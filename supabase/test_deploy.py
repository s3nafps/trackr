"""Run against a disposable local PostgreSQL cluster. Production secrets are never read."""
from contextlib import closing
from hashlib import sha256
import os
from pathlib import Path
import ssl
import tempfile
import unittest

import psycopg2

from deploy import BASELINE, PROJECT, ROOT, Stop, connection_options, database_error, deploy, migrations


class Deployment(unittest.TestCase):
    def test_safe_diagnostics(self):
        for message, expected in (
            ("FATAL: password authentication failed for user", "authentication"),
            ("SSL error: certificate verify failed", "certificate"),
            ("server certificate does not match host name", "certificate"),
            ("FATAL: Tenant or user not found", "pooler"),
            ("could not translate host name", "DNS"),
            ("connection timed out", "timeout"),
            ("unexpected error", "connection"),
        ):
            with self.subTest(message=message):
                diagnostic = database_error(psycopg2.OperationalError(message + " private-value"))
                self.assertIn(expected, diagnostic)
                self.assertNotIn("private-value", diagnostic)

    def test_target(self):
        uri = f"postgresql://postgres.{PROJECT}:pass%40word@aws-0-region.pooler.supabase.com:5432/postgres"
        self.assertEqual(connection_options(uri)["password"], "pass@word")
        self.assertEqual(connection_options(uri + "?sslmode=disable")["sslmode"], "verify-full")
        pem = Path(connection_options(uri)["sslrootcert"]).read_text()
        self.assertEqual(pem.count("-----BEGIN CERTIFICATE-----"), 1)
        self.assertEqual(sha256(ssl.PEM_cert_to_DER_cert(pem)).hexdigest(),
                         "807025ad50d4ed219d2c9c7d299c004f824eb00cf7f65afef607d07b72e6cafa")
        for bad in ("", uri.replace(PROJECT, "other"), uri.replace("5432", "6543"), uri.replace(".com", ".com.invalid")):
            with self.assertRaises(Stop):
                connection_options(bad)

    def test_migrate(self):
        host = os.environ.get("TEST_PG_SOCKET", "127.0.0.1")
        self.assertTrue(host == "127.0.0.1" or host.startswith("/"))
        with closing(psycopg2.connect(host=host, port=os.environ.get("TEST_PG_PORT", "5432"),
                                      user="postgres", dbname="postgres", password="local-test-only")) as db:
            self.exercise(db)

    def exercise(self, db):
        files = migrations()
        with self.assertRaises(Stop):
            deploy(db, "apply", files)
        with db, db.cursor() as cur:
            cur.execute("""
                create role anon;
                create role authenticated;
                create schema auth;
                create table auth.users(id uuid primary key, email text, raw_user_meta_data jsonb);
                create function auth.uid() returns uuid language sql stable as $$
                    select (current_setting('request.jwt.claims',true)::jsonb->>'sub')::uuid
                $$;
                grant usage on schema auth to authenticated;
                alter default privileges in schema public grant all on tables to authenticated;
                create publication supabase_realtime
            """)
            for version, path in files.items():
                if version <= BASELINE:
                    cur.execute(path.read_text())
        deploy(db, "plan", files)
        # Production still has the single-profile RPC. ProfileRepository supports both formats.
        with db, db.cursor() as cur:
            cur.execute("drop function public.my_profile()")
            cur.execute(files["20261009000001"].read_text())
        deploy(db, "plan", files)
        with db, db.cursor() as cur:
            cur.execute("grant execute on function public.my_profile() to anon")
        with self.assertRaises(Stop):
            deploy(db, "plan", files)
        with db, db.cursor() as cur:
            cur.execute(files["20261101000001"].read_text())
        with self.assertRaises(Stop):
            deploy(db, "verify", files)
        with tempfile.TemporaryDirectory() as tmp:
            broken = Path(tmp) / "20991231000000_broken.sql"
            broken.write_text("select 1/0")
            with self.assertRaises(psycopg2.errors.DivisionByZero):
                deploy(db, "apply", {**files, "20991231000000": broken})
            with db, db.cursor() as cur:
                cur.execute("select to_regclass('public.night_votes'), to_regclass('trackr_deploy.applied')")
                self.assertEqual(cur.fetchone(), (None, None))
            deploy(db, "apply", files)
            deploy(db, "apply", files)
            deploy(db, "verify", files)
            with self.assertRaises(Stop):
                deploy(db, "apply", {**files, "20261213000001": broken})
        # The older test files signal success with an intentional exception to roll back fixtures.
        for path in sorted((ROOT / "tests").glob("*.sql")):
            with self.subTest(script=path.name):
                try:
                    with db, db.cursor() as cur:
                        cur.execute(path.read_text())
                except psycopg2.errors.RaiseException as exc:
                    self.assertRegex(exc.diag.message_primary, r"^[A-Z_]+_TESTS_PASSED$")
                print("Passed", path.name)


if __name__ == "__main__":
    unittest.main()

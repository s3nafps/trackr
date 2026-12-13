"""Deploy Trackr SQL after the manually installed 1.18 baseline. Requires psycopg2."""
import argparse
from contextlib import closing
from hashlib import sha256
import os
from pathlib import Path
import re
from urllib.parse import unquote, urlsplit

import psycopg2

ROOT = Path(__file__).resolve().parent
BASELINE = "20261102000001"
PROJECT = "xxmosmbtgojzhvzgnxuf"
TABLES = ("night_votes", "watch_parties", "episode_reviews", "showcases")


class Stop(Exception):
    """Safe, credential-free diagnostic for the workflow log."""


def database_error(error):
    # libpq connection errors often lack SQLSTATE. Never log the raw diagnostic.
    if error.pgcode:
        return f"Database check failed (SQLSTATE {error.pgcode})."
    message = str(error).lower()
    for markers, reason in (
        (("certificate", "unknown ca"), "TLS certificate verification failed"),
        (("tenant or user not found",), "pooler did not recognize the project or user"),
        (("authentication failed", "invalid password", "wrong password", "sasl authentication"),
         "database authentication failed; check the database password and URL encoding"),
        (("could not translate host", "name resolution"), "DNS lookup failed"),
        (("too many connections", "max client", "pool timeout"), "pooler connection limit"),
        (("timeout", "timed out"), "connection timeout"),
        (("connection refused",), "connection refused"),
        (("ssl", "tls"), "TLS negotiation failed"),
    ):
        if any(marker in message for marker in markers):
            return f"Database check failed: {reason}."
    return "Database check failed: unclassified connection error."


def connection_options(uri):
    # Only allow Trackr's Supabase session pooler. Ignore DSN options that could override TLS.
    try:
        url = urlsplit(uri)
        valid = (url.scheme in {"postgres", "postgresql"} and url.port == 5432
                 and url.username == f"postgres.{PROJECT}" and url.path == "/postgres"
                 and re.fullmatch(r"[a-z0-9-]+\.pooler\.supabase\.com", url.hostname or "")
                 and url.password and not url.fragment)
    except ValueError:
        valid = False
    if not valid:
        raise Stop("Set SUPABASE_DB_URL to the Trackr Session pooler URI (port 5432) with an encoded password.")
    return dict(host=url.hostname, port=5432, user=url.username, dbname="postgres",
                password=unquote(url.password), sslmode="verify-full",
                sslrootcert="/etc/ssl/certs/ca-certificates.crt", connect_timeout=15)


def migrations():
    files = {}
    for path in sorted((ROOT / "migrations").glob("*.sql")):
        match = re.fullmatch(r"(\d{14})_[a-z0-9_]+\.sql", path.name)
        if not match or match[1] in files:
            raise Stop("Expected a unique 14-digit version and lowercase name for each SQL file.")
        files[match[1]] = path
    if BASELINE not in files:
        raise Stop("Missing the Trackr 1.18 database baseline.")
    return files


def check_baseline(cur):
    # Some migrations were run in the SQL editor and never registered with the CLI.
    cur.execute("""
        select to_regclass('public.shared_list_items') is not null
           and to_regclass('public.shared_list_members') is not null
           and to_regclass('public.watch_events') is not null
           and to_regprocedure('public.is_list_member(uuid)') is not null
           and to_regprocedure('public.are_friends(uuid,uuid)') is not null
           and to_regprocedure('public.delete_account()') is not null
           and to_regprocedure('public.social_notifications(timestamptz)') is not null
           and exists (
               select from pg_proc where oid = to_regprocedure('public.my_profile()')
                 and prorettype = to_regtype('public.profiles') and prosecdef
                 and has_function_privilege('authenticated', oid, 'execute')
                 and not has_function_privilege('anon', oid, 'execute')
           )
           and (select count(*) from information_schema.columns where table_schema = 'public'
                and table_name = 'list_entries' and column_name in ('notify','completed_at','rewatch_count')) = 3
    """)
    if not cur.fetchone()[0]:
        raise Stop("The hosted database is missing Trackr prerequisites. Check its 1.18 schema before deploying.")


def check_movie_night(cur):
    cur.execute("""
        select c.relname from pg_class c join pg_namespace n on c.relnamespace=n.oid
        where n.nspname='public' and c.relname=any(%s) and c.relrowsecurity
          and (select count(*) from pg_policy p where p.polrelid=c.oid) >= 2
          and not has_table_privilege('anon', c.oid, 'select')
          and has_table_privilege('authenticated', c.oid, 'select')
    """, (list(TABLES),))
    if {row[0] for row in cur} != set(TABLES):
        raise Stop("Movie Night table, policy or grant verification failed.")


def deploy(conn, mode, files):
    new = {v: (path, path.read_bytes()) for v, path in files.items() if v > BASELINE}
    with conn, conn.cursor() as cur:
        if mode != "apply":
            cur.execute("set transaction read only")
        cur.execute("set local lock_timeout = '10s'")
        cur.execute("set local statement_timeout = '90s'")
        if mode == "apply":
            cur.execute("select pg_advisory_xact_lock(hashtext('trackr.deploy'))")
        check_baseline(cur)
        cur.execute("select to_regclass('trackr_deploy.applied')")
        applied = {}
        if cur.fetchone()[0]:
            cur.execute("select version, digest from trackr_deploy.applied order by version")
            applied = dict(cur)
        if list(applied) != list(new)[:len(applied)]:
            raise Stop("The hosted migration history diverges from this checkout. Refusing to deploy.")
        pending = []
        for version, (path, sql) in new.items():
            digest = sha256(sql).hexdigest()
            if version not in applied:
                pending.append((version, path.name, digest, sql))
            elif applied[version] != digest:
                raise Stop(f"Already deployed migration changed: {path.name}")
        print("Pending migrations:", ", ".join(row[1] for row in pending) or "none")
        if pending and mode == "plan":
            return
        if pending and mode == "verify":
            raise Stop("The hosted database still has pending migrations.")
        if pending:
            cur.execute("""
                create schema if not exists trackr_deploy;
                revoke all on schema trackr_deploy from public, anon, authenticated;
                create table if not exists trackr_deploy.applied (
                    version text primary key, filename text not null, digest text not null,
                    applied_at timestamptz not null default now()
                );
                revoke all on trackr_deploy.applied from public, anon, authenticated
            """)
            for version, filename, digest, sql in pending:
                print("Applying", filename, flush=True)
                cur.execute(sql.decode("utf-8"))
                cur.execute("insert into trackr_deploy.applied(version,filename,digest) values (%s,%s,%s)",
                            (version, filename, digest))
            cur.execute("notify pgrst, 'reload schema'")
        check_movie_night(cur)
    print("Verified Movie Night tables, row security and grants.")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=("plan", "apply", "verify"))
    mode = parser.parse_args().mode
    files = migrations()
    options = connection_options(os.environ.pop("SUPABASE_DB_URL", ""))
    with closing(psycopg2.connect(**options)) as conn:
        deploy(conn, mode, files)
        if mode == "apply":
            deploy(conn, "verify", files)


if __name__ == "__main__":
    try:
        main()
    except Stop as error:
        raise SystemExit(str(error)) from None
    except psycopg2.Error as error:
        raise SystemExit(database_error(error)) from None

# Trackr database deployments

The [Supabase migrations workflow](https://github.com/s3nafps/trackr/actions/workflows/supabase.yml) tests the upgrade on disposable PostgreSQL 17 before deploying changes to the Trackr project. A push to main that changes a migration runs the workflow. Manual runs on main offer **plan**, **apply** and **verify**. Plan and verify are read-only. Verify fails if any changes are pending. Check the successful deployment and CI for the release commit before tagging an APK.

## One-time setup

1. In [GitHub Environments](https://github.com/s3nafps/trackr/settings/environments), create or open `supabase-production`. Restrict deployments to **Selected branches and tags** with only the **branch** `main`. Restrict who can merge changes to main. A workflow on that branch could use the database credential.
2. In [Supabase](https://supabase.com/dashboard/project/xxmosmbtgojzhvzgnxuf), choose **Connect** and the **Session pooler** URI on port 5432. Replace the password placeholder with the database password, percent-encoding reserved characters locally. Keep the result private.
3. Add the URI to GitHub as the **environment secret** `SUPABASE_DB_URL`. The app and Android release jobs have no need for this credential.
4. Run **plan** on main and review the filenames. Run **apply** if the migration has not already been deployed by the push. The workflow verifies the schema after committing. Use **verify** to repeat that check.

## Database TLS

The migration client uses `verify-full` with the [Supabase production root certificate](https://supabase-downloads.s3-ap-southeast-1.amazonaws.com/prod/ssl/prod-ca-2021.crt) in `prod-ca-2021.crt`. This public certificate applies only to the migration connection. It expires on April 26, 2031. When Supabase rotates the root, download its replacement from **Database settings → SSL Configuration** and verify its SHA-256 fingerprint before updating the certificate and the test in `test_deploy.py`.

## Migration history

This project's baseline through `20261102000001` was installed using a mix of Supabase tools and the SQL editor. The workflow checks for the expected schema before proceeding. It does not replay those files or rewrite Supabase CLI history. Fresh installations need the baseline first.

Add a new, higher 14-digit version followed by an underscore and a lowercase name. Keep SQL transactional, without explicit commits. The deployment takes a database lock, executes all pending migrations and records their filenames and SHA-256 hashes in `trackr_deploy.applied` in one transaction. An error before commit rolls back that batch. Re-running an unchanged deployment verifies the current state. Never edit or delete applied migrations. Add a corrective migration instead.

If a change has already been applied outside this workflow, stop and reconcile the actual schema and deployment history before proceeding. Avoid running another migration tool on the same files.

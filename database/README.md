# KNOUX AI — local database contract

This documents the app's on-device persistence so the privacy policy and the
code cannot drift apart.

## What is stored, and where

- **Room** (`app/src/main/java/com/knoux/ai/database/AppDatabase.kt`), database
  file `knoux_audit.db`, in the app's private data directory.
- Version **2**, `exportSchema = true`, schemas under `app/schemas/`.
- Entities: scan sessions, observed items, operation requests, item outcomes,
  scoped grants, storage snapshots, battery samples, permission events, feature
  capabilities.

## Encryption — the honest statement

The Room database is **not** encrypted with SQLCipher and this project makes no
such claim. Its protection is Android's per-app sandbox plus the device's own
disk encryption and screen lock.

Only two things are encrypted with an Android Keystore (AES-GCM) key:

- the account session token (`KnouxSessionStore`), and
- the AI-provider API-key vault (`CredentialVault`).

This matches the privacy policy, which explicitly says the database is not
additionally encrypted.

## Migrations

- `MIGRATION_1_2` exists (adds `battery_samples`).
- There is **no** `fallbackToDestructiveMigration`. Any future schema change
  must ship an explicit migration **and** bump the Room version, or the app will
  crash on upgrade. Keep `app/schemas/` committed so migrations stay testable
  (`AppDatabaseMigrationJvmTest` compares generated SQL to the exported schema).

## Backup

Room is excluded from Android backup for both transports: `filtered_backup.xml`
(API ≤ 30) and `data_extraction_rules.xml` (API ≥ 31). See the privacy policy's
Backup paragraph.

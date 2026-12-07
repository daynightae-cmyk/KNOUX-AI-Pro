# Account deletion — KNOUX AI

Google Play requires an account-deletion path (in-app **and** a publicly reachable
web page) for any app that offers account creation. KNOUX AI offers optional
Supabase sign-in, so both are provided here.

## In-app path (implemented in this repository)

`Settings → حذف الحساب` (`Delete account`).

- Route: `delete-account` (`MainActivity.DELETE_ACCOUNT_ROUTE`).
- Screen: `app/src/main/java/com/knoux/ai/ui/v2/DeleteAccountScreen.kt`.
- Network call: `KnouxAuthApi.eraseMyAccount()` →
  `POST {supabaseUrl}/rest/v1/rpc/ka_erase_my_account` with the user's own JWT.
- SQL: `database/supabase/003_account_erasure.sql` — `security invoker`, so RLS
  scopes the deletes to `auth.uid()`. The function returns per-table counts, which
  the screen shows as the real audit receipt. It then signs the user out locally.
- Test: `AccountErasureContractTest` pins all of the above.

Deliberately **not** done from the client: deleting the `auth.users` row. That
needs the `service_role` key, which must never ship in the app. It is a
server-side owner step (`supabase.auth.admin.deleteUser(userId)`).

## Web path (owner must publish)

A ready page is provided at `play-console/web/delete-account.html`. Host it at:

- `https://knoux.ai/delete-account.html` (Arabic + English on one page)

Then set the Play Console "Data deletion URL" to that address.

## Owner actions before review

1. Apply `database/supabase/001_core.sql`, `002_rls.sql`, `003_account_erasure.sql`
   to the production project (see `database/supabase/README_DEPLOYMENT.md`).
2. Publish `delete-account.html` at the URL above.
3. Set the Data-deletion URL in the Play Console listing.
4. Decide the operational path for the `auth.users` deletion request (manual admin
   or an Edge Function running with the service role), and respond within 30 days.

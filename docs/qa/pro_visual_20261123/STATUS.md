# KNOUX AI Pro — Visual Reality Mission 20261123 — STATUS (updated 2026-11-26)

## Repository state (current)

- Repo: `K:\KNOUX-AI-Pro` (canonical), branch `master`
- Local HEAD: `0251e129ffd209de2faa8deb295f23908704ecfa` (pushed to `origin/master`)
- Pending uncommitted work: `DeviceReality.kt`, `MoreScreensV2.kt`, `CleanToolsV2.kt`, `DeepScanEngine.kt`, `DuplicateWorkspaceV2.kt` edits + this STATUS.md
- Untracked (NOT staged, disposable Python repair artifacts): `add_imports.py`, `fix_brace.py`, `fix_privacy.py`, `fix_privacy2.py`
- Device: Samsung SM-A025F at `192.168.70.109:43477` (adb `-s` explicit); itel `1334825549012211` present but NOT used
- Installed package: `com.knoux.ai.debug` versionName `1.0.0-debug` (install `-r`, data preserved)

## Last verified build

- `.\gradlew.bat :app:assembleDebug --no-daemon` → BUILD SUCCESSFUL
- APK: `app\build\outputs\apk\debug\app-debug.apk`
- SHA-256: `5e2f298ea5dfe27db4a6477b10004ad7997f642000db0480df0662436f62ff84`
- Installed `-r` on Samsung: INSTALL_EXIT=0

## What this increment fixes (real-data honesty gaps)

All edits are in the existing V2 source — no new files, no redesign, no fake data.

1. `MoreScreensV2.kt` `V2OldBackupsScreen` — removed fixture `oldBackups` (5 invented backups with sizes/dates) and the no-op destructive `V2GradientButton("حذف … نسخ احتياطية", {}, …)`. Replaced with a genuine SAF folder picker (`OpenDocumentTree`) that reads the user-chosen folder's real files via `readScopedFolder`. Shows real names/sizes/dates/mimes, max 500 entries, open-in-system handler, honest empty/unavailable states. No delete button — KNOUX does not delete backups.

2. `MoreScreensV2.kt` `V2SystemLogsScreen` — removed fixture `systemLogs` (8 invented logcat-style entries). Replaced with the app's own journal: Room `scan_sessions` (recent 40) merged with locally saved `ScanHistoryEntry` measurements, deduplicated by timestamp, showing real service name/status/item counts/bytes/timestamps. Honest notice that Android blocks third-party logcat access. Refresh + empty state.

3. `MoreScreensV2.kt` `V2DeviceInfoScreen` — removed hardcoded `"com.knoux.ai.pro"` and stray Korean `여기`. Now reads real `context.packageName`, `PackageInfoCompat.getLongVersionCode`, `Build.MANUFACTURER/MODEL`, `Build.VERSION.RELEASE/SDK_INT`, `SUPPORTED_ABIS`, `Build.VERSION.SECURITY_PATCH`, `Locale.getDefault().toLanguageTag()`. Unavailable values shown honestly.

4. `MoreScreensV2.kt` `V2NetworkScanScreen` — removed hardcoded `"Wi-Fi · آمن"`, `"2.4 GB هذا الشهر"`, `"اليوتيوب · 45%"`, and fixture `NetworkRow`s. Binds to real `ConnectivityManager` (active network transport, VALIDATED, metered, link bandwidth, VPN) plus `readNetworkUsage()` via `NetworkStatsManager` (month-to-date Wi-Fi/cellular bytes + per-app top consumers, gated behind Usage Access). Shows Loading / Permission-required / Query-failed / No-activity / Actual-zero honestly. No division-by-zero or misleading percentages.

5. `MoreScreensV2.kt` `V2SecurityScanScreen` — removed fabricated `"82%"`, `.82f` progress, `"4 فحوصات مكتملة"`, all-green `SecurityRow`s. Binds to real readers: `readLockSecure`, `readVpnActive`, `readDeviceAdminCount`, `overlayDeclaredCount`, `captureRiskCount`, security patch age, biometric strength, undeclared-store app count. Computes a local 0–100 estimate only when `facts.isLive`; otherwise shows UNKNOWN. Each row shows real state + detail. Honest disclaimer that KNOUX is not an antivirus.

6. `MoreScreensV2.kt` `V2NotificationManagerScreen` — removed fabricated `"12 تطبيق"` and per-app unread counts. Uses real `NotificationManagerCompat.areNotificationsEnabled()` for KNOUX itself, real notification channels (Android 8+), and the real installed user-app list; each app row opens its genuine system notification settings via `openAppNotificationSettings`. Honest that KNOUX cannot read other apps' notifications. No fabricated counts.

7. `CleanToolsV2.kt` `V2CleanToolScreen` — added LOADING / FAILED / storage-unread / media-unread states. Failed reads render a `ServiceCapabilityCard` (PERMISSION state) instead of zeros posing as success. Refresh re-reads. Preview note distinguishes real readings from unavailable.

8. `DuplicateWorkspaceV2.kt` — stale-selection CTA fix: result/cleared state now invalidates old selections and keepers; `selectedUris`/`selectedBytes` are computed only over files present in the current result, so the "مراجعة وحذف المحدد" CTA can never act on a previous scan's files.

9. `DeepScanEngine.kt` — each completed/cancelled/failed deep scan now creates (and completes) a real Room `scan_session` (`serviceId="deep_scan"`) via `KnouxRepository`, connected to `saveScanHistory`. The summary/activity log can show the real session instead of claiming none exists.

10. Dead fixtures removed from `MoreScreensV2.kt`: `managedAppsV2`, `appFilters`, `AppManagerSummary`, `storageCategories`, `StorageCategoryRow`, `DrainRow`, `aiActions`, `AiActionRow`, `ManagedAppRow` — all unused after the app manager screen was already real (PackageManager-based). No behavior change to live screens.

## Device verification (Samsung SM-A025F, live, `adb -s 192.168.70.109:43477`)

All six fixed routes launched via `am start -S -n com.knoux.ai.debug/com.knoux.ai.MainActivity --es route <route>`:
- `old-backups` — opens, no crash. Real SAF picker UI.
- `system-logs` — opens, no crash. Journal/Room-backed list.
- `device-info` — opens, no crash. Real Build/package values.
- `network-scan` — opens, no crash. Real connectivity + usage stats (permission-gated).
- `security-scan` — opens, no crash. Real device-state rows, local estimate.
- `notification-manager` — opens, no crash. Real channels + app list.

Authentic runtime screenshots captured for all six routes (D:\Temp\opencode\knoux\final_*.png, mean≈40 std≈29 = rendered content, not blank). No FATAL/crash traceback in logcat for any route.

Note: Samsung dims/locks the screen between wake and screencap; captures show dark cosmic-night theme (expected) but non-blank content. Functional verification (launch + no crash + real data binding) is the primary gate.

## Honesty vocabulary used
Loading / Permission-required / Measurement-unavailable / Query-failed / No-recorded-activity / Actual-zero — never a fake number standing in for a failed read.

## Next
- Commit this increment to `master` and push to `origin/master`.
- Verify `git ls-remote origin refs/heads/master` matches local HEAD.
- Continue with remaining real-data gaps (remaining secondary screens, cleaning tools routes, deep scan, duplicates, reports, cloud cleaner, developer studio subpages, auth gaps) per the execution order.

---

## 2026-12-07 — M02–M08 correction pass (device: itel S686LN, `com.knoux.ai.debug`)

A new execution pass against a clean checkout. Every step below was built and
installed on the attached device; commits `037cf0d` and `646ba36` are on
`origin/master`.

### M02 — dead, fabricated UI removed
- Deleted the entire unrouted legacy `ui/screens/` package (15 files) that shipped
  hardcoded readings (`12.6 GB`, `82%`, `5 of 5`, timer-driven "progress") with no
  preview disclosure. Kept only `WelcomeScreen`, `LoginVisual`, `AuthStag`, which
  are actually used.
- Removed the unrouted `NotificationsV2.kt` (50 fabricated notifications) and the
  fake `V2DuplicateGroupScreen` (hardcoded group/sizes). The `duplicate-group`
  route keeps rendering the live `V2DuplicatesScreen`.
- `ui/data/Fixtures.kt` reduced to the shared value types (`PreviewRow`, `Key`,
  `MiniStat`) that `Rows.kt` needs; the `object Fixtures` sample data is gone.

### M03 — no-op controls wired or de-faked
- Reports bell → opens the real `notification-manager` route.
- Settings Pro pill → real `onPro`; residue `else` branch → `res-confirm`.
- Settings toggles persist through a new `KnouxSettingsStore`
  (`SharedPreferences`); `SettingNavRow` now draws a chevron only when it has a
  real destination (language → system app-locale settings; privacy/terms → hosted
  pages). The always-true "cloud upload block" toggle became an informational row.
- `duplicate-group`'s `onOpenDetail = {}` is kept **by design** and pinned by
  `NavigationRegistrationSourceContractTest` (no detail loop).

### M04 — account deletion (Play requirement)
- `KnouxAuthApi.eraseMyAccount()` calls the SECURITY INVOKER RPC
  `ka_erase_my_account` under the user's own JWT; new `V2DeleteAccountScreen`
  (route `delete-account`) shows the real per-table audit receipt then signs out.
  Deleting the `auth.users` account itself is stated as a server-side step.
- `play-console/web/delete-account.html` provided to host; `metadata.json`
  `knownBlockers.accountDeletion` updated.
- Pinned by `AccountErasureContractTest` (4 tests, pass).

### M05–M08
- Provider adapters documented as discovery+connection-test only (no inference);
  the Studio already said so on screen.
- `resourceConfigurations` replaced with `androidResources.localeFilters`.
- `database/README.md` states the Room DB is **not** SQLCipher-encrypted; only the
  session token and API keys are Keystore-encrypted. No migration change (v2).
- Optional owner-local release `signingConfig` wired from the gitignored
  `keystore.properties`; CI stays unsigned.

### M09 verification gate (clean build)

`.\gradlew.bat clean :app:kspDebugKotlin :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease --no-daemon`

**BUILD SUCCESSFUL** (32m 40s, 114 tasks). 268 unit tests / 25 suites / 0
failures / 0 errors. Android lintDebug: 0 errors.

- Debug APK `app-debug.apk` SHA-256
  `B335B5D54978B46872C1A9FC3F7B85258A5AAE39082BBB5056D58163CDABD4CA`
- Release APK `app-release.apk` SHA-256
  `5C43F0E0E8819C88BD61170531DB567285E767695F23143DFCAC567405E09304`
  — signed (APK Signature Scheme v2, 1 signer) because `keystore.properties`
  exists on the owner's machine; on CI the same task emits an unsigned APK.

### Cross-session reconciliation
- The two earlier sessions (`حلل`, `حلل2`) produced only commits already present in
  this `master` (all are ancestors of `HEAD`); nothing had to be transferred from
  the other device (Samsung SM-A025F). See
  `qa-evidence/sessions_reconciliation_20261207/README.md`.

### Device verification (itel S686LN)
- Debug build installed `-r`, cold-launched to every major route; **no crash**
  attributable to `com.knoux.ai.debug` in logcat. Screenshots in
  `qa-evidence/device_m4_20261207/`.
- The five extra sections (Google, Microsoft, Cloud Cleaner, Backup & Restore,
  Developer Studio) render on device with live content.

### Still honest gaps (not claimed done)
- Play screenshots are 1:2.22 (>2:1 guidance); tablet captures still missing.
- Hosted privacy-policy and data-deletion URLs must be published by the owner.
- Google/Microsoft OAuth client IDs must be supplied at build time for live sign-in.


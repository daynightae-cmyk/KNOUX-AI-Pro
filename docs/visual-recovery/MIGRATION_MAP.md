# PHOENIX — Original Visual DNA Migration Map

Compact execution map for the source-level convergence of the original
(itel) KNOUX AI Pro visual identity with the modern functional repository.
This file is an execution aid, not the deliverable — no value here replaces
a real device check.

## Donor identity (verified on the itel, read-only)

| Field | Value |
|---|---|
| Donor device | itel S686LN · Android 15 · serial `1334825549012211` |
| Donor package | `com.knoux.ai.debug` (`1.0.0-debug`, versionCode 1) |
| Non-donor | `com.knoux.ai` `0.1.0-preview` — installed for a secondary/clone user, no launcher activity for user 0, renders black. Not the visual donor. |
| Extracted APK | `K:\_knoux_recovery\donor_apk\com.knoux.ai.debug_1.0.0-debug_base.apk` (28.39 MB) |
| SHA-256 | `D2CBBA75…1AD01` (full value in the build evidence log) |
| Splits | none — single base APK (`pm path` returned one entry) |
| Donor screenshot | `K:\_knoux_recovery\2026-11-29_donor_evidence\B_debug_1.0.0_debug.png` |

The donor’s `res/drawable*` PNG set is **byte-identical** to the repository’s
`app/src/main/res/drawable-nodpi` (52 files compared by SHA-256). The visual
regression was never in the artwork — it was in the Compose composition.

## Matching source

| Field | Value |
|---|---|
| Matching Home source | `git show 8bc2200:app/src/main/java/com/knoux/ai/ui/v2/HomeV2.kt` — `HomeServiceMini` ×10, `HomeServiceGridRow(firstRow/secondRow)`, `DeviceHealthCard()`, `HomeScanCenterpiece()` + `HomeScanOrb()` (`knoux_symbol_alpha` 45dp, "فحص ذكي شامل" / "Deep Scan"). |
| Extracted copy | `K:\_knoux_recovery\donor_source_8bc2200\HomeV2.kt` |
| Provenance note | The donor shipped **hardcoded** values (`46.8 GB / 72.4 GB`, `5.6 GB / 8 GB`, `93%`, ring `92%`, chip `72%`). Those were intentionally replaced by real `DeviceFacts` reads in later commits — the migration restores the **layout**, never those constants. |

## Screen-by-screen map

| ORIGINAL_SCREEN | ORIGINAL_PACKAGE | ORIGINAL_ASSETS | MATCHING_SOURCE | CURRENT_COMPOSABLE | CURRENT_VIEWMODEL | CURRENT_ROUTE | FUNCTIONAL_ENGINE | MIGRATION_STATUS | ACTUAL_VISUAL_EVIDENCE |
|---|---|---|---|---|---|---|---|---|---|
| Home | com.knoux.ai.debug | knoux_stag_home, knoux_symbol_alpha, knoux_home_icon_* (duplicate/privacy/clean/storage/battery/ai), knoux_svc_residue/apps/deepscan | 8bc2200 HomeV2.kt | `V2HomeScreen` (HomeV2.kt) | `rememberDeviceFacts` + activity-scoped `DeepScanViewModel` | `home` | DeviceReality, DeepScanEngine | MIGRATED — donor 2×5 grid, full-width health glass, K orb with real scan chip, Insights/Protection side cards, donor header (bell+profile left, menu+crown right) | `K:\_knoux_recovery\2026-11-29_phoenix\PHONE_home.png` |
| Clean | com.knoux.ai.debug | knoux_sec1_* | 8bc2200 + SectionHubRef | `V2CleanHubScreen` → `V2SectionHubRefScreen` | SectionServiceViewModel family | `clean` | SmartClean workflow | COSMIC IDENTITY PRESENT — same Ref* system, layout retained | pending capture |
| Tools | com.knoux.ai.debug | knoux_sec5_* | SectionHubRefV2 | `V2ToolsHubScreen` → `V2ToolsHubRefScreen` | SectionServiceViewModel family | `tools` | device readers | COSMIC IDENTITY PRESENT + 4 extra services relocated here | pending capture |
| Reports | com.knoux.ai.debug | knoux_sec10_* | SectionHubRefV2 | `V2ReportsScreen` | ReportsJournal / Room | `reports` | KnouxRepository | COSMIC IDENTITY PRESENT | pending capture |
| PRO | com.knoux.ai.debug | crown + gold | DesignSystem `ProTheme` | `V2ProScreen` | Pro state | `pro` | — | **OPEN** — still renders the brown/gold world, must move to cosmic violet + gold accents | pending |
| Deep Scan | com.knoux.ai.debug | knoux_symbol_alpha | DeepScanEngine (current) | `V2DeepScanScreen` | `DeepScanViewModel` (now shared with Home) | `deepscan` | DeepScanEngine | SHARED ENGINE — Home orb starts the same engine | pending |
| Residue (M03) | com.knoux.ai.debug | knoux_svc_residue | ResidueSafety + ResidueSharedViewModel | `V2ResidueScreen` | `ResidueSharedViewModel` | `residue` | Residue safety contract A–H | PRESERVED — 29 regression tests green (forced run) | test log |
| Duplicates (M02) | com.knoux.ai.debug | knoux_home_icon_duplicate | DuplicateWorkspaceViewModel | `V2DuplicatesScreen` | `DuplicateWorkspaceViewModel` | `duplicates` | MediaStore + consent | PRESERVED | pending |
| Privacy (M04) | com.knoux.ai.debug | knoux_home_icon_privacy | SectionHubRef | `V2PrivacyScreen` | SectionServiceViewModel | `privacy` | PackageManager audit | COSMIC IDENTITY PRESENT | pending |
| App Manager (M05) | com.knoux.ai.debug | knoux_svc_apps | SectionHubRef | `V2AppManagerScreen` | SectionServiceViewModel | `appmanager` | PackageManager | COSMIC IDENTITY PRESENT | pending |
| Battery (M06) | com.knoux.ai.debug | knoux_home_icon_battery | SectionHubRef | `V2BatteryScreen` | SectionServiceViewModel | `battery` | BatteryManager | COSMIC IDENTITY PRESENT | pending |
| Storage (M01) | com.knoux.ai.debug | knoux_home_icon_storage | SectionHubRef | `V2StorageScreen` | `StorageAnalyzerViewModel` | `storage` | StatFs / MediaStore | COSMIC IDENTITY PRESENT | pending |
| AI Optimization (M09) | com.knoux.ai.debug | knoux_home_icon_ai | SectionHubRef | `V2AiScreen` | SectionServiceViewModel | `ai` | live recommendations | COSMIC IDENTITY PRESENT | pending |

## Rules held during this migration

1. The donor APK was never modified, uninstalled, replaced or cleared on the itel.
2. No static screenshot implementation: every control is a real Compose control.
3. No fabricated numbers: the donor's hardcoded 92% / 72% / 46.8 GB are gone and
   replaced by live `DeviceFacts` reads of the Samsung.
4. No second service engine: Home and the Deep Scan screen share one
   `DeepScanViewModel` (activity scope).
5. The M03 safety contract (operation identity, consent, stale-confirmation
   rejection, protected-item enforcement, real history) is untouched.

## Defects found on the real device and how they were fixed

| Defect | Root cause | Fix |
|---|---|---|
| Home health panel stuck on «جاري القراءة / غير متاح» and an empty gauge | `readDeviceFacts` measures packages, MediaStore and caches in one pass; on the SM-A025F that takes many seconds, and the panel only ever saw the finished snapshot | `readQuickDeviceFacts` publishes battery + storage + RAM (single system calls) first; the heavy read then refines the same snapshot |
| Bottom tab highlighted «الأدوات» while Home was on screen | The system restores the previous session's navigation back stack; the debug route painted Home while the restored stack still pointed at a tools route | The navigation controller is keyed on the debug route (`key(shellStartRoute)`), so an inspection route always starts from a clean stack. A normal launch keeps the session restore |
| The Tools hub opened as a blank dark screen | Same restore artifact: the restored stack pointed at a route that no longer exists | Same fix — verified by launching with `--activity-clear-task` (Tools hub renders fully) |
| The stag collided with the centred «KNOUX AI Pro» wordmark and the crown | The recovered stag was scaled 186×233dp at a 34dp offset | Stag is now 152×190dp at a 44dp offset; the lit ground ridge follows the new hoof line |

## Evidence

| Capture | Device | File |
|---|---|---|
| Donor Home (reference) | itel `1334825549012211` | `K:\_knoux_recovery\2026-11-29_donor_evidence\B_debug_1.0.0_debug.png` |
| Migrated Home (before the three fixes) | Samsung `192.168.70.109:43477` | `K:\_knoux_recovery\2026-11-29_phoenix\PHONE_home.png` |
| Migrated Home (clean stack) | Samsung | `K:\_knoux_recovery\2026-11-29_phoenix\PHONE_home_cleartask.png` |
| Tools hub with the four relocated services | Samsung | `K:\_knoux_recovery\2026-11-29_phoenix\PHONE_route_tools2.png` |
| Forced M03 safety test (26 tasks executed) | JVM | `K:\_knoux_recovery\logs\m03_safety_test_forced.log` |


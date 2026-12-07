# Visual parity audit — 2026-12-08

Static mapping of every approved reference to its implemented route, so the
runtime visual gate (`docs/qa/VISUAL_GATE_PRO.md`) can be run route-by-route on a
device. "Data-bound" means the route reads `DeviceReality` / Room or an Android
API for real; "static" means it renders fixed structure only. This document does
**not** claim pixel parity — that is decided by comparing a runtime capture to the
reference on a device.

## Primary reference set — `design/refs20_complete/`

| # | Reference | Route / screen | Data | Runtime capture |
|---|---|---|---|---|
| 01 | Splash_Logo_Smile | splash + `splash/KnouxSplash` | static (brand animation) | pending |
| 02 | Home_Dashboard | `home` (`HomeV2`) | data-bound | ✅ `device_m4/01-home` |
| 03 | Privacy_Sweep | `privacy` (`V2PrivacyScreen`) | data-bound (PackageManager) | ✅ `device_m4/05-privacy` |
| 04 | Duplicate_Files_Finder | `duplicates` (`V2DuplicatesScreen`) | data-bound (MediaStore + SHA-256) | ✅ `device_m4/07-duplicates` |
| 05 | Deep_Scan | `deepscan` (`V2DeepScanScreen`) | data-bound (staged real reads) | ✅ `device_m4/02-deepscan` |
| 06 | Reports_Insights | `reports` (`V2ReportsScreen`) | data-bound (Room) | ✅ `device_m4/11-reports` |
| 07 | App_Residue_Cleanup | `residue` (`ResidueScreens`) | data-bound + SAF | ✅ `device_m4/08-residue` |
| 08 | Storage_Analyzer | `storage` (`V2StorageScreen`) | data-bound (StatFs + MediaStore) | ✅ `device_m4/04-storage` |
| 09 | Battery_Saver | `battery` (`V2BatteryScreen`) | data-bound (BatteryManager) | ✅ `device_m4/06-battery` |
| 10 | AI_Optimization | `ai` (`V2AiScreen`) | data-bound aggregates | ✅ `device_m4/10-ai` |
| 11 | Smart_Clean_Center | `smartclean` (+ 15 `clean-*` tools) | data-bound (cache + MediaStore) | ✅ `device_m4/03-smartclean` |
| 12 | Duplicate_Group_Review | `duplicate-group` → live `V2DuplicatesScreen` | data-bound | ✅ `device_m4/14-duplicate-group` |
| 13 | Privacy_Risk_Inspector | `privacy-risk` | data-bound | pending |
| 14 | Deep_Scan_Summary | `deep-scan-summary` | data-bound (Room) | pending |
| 15 | Performance_Report_Detail | `performance-report` | data-bound (Room) | pending |
| 16 | Residue_Item_Review | `residue-item` | data-bound | pending |
| 17 | Installed_Apps_Review | `appmanager` / `installed-apps` | data-bound (PackageManager) | ✅ `device_m4/09-appmanager` |
| 18 | Storage_Breakdown | `storage-breakdown` | data-bound | pending |
| 19 | Battery_Diagnostics | `bat-readings` | data-bound | pending |
| 20 | AI_Recommendations | `ai-recommendations` | data-bound aggregates | pending |

## Newer owner references (developer / auth / pro)

| Reference | Route | Runtime capture |
|---|---|---|
| `developer_hub.png`, `developer_studio_variant_0*` | `developer-studio` | ✅ `device_m4/24-developer-studio` |
| `google-storage` art | `google-storage` | ✅ `device_m4/20-google-storage` |
| `microsoft-storage` art | `microsoft-storage` | ✅ `device_m4/21-microsoft-storage` |
| cloud/mail art | `cloud-cleaner` | ✅ `device_m4/22-cloud-cleaner` |
| backup art | `backup-restore` | ✅ `device_m4/23-backup-restore` |
| `welcome_founder.png`, `identity_verification.png` | onboarding → `login` | ✅ `device_m4/25-onboarding`, `26-login` |
| `pro_home_dashboard.png` | `pro` | pending |

## The five extra sections — owner's open complaint

The owner reported the four extra sections (Developer / Google / Microsoft /
Cloud) were not visible on the phone. In this pass all five render on the itel
S686LN with live content (captures `20`–`24`). The `6ae8e8d` commit ("Make the
four extra hubs reachable by touch") is already in `master`.

## Known, honest gaps (owner decisions)

1. **Aspect ratio.** Device captures are 1080×2436 (1:2.255). Play wants ≤ 2:1, so
   the store set must be cropped/padded to 1080×2160 or re-shot. The currently
   committed `play-console/screenshots/phone/*` are 720×1600 (1:2.22) and were
   flagged "approved, must not be altered" — left as an owner decision.
2. **Tablet screenshots.** `distribution.deviceTypes` declares tablet; no tablet
   capture exists. Needs a tablet/emulator.
3. **Detail/report routes** (`13`–`20`) still need their runtime captures to close
   the gate.

## How to close this on a device

```
adb shell am start -S -n com.knoux.ai.debug/com.knoux.ai.MainActivity --es route <route>
adb exec-out screencap -p > qa-evidence/visual_gate/<n>-<route>.png
```
then compare against the matching reference in `design/`.

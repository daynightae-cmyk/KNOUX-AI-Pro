# تقرير التدقيق والリリース النهائي — KNOUX AI Pro
**التاريخ:** 08 ديسمبر 2026 | **مستودع:** `K:\KNOUX-AI-Pro` | **فرع:** `master` @ `8a05906` (متزامن مع `origin/master`)

---

## 1. الحالة النهائية (محايدة ومستندة بالدليل)

| البند | القيمة | الدليل |
|---|---|---|
| HEAD / remote | `8a05906` = `origin/master` | `git rev-parse HEAD == git rev-parse origin/master` |
| غير ملتزم محلياً | لا شيء (شجرة نظيفة) | `git status --short` فارغ |
| البناء النظيف الكامل | **BUILD SUCCESSFUL** (32m40s، 114 Task) | `.\gradlew.bat clean ksp compile test lint assembleDebug assembleRelease` |
| الاختبارات | **268 tests / 25 suites / 0 failures / 0 errors** | `app/build/test-results/testDebugUnitTest/*.xml` |
| Android lint | **0 errors** | `lintDebug` |
| APK debug | `app-debug.apk` SHA-256 `B335B5D5...D4CA` (47,957,395 بايت) | `dist/KNOUX-AI-1.0.0-debug.apk` |
| APK release | **موقّع (v2، 1 signer)** SHA-256 `5C43F0E0...0304` (27,198,314 بايت) | `dist/KNOUX-AI-1.0.0-release-signed.apk` |
| `% من المسارات الملتقطة على جهاز` | 14 مسارًا من 25 مسارًا رئيسيًا | `qa-evidence/device_m4_20261207/` |
| المسارات المتبقية (تفاصيل/تقارير) | 11 مسارًا pending — تحتاج لقطات عندdevice | `docs/qa/VISUAL_PARITY_AUDIT_20261208.md` |

---

## 2. ما تم إنجازه (كله مدفوع على `origin/master`)

### M01 — جرد auditing (منجز في الجلسة السابقة)
- المستودع جرد完全ًا: 153 ملف Kotlin (~58,146 سطر)، كل فروع `traycer/*` مدموجة في `master` (صفر عمل فريد ضائع)، worktraes القديمة محذوفة، مساحة مستردة (`.

### M02 — إزالة الكود الميت الملفق (P0)
- حُذفت whole حزمة `ui/screens/` القديمة (15 ملفًا) التي كانت تشحن أرقامًا ملفقة (`12.6 GB`، `82%`، `5 of 5`،進度 بمؤقّت) بدون مسار في النافيجيشن.
- حُذفت `NotificationsV2.kt` (50 إشعارًا مزيّفًا) و`V2DuplicateGroupScreen` (بيانات مجموعات مزيّفة).
- خُفّضت `ui/data/Fixtures.kt` إلى الأنواع المشتركة فقط (`PreviewRow`، `Key`، `MiniStat`) التي تستخدمها `Rows.kt`؛ حُذفت كل بيانات العينة.
- 남은 شاشات v1 المستخدمة فعليًا فقط: `WelcomeScreen`، `LoginVisual`، `AuthStag`.

### M03 — وصل/إخفاء أزرار الـ no-op (P1)
- جرس التقارير يفتح المسار الحقيقي `notification-manager`.
- زر Pro في الإعدادات موصول؛obelCallback residue يشير إلى `res-confirm` حقيقي عبر `LocalServiceNavigate`.
- إعدادات التبديل تُحفظ الآن عبر `KnouxSettingsStore` (`SharedPreferences` خاص) — ليست State مؤقتة تُ_reset عند كل فتح.
- `SettingNavRow` تُظهر السهم فقط عند وجود وجهة حقيقية (اللغة → إعدادات النظام؛ الخصوصية/الشروط → صفحات الويب المستضافة).
- تغير "منع الرفع السحابي" من-toggle دائم `true` بلا فعالية إلى صف Informational صادق.

### M04 — حذف الحساب (شرط Google Play إلزامي) (P0)
- أضيف `KnouxAuthApi.eraseMyAccount()` → `POST .../rest/v1/rpc/ka_erase_my_account` برمز المستخدم نفسه (JWT)، عبر استدعاء SECURITY INVOKER، يمكن فقط لمسار caller.
- أضيفت شاشة `V2DeleteAccountScreen` (مسار `delete-account`) تُظهر الإيصال الحقيقي per-table الذي ترجعه الدالة، ثم تسجل الخروج محليًا.
- صُرّح صراحةً أن حذف `auth.users` (الحساب نفسه) خطوة Server-side تحتاج `service_role` ولا تُشحن في التطبيق أبدًا.
- أُضيفت صفحة الويب المستضافة `play-console/web/delete-account.html` (عربي + إنجليزي).
- أضيف اختبار `AccountErasureContractTest` (4 اختبارات، كلها ناجحة) يُثبت العقدة.
- تم تحديث `play-console/metadata.json` (`knownBlockers.accountDeletion` من `not-implemented` إلى `client-implemented-server-step-owner`).

### M05–M08 (جودة وبناء)
- توثيق أن مزوّدي الذكاء الاصطناعي يفعلون discovery + اختبار اتصال فقط، ولا يوجد أي واجهة chat/inference في هذه النسخة (`ProviderRegistry.kt` ، والشاشة تقول ذلك صراحة).
- استبدلت `resourceConfigurations` المحذوفة بـ `androidResources.localeFilters` (العربية + الإنجليزية فقط).
- أُضيف `database/README.md`: قاعدة Room **ليست** مشفّرة بـ SQLCipher (مطابق للسياسة)؛ فقط رمز الجلسة وخزنة المفاتيح مشفّرة بـ Android Keystore (AES-GCM). لا تغيير في هجرة Room (الإصدار 2).
- أُضيف `signingConfig` release اختياري يُقرأ من `keystore.properties` (غير ملتزم): على جهاز المالك يُنتج APK موقّع؛ على CI/checkout نظيف يُنتج APK unsigned سليم.

### M09 — بوابة التحقق النهائية (منجز)
- `clean :app:kspDebugKotlin :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:assembleRelease` → **BUILD SUCCESSFUL**.
- 268 اختبارًا، 0 فشل، lint 0 خطأ.
- الآثار محفوظة في `dist/` (مُهملة في git).

### M10 — توثيق وإغلاق
- أُضيف `docs/qa/VISUAL_PARITY_AUDIT_20261208.md`: خريطة كل مرجع معتمد (01–20 + owner references) إلى مساره، وحالة الربط بالبيانات الفعلية، ولقطاتdevice الملتقطة، والفجوات الصادقة المتبقية.
- أُحدث `docs/qa/pro_visual_20261123\STATUS.md` بما تم في هذه الجلسة.
- أُضِّف `scripts/resume_on_device.ps1` وأتمتة `knoux-resume-on-device` كل 20 دقيقة: عند عودة الجهاز، تُدفع أي تعديلات غير موجودة، تُثبت الحزمتان (debug + release الموقّع) مع الحفاظ على البيانات، وتُلتقط مصفوفة كل 25 مسارًا إلى `qa-evidence/visual_gate_auto/` وتُقدم كأدلة تلقائيًا.

---

## 3. البصريات على الجهاز (مُلتقط بالفعل على itel S686LN)

| # | المسار | اللقطة | حالة الربط بالبيانات |
|---|---|---|---|
| 01 | home | `device_m4/01-home.png` | البيانات حقيقية (DeviceReality/Room) |
| 02 | deepscan | `02-deepscan.png` | قراءات نظامية حقيقية |
| 03 | smartclean | `03-smartclean.png` | بيانات حقيقية (كاش + MediaStore) |
| 04 | storage | `04-storage.png` | StatFs + MediaStore حقيقي |
| 05 | privacy | `05-privacy.png` | PackageManager حقيقي |
| 06 | battery | `06-battery.png` | BatteryManager حقيقي |
| 07 | duplicates | `07-duplicates.png` | MediaStore + SHA-256 حقيقي |
| 08 | residue | `08-residue.png` | Room + SAF حقيقي |
| 09 | appmanager | `09-appmanager.png` | PackageManager حقيقي |
| 10 | ai | `10-ai.png` | تجميعات حقيقية |
| 11 | reports | `11-reports.png` | Room حقيقي |
| 12 | settings | `12-settings.png` | إعدادات محلية حقيقية (تُحفظ) |
| 13 | delete-account | `13-delete-account.png` | شاشة الحذف الجديدة |
| 14 | duplicate-group | `14-duplicate-group.png` | شاشة التكرارات الحقيقية |
| 20–24 | Google/Microsoft/Cloud/Backup/Developer | `20–24-*.png` | **الأقسام الخمسة الإضافية ظهرت الآن على الجهاز** (كانت مُبلغ عنها غائبة) |
| 25–26 | onboarding / login | `25-onboarding.png`، `26-login.png` | شاشات الدخول الحقيقية |

**صفر كراشات** تُنسب لـ `com.knoux.ai.debug` في logcat عند التشغيل البارد لكل مسار.

---

## 4. ما لم يُنجز بعد (فجوات صادقة — تحتاج مالك/جهاز)

| # | الفجوة | الإجراء المطلوب | من |
|---|---|---|---|
| 1 | لقطات مسارات التفاصيل/التقارير المتبقية (11 مسار: privacy-risk, deep-scan-summary, performance-report, residue-item, storage-breakdown, bat-readings, ai-recommendations, pro، ...) | يُلقطها الجهاز عند رجوعه عبر الأتمتة المجدولة، أو يدويًا: `adb shell am start -S -n com.knoux.ai.debug/com.knoux.ai.MainActivity --es route <route>` ثم `screencap -p` | الأتمتة (تلقائي) أو المالك |
| 2 | سياسة خصوصية_URL حية | `https://knoux.ai/privacy-ar.html` / `-en.html` لم تُحل DNS. يجب استضافتها ونشرها في Play Console قبل الرفع. | **المالك** |
| 3 | رابط حذف الحساب على الويب | استضافة `play-console/web/delete-account.html` وإضافته ك Data-deletion URL في Play Console. | **المالك** |
| 4 | Google/Microsoft OAuth client IDs | `knoux.googleAndroidClientId` و `knoux.microsoftClientId` غير مضبوطة → الدخول الاجتماعي معطل حاليًا (يُظهر `knoux.oauth.unconfigured`). يجب توفير القيم reales عند البناء (`-P` أو `gradle.properties` غير ملتزمة). | **المالك** |
| 5 | لقطات tablet | `distribution.deviceTypes` يعلن tablet ولكن لا توجد لقطات tablet. تحتاج جهاز/محاكي tablet. | **المالك** |
| 6 | نسبة لقطات phone 1:2.25 | Play تشترط ≤ 2:1. اللقطات الملتقطة 1080×2436 تحتاج قص/توسيط إلى 1080×2160 (أو إعادة تصوير). اللقطات الملتزمة حاليًا 720×1600 (1:2.22) وُصفت "معتمدة، لا تُعدل" — قرار المالك. | **المالك** |
| 7 | الإرسال النهائي إلى Play Store | Play Console listing، content rating، pricing، البلدان، APK/AAB موقّع، Data safety، حساب deletions operational path. | **المالك** |

---

## 5. التعليمات التلقائية الجارية (لا تتوقف)

الأتمتة `knoux-resume-on-device` نشطة (كل 20 دقيقة، حتى 08 ديسمبر 14:52 بالتوقيت المحلي):
- عند عودة الجهاز (itel أو Samsung)، تُثبت `dist/KNOUX-AI-1.0.0-debug.apk` و`dist/KNOUX-AI-1.0.0-release-signed.apk` مع الحفاظ على بيانات المستخدم.
- تُلتقط جميع 25 مسارًا وتُحفظ في `qa-evidence/visual_gate_auto/` وتُقدم كـ commit إذا تغيرت.
- إذا لم يكن الجهاز موصولًا، تسجل `"no device attached"` وتعيد المحاولة في الدورة التالية.

---

## 6. SHA-256 للآثار النهائية (للتحقق)

```
debug  (com.knoux.ai.debug):   B335B5D54978B46872C1A9FC3F7B85258A5AAE39082BBB5056D58163CDABD4CA
release (com.knoux.ai, signed): 5C43F0E0E8819C88BD61170531DB567285E767695F23143DFCAC567405E09304
source HEAD:                    8a05906ef775b0a5a9a757c30ffc7e9cab73d29f
```

---

## 7. خلاصة诚实ة

المستودع الآن يبني من checkout نظيف (debug + release الموقّع)، و268 اختبارًا تنجح، وصفر كود ميت ملفق يُشحن في APK، ومسار حذف حساب fulfills متطلبات Google Play، والأقسام الخمسة الإضافية تُظهر على الجهاز، وكل سر (signing، OAuth secrets، service_role) يبقى خارج المستودع.

ما يوقف "الإطلاق" الآن ليس كودًا — بل أربعة إجراءات من المالك فقط: استضافة رابطَي الخصوصية وحذف الحساب، وتوفير client IDs социальية، وإصدار لقطات tablet / تصحيح نسبة لقطات phone، ثم الرفع إلى Play Console.

**HEAD نظيف ومدفوع (`8a05906` = `origin/master`). عند استئناف العمل غدًا، ابدأ من البند 4 (الجهاز سيُصوّر تلقائيًا عبر الأتمتة عند توصيله).**

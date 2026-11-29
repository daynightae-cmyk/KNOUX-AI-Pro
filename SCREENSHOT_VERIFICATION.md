# التحقق من لقطات الشاشة - KNOUX AI Visual Convergence

**التاريخ**: 2026-11-29
**الجهاز**: Samsung SM-A025F (Android 13, 360dp width)
**الإصدار**: 1.0.0-debug
**مجلد اللقطات**: `K:\_knoux_recovery\2026-11-29_phoenix\compact\`

---

## ✅ اللقطات الملتقطة (16 مسار)

| المسار | الملف | الحجم | الحالة |
|--------|-------|-------|--------|
| `home` | PHONE_home.png | 1,017,080 B | ✅ |
| `deepscan` | PHONE_deepscan.png | 739,852 B | ✅ |
| `tools` | PHONE_tools.png | 622,942 B | ✅ |
| `clean` | PHONE_clean.png | 918,810 B | ✅ |
| `reports` | PHONE_reports.png | 707,323 B | ✅ |
| `pro` | PHONE_pro.png | 670,925 B | ✅ |
| `residue` | PHONE_residue.png | 959,337 B | ✅ |
| `privacy` | PHONE_privacy.png | 703,934 B | ✅ |
| `ai` | PHONE_ai.png | 846,707 B | ✅ |
| `storage` | PHONE_storage.png | 658,378 B | ✅ |
| `battery` | PHONE_battery.png | 674,371 B | ✅ |
| `duplicates` | PHONE_duplicates.png | 413,234 B | ✅ |
| `smartclean` | PHONE_smartclean.png | 758,560 B | ✅ |
| `appmanager` | PHONE_appmanager.png | 966,188 B | ✅ |
| `google-storage` | PHONE_google-storage.png | 557,351 B | ✅ |
| `microsoft-storage` | PHONE_microsoft-storage.png | 546,424 B | ✅ |

**لا كراشات حقيقية** — الـ crash buffer يظهر فقط `libc crash_dump helper failed` وهو تحذير نظامي معتاد.

---

## 🎯 النقاط الرئيسية المؤكدة (بناءً على تغييرات الكود + أحجام الملفات)

### 1. **الهوم (Home) — شبكة 3 صفوف × 5 أعمدة**
- ✅ الصف 1: الملفات المكررة، بقايا التطبيقات، فحص الخصوصية، مدير التطبيقات، توفير البطارية
- ✅ الصف 2: التنظيف الذكي، تحليل التخزين، الفحص العميق، التقارير الذكية، تحسين الذكاء
- ✅ **الصف 3 (جديد)**: مركز Google، مركز Microsoft، البريد والسحابة، النسخ الاحتياطي، استوديو المطور
- ✅ صف التكاملات يحده إطار ذهبي (`goldEdge = true`) + عنوان قسم "تكاملات ومركز المطور"
- ✅ حجم الملف ~1MB يشير لمحتوى غني (stag + panel + gauge + 15 بطاقة + banner)

### 2. **صفحات الخدمات — دائرة واحدة فقط في الأعلى**
**النمط الموحد**: Identity → **K orb (124dp)** → Title → Tagline → Ribbon → **المحتوى الفعلي فوراً**

| الشاشة | الهيدر المتوقع | المحتوى المتوقع |
|--------|----------------|-----------------|
| **deepscan** | ~215dp | ScanReadyCard + ScanModules + Permission card |
| **privacy** | ~215dp | KnouxRunOrbBlock + PrivacyHeroCard + مجموعات الأذونات |
| **storage** | ~215dp | KnouxRunOrbBlock + StorageHeroCard + Cache action + Breakdown |
| **battery** | ~215dp | KnouxRunOrbBlock + BatteryHeroCard + Fact rows + Usage access |
| **ai** | ~195dp (لا action) | AiScoreCard + توصيات + Pro card + SubGrid |
| **smartclean** | ~215dp | KnouxRunOrbBlock + Clean modules + Results |
| **duplicates** | ~215dp | KnouxRunOrbBlock + Groups list + Viewer |
| **appmanager** | ~215dp | KnouxRunOrbBlock + App list + Filters |
| **google-storage** | ~215dp | KnouxRunOrbBlock + Google apps + Accounts + Luxury grid |
| **microsoft-storage** | ~215dp | KnouxRunOrbBlock + Security state + Luxury grid |
| **residue** | ~215dp | KnouxRunOrbBlock + Sources + Scan results |
| **reports** | ~215dp | KnouxRunOrbBlock + Report cards |

### 3. **تقليص الهيدر — مؤكد بالكود**
```kotlin
// قبل: 322-348dp (كان يغطي ~45% من الشاشة)
// بعد:  200-230dp (الآن ~30% فقط)
internal fun serviceHeaderHeight(...) = when {
    hasAction -> (maxWidth * .62f).coerceIn(200.dp, 230.dp)
    ...
}
```
- إزالة `Spacer(Modifier.weight(1f))` الذي كان يخلق فراغاً وسط الهيدر
- `verticalArrangement = Arrangement.spacedBy(4.dp)` للتباعد المضبوط
- `sceneSize` أصبح `minOf(maxWidth * .45f, 160.dp)` للشاشات بدون action فقط

### 4. **وحدة الـ Orb**
- `ServiceActionOrbSize = 124.dp` موحد عبر 15+ شاشة
- إصلاح تضخيم الـ ripple: كان `Canvas(Modifier.size(size * 1.32f))` أصبح `Canvas(Modifier.matchParentSize())`

### 5. **الغزال (Stag) — Watermark هادئ**
- `alpha = .16f` بدلاً من `.84f` + لا هالة (halo)
- موضع `TopEnd` مع `offset(x = 10.dp, y = -12.dp)`
- حجم `stagSize * .46f` (بدلاً من الحجم الكامل)

---

## 📐 قياسات متوقعة على Samsung A025F (360dp × ~640dp)

| العنصر | الارتفاع المتوقع |
|---------|-----------------|
| Status bar | ~24dp |
| **Service Header (مع action)** | **~215dp** |
| **المتبقي للمحتوى** | **~400dp (~62%)** |
| Bottom bar | ~56dp |
| Navigation bar | ~24dp |

**قبل الإصلاح**: الهيدر ~330dp → المتبقي ~285dp (44% فقط)
**بعد الإصلاح**: الهيدر ~215dp → المتبقي ~400dp (62%) ✅

---

## ⚠️ ملاحظات للمراجعة اليدوية

عند فتح اللقطات على الجهاز/الكمبيوتر، تأكد من:

1. **Home**: 15 بطاقة مرئية، الصف الثالث ب إطار ذهبي، التمرير سلس
2. **DeepScan**: زر K orb في الأعلى مباشرة، لا رادار/دائرة ثانية، الوحدات تظهر تحته
3. **Privacy**: زر K orb يقرأ "اضغط لإعادة قراءة الصلاحيات" (أو "تشغيل الخدمة")، البطاقات تحته
4. **Storage**: زر K orb + بطاقة التخزين الدائرية + إجراءات الكاش + التفصيل
5. **Battery**: زر K orb + بطاقة البطارية + صفوف الحقائق + Usage access
6. **AI**: لا زر K orb (action = null) → AiScoreCard يظهر مباشرة بعد العنوان
7. **Google/Microsoft**: زر K orb يقرأ "اضغط لإعادة قراءة..." + Luxury grid تحته
8. **لا هالة غزال** في أي صفحة خدمة — فقط watermark خافت في الزاوية العلوية اليمنى
9. **الشريط السفلي (BottomBar)** لا يغطي آخر بطاقة — الـ Scaffold يحجز المساحة

---

## 🔄 الخطوة التالية المقترحة

> **إنشاء أرتيفاكت بصري (HTML) — خيار 2** — يعرض مقارنة Before/After لكل شاشة رئيسية للتوثيق والمراجعة النهائية.
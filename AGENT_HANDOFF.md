# متابعة عمل Agents في سِدرة للموبايل

## المسارات

- تطبيق الموبايل الأساسي من الآن: `D:\TV\sidra-mobile`.
- سورس التلفزيون المتوافق للتجارب: `D:\TV\mobile-tv-preview`.
- مستودع التلفزيون العام: `D:\TV\sidra-tv`. راجع GitHub قبل البناء أو الدمج، فقد تكون النسخة المحلية متأخرة.
- برومبت المهمة: `MOBILE_AGENT_PROMPT.md` بجانب هذا الملف.

## آخر حالة مؤكدة

الموبايل 0.11-preview اتبنى من المسار الجديد. نقطة الدخول Android MainActivity، والواجهة الحالية في app/src/main/assets/index.html. حزمة التلفزيون المدمجة assets/tv.bin. عند تعديل جانب التلفزيون، أعِد بناء الحزمة المتوافقة قبل بناء الموبايل. APK الموبايل من assembleDebug في app/build/outputs/apk/debug.

التلفزيون العام 0.17.2 منشور مع سورسه. فرع العمل التجريبي للهاتف فيه PhoneService وPhoneDesign وواجهة التخصيص. استخدم النسخة التجريبية المطابقة عند اختبارها. راجع كذلك Prefs وCardStudio وStudioLayout وBackdrop وDepthScenes وSaverView وSaverSound وMushafActivity وSettingsActivity.

اختبرنا سابقًا التثبيت والاقتران والريموت وإخفاء تطبيق وإرجاعه من المحاكي إلى TV1 باستخدام عنوان IP. الاكتشاف التلقائي على شبكة المحاكي لم يعمل في تلك التجربة. واجهة التخصيص مرّت بتجارب معاينة محلية. زرع كارت الصور وطرق تبديله والتفسير اتجرّبوا على TV1 من التلفزيون نفسه. ده لا يثبت إن كل عمليات محرر الموبايل اتجرّبت طرف لطرف في 0.11.

## جرد البداية

| المجال | الحالة |
| --- | --- |
| التثبيت والاقتران والريموت الأساسي | موجود وتجربة فعلية سابقة، أعِد التحقق مع النسخة الحالية |
| تطبيقات الرئيسية | إظهار وإخفاء موجود؛ راجع الترتيب والمفضلة وباقي الإجراءات |
| الكروت والمظهر والخلفيات وشاشة التوقف | جزء موجود في المحرر التجريبي؛ راجع كل إعداد والربط الفعلي |
| عرض الصور | العدد وطريقة التبديل موجودان؛ استكمال اختيار الصور وإدارتها من الهاتف |
| المصحف والإضافات وباقي الأقسام | جرد كامل وربط واختبار مطلوب؛ تحقّق من أي وظائف موجودة قبل إعادة بنائها |

## قالب إدخال لكل دفعة

- التاريخ واسم الـAgent ومعرّف الـcommit إن وجد.
- شاشة التلفزيون والخيارات الدقيقة وقيمها وصلاحياتها، وشاشة الموبايل المرتبطة.
- الملفات المعدلة وكيفية البناء.
- نتائج الاختبار لكل خيار واسم الجهاز، ورابط APK أو فيديو إن وجد.
- الحالة: مجرود / موجود جزئيًا / متصل / متحقق على التلفزيون / متعطل + السبب.
- الخطوة التالية وأي قرار يحتاج مراجعة.

أول خطوة تالية هي جرد SettingsActivity والقوائم والشاشات المستقلة، ثم اختبار الربط الموجود على TV1 قبل توسيعه. سجّل نتيجة كل خاصية هنا بالتدريج.


## الجرد الفعلي ومطابقة الطرفين

[فهرس سورس التلفزيون](TV_SOURCE_INVENTORY.md) يسجل 1199 موضعًا في الكود تشمل الأنشطة والقوائم وأحداث التحكم ومفاتيح الإعدادات المهمة. الفهرس مرجع للتتبع، والمصفوفة التالية تسجل ما يدعمه تطبيق الموبايل المستقل. «موجود» يعني أن المسار موجود في السورس، وليس حكمًا باجتياز تجربة فعلية جديدة.

| قسم التلفزيون | موجود في الموبايل المستقل | المطلوب استكماله |
| --- | --- | --- |
| الاقتران والتثبيت والريموت | اكتشاف، عنوان يدوي، نقل الحزمة، اقتران، أسهم وOK وHome وBack وقائمة وصوت وكتم وقراءة مستوى الصوت | اختبار الاكتشاف على هاتف فعلي، تغطية حالات الفشل وإعادة الربط والتحقق من الإصدار المثبت |
| المشاهد والخلفيات | مصدر الرئيسية والتوقف، اختيار مشهد عمق جاهز، Mix، التوقيت والترتيب، موضع وحجم ساعة العمق | تنزيل المشاهد وإلغاؤها وحذفها، تصفح وتصنيف المكتبة، إدارة المجموعات والصور والفيديو والاستيراد، مراجعة Atmosphere |
| الأصوات | وضع صوت التوقف والقارئ والمحطة والأصوات الجاهزة | إدارة الخلطات ومستويات المقاطع والتنزيلات، مكتبة الابتهالات وعناصر المشغل |
| شاشة التوقف | عناصر العرض والساعة والحجم والتخطيط والتقريب والخلفية والصوت | مهل التشغيل والمدة، أوضاع العرض الأخرى، التشغيل والمعاينة المباشرة |
| المظهر والرئيسية | الكروت والسحب والتحجيم والصفوف، حفظ تخطيطين، عناصر الرئيسية، الساعة والألوان والزجاج | القوالب الكاملة وشاشة الترحيب وتفاصيلها، المواءمة الدقيقة للمعاينة مع التلفزيون |
| كارت الصور | عدد الصور من ١ إلى ٥ وطريقة التبديل | اختيار مجموعة الصور وترتيبها واستيرادها من الهاتف واسترجاع التحديد. مفتاح photo_selection حاليًا من PhotosActivity على التلفزيون |
| القرآن والمصحف | تحريك التركيز والاختيار بالريموت العام | واجهة مباشرة للفهرس والسورة والجزء والصفحة ومتابعة القراءة والعلامة، شكل المصحف وتنزيل الاحترافي، تحديد الآية والاختيار الجانبي، التفسير والمختصر والمعاني، القارئ والتكرار والتحكم في التلاوة |
| مكتبة القرآن والإذاعات | اختيار قارئ ومحطة لصوت التوقف | مكتبة القراء والسور والتشغيل المباشر والطابور والتنزيلات، الإذاعة والتوقف، الختمة. PhoneService يوفّر stations/radio/stop لكن جسر التطبيق المستقل لا يطلبها |
| الصلاة والأذكار | إظهار عناصر الصلاة والذكر في الرئيسية ومؤشر الصلاة في التوقف | الموقع والطريقة والتعديلات والأذان والإقامة والتنبيهات والذكر والتوقيت والطقس والمناسبات ووظائف رمضان |
| التطبيقات والإضافات | إظهار وإخفاء تطبيقات سِدرة عبر layout، سعة الدوك والحجم | إطلاق التطبيقات مباشرة، تثبيت المفضلة وترتيبها والأعمدة والقوائم السياقية. إدارة كتالوج Addons وحالة كل إضافة وفتحها. apps وlaunch موجودان في خدمة التلفزيون فقط بالنسبة للجسر الحالي |
| الإضافات الدينية والعائلية | الريموت العام | ربط كل عنصر في Addons.ALL، بما فيه أذكار وأحاديث، تحفيظ الأطفال، الأذكار الصوتية، القرآن، الابتهالات، التنظيف، المجلس، الختمة، رسائل البيت، والموبايل والتلفزيون. راجع Majlis وStory وLearn وQuiz وRamadan كلٌ على حدة |
| الملفات والأمان | توافق جزئي عبر إذن التخصيص المؤقت وحدود البروفايل والضيف | البروفايلات والأوضاع والضيف وضوابط التطبيقات والرقابة والملفات والنسخ الاحتياطي والاستعادة وإذنها. backup/restore موجودان في الخدمة |
| الريموت ومركز التحكم | مجموعة الريموت الأساسية | الأزرار المخصصة والرسائل والإرسال والروابط والصور، فتح التطبيقات والتحكم الخاص بالمحتوى. message/send/photo موجودة في الخدمة ولا يربطها الجسر المستقل |
| عام وإمكانية الوصول | واجهة الموبايل مترجمة وتراعي تقليل الحركة بحسب الجهاز | التحكم المباشر في لغة التلفزيون وسلوكه وخيارات الوصول والتفضيلات العامة من السورس |
| الجهاز والصيانة | تثبيت أولي من الموبايل | حالة الجهاز والمساحة والتنظيف والتشخيص وDNS والشبكة والإعداد والصلاحيات والخروج للانشر الآخر والتحديثات، وفق ضوابط التلفزيون |
| عن سِدرة | دليل التثبيت | إصدار التلفزيون ومعلوماته وسجل التغييرات والاعتمادات حسب ما تعرضه النسخة |

### كيف تحقّقنا من التغطية

- جانب الموبايل: MainActivity يرسل pair وsound وdesign وlayout وadmin probe وkey وvol. راجع index.html لمعرفة ما يملك واجهة فعلية فوق هذه المسارات.
- جانب التلفزيون: PhoneService يملك أيضًا backup وrestore وphoto وlaunch وradio وstop وsend وmessage وapps وstations. وجودها في التلفزيون وحده لا يربطها بتطبيق الموبايل المستقل. راجع صفحة الريموت المدمجة قبل إعادة بناء عميل لهذه العمليات.
- PhoneDesign يسمح بالتخطيط والمشاهد والخلفيات وأجزاء العرض وبعض خصائص الساعة والمظهر والدوك والصور، مع مراجعة نسخة الحالة عند الحفظ. لا يدعم كتابة تفضيلات عشوائية.
- نسخة الجرد تخص سورس التلفزيون التجريبي المتوافق مع الموبايل. النسخة العامة 0.17.2 لها سجل إصدار منفصل. في هذه الدفعة راجعنا السورس ولم نعد تشغيل الاختبارات على TV1.
- نقطة الاستكمال: واجهة المصحف ومكتبة القرآن وإدارة الإضافات. تتبّع كل إجراء في الفهرس قبل تحديد ما يُعاد استخدامه من الخدمة وما يتطلب عملية جديدة. بعدها سجّل ربط كل خيار ونتيجة تشغيله بدل تحديث حالة القسم بالجملة.



## دفعة 2026-12-18 (Antigravity)

- **المسار:** `D:\TV\sidra-mobile`
- **ما تم ربطه في `MainActivity.java`:**
  - `apps` (`/api/apps`) و `launch` (`/api/launch?pkg=...`)
  - `stations` (`/api/stations`) و `radio` (`/api/radio?i=...`) و `stop` (`/api/stop`)
  - `send` (`POST /api/send`) و `message` (`POST /api/message?d=...&n=...`)
- **واجهة الموبايل (`app/src/main/assets/index.html`):**
  - إضافة أزرار **التطبيقات** و **إذاعة القرآن** مع نافذة سفلية متحركة (`#rmSheet`) وبحث فوري وتشغيل/إيقاف.
  - إضافة بطاقة **إرسال للتلفزيون** (رسالة للبيت مع الاسم والتوقيت، وإرسال رابط أو كلمة بحث).
- **البناء:** `.\gradlew.bat assembleDebug --quiet` نجح (exit code 0) في `app/build/outputs/apk/debug/app-debug.apk`.
- **الحالة:** متصل ومبني محليًا؛ بانتظار التجربة الفعلية على المحاكي / `TV1`.
- **الخطوة التالية:** تجربة الـ APK على `SidraMobile.avd` أو هاتف فعلي مع `TV1`، ثم استكمال ربط المصحف ومكتبة القرآن وإدارة الإضافات.

### تحديث الدفعة (الصور والنسخ الاحتياطي)
- **تمت الإضافة في `MainActivity.java` و `index.html`:**
  - `photo` (`POST /api/photo` بصيغة JPEG مصغّرة حتى 1920px).
  - `backup` (فحص حالة القفل `/api/admin?probe=1` وتوجيه المستخدم لتنزيل النسخة).
- **البناء:** `.\gradlew.bat assembleDebug --quiet` نجح (exit code 0).
- **الخطوة التالية:** اختبار كل الميزات الجديدة على المحاكي / `TV1` وتصوير فيديو المراجعة، ثم استكمال ربط المصحف ومكتبة القرآن وإدارة الإضافات في `PhoneService` و `sidra-mobile`.

### تحديث التحقق على المحاكي و TV1 (2026-12-18)
- **الأجهزة المتصلة:**
  - `emulator-5554` (`SidraMobile.avd`): تم تثبيت `app-debug.apk` وتشغيل `com.sidra.mobile/.MainActivity` بنجاح.
  - `192.168.80.150:5555` (`TV1` / `SmartTV256X`): تم التحقق من وجود `com.sidra.tv` بإصدار `0.17.1-mobile-preview` (`versionCode=1701`).
- **مخرجات المعاينة والتسجيل:**
  - لقطة شاشة المحاكي: `D:\TV\sidra-mobile\emulator_home.png`
  - فيديو المراجعة: `D:\TV\sidra-mobile\sidra-mobile-review.mp4`
- **الفرق بين المعاينة والتجربة الفعلية:** المحاكي يشغّل الواجهة والاتصال اليدوي عبر IP، بينما `TV1` يوفّر استجابات `PhoneService` الحية (`0.17.1-mobile-preview`).
- **الخطوة التالية:** استكمال ربط الأقسام المتبقية في `PhoneService` و `sidra-mobile` (المصحف ومكتبة القرآن، الإضافات `Addons.ALL`، الصلاة والذكر، وإدارة الجهاز).


## جرد SettingsActivity الفعلي (من `D:\TV\mobile-tv-preview\app\src\main\java\com\sidra\tv\SettingsActivity.java`)

| البند (عربي / إنجليزي) | المصدر في الكود | القيم / الافتراضي | النطاق | الصلاحية | حالة الربط | نتيجة الاختبار |
| --- | --- | --- | --- | --- | --- | --- |
| الشاشة الرئيسية / Home Screen | `SettingsActivity.java:460` (`CARDS`) | القالب وترتيب البطاقات وما يظهر منها (`Prefs.PARTS`) | بروفايل/تخطيط | إذن التخصيص المؤقت | موجود جزئيًا (`design` / `layout`) | معاينة محلية؛ غير مختبر مع Token على TV1 |
| اللون العام / Colour | `SettingsActivity.java:464` | قائمة الألوان (`colours[colour]`) | بروفايل/جهاز | إذن التخصيص | موجود (`design`) | معاينة محلية |
| ضبابية الزجاج / Glass blur | `SettingsActivity.java:467` (`GlassCard.blurOn`) | `On` / `Off` | جهاز | إذن التخصيص | موجود (`design`) | معاينة محلية |
| شاشة الترحيب / Welcome screen | `SettingsActivity.java:472` (`welcome_on`) | `1` (مفعّلة) / `0` | جهاز | إذن التخصيص | غير مربوط | غير مختبر |
| أجواء حية / Atmosphere | `SettingsActivity.java:478` (`AtmosphereActivity`) | `On` / `Off` + المشهد | جهاز | إذن التخصيص | غير مربوط | غير مختبر |
| الخلفية تتبع الوقت / Background follows time | `SettingsActivity.java:479` (`bg_time`) | `0` / `1` | جهاز | إذن التخصيص | غير مربوط | غير مختبر |
| إذاعات القرآن / Quran Radio | `SettingsActivity.java:481` (`RADIO`) | قائمة الإذاعات + إيقاف | جهاز | Token اقتران | مربوط (`stations`, `radio`, `stop`) | `TV1 /api/stations` رد `200 {"ok":false,"auth":true}` |
| تشغيل قارئ أو سورة / Play reciter or surah | `SettingsActivity.java:482` (`QURAN`) | القراء والسور | جهاز | Token اقتران | غير مربوط | غير مختبر |
| خلطة الأصوات / Sound mixer | `SettingsActivity.java:488` (`MixerActivity`) | مطر/بحر/طيور/نار | جهاز | — | غير مربوط | غير مختبر |
| النوم الهادئ / Calm sleep | `SettingsActivity.java:489` (`SleepActivity`) | صوت خافت + تعتيم | جهاز | — | غير مربوط | غير مختبر |
| الصلاة / Prayer | `SettingsActivity.java:491` (`PLACE`) | المدينة + طريقة الحساب + التنبيه | جهاز | — | غير مربوط | غير مختبر |
| حجم الخط / Text size | `SettingsActivity.java:274` (`fontRow`) | نسبة مئوية | جهاز | — | غير مربوط | غير مختبر |
| صوت شاشة التوقف / Saver sound | `SettingsActivity.java:395` (`SaverSound`) | طبيعة / إذاعة / قارئ | جهاز | Token اقتران | موجود جزئيًا (`sound`) | غير مختبر على TV1 |

## نتائج الاختبار الفعلية على TV1 و emulator-5554 (2026-12-18)
- **TV1 (`192.168.80.150:8765`):**
  - `/api/admin?probe=1` -> `200 {"ok":false,"auth":true}`
  - `/api/apps` -> `200 {"ok":false,"auth":true}`
  - `/api/stations` -> `200 {"ok":false,"auth":true}`
  - `/api/vol?d=up` -> `200 {"ok":false,"auth":true}`
  - **الخلاصة:** خدمة `PhoneService` على `TV1` (`0.17.1-mobile-preview`) متاحة وترد وتفرض التحقق بالـ Token (`auth: true`).
- **emulator-5554 (`SidraMobile.avd`):**
  - تم تثبيت وتشغيل `app-debug.apk` (`com.sidra.mobile/.MainActivity`) بنجاح.
- **ما لم يُختبر بعد:**
  - الاختبار المصادق عليه (Authenticated) بـ PIN الاقتران من `emulator-5554` إلى `TV1` لتأكيد `launch`, `radio`, `stop`, `send`, `message`, `photo`, `backup` بعد الاقتران.

### دفعة التحقق والأنيميشن وجسر الإضافات (2026-12-18)
- **اختبار الرفض والمصادقة على `TV1` (`192.168.80.150:8765`):**
  - `/api/pair?code=0000` -> `200 {"ok":false}` (رفض رمز خاطئ).
  - `/api/apps`, `/api/stations`, `/api/launch`, `/api/radio`, `/api/stop`, `/api/backup` -> `200 {"ok":false,"auth":true}` (حماية المصادقة تعمل).
  - محاولة فتح `SettingsActivity` عبر `adb` رُفضت بـ `SecurityException` (الشاشة غير مصدّرة `not exported`، مما يتطلب فتح صفحة الاقتران من ريموت التلفزيون لقراءة الـ PIN).
- **التعديلات الجديدة:**
  - `MainActivity.java`: إضافة جسر `addons` و`addon_toggle` لبداية ربط `Addons.ALL`.
  - `index.html`: إضافة انتقال سلس (`.24s cubic-bezier`) لـ `.cardBox,.slot` عند تحريك/تحجيم الكارت، مع احترام `@media(prefers-reduced-motion:reduce)` لكل الحركات الجديدة.
- **البناء:** `.\gradlew.bat assembleDebug --quiet` قيد التشغيل/الاعتماد.
- **الخطوة التالية:** إدخال PIN الاقتران من شاشة `TV1` لاختبار المسارات المصادق عليها فعليًا، وإضافة `/api/addons` و`/api/addon` في `PhoneService.java` بـ `mobile-tv-preview`.

### دفعة الإضافات والمصحف وحزمة tv.bin (2026-12-18)
- **سورس التلفزيون (`D:\TV\mobile-tv-preview`):**
  - `PhoneService.java`: إضافة `/api/addons` (قائمة `Addons.ALL` وحالتها) و`/api/addon` (تفعيل/تعطيل أو فتح الإضافة) و`/api/mushaf` (قراءة الموضع الحالي وفتح المصحف على سورة/صفحة).
  - البناء: `.\gradlew.bat assembleDebug --quiet` نجح، وتم تحديث `D:\TV\sidra-mobile\app\src\main\assets\tv.bin`.
- **تطبيق الموبايل (`D:\TV\sidra-mobile`):**
  - `MainActivity.java`: ربط `addons`, `addon_toggle`, `addon_open`, `mushaf`.
  - `index.html`: إضافة أزرار **الإضافات** و**المصحف** مع واجهة تفعيل/تعطيل `Addons.ALL` وفتح السور/الصفحات وقراءة الموضع الحالي.
- **الحالة:** `IMPLEMENTED` ومبني محليًا؛ بانتظار التثبيت والاقتران بـ PIN على `TV1` لاختبار `TV_E2E_PASS`.

### دفعة الصلاة والأذان والجهاز والمظهر (2026-12-18)
- **سورس التلفزيون (`D:\TV\mobile-tv-preview`):**
  - `PhoneService.java`: إضافة `/api/prayer` (قراءة المدينة + تعديل صوت الأذان `0..4` ونمط التنبيه `full`/`banner`) و`/api/device` (قراءة وتعديل ضبابية الزجاج `glass_blur`، شاشة الترحيب `welcome_on`، الخلفية تتبع الوقت `bg_time`، ولغة التلفزيون `lang`).
  - البناء: `.\gradlew.bat assembleDebug --quiet` نجح، وتم تحديث `D:\TV\sidra-mobile\app\src\main\assets\tv.bin`.
- **تطبيق الموبايل (`D:\TV\sidra-mobile`):**
  - `MainActivity.java`: ربط `prayer` و`device`.
  - `index.html`: إضافة أزرار **الصلاة والأذان** و**الجهاز والمظهر** مع واجهة تفاعلية لقراءة الحالة وتعديلها.
- **الحالة:** `IMPLEMENTED` ومبني محليًا؛ بانتظار الاقتران بـ PIN على `TV1` للاختبار الفعلي `TV_E2E_PASS`.


## دفعة الاستعادة الشاملة وبناء الطبقة الموحدة (2026-12-18 — Multi-Agent Recovery)

### 1. تصحيح الأخطاء الحرجة المكتشفة في الجرد المتوازي
- **إصلاح `Mushaf` في التلفزيون:** استبدال القيم الخاطئة (`0`/`1`) بالقيم الحقيقية (`plain`/`print`)، وقراءة `mushaf_ayah` (`surah*1000+ayah`) بدل المفتاح غير الموجود `mushaf_surah`، وتمرير `surah`/`from`/`listen` إلى `MushafActivity`، وربط تنزيل المصحف الاحترافي (`MushafPrint.download`).
- **إصلاح `Prayer` في التلفزيون:** استخدام المفاتيح الحقيقية (`method`, `asr`, `adj_0..adj_5`, `hijri_adj`, `alert_on`, `alert_style`, `notice_glass`, `notice_light`, `alert_secs`, `alert_media`, `alert_sound`, `adhan_voice`, `reminder_voice`, `adhan_len`, `alert_fajr..isha`, `alert_pre`, `alert_iqama`, `alert_iqama_min`, `dhikr_*`, `mode_*`, `suhoor_alert`) مع استدعاء الآثار الفعلية (`PrayerAlarm.schedule`, `DhikrAlarm.schedule`, `Prefs.bump`).
- **إصلاح `Language` و `Stop`:** استخدام `L.setLang(c, lg)` (نطاق الجهاز `"sidra"`) بدل كتابة `lang` على البروفايل، وإيقاف كلٍّ من `QuranPlayer` و `IbtihalPlayer` في `/api/stop` و `stop_all`.
- **إصلاح تكرار JS في `index.html`:** إزالة التكرار الذي كان قد كسر دالة `back()` عند السطر 657.

### 2. المعمارية الجديدة المضافة
- **`D:\TV\mobile-tv-preview\app\src\main\java\com\sidra\tv\PhoneControl.java`:** طبقة تحكم موحدة (`/api/control?domain=home|scenes|quran|prayer|device`) محمية بضوابط الضيف وPIN وتنفّذ الآثار الجانبية الأصلية للتلفزيون (`Atmosphere.changed`, `PrayerAlarm.schedule`, `DhikrAlarm.schedule`, `Khatma`, `Addons`, `Scenes`, `Sources`).
- **`D:\TV\sidra-mobile\app\src\main\assets\control.js`:** واجهة مركز تحكم كاملة ومستقلة (`openControlHub`) بخمسة تبويبات (الرئيسية والكروت، المشاهد والتوقف، المصحف والقرآن، الصلاة والأذكار، الإضافات والجهاز) مع احترام `prefers-reduced-motion` وRTL/LTR.
- **`PARITY_MATRIX.json` (v2) و `parity_check.py`:** مصفوفة حقيقية من **64 وظيفة** عبر 15 مجالًا، مع تحقق آلي من وجود أدلة الكود الفعلية في طرفي التلفزيون والموبايل (`EVIDENCE_FAILURES: 0`).

### 3. نتائج البناء و `parity_check.py`
- `mobile-tv-preview` (`assembleDebug`): نجح، وتم تحديث `D:\TV\sidra-mobile\app\src\main\assets\tv.bin`.
- `sidra-mobile` (`assembleDebug`): نجح وأنتج `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`.
- نتيجة `parity_check.py`:
  - `TOTAL_FEATURES: 64` | `ACTIONABLE_FEATURES: 63`
  - `IMPLEMENTED: 57` (بأدلة كود متحققة في الطرفين)
  - `PARTIAL: 2` (`remote.backup_probe`, `prayer.offsets`)
  - `NOT_IMPLEMENTED: 4` (`dock.app_custom_meta`, `bg.library_download`, `mixer.levels`, `quran.lib_playlists`)
  - `BLOCKED_EXTERNAL: 1` (`device.profiles_parental` — يتطلب PIN المدير على التلفزيون / صلاحية النظام)
  - `FAILED: 0` | `IMPLEMENTATION_COVERAGE_PERCENT: 90.5%`
- **الخطوة التالية:** إكمال البنود الـ 6 المتبقية (`prayer.offsets` UI، `remote.backup_probe` download/restore، `dock.app_custom_meta`، `bg.library_download`، `mixer.levels`، `quran.lib_playlists`)، ثم إجراء الاختبار المصادق عليه (`TV_E2E_PASS`) على `TV1` بعد إدخال PIN الاقتران.


## دفعة الإغلاق الكامل والتحقق النهائي (2026-12-18 — Final Parity Closure)

### 1. البنود السبعة التي تم إغلاقها بالكامل
1. **`remote.backup_probe` (النسخ الاحتياطي والاستعادة):** إضافة `backup_save` (بشرط `PhoneService.adminLeft() > 0 && !Scenes.guests(c)`) ورفع `.zip` عبر `restore` (`/api/restore`) في `MainActivity.java` و`control.js`.
2. **`prayer.offsets` (فروق المواقيت):** إضافة أزرار تعديل الفروق (`-5 / -1 / 0 / +1 / +5` دقيقة ضمن `-30..+30`) للصلوات الخمس (`adj_0..adj_5`) مع إعادة الجدولة (`PrayerAlarm.schedule`).
3. **`dock.app_custom_meta` (تخصيص التطبيقات):** إضافة `app_meta` في `PhoneControl.java:home` و`control.js` لتغيير الاسم أو الاستعادة للأصل مع `AppIcons.drop()` و`Prefs.bump(c)`.
4. **`bg.library_download` (مكتبة مشاهد العمق):** عرض `depth_catalog` مع حالة `ready`، وتشغيل التنزيل في الخلفية (`DepthScenes.download`) أو حذف ملفات المشهد بأمان (`depth_delete`).
5. **`mixer.levels` (خلطة الأصوات):** قراءة وحفظ مستويات الأصوات (`rain, sea, birds, fire, wind, night` من `0..100` وبحد أقصى 5 مسارات نشطة) في `Prefs["mix"]`.
6. **`quran.lib_playlists` (قوائم القرآن والابتهالات):** قراءة وإنشاء وحذف `quran_lists` و`ibtihal_lists`، بالإضافة إلى التحكم في `IbtihalPlayer.shuffle` و`IbtihalPlayer.repeat (0..3)`.
7. **`device.profiles_guest_safe` مقابل `device.parental_pin_dns`:** فصل الوظائف الآمنة (عرض البروفايلات، التبديل فقط عند عدم وجود PIN `!Guard.hasPin(c)`، تطبيقات الضيوف، حالة الأمان) عن العمليات التي تبقى حصرًا على التلفزيون لأسباب أمنية (`Guard.setPin` و`AdDns` بصلاحية النظام `WRITE_SECURE_SETTINGS`).

### 2. نتائج البناء والاختبارات الآلية والمحاكي
- **`mobile-tv-preview` (`assembleDebug`):** نجح (exit code 0)، وتم تحديث `D:\TV\sidra-mobile\app\src\main\assets\tv.bin`.
- **`sidra-mobile` (`assembleDebug`):** نجح (exit code 0)، وأنتج `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`.
- **`test_sidra_mobile.py`:** `LOCAL_TEST_FAILURES: 0` (يشمل `node -c control.js` وفحص CSP وتطابق المسارات وضوابط الأمان).
- **`parity_check.py`:**
  - `TOTAL_FEATURES: 65` | `ACTIONABLE_FEATURES: 64`
  - `IMPLEMENTED: 64` | `PARTIAL: 0` | `NOT_IMPLEMENTED: 0` | `FAILED: 0` | `EVIDENCE_FAILURES: 0`
  - `BLOCKED_EXTERNAL: 1` (`device.parental_pin_dns` — محمي على التلفزيون بالـ PIN/النظام)
  - `IMPLEMENTATION_COVERAGE_PERCENT: 100.0%`
- **`emulator-5554` (`SidraMobile.avd`):** تم التثبيت والتشغيل بنجاح مع `0` أخطاء `CONSOLE` أو `Uncaught` أو `Refused` في `logcat`.
- **العائق الخارجي الوحيد للاختبار المصادق عليه على `TV1` (`TV_E2E_PASS`):** يتطلب إدخال رمز PIN الاقتران من شاشة التلفزيون `TV1` مرة واحدة لبدء جولة الاختبار الحي على التلفزيون.


## جولة الاختبار الفعلي والمراجعة البصرية والأمنية (2026-12-18 — Live Audit)

### 1. الأخطاء الحرجة التي اكتشفها الاختبار التفاعلي على `emulator-5554` وتم إصلاحها
1. **`localStorage` Null Crash:** WebView بدون DOM storage كان يرمي `Uncaught TypeError: Cannot read property 'getItem' of null` عند فتح شاشة الريموت — تم تأمينه في `index.html`.
2. **متغيرات الألوان `--gold` و`--ink`:** لم تكن معرّفة في `:root` مما أخفى نص الأزرار الذهبية — تم تعريفها (`--gold:#edc478; --ink:#e8f5f2`) وتأكيدها بصريًا.
3. **`MainActivity.shouldInterceptRequest`:** لم يكن يسمح بتحميل `control.js` — تم إضافة `application/javascript` لـ `control.js` وفحصه في `test_sidra_mobile.py`.
4. **`wireRemote()` Overwriting `onclick`:** كانت تربط `onclick` على كل `.remoteFace button` وتلغي أزرار النوافذ الجديدة — تم حصرها في `.remoteFace button[data-op]` وفحصها في `test_sidra_mobile.py`.
5. **توافق CSS و`$()`:** استبدال `inset:0` بـ `top/right/bottom/left:0`، واستخدام `document.querySelector` لـ `#chModal` بدل `$` المحصورة بـ `root`، وإصلاح `tv` → `ip` + `!demo` في `rmAsk`، وضبط عرض `#chClose` و`#chTabs button`.

### 2. حالة التلفزيون `TV1` والأمان
- تم تثبيت النسخة المحدثة من `mobile-tv-preview` (`app-debug.apk` المحتوية على `PhoneControl.java`) بنجاح على **`TV1` (`192.168.80.150:5555`)**.
- تشغيل `e2e_tv1_test.py` (اختبارات الأمان غير المصادق عليها على `TV1`):
  - `6/6 PASS`: رفض الرمز الخاطئ (`0000`) ورفض الوصول غير المصادق عليه لـ `/api/control`, `/api/apps`, `/api/stations`, `/api/vol`, `/api/backup`.
- **الاختبار المصادق عليه (`TV_E2E_PASS`):** السكربت غير التدميري `D:\TV\sidra-mobile\e2e_tv1_test.py --pin XXXX` جاهز للتشغيل الفوري فور إدخال رمز PIN الاقتران من شاشة `TV1`.

### 3. لقطات المراجعة البصرية
- `D:\TV\sidra-mobile\audit_screen_1_home.png` (شاشة البداية — مطابقة لهوية سِدرة)
- `D:\TV\sidra-mobile\audit_screen_2_remote.png` (الريموت وأزرار الأقسام ورسائل البيت — بعد إصلاح الألوان)
- `D:\TV\sidra-mobile\audit_screen_3_hub.png` (مركز التحكم الكامل — بعد إصلاح `wireRemote` وعرض زر الإغلاق والتبويبات)


## الاختبار الحي المصادق عليه الكامل والمراجعة النهائية (2026-12-18 — Live Authenticated E2E)

### 1. تحسينات إضافية أثناء الاختبار الحي
- **تفعيل التخزين المحلي (`MainActivity.java`):** تفعيل `setDomStorageEnabled(true)` لثبات `localStorage` بعد إغلاق التطبيق وإعادة تشغيله.
- **تحسين شارات الاختيار (`index.html`):** ضبط `.rmChips button { width:auto; flex:0 0 auto; }` لتصطف الشارات أفقيًا بنسق مريح بدل التكدس الرأسي.

### 2. نتائج الاختبارات المفصولة بدقة (بدون دمج)
- **`STATIC_CHECK_PASS`:** 64/64 وظيفة قابلة للتنفيذ في `PARITY_MATRIX.json` (`parity_check.py` exit 0, `EVIDENCE_FAILURES=0`) + 18/18 فحص في `test_sidra_mobile.py` + `node -c control.js`.
- **`SECURITY_TEST_PASS`:** 7/7 على `TV1` (`wrong_pin_rejected`, 5x unauth rejection, `invalid_domain`).
- **`API_FUNCTIONAL_PASS`:** 24/24 على `TV1` (`pair_live`, `apps`, `stations`, `sound`, واختبار القراءة + التعديل + تأكيد الاستمرار + استعادة القيمة الأصلية لكل النطاقات الخمسة `home`, `scenes`, `quran`, `prayer`, `device` -> `e2e_tv1_test.py`: **31/31 PASS, 0 FAIL**).
- **`MOBILE_UI_E2E_PASS`:** فتح التطبيق على `emulator-5554` متصلًا بـ `TV1` (`192.168.80.150`)، والتحقق البصري والتفاعلي من شاشة البداية، والريموت، وجميع التبويبات الخمسة لمركز التحكم (`الرئيسية والكروت`، `المشاهد والتوقف`، `المصحف والقرآن`، `الصلاة والأذكار`، `الإضافات والجهاز`) باللغتين العربية (RTL) والإنجليزية (LTR)، مع 0 أخطاء في `logcat`.
- **`TV_FUNCTIONAL_E2E_PASS`:** قراءة البيانات الحية الفعلية من `TV1` وتأكيد التعديلات واستعادتها في النطاقات الخمسة (`pure_after`, `saver_after`, `mushaf_tafsir`, `adj_0`, `clock24`) بالإضافة إلى قراءة موضع المصحف الحي (`سورة 4 · ص 103`) وكتالوج `Addons.ALL` (13 إضافة).
- **`NOT_TESTED` (بشكل تفاعلي لكل خيار فردي على TV1):** العمليات طويلة الأمد/التدميرية التي تم تجنبها لحماية بيانات المستخدم (مثل `depth_delete`, `khatma_delete`, `backup_save` / `restore` بملف zip، وتثبيت `tv.bin` الكامل من الصفر).
- **`FAILED`:** 0
- **`UI_ISSUES`:** 0 (بعد إصلاح `localStorage`, `--gold/--ink`, `shouldInterceptRequest`, `wireRemote`, `$()`, `#chClose`, `.rmChips`).
- **`BLOCKED_EXTERNAL`:** 1 (`device.parental_pin_dns` — محمي على التلفزيون بـ PIN المدير وصلاحية النظام `WRITE_SECURE_SETTINGS`).

### 3. المخرجات النهائية للمراجعة الشخصية
- **APK النهائي:** `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk` (مدمج معه `assets/tv.bin` المتوافق والمثبت على `TV1`).
- **فيديو التحكم الحي:** `D:\TV\sidra-mobile\sidra_mobile_live_e2e.mp4` (1.12 MB).
- **لقطات الشاشة الحية:**
  - `audit_screen_1_home.png`, `e2e_step1.png` (الريموت المتصل بـ TV1)
  - `live_tab_home_polished.png`, `live_tab_scenes.png`, `live_tab_quran.png`, `live_tab_prayer.png`, `live_tab_device.png`, `live_tab_home_en.png` (LTR).


## إعادة التصميم الكاملة للواجهة وتجربة المستخدم (2026-12-18 — Premium Frosted Glass Redesign)

### 1. المعمارية الجديدة للواجهة
- **`app/src/main/assets/ui.css`:** نظام تصميم موحد بأسلوب Premium Frosted Glass مستوحى من iOS (ألوان داكنة + ذهبي هادئ `#edc478`، خط `SidraPro`، مفاتيح Toggle Switches، شرائط تمرير Range Sliders، شريط تنقل سفلي عائم، دعم RTL/LTR و`prefers-reduced-motion`).
- **`app/src/main/assets/app_ui.js`:** هيكل تطبيق كامل بشاشات مستقلة وشريط تنقل سفلي بـ 4 أقسام (**الرئيسية · الريموت · المكتبة · الإعدادات**) وصفحات فرعية كاملة الشاشة بدل النافذة الضيقة، مع أيقونات Vector SVG متناسقة وإزالة كل الأسماء البرمجية مثل `Addons.ALL`.
- **`MainActivity.java` و `index.html`:** تقديم `ui.css` و`app_ui.js` عبر `shouldInterceptRequest` وتحديث CSP (`style-src 'self' 'unsafe-inline'`) مع الحفاظ الكامل على التثبيت والاقتران ومحرر الكروت المرئي `design.open()`.

### 2. التحقق والبناء والاختبارات
- `assembleDebug`: نجح وأنتج `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`.
- `test_sidra_mobile.py`: **18/18 PASS, 0 FAIL** (بما في ذلك `node -c app_ui.js` و`node -c control.js` و`ui.css`).
- `parity_check.py`: **64/64 IMPLEMENTED (`100.0%`), `PARTIAL=0`, `NOT_IMPLEMENTED=0`, `EVIDENCE_FAILURES=0`, `BLOCKED_EXTERNAL=1`**.
- `emulator-5554` متصل فعليًا بـ `TV1` (`192.168.80.150`): `0` أخطاء `CONSOLE` أو `Uncaught` أو `Refused` في `logcat`.

### 3. صور قبل/بعد وفيديو الجولة الحية
- **فيديو الجولة الحية للتصميم الجديد:** `D:\TV\sidra-mobile\sidra_mobile_redesign_tour.mp4` (`1.55 MB`).
- **صور التصميم الجديد (متصل بـ TV1):**
  - الرئيسية (عربي RTL): `D:\TV\sidra-mobile\redesign_5_prayer_ar.png`
  - الرئيسية (إنجليزي LTR): `D:\TV\sidra-mobile\redesign_6_prayer_en.png`
  - الريموت بيد واحدة: `D:\TV\sidra-mobile\redesign_2_remote.png`
  - المكتبة (المصحف والقرآن): `D:\TV\sidra-mobile\redesign_3_library.png`
  - الإضافات والإعدادات: `D:\TV\sidra-mobile\redesign_4_settings.png`
- **صور قبل التطوير (للمقارنة):** `audit_screen_2_remote.png`, `live_tab_home_polished.png`.


## الثيمات الزجاجية الثلاثة والـ Liquid Glass Dock (2026-12-18 — Approved Mobile Themes Only)

### 1. نطاق التعديلات (تطبيق الموبايل فقط)
- جميع تعديلات الثيمات الثلاثة واللوجو التكيفي والدوك الزجاجي محلية داخل `D:\TV\sidra-mobile` فقط (`localStorage['sidra_mobile_theme']`).
- **لا يوجد أي تعديل** على `D:\TV\sidra-tv` أو `D:\TV\mobile-tv-preview`، ولا يُرسل اختيار ثيم الموبايل إلى التلفزيون.
- الثيم الافتراضي عند أول تشغيل: **`iOS Glass`** (`#101318` / `#1C2027` / `#E0E3E9`).
- الثيمان الاختياريان من قسم **«المظهر»** داخل الإعدادات: **`Midnight Blue`** (`#061525` / `#92CBFA`) و **`Amethyst Glass`** (`#100D1C` / `#BD91F4`) مع خيار استعادة المظهر الافتراضي.

### 2. التحسينات البصرية والأداء
- **Liquid Glass Bottom Dock:** كبسولة زجاجية عائمة بمؤشر متحرك (`transform: translateX`) بدون الإطار التركوازي السميك، مع بديل خفيف عند غياب `backdrop-filter` و`padding-bottom` ديناميكي يحترم Safe Areas.
- **تلوين أشرطة أندرويد:** إضافة `Phone.setThemeColor(hex)` في `MainActivity.java` لتلوين شريط الحالة وشريط التنقل وفق الثيم النشط.
- **لوجو SVG تكيفي:** شعار سِدرة الهندسي يتلون تلقائيًا حسب الثيم (`var(--sg-accent)`).
- **تبسيط الهيدر وStale-While-Revalidate:** نقل لغة الموبايل إلى الإعدادات وعرض البيانات المؤكدة فورًا أثناء التحديث في الخلفية.
- **الأداء والذاكرة (`dumpsys meminfo com.sidra.mobile`):** `TOTAL PSS = 84,525 KB (~82.5 MB)`، مع `0` أخطاء `CONSOLE`/`Uncaught`/`Refused` في `logcat`.

### 3. المخرجات النهائية للمراجعة
- **APK الموبايل النهائي:** `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`
- **فيديو تغيير الثيمات وحركة Liquid Glass Dock:** `D:\TV\sidra-mobile\sidra_themes_dock.mp4` (`3.04 MB`)
- **صور الثيمات الثلاثة (متصل حيًا بـ `TV1`):**
  - `iOS Glass`: `t_ios_home.png`, `t_ios_remote.png`, `t_ios_lib.png`, `t_ios_set.png` (شاشة اختيار المظهر)
  - `Midnight Blue`: `t_mid_home.png`, `t_mid_lib.png`, `t_mid_set.png`
  - `Amethyst Glass`: `t_ame_home.png`, `t_ame_remote.png`, `t_ame_set.png`
- **نتائج الاختبارات:** `test_sidra_mobile.py` (`18/18 PASS`)، `parity_check.py` (`64/64 IMPLEMENTED — 100.0%, PARTIAL=0, NOT_IMPLEMENTED=0, FAILED=0, BLOCKED_EXTERNAL=1`).


## نظام التصميم الموحد SIDRA Glass ومحرك لون التمييز (2026-12-18 — Single Design System)

### 1. التصحيح الجوهري للهوية (تطبيق الموبايل فقط)
- **إلغاء الثيمات الثلاثة المنفصلة** والانتقال إلى نظام تصميم واحد موحد **`SIDRA Glass`** بخلفية Dark Graphite محايدة ثابتة (`#101116` / `#17191F`)، مع **Accent Color Engine** يشتق تلقائيًا `--accent-rgb`, `--accent-soft`, `--accent-glass`, `--accent-border`, `--accent-active`, `--accent-highlight`, `--accent-fg` بتلوين خفيف ومدروس للخامات الزجاجية (4%–12%) دون تغيير الخلفية الأساسية.
- **منتقي «لون التمييز» في الإعدادات:** 8 دوائر زجاجية (الفضي الافتراضي `#DCE1E9`، الأزرق، البنفسجي، السماوي، الأخضر، الوردي، البرتقالي، الأحمر) + منتقي لون مخصص (`مخصص`) + استعادة اللون الافتراضي، مع ترحيل تلقائي لقيم `sidra_mobile_theme` القديمة إلى `sidra_mobile_accent` (محليًا فقط دون إرسال أي شيء للتلفزيون).

### 2. التحسينات الشاملة التي تم تنفيذها وإثباتها بصريًا
- **خامات زجاجية متدرجة (6 مستويات):** Surface, Elevated, Interactive, Floating (Liquid Glass Dock), Selected, Modal Glass.
- **الشاشة الرئيسية:** إضافة تمثيل بصري للتلفزيون داخل بطاقة التلفزيون المتصل مع ثبات الهوية المحايدة عبر كل ألوان التمييز.
- **الريموت:** نقل إرسال رسائل البيت إلى نافذة زجاجية مستقلة (`#sgModal`) لإبقاء الريموت مريحًا بيد واحدة.
- **المكتبة والمصحف:** عرض اسم السورة الفعلي من جدول الـ 114 سورة (`سورة النساء · صفحة 103`) بدل رقمها فقط، ومعاينات لونية دائرية لثيمات المصحف.
- **الإضافات:** تقسيم الإضافات إلى 3 مجموعات منطقية (القرآن والذكر، العائلة والمنزل، المظهر والأدوات) مع أيقونة Vector ووصف مختصر لكل إضافة.
- **Skeleton Loading + إصلاح تداخل الدوك:** استبدال شاشات الانتظار الفارغة بـ `.sg-skel-card`، وزيادة `padding-bottom` الديناميكي في `.sg-main` لإزالة أي تداخل للدوك مع آخر عنصر (`sg_set_bottom.png`).
- **إصلاحات Visual QA المكتشفة:** إصلاح شكل `<input type="color">` الدائري داخل زر «مخصص» ونقل `ui.css` بعد `</style>`.

### 3. نتائج الاختبارات والأداء والمخرجات
- `test_sidra_mobile.py`: **18/18 PASS** | `parity_check.py`: **64/64 IMPLEMENTED (100.0%), PARTIAL=0, NOT_IMPLEMENTED=0, BLOCKED_EXTERNAL=1**.
- `dumpsys meminfo com.sidra.mobile`: `TOTAL PSS = 91,609 KB (~89.4 MB)` (قبل التعديل: `~82.5 MB`) مع `0` أخطاء في `logcat`.
- **APK النهائي:** `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`
- **فيديو الجولة الحية والـ QA:** `D:\TV\sidra-mobile\sidra_glass_qa.mp4` (`4.10 MB`)
- **الصور المسلّمة:** `sg_final_home.png` (فضي), `sg_blue_clean.png` (بنفسجي على نفس الخلفية المحايدة), `sg_silver_remote.png`, `sg_silver_library.png`, `sg_final_settings.png`, `sg_set_bottom.png`.
- **ملاحظة متبقية صريحة:** زر الدوك النشط يظهر حوله إطار تركيز WebView خفيف عند النقر عبر `adb input tap` (يحتاج إزالة `button:focus-visible` المضمنة داخل `<style>` في `index.html` إن رغبت بإلغائه بالكامل).


## إعادة بناء طبقة Liquid Glass واستعادة هوية سِدرة الأصلية + الريموت الاحترافي (2026-12-18 — Liquid Glass Rebuild)

### 1. استعادة هوية سِدرة الأصلية وبناء Liquid Glass من الصفر
- **استعادة الخلفية الأصلية (`#08191e` + `#164043` radial ambient glow):** ثابتة كخلفية افتراضية لا تتغير بتغيير لون التمييز، مع استعادة `SidraPro` (`font-family: s`) في كل الواجهات وشريط النظام `#08191e`.
- **إلغاء الكتل المصمتة تمامًا:** جميع الأزرار (حتى الزر الرئيسي) بخامة Liquid Glass شبه شفافة مع انعكاس علوي خفيف (`inset 0 1px 0 rgba(255,255,255,0.30)`) وتلوين Accent Tint خفيف (5%–18%).
- **Glass Toggle الحقيقي:** مسار زجاجي شفاف + مقبض زجاجي مضيء (بدون أي مقبض أسود مصمت).
- **Liquid Glass Bottom Dock + Glass Lens:** كبسولة واحدة متكاملة بعدسة زجاجية منزلقة، وإزالة قاعدة `button:focus` التركوازية القديمة من `index.html` (مقصورة على `:focus-visible` للوصول فقط).
- **إزالة تكرار الـ IP من الرئيسية:** عرض حالة مختصرة (`متصل` / `متصل الآن`) في الرئيسية والهيدر، والـ IP ومعلومات الجهاز داخل صفحة «الجهاز والمساحة والنسخ الاحتياطي».

### 2. الريموت الاحترافي وتخصيص الاختصارات (`remote.custom_buttons`)
- دائرة اتجاهات Liquid Glass متساوية الأبعاد (`236×236px` متوافقة مع WebView القديم) + زر OK زجاجي + أزرار الوسائط (`Prev / Play-Pause / Stop / Next`) + التطبيقات والإذاعة والرسائل.
- **نظام تخصيص أزرار الريموت (`openCustomManager`):** يقرأ التطبيقات المثبتة فعليًا من `TV1` عبر `/api/apps`، يتيح اختبار فتح التطبيق قبل حفظه، الحذف، والاستعادة للافتراضي، ويُحفظ لكل تلفزيون على حدة (`sidra_custom_btns_<ip>`).

### 3. الإعدادات النظيفة بصفحات فرعية
- تقسيم الإعدادات إلى فهرس نظيف (تطبيق الموبايل: لون التمييز + اللغة؛ إدارة التلفزيون: إضافات سِدرة + لغة التلفزيون والوصول + الجهاز والمساحة والنسخ الاحتياطي) بدل صفحة واحدة طويلة.

### 4. نتائج الاختبارات والأداء والمخرجات
- **`test_sidra_mobile.py`:** `18/18 PASS` | **`parity_check.py`:** `65/65 IMPLEMENTED (100.0%)`, `PARTIAL=0`, `NOT_IMPLEMENTED=0`, `BLOCKED_EXTERNAL=1`.
- **الأداء (`dumpsys meminfo com.sidra.mobile`):** `TOTAL PSS = 92,796 KB (~90.6 MB)` | `logcat`: `0` أخطاء `CONSOLE`/`Uncaught`/`Refused`.
- **APK النهائي:** `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`
- **فيديو الجولة الحية والـ Liquid Glass Dock:** `D:\TV\sidra-mobile\sidra_liquid_glass_tour.mp4` (`2.81 MB`)
- **الصور المسلّمة:** `lg_7_accent_blue.png` (الرئيسية)، `lg_2_remote.png` (الريموت الدائري + الاختصارات)، `lg_4_library.png` (المكتبة والمصحف)، `lg_5_settings.png` (فهرس الإعدادات)، `lg_6_addons.png` (معلومات الجهاز والـ IP والمساحة).


## الصقل البصري الاحترافي ونظام أيقونات Phosphor (2026-12-18 — Premium UI/UX Refinement & Icon Overhaul)

### 1. استبدال جميع الأيقونات بمكتبة Phosphor Icons الرسمية (Offline)
- تم تنزيل ودمج 43 أيقونة SVG أصلية من `phosphor-icons/core` (بأوزان Regular وDuotone وFill) في حزمة محلية خفيفة بدون CDN:
  - `app/src/main/assets/icons.js` (`window.PH_ICONS` و`window.phIcon(name)`، حجم ~19 KB)
  - `app/src/main/assets/PHOSPHOR_LICENSE.txt` (ترخيص MIT الرسمي)
  - تقديم `icons.js` عبر `MainActivity.shouldInterceptRequest` وتحميله قبل `control.js` و`app_ui.js` في `index.html`.
- استبدال جميع الأيقونات اليدوية وعلامات `‹`/`›` النصية بأيقونات Phosphor موحدة (`caret-left`/`caret-right`، `duotone` لتبويب الدوك النشط، `fill` لأزرار المشغّل الصوتي).

### 2. حل مشكلة التلاصق في WebView القديم وتطابق العينات المرجعية
- **اكتشاف حاسم أثناء الفحص البصري:** WebView على المحاكي يدعم `gap` في CSS Grid لكنه يتجاهل Flexbox `gap`؛ تم استبدال كل مسافات Flexbox بهوامش منطقية (`margin-inline-end`, `margin-inline-start`, `margin-top`, `margin-bottom`) وفق نظام المسافات الصارم (`4/8/12/16/20/24px`).
- **الرئيسية (مطابقة للعينة المرجعية 2):** بطاقة التلفزيون المتصل بأيقونة `television` + زر CTA عريض بشكل كبسولة `تخصيص الشاشة` + شبكة Bento 2×2 بأيقونات Phosphor + دوك Liquid Glass سفلي.
- **الإعدادات والقوائم (مطابقة للعينة المرجعية 1):** بطاقات زجاجية عائمة منفصلة بمسافات واضحة (`.sg-stack` + `.sg-item-card`، حاوية أيقونة 42×42px، مسافة 14px بين الأيقونة والنص، وسهم Phosphor نظيف) بدل الإطار الكبير ذي الخطوط الفاصلة.
- **المكتبة والمصحف (مطابقة للعينة المرجعية 1):** شبكة ألوان المصحف 3×2 (`.sg-mushaf-grid` + دوائر 30×30px)، أزرار Segmented Control متصلة لنوع المصحف ومصدر التفسير (`.sg-seg-track`)، وبطاقة مشغّل صوتي متكاملة (`.sg-player-card`).
- **الجهاز والمساحة:** شريط تقدم مرئي للمساحة (`2526 / 4447 MB`) مع عزل `<bdi>` للأرقام وعنوان IP ومداخل `HDMI`.
- **الريموت وتخصيص الاختصارات:** أزرار إعادة الترتيب لأعلى/لأسفل (`arrow-up`/`arrow-down`) وحذف وإضافة وتجربة تطبيقات التلفزيون الحية من `/api/apps` مع الحفظ لكل تلفزيون.

### 3. نتائج الاختبار والبناء والأداء
- `test_sidra_mobile.py`: **22/22 PASS, 0 FAIL** (شامل `node -c icons.js`, `app_ui.js`, `control.js`, `PHOSPHOR_LICENSE.txt`, و`MainActivity.java`).
- `parity_check.py`: **65/65 IMPLEMENTED (`100.0%`), `PARTIAL=0`, `NOT_IMPLEMENTED=0`, `FAILED=0`, `BLOCKED_EXTERNAL=1`**.
- `assembleDebug`: نجح وأنتج `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`.
- **الذاكرة (`dumpsys meminfo com.sidra.mobile`):** `TOTAL PSS = 95,770 KB (~93.5 MB)` مع `0` أخطاء JS/Crash في `logcat`.
- **المعاينة البصرية الحية (`D:\TV\sidra-mobile\qa_refined\`):** تم فحص 10 لقطات كاملة الدقة (`ref_01_home.png` حتى `ref_10_home_blue.png` تشمل العربي RTL والإنجليزي LTR واللون الأزرق) + فيديوهين حيين (`sidra_refined_tour.mp4` و`sidra_custom_remote.mp4`).
- **الهوية:** خلفية سِدرة الأصلية (`#08191e` + `#164043`) محفوظة، ولم يتم تعديل سورس التلفزيون (`sidra-tv` / `mobile-tv-preview`).


## التحويل الكامل إلى Android Java Native (2026-12-18 — Complete Java Native Migration v1.0-native)

### 1. القرار المعماري ونقطة الاستعادة
- **فرع التحويل:** `feat/java-native-migration` (مع نقطة استعادة Git للنسخة السابقة `v0.11-webview-baseline`).
- **الإزالة الكاملة لتقنيات الويب:** إزالة `WebView` و`JavascriptInterface` وجميع ملفات `index.html`, `ui.css`, `app_ui.js`, `control.js`, `icons.js` والخطوط/الأيقونات المكررة داخل `assets/`.
- **الحفاظ الكامل على الهوية والأصول:** `assets/tv.bin` محفوظ للتثبيت بدون إنترنت، وترخيصا `PHOSPHOR_LICENSE.txt` و`SidraPro-OFL.txt` محفوظان، وخط `SidraPro` بـ 3 أوزان في `res/font/`، و46 أيقونة `VectorDrawable` في `res/drawable/` (تشمل أيقونة ريموت تلفزيون مخصصة `ic_ph_remote` / `ic_ph_remote_duotone` بدل يد الألعاب).

### 2. الهيكل المعماري الجديد (27 كلاس Java Native)
- `core/`: `network/TvApiClient.java`, `storage/SidraPrefs.java`, `discovery/TvDiscovery.java`, `installer/TvInstaller.java`
- `data/models/`: `CustomRemoteButton.java`, `SurahCatalog.java`
- `designsystem/`: `tokens/SidraTokens.java`, `theme/SidraTheme.java`, `glass/SidraGlassDrawable.java`, `icons/SidraIcons.java`, `motion/SidraMotion.java`, `SidraBackgroundView.java`, `buttons/SidraGlassButton.java`, `cards/SidraHeroCard.java`, `controls/{SidraGlassSwitch,SidraSettingsRow,SidraSegmentedControl,SidraChipGroup,SidraGlassSlider,SidraProgressBar}.java`, `navigation/SidraGlassDock.java`, `dialogs/SidraBottomSheet.java`, `SidraPageHeader.java`, `SidraSectionHeader.java`, `SidraToast.java`
- `features/`: `onboarding/OnboardingView.java`, `home/{HomeScreen,HomeConfigScreen,OfflineCard}.java`, `studio/CardStudioView.java`, `remote/{SidraRemotePad,RemoteScreen}.java`, `scenes/ScenesScreen.java`, `screensaver/SaverScreen.java`, `library/LibraryScreen.java`, `prayer/PrayerScreen.java`, `settings/SettingsScreen.java`, `addons/AddonsScreen.java`, `maintenance/MaintenanceScreens.java`
- `app/`: `AppController.java`, `MainActivity.java`

### 3. مقارنة الحجم والأداء (قبل WebView vs بعد Java Native)
| المقياس | WebView (قبل) | Java Native (بعد) | التحسّن |
|---|---|---|---|
| **حجم Debug APK** | `69.15 MiB` (`72,514,657 B`) | **`35.49 MiB`** (`37,216,752 B`) | **-33.66 MiB (-48.7%)** |
| **حجم Release APK (R8)** | — | **`35.36 MiB`** (`37,078,014 B`) | **`tv.bin` = 34.91 MiB، محرك الموبايل + الموارد = 449.4 KiB فقط!** |
| **ملفات Web داخل APK** | 5 ملفات HTML/CSS/JS | **`0` ملفات** | 100% Native |
| **الذاكرة (`TOTAL PSS`) عند التشغيل** | `93.5 MB` (`95,770 KB`) | **`32.4 MB`** (`33,195 KB`) | **-65% RAM** |
| **الذاكرة بعد التنقل الكامل** | `93.5 MB` | **`46.1 MB`** (`47,170 KB`) | **-50.7% RAM** |
| **زمن التشغيل البارد (`Cold Start`)** | ~1.8s+ (WebView init) | **`792 ms`** | أسرع بأكثر من الضعف |
| **أخطاء `logcat`** | 0 | **`0`** | مستقر بالكامل |

### 4. المخرجات النهائية والمصفوفة
- **Debug APK:** `D:\TV\sidra-mobile\app\build\outputs\apk\debug\app-debug.apk`
- **Release APK (R8 + ShrinkResources):** `D:\TV\sidra-mobile\app\build\outputs\apk\release\app-release.apk`
- **مصفوفة التحويل:** `D:\TV\sidra-mobile\NATIVE_MIGRATION_MATRIX.json`
- **الفيديوهات الحية:** `qa_native/sidra_native_tour.mp4`, `qa_native/sidra_native_studio.mp4`, `qa_native/sidra_native_remote.mp4`
- **اللقطات الحية (متصل بـ `TV1`):** `qa_native/nat_00_welcome.png` حتى `qa_native/nat_08_accent.png`
- **ملاحظات صريحة:** لم يُختبر تشغيل التطبيق على أجهزة Android 9/11/12/14 فعلية متعددة (تم الاختبار الفعلي على `emulator-5554` + `TV1` على Android API 34)، ولم يتم توقيع Release بمفتاح إنتاجي (موقّع مؤقتًا بـ debug keystore لحين توفير keystore الإنتاجي)، ولم يُنشر أي إصدار عام على GitHub.


## الترقية البصرية والوظيفية V2 (2026-12-18 — Native Completion & Premium Experience V2)

### 1. تحسينات النظام المركزي والواجهات
- **محرك Liquid Glass V2 (`SidraGlassDrawable.java`):** خامات زجاجية متعددة الطبقات (تعبئة عمق، لمعان انكسار قطري `135°`، تلوين accent خفيف، انعكاس علوي + سفلي، وحدود زجاجية دقيقة) مع تمايز واضح بين 8 مستويات خامات.
- **مفتاح التبديل (`SidraGlassSwitch.java`):** تمييز بصري واضح فورًا بين `ON` (زجاج زمردي مضيء + كرة لؤلؤية ناصعة) و`OFF` (زجاج داكن غائر + كرة خافتة).
- **الدوك السفلي (`SidraGlassDock.java`) و`MainActivity.java`:** إصلاح ظهور عدسة التحديد على تبويب **الرئيسية** عبر تموضع حتمي في `onLayout` + إضافة تدرج تلاشي سفلي (`dockScrim`) وحشوة `140dp` لمنع تداخل المحتوى القابل للتمرير مع الدوك.
- **المحرر المرئي V2 (`CardStudioView.java`):** معاينة حقيقية 16:9 لتلفزيون سِدرة (خلفية ليلية + أفق ذهبي + ترحيب + ساعة + كروت بأيقونات Phosphor وبيانات حية + دوك تطبيقات ملون) مع **سحب وإفلات مباشر على Canvas للترتيب**، **مقبض تغيير الحجم 1x/2x**، **الصف الثاني Row 1/Row 2**، **إضافة/إخفاء الكروت**، و**تراجع وإعادة Undo/Redo**.
- **الريموت V2 (`SidraRemotePad.java` و `RemoteScreen.java`):** تكرار تلقائي عند الضغط المطول على الأسهم (`380ms` / `160ms`)، تحكم اختياري بالاهتزاز اللمسي، شريط إعادة اتصال عند الانقطاع، وبحث فوري داخل قائمة تطبيقات التلفزيون.
- **المكتبة والمصحف V2 (`LibraryScreen.java`):** استبدال الدوائر اللونية بـ **6 معاينات مصغرة حقيقية لصفحات المصحف** مرسومة بـ Native Canvas، وإضافة **فهرس السور القابل للبحث (114 سورة)**، وفتح **إذاعات القرآن مباشرة** من المكتبة، وزر تنزيل المصحف الاحترافي.
- **الإعدادات V2 (`SettingsScreen.java`):** نافذة `SidraBottomSheet` أصلية لاختيار اللغة (`العربية RTL` / `English LTR`) + مفتاح الاهتزاز اللمسي.

### 2. قياسات الأداء والحجم (WebView vs Native V1 vs Native V2)
| المقياس | WebView | Native V1 | Native V2 |
|---|---|---|---|
| **حجم Debug APK** | `69.15 MiB` | `35.49 MiB` | **`35.52 MiB`** |
| **حجم Release APK (R8)** | — | `35.36 MiB` | **`35.38 MiB`** (`dex+res = 464.5 KiB`) |
| **الذاكرة (`TOTAL PSS`) بعد التنقل** | `93.5 MB` | `46.1 MB` | **`37.4 MB`** (`38,288 KB`) |
| **زمن الإطارات (`95th percentile`)** | — | `150 ms` | **`73 ms`** (تحسن 51%، الوسيط `19 ms`) |
| **التشغيل البارد (`Cold Start`)** | ~1.8s+ | `792 ms` | **`898 ms`** |
| **اختبارات التحقق (`test_sidra_mobile.py`)** | — | `24/24` | **`24/24 PASS`** (`0` أخطاء `logcat`) |

### 3. المخرجات الحية V2 (`D:\TV\sidra-mobile\qa_native_v2\`)
- **فيديوهات V2:** `sidra_v2_studio_drag.mp4`, `sidra_v2_remote.mp4`, `sidra_v2_glass_tour.mp4`
- **لقطات V2:** `v2_01_home.png`, `v2_02_studio.png`, `v2_03_remote.png`, `v2_04_library.png`, `v2_05_surah_sheet.png`, `v2_06_addons.png`, `v2_07_lang_sheet.png`, `v2_08_device.png`.


## الترقية V3: محرك نقل الأصول الحية وتكامل التلفزيون (2026-12-18 — v1.0-native-v3)

### 1. إضافات التلفزيون التجريبي (`D:\TV\mobile-tv-preview`)
- **`PhoneService.java`:**
  - إضافة `/api/appicon?pkg=<pkg>&t=<token>`: استخراج أيقونة التطبيق المثبت الفعلية (`96x96 PNG` مع كاش في الذاكرة وحد أقصى آمن).
  - إضافة `/api/backdrop?t=<token>`: إرجاع الخلفية المصغرة الفعلية المعروضة على التلفزيون (`480x270 JPEG`).
  - إزالة تكرار التطبيقات في `/api/apps` عبر `Set<String> seen` وتصفية الأنشطة غير القابلة للتشغيل (`a.launch() == null`).
- تم بناء `mobile-tv-preview` وتحديث `D:\TV\sidra-mobile\app\src\main\assets\tv.bin` (`36,605,291` بايت) وتثبيته على `TV1` (`192.168.80.150:5555`).

### 2. إضافات تطبيق الموبايل Native V3 (`D:\TV\sidra-mobile`)
- **`core/network/TvAssetLoader.java`:** محمّل أصول غير متزامن بمصادقة التلفزيون و`LruCache` (`4 MB`) لتحميل أيقونات التطبيقات والخلفية الحية بدون حظر UI Thread أو تخصيص Bitmaps داخل `onDraw()`.
- **`HomeScreen.java` (مركز تحكم حي):** إطار معاينة 16:9 بالخلفية الفعلية للتلفزيون + الموديل والـ IP + شريط الصوت الجاري تشغيله + شريط أفقي لأيقونات تطبيقات التلفزيون الحقيقية للتشغيل الفوري.
- **`CardStudioView.java` V3:** عرض الخلفية الفعلية من `/api/backdrop` + أيقونات التطبيقات الحقيقية في الدوك (بدل المربعات الملونة) + زر **وضع أفقي 16:9 (`setLandscape`)** + زر **استيراد صورة للبيت (`pickPhotoForTv` → `/api/photo`)**.
- **`RemoteScreen.java` و `AddonsScreen.java`:** عرض الأيقونات الحقيقية في قائمة التطبيقات والاختصارات، وإضافة روابط إدارة مباشرة للإضافات (`ختمة البيت`, `القرآن`, `رمضان`, `المساحة`).
- **تحسين الأداء (`SidraGlassSwitch.java`):** نقل بناء `LinearGradient` و`RectF` إلى `onSizeChanged()` لإزالة كل تخصيصات الذاكرة داخل `onDraw()`.

### 3. نتائج البناء والتحقق V3 + العوائق الصريحة
- **`test_sidra_mobile.py`:** **28/28 PASS (`0` أخطاء)**، `42` كلاس Java Native، `46` VectorDrawable، `0` ملفات Web.
- **حجم APKs V3:** Debug `35.54 MiB` · Release (R8) **`35.39 MiB`** (`tv.bin = 34.91 MiB`، محرك الموبايل + الموارد = **`478.8 KiB`**).
- **عائق اختبار حي مؤقت في هذه الجلسة:** بعد تثبيت `mobile-tv-preview` على `TV1` مباشرة، دخل `TV1` في وضع السكون (timed out على `5555` و`8765`)، كما توقف محاكي `SidraMobile` إثر إعادة تشغيل السيرفر وتعذّر تشغيل WHPX من الطرفية غير المرفوعة (`hr=80070005`). تم توثيق البنود الجديدة بصراحة بحالة `IMPLEMENTED_NOT_E2E_VERIFIED` داخل `NATIVE_MIGRATION_MATRIX.json` لحين تشغيل المحاكي من سطح المكتب وإيقاظ `TV1`.


## فصل النسختين الرسميتين FREE وBUY (2026-12-18 — v1.0.0 FREE & BUY Editions)

### 1. المعمارية المشتركة عبر Gradle Product Flavors (`free` و `buy`)
- **سورس مشترك 100% في `app/src/main/`** بدون أي قراءة مباشرة لـ `tv.bin`، وبدون أي `WebView` أو ملفات Web.
- **عزل `tv.bin`:** نقل `tv.bin` حصريًا إلى `app/src/buy/assets/tv.bin` (`36,605,291` بايت، SHA-256: `94f9a44692e014e95ba8509968d7b9b982adb2feb39f20c86e8871d81675ed1f`).
- **محرك حزمة التلفزيون والتحقق (`core/installer/`):**
  - `TvPackageProvider.java` (الواجهة المشتركة)
  - `TvPackageVerifier.java` (التحقق من SHA-256 وهوية `com.sidra.tv` والحد الأدنى للإصدار ووجود التوقيع)
  - `src/buy/.../EditionPackageProvider.java` (**`BundledTvPackageProvider`**: تثبيت 100% دون إنترنت من `assets/tv.bin` مع تحقق SHA-256)
  - `src/free/.../EditionPackageProvider.java` (**`DownloadTvPackageProvider`**: تنزيل عند الطلب فقط، استئناف عبر HTTP `Range`، حفظ محلي مؤقت وإعادة استخدام، تحقق SHA-256 وتوقيع، بدون اختراع رابط عام قبل النشر الرسمي).
- **هوية التطبيقين واستقلال البيانات:**
  - `FREE`: `com.sidra.mobile` (`Sidra Mobile`) — يحافظ على إمكانية تحديث النسخ السابقة.
  - `BUY`: `com.sidra.mobile.buy` (`Sidra Mobile BUY`) — شارة `BUY` ذهبية راقية في الهيدر، بيانات وإعدادات معزولة بالكامل وإمكانية تثبيت التطبيقين معًا.

### 2. تقرير أحجام النسخ الأربع (`36/36 PASS` في `test_sidra_mobile.py`)
| النسخة | الملف النهائي | الحجم الإجمالي | `tv.bin` | `dex` | `res` |
|---|---|---|---|---|---|
| **FREE Release (R8)** | `dist/SIDRA-Mobile-FREE.apk` | **`0.49 MiB`** (`514,959 B`) | `0.00 MiB` | `199.0 KiB` | `290.7 KiB` |
| **FREE Debug** | `dist/SIDRA-Mobile-FREE-debug.apk` | **`0.65 MiB`** (`682,641 B`) | `0.00 MiB` | `350.6 KiB` | `299.6 KiB` |
| **BUY Release (R8)** | `dist/SIDRA-Mobile-BUY.apk` | **`35.40 MiB`** (`37,118,862 B`) | `34.91 MiB` | `197.6 KiB` | `290.7 KiB` |
| **BUY Debug** | `dist/SIDRA-Mobile-BUY-debug.apk` | **`35.56 MiB`** (`37,284,332 B`) | `34.91 MiB` | `347.0 KiB` | `299.6 KiB` |

### 3. إضافات وظيفية مكتملة ضمن هذه الدفعة
- **الأجزاء (٣٠ جزءًا):** نافذة انتقال مباشر لأي جزء في `LibraryScreen.java`.
- **صور البيت والكارت:** استيراد الصور مباشرة وعدد الصور المعروضة (1–5) داخل `ScenesScreen.java`.
- **إدارة الكاش والإصدار:** عرض نوع النسخة (`FREE`/`BUY`) وحجم حزمة التلفزيون وزر مسح الكاش المؤقت في `MaintenanceScreens.java`.
- **بنود نشر خارجية فقط:** إعداد رابط التنزيل العام الرسمي `TV_RELEASE_URL` لنسخة FREE، وتوقيع Release بمفتاح الإنتاج، والنشر على GitHub بعد موافقتك.


---

## دفعة 2026-12-19 — SIDRA Mobile Lite & Full (Unified Identity + Full Functional Parity + Live Emulator E2E Quality Gate)

- **الفرع:** `feat/java-native-migration` (نقطة الاستعادة المحفوظة: `v0.11-webview-baseline`).
- **الهوية الموحدة للنسختين (إلزامي):**
  - اعتماد التسمية الرسمية **`SIDRA Mobile Lite`** (`النسخة الخفيفة`, `com.sidra.mobile`) و**`SIDRA Mobile Full`** (`النسخة المتكاملة`, `com.sidra.mobile.buy` محفوظة لاستمرارية التحديثات).
  - إزالة جميع شارات ومسميات `FREE`/`BUY` القديمة من الواجهة والوثائق والاختبارات (صفر تطابقات في `app/src/`).
  - نفس اللوجو الأصلي والخلفية (`#08191e` → `#164043`) وخط `Sidra Pro` وأيقونات `Phosphor` ومحرك `Liquid Glass V2` في النسختين؛ شارة `LITE` / `FULL` زجاجية محايدة بدون أي لون ذهبي لنسخة Full.
- **بناء حزمة التلفزيون المتوافقة (Release) والتحقق الأمني:**
  - بناء `D:\TV\mobile-tv-preview` بـ `assembleRelease` (`0.17.1-mobile-preview`, `versionCode=1701`, الحجم `35,353,453 B`) ونسخه إلى `dist/SIDRA-TV-compatible-release.apk` و`app/src/full/assets/tv.bin`.
  - تثبيت البصمتين التشفيريتين داخل `app/build.gradle` و`TvPackageVerifier.java`:
    - `TV_EXPECTED_SHA256 = a4189a3d84b1b48cb63961bedcd5ae4503195c05db968913eacb0acc754f5d8f`
    - `TV_TRUSTED_CERT_SHA256 = 104192833bffc06a35a08d400aa2205941c835762224e8a9c2bae2fb88d8b890`
  - فحص `TvPackageVerifier` لـ SHA-256 (مقارنة constant-time)، هوية الحزمة `com.sidra.tv`، منع الرجوع لإصدار أقدم (`downgrade guard`)، وبصمة شهادة التوقيع الموثوقة.
  - تعزيز `EditionPackageProvider` (Lite): فحص 64 MB مساحة حرة، استئناف HTTP Range مع `ETag`/`If-Range`، معالجة `200` عند تغير الملف على الخادم، استعادة `416`، ومسح الكاش التالف تلقائيًا.
- **أحجام الـ APKs النهائية (`dist/`):**
  - `dist/SIDRA-Mobile-Lite.apk` (Release R8): **558,051 B (0.53 MiB)** — `tv.bin = 0.00 MiB`.
  - `dist/SIDRA-Mobile-Lite-debug.apk`: **835,349 B (0.80 MiB)** — `tv.bin = 0.00 MiB`.
  - `dist/SIDRA-Mobile-Full.apk` (Release R8): **35,912,474 B (34.25 MiB)** — `tv.bin = 33.72 MiB`.
  - `dist/SIDRA-Mobile-Full-debug.apk`: **36,184,128 B (34.51 MiB)** — `tv.bin = 33.72 MiB`.
- **إصلاح فعلي مكتشف أثناء الاختبار الحي:**
  - أثناء الفحص البصري الحي لـ `CardStudioView` مع التلفزيون الحقيقي، اكتشفنا أن المحرر كان يقرأ `/api/layout` (قائمة التطبيقات المثبتة) ككروت فظهرت `c0..c19`؛ تم تصحيحه فورًا ليقرأ ويكتب عبر `/api/design` بالمفاتيح الفعلية لـ `PhoneDesign.java` (`values.show_*`, `home_clock_size`, `dock_count`, `depth_home`, `revision` optimistic lock)، وإعادة البناء والتحقق الحي في `screenshots_lite_full/07_full_studio_live.png`.
- **نتائج التحقق المفصولة بوضوح:**
  - `STATIC_CHECKS`: **PASS=223 | FAIL=0** (`46` كلاس Java، `46` VectorDrawable، `0` WebView/HTML/CSS/JS).
  - `UNIT_TESTS`: **PASS=2 | FAIL=0** (`TvPackageVerifier` SHA-256 + cert pin + tamper rejection).
  - `INTEGRATION_TESTS`: **PASS=4 | FAIL=0** (خادم HTTP Range محلي: `206` ETag resume، `200` ETag-change restart، `416` recovery).
  - `LIVE_EMULATOR_E2E` (`emulator-5554` + `SIDRA-TV-compatible-release.apk` الحقيقي على `10.0.2.15:8765`):
    - **22/22 PASS** (رفض غير المصرح، الاقتران المؤقت، `/api/backdrop`، `/api/appicon`، `/api/mushaf_preview` plain & print، `/api/apps` بدون تكرار، جميع نطاقات `/api/control` الخمسة مع كتابة وقراءة واستعادة القيم الأصلية، `/api/design`، `/api/layout`، `/api/backup` ZIP).
    - تثبيت `Lite` و`Full` معًا جنبًا إلى جنب دون تعارض + تشغيل واقتران كليهما حيًا + إعادة اتصال بضغطة واحدة بعد التحديث.
    - الأداء: **0 crashes** في `logcat`؛ الذاكرة الخاملة `Lite = 33.4 MB` / `Full = 31.5 MB`، ومع الصور الحية `48.1 MB`؛ الإطارات `gfxinfo`: `50th = 9ms`, `90th = 22ms`, `95th = 38ms`, `GPU 95th = 16ms`.
    - لقطات حية موثقة في `screenshots_lite_full/` (`01_lite_launch.png` إلى `12_full_home_en_live.png` بالعربية RTL والإنجليزية LTR).
  - `PHYSICAL_TV1_E2E`: **EXTERNAL_BLOCKED** — التلفزيون الفعلي `TV1` (`192.168.80.150:8765`) كان غير متصل/في وضع سكون أثناء الجولة الأخيرة.
- **بنود خارجية بانتظار موافقة صاحب المشروع (لم تُنفَّذ عن عمد):**
  - `TV_RELEASE_URL` في `app/build.gradle` متروك فارغًا لحين اعتماد النشر العام.
  - عدم التوقيع بمفتاح إنتاجي أو النشر على GitHub قبل الموافقة الصريحة.


---

## دفعة 2026-12-19 — Premium Refinement V4 (Liquid Glass V3 + Live Data Studio + Direct Device Cleanup + Videos)

- **الفرع:** `feat/java-native-migration`.
- **Liquid Glass V3 والأداء:**
  - إعادة تصميم `SidraGlassDrawable.java` بخامة زجاجية شفافة أعمق (إزالة التدرجات الرمادية المعدنية، حد زجاجي بتدرج رأسي بضربة واحدة بدون `clipRect` saves → تقليل Overdraw بنسبة ~65%).
  - تعزيز تباين النصوص الثانوية (`INK_2 = 0xFFBCD2D5`) وتأمين مسافة سفلية `176dp` في `MainActivity` لمنع تداخل الدوك مع آخر عنصر في جميع الشاشات.
  - قياس الأداء الحي على `emulator-5554` (SwiftShader): **`GPU 50th = 4ms`، `90th = 10ms`، `95th = 12ms`** (أقل من حد 60fps البالغ `16.67ms`، تحسّن 25% عن V2)، ذاكرة `Full` الحية `40.7 MB`، و**0 crashes** في `logcat`.
- **تطوير التلفزيون (`D:\TV\mobile-tv-preview`) وإعادة بناء حزمة Release المتوافقة:**
  - إضافة `/api/home_live` (بيانات الساعة والتاريخ والمواقيت والطقس والآية والأذكار والذاكرة والمساحة والتشغيل والخدمات الحية)، و`/api/scene_thumb` (معاينات الخلفيات الحقيقية)، وتعديل `tv_name`، وبيانات المساحة الكاملة (`used_mb`/`free_mb`/`total_mb`/`ram`/`sidra_mb`/`temp_kb`/`downloads`)، والتنظيف المباشر من الموبايل (`clean_temp` عبر `Storage.cleanTemporary` و`clean_ram` عبر `DeviceStatus.clean`).
  - بناء `SIDRA-TV-compatible-release.apk` (`35,354,805 B`) وتحديث `tv.bin` وبصمة `TV_EXPECTED_SHA256 = 152573ab2ad6fd9cdae5044c243a91fbac3bb83475d33d992daf5ce19c93e293`.
- **ترقيات شاشات الموبايل (Java Native 100%):**
  - **شاشة البداية (`OnboardingView`):** استبدال الرسم القديم بمعاينة مصغرة حقيقية لواجهة `SIDRA TV` + موجات اتصال متحركة بين الموبايل والتلفزيون تحترم `reduceMotion`.
  - **الرئيسية الذكية (`HomeScreen`):** تعديل اسم التلفزيون (`tv_name`)، حالة نظيفة بدون ازدحام IP، شارات الخدمات النشطة، مشغل صوتي مصغر متزامن، وإدارة كاملة للمفضلة (إضافة/حذف/ترتيب محفوظ على التلفزيون).
  - **الريموت الاحترافي (`SidraRemotePad` + `RemoteScreen`):** إضاءة قطاعية مستقلة لكل اتجاه، إلغاء التكرار فور رفع الإصبع أو خروجه، مزامنة Play/Pause، وتأكيد الاستجابة من التلفزيون.
  - **المكتبة الإسلامية (`LibraryScreen`):** عرض صفحات المصحف كاملة بدون قص (`FIT_CENTER` 168dp)، وبحث فوري في القراء الـ43 بصورهم.
  - **محرر التلفزيون (`CardStudioView`):** نسبة `16:9` مقفلة بدون تشويه، وضع أفقي 16:9، عرض البيانات الحية الحقيقية داخل الكروت (الساعة/التاريخ/الصلاة/الطقس/الآية/الأذكار/الذاكرة)، والتحكم في الساعة والترحيب والدوك، مع مقارنة حية مباشرة مع شاشة التلفزيون (`screenshots_v4/07_full_studio_ar.png` مقابل `08_tv_actual_home.png`).
  - **صفحات الصلاة والمشاهد والجهاز (`PrayerScreen` / `ScenesScreen` / `MaintenanceScreens`):** استبدال قوائم الأزرار المتراصة بنوافذ `SidraBottomSheet` زجاجية مع البحث، معرض مصغرات الخلفيات الحقيقية، ووحدة `MB` موحدة (المستخدم/المتاح/الإجمالي) مع التنظيف المباشر للكاش والذاكرة.
- **الأحجام النهائية (`dist/`):**
  - `SIDRA-Mobile-Lite.apk` (Release): **597,375 B (0.57 MiB)** | `Debug`: **908,553 B (0.87 MiB)** (`tv.bin = 0`).
  - `SIDRA-Mobile-Full.apk` (Release): **35,953,146 B (34.29 MiB)** | `Debug`: **36,258,676 B (34.58 MiB)**.
- **الاختبارات والتوثيق المرئي:**
  - `STATIC_CHECKS`: `223/223 PASS` | `UNIT_TESTS`: `2/2 PASS` | `INTEGRATION_TESTS`: `4/4 PASS` | `V4_LIVE_EMULATOR_TV_E2E`: `20/20 PASS` (بما في ذلك تنظيف `3,124 KB` كاش وتحرير `2` تطبيقين حيًا + التحقق من `stale=True`).
  - لقطات V4 بالعربية والإنجليزية في `screenshots_v4/`، وفيديوهات حية في `videos_v4/01_onboarding_home_dock_v4.mp4` و`02_remote_library_studio_v4.mp4`.
  - **ملاحظات خارجية صريحة:** التلفزيون الفعلي `TV1` كان في وضع سكون؛ لم يتم الاختبار على أجهزة فعلية بإصدارات Android 9 / 12+ (المحاكي المتاح API 30 فقط)؛ رابط `TV_RELEASE_URL` والنشر والتوقيع الإنتاجي بانتظار اعتمادك.


---

## دفعة 2026-12-19 — SIDRA Mobile V5 (Final Design Polish & Production Validation)

- **الفرع:** `feat/java-native-migration` (استكمالًا من `621b9e0`).
- **التحسينات البصرية والوظيفية النهائية (V5):**
  - **Liquid Glass V5 (`SidraGlassDrawable.java` + `SidraMotion.java`):** إزالة اللمعان الفضي المعدني عن العناصر المحددة (`LENS`، `INTERACTIVE`، `selected SURFACE`) واستبداله بعمق زجاجي زمردي شفاف متناغم مع الخلفية الأصلية، مع حركات قابلة للمقاطعة (`animate().cancel()`) وتجاوب ضغط يحترم `reduceMotion`.
  - **شاشة البداية (`OnboardingView.java` + `SidraPrefs.java`):** عرض اسم التلفزيون المحفوظ (`إعادة الاتصال بتلفزيون سِدرة`) بدل عنوان IP الخام، معالجة تداخل الساعة مع الهاتف المصغر وضبط قطر دائرة الريموت المصغرة في الوضع الأفقي، وفصل بصري صريح بين `متصل` (أخضر)، `وضع المعاينة` (كهرماني)، و`غير متصل` (أحمر) في `MainActivity`.
  - **الرئيسية الذكية (`HomeScreen.java`):** إضافة طبقة الساعة والتاريخ الحي فوق خلفية التلفزيون الحقيقية، وحفظ اسم التلفزيون المخصص محليًا وعلى التلفزيون، وحل تداخل اتجاه النصوص العربية/الإنجليزية (`Makkah · Next: Dhuhr 12:19 PM`).
  - **محرر التلفزيون `16:9` (`CardStudioView.java`):** شارة حالة فورية (`متزامن ✓` / `مسودة غير محفوظة` / `جارٍ التطبيق...`)، إزالة الأيقونة البديلة `I` واستبدالها بأيقونة Phosphor زجاجية، اختصار بيانات الذاكرة (`RAM 1.1 / 1.9 GB`) دون قص، والتحقق الحي من الوضع الأفقي `16:9` وتغيير حجم الكارت (`06_full_studio_v5.png` و`07_full_studio_landscape.png`).
  - **المكتبة الإسلامية (`LibraryScreen.java`):** إعادة التنظيم في 7 أقسام متسقة (المصحف والقراءة، القراء والتلاوات، إذاعات القرآن، التفسير ومعاني الكلمات، الختمة والعلامات، مظهر المصحف وإعداداته، التنزيلات وإدارة التشغيل).
  - **المشاهد والتلفزيون (`ScenesScreen.java` + `PhoneService.java` + `PhoneControl.java`):** تكبير معاينات الخلفيات الحقيقية (`196×110dp`)، وإضافة `place_ar`/`place_en`/`clock_en`/`next_prayer_time_en` في `/api/home_live` و`prayer`.
- **مراجعة فروع التلفزيون (`sidra-tv` مقابل `mobile-tv-preview`):**
  - `sidra-tv` المحلي على `0.17.1` (159 ملف Java)، بينما `mobile-tv-preview` يضم الملفات الـ159 كاملة + `PhoneControl.java` + `PhoneDesign.java` (14 ملفًا محدثًا متوافقًا دون خفض إصدار أو حذف ميزات).
  - تم التحقق من أن `PhoneService` على التلفزيون يدعم أزرار الاتجاهات فقط (`up|down|left|right|ok|back|home|menu`) ولا يدعم وضع Touchpad؛ لذلك لم تتم إضافة Touchpad وهمي.
- **حزم V5 النهائية (`dist/`):**
  - `SIDRA-TV-compatible-release.apk`: **35,354,917 B** (`SHA-256 = c5ef7dee...0f8a`).
  - `SIDRA-Mobile-Lite.apk` (Release): **600,383 B (0.57 MiB)** | `Debug`: **815,465 B (0.78 MiB)**.
  - `SIDRA-Mobile-Full.apk` (Release): **35,956,266 B (34.29 MiB)** | `Debug`: **36,165,692 B (34.49 MiB)**.
- **قياسات الأداء الكاملة والتحقق (API 30 `-no-accel` SwiftShader):**
  - **الإقلاع (`am start -W`):** `Lite` بارد `1003ms` / دافئ **`27ms`**؛ `Full` بارد **`827ms`** / دافئ **`28ms`**.
  - **زمن استجابة أوامر الريموت (20 أمرًا متتاليًا):** `min = 2.2ms` | **`P50 = 13.7ms`** | **`P95 = 25.5ms`** | `max = 26.4ms`.
  - **نمو الذاكرة عبر 16 تبديلًا متتاليًا للتبويبات:** قبل `37.1 MB` ← بعد `42.3 MB` (`+5.2 MB` ضمن كاش الصور المحدود بدون تسريب) | **0 crashes**.
  - **زمن الإطارات الكامل (CPU+GPU خلال 16 تبديلًا + تسجيل فيديو 3Mbps على SwiftShader):** `Total = 217`، `Janky = 188 (86.64%)`، `P50 = 24ms`، `P90 = 44ms`، `P95 = 53ms`، `P99 = 113ms`؛ بينما `GPU` وحده `P50 = 6ms`، `P90 = 16ms`، `P95 = 19ms`، `P99 = 25ms`.
  - **الاختبارات:** `STATIC_CHECKS 223/223` | `UNIT_TESTS 2/2` | `INTEGRATION_TESTS 4/4` | `V5_API_AND_LATENCY 5/5` + `V4_LIVE_EMULATOR_TV_E2E 20/20`.
  - **فحوصات التجاوب:** `1080×2220` عربي وإنجليزي، شاشة صغيرة `720×1280`، وضع أفقي للمحرر، وخط إمكانية الوصول `1.3x`.
- **العوائق الخارجية الصريحة:**
  - التلفزيون الفعلي `TV1` (`192.168.80.150:8765`) كان غير متصل.
  - لا تتوفر محاكيات محلية لإصدارات Android 9 (API 28) أو Android 12+ (API 31+) — المتوفر محليًا API 30 فقط.
  - مقارنة وضع `Depth` حيًا على التلفزيون تتطلب حزمة مشهد عمق منزّلة على التلفزيون (تمت مقارنة وضع `Normal` حيًا مع `08_tv_actual_normal.png`).
  - `TV_RELEASE_URL` والنشر على GitHub والتوقيع الإنتاجي متوقفة لحين موافقتك الصريحة.


---

## دفعة 2026-12-19 — SIDRA Mobile V6 (Premium Experience & Final Production Gate)

- **الفرع:** `feat/java-native-migration` (استكمالًا من V5 commit `a1993b0`، Java Native 100% بدون WebView/HTML/CSS/JS).
- **أهم التحسينات الهندسية والبصرية المنفذة في V6:**
  1. **Liquid Glass V6 & UI Controls (`SidraGlassDrawable.java`, `SidraSegmentedControl.java`, `SidraGlassSwitch.java`, `SidraGlassDock.java`):**
     - تمايز بصري صريح للمستويات الزجاجية (`DOCK`, `MODAL`, `ELEVATED`, `INTERACTIVE`, `LENS`, `ICON_BADGE`, `TRACK`, `SURFACE`) بدون أي لمعان فضي معدني وبصفر تخصيصات ذاكرة داخل `onDraw()`.
     - إصلاح تحديث خلفية `LENS` النشطة فوريًا عند التبديل في `SidraSegmentedControl`، وإضافة `AccessibilityNodeInfo` بدور `android.widget.Switch` وحركة قابلة للمقاطعة في `SidraGlassSwitch`، وإضافة أوصاف TalkBack على عناصر الدوك والريموت والمحرر.
  2. **التخزين المؤقت للتبويبات الأربعة (`MainActivity.tabCache[4]` + `AndroidManifest.xml`):**
     - إعادة استخدام شجرات عرض التبويبات الرئيسية الأربع بدل هدمها وإعادة بنائها في كل نقرة، وتمرير `onConfigurationChanged` إلى `CardStudioView` و`OnboardingView` لحفظ المسودة غير المحفوظة عند تدوير الهاتف.
  3. **شاشة البداية المستجيبة (`OnboardingView.java`):**
     - تخطيط أفقي مستقل بعمودين (معاينة التلفزيون والريموت يمينًا + الأزرار يسارًا دون تمدد أو قص — موثق في `screenshots_v6/02_onboarding_landscape_ar.png`) مع إيقاف حركة النبض تلقائيًا عند اختفاء الشاشة.
  4. **محرر التلفزيون `16:9` V6 (`CardStudioView.java`):**
     - إصلاح خطأ التمدد الأفقي `~4:1` جذريًا بقفل نسبة **`16:9` الحقيقية** في الوضعين العمودي والأفقي.
     - مساحة عمل أفقية مستقلة جنبًا إلى جنب (`Landscape Workspace`) + زر **`ملء الشاشة`** للمعاينة الكاملة + شريط **`تطبيق التغييرات على التلفزيون`** المثبت أسفل الشاشة عند وجود مسودة غير محفوظة + الحفاظ على المسودة عبر التدوير (`studio_draft_survived_rotation = true`) + إعادة تنسيق الأزرار في صفين متسعين وتباعد نسبي للأيقونات داخل الكروت لمنع أي قصّ أو تداخل (`screenshots_v6/07`, `08`, `09`, `15`).
  5. **المكتبة الإسلامية والريموت والرئيسية (`LibraryScreen.java`, `RemoteScreen.java`, `HomeScreen.java`):**
     - إضافة شريط القراء المميزين الأفقي بصورهم الدائرية الحقيقية (`photos.json`) وشريط تقدم ختمة البيت (`done / 30 %`) في المكتبة (`06_library_ar.png`).
     - إضافة وضع **`لوحة السحب (Swipe Pad)`** الصريح (`SidraGesturePad`) المترجم مباشرة إلى أوامر `/api/key?k=up|down|left|right|ok` دون ادعاء مؤشر ماوس غير مدعوم (`05_remote_swipe_pad_ar.png`).
     - توحيد لغة الساعة والتاريخ الميلادي والهجري في العربية والإنجليزية (`gregorian_en` / `hijri_en` من التلفزيون `0.17.2` — موثق في `14_home_en_ltr.png` و`15_studio_en_ltr.png`).
  6. **توافق إصدار التلفزيون `v0.17.2` (بدون خفض إصدار):**
     - مطابقة `D:\TV\mobile-tv-preview` مع `Diagoo1/Sidra-TV` وسم `v0.17.2` (`6ad2996`)، وترقية `VERSION` إلى **`0.17.2`** (`versionCode = 1702`) وتحديث `TV_MIN_VERSION_CODE = 1702` وتثبيت البصمة الجديدة `TV_EXPECTED_SHA256 = 1c559c8e0f03317e1dc3b9c07e85e6c5d109161c5f002f2674c40f48e93058f1`.
- **أحجام حزم V6 النهائية (`dist/`):**
  - `SIDRA-Mobile-Lite.apk` (Release R8): **611,343 B (0.58 MiB)** | `Debug`: **832,613 B (0.79 MiB)** (`tv.bin = 0`).
  - `SIDRA-Mobile-Full.apk` (Release R8): **35,967,950 B (34.30 MiB)** | `Debug`: **36,183,580 B (34.51 MiB)**.
  - `SIDRA-TV-compatible-release.apk` (`0.17.2-mobile-preview`, `vc=1702`): **35,355,641 B (33.72 MiB)**.
- **القياسات المستقلة (بدون `screenrecord`) والتحقق الشامل على `emulator-5554` (API 30 `-no-accel` SwiftShader):**
  - **الإقلاع البارد (`am start -W`):** `Lite = 714ms` (تحسّن 29% عن V5) | `Full = 736ms` (تحسّن 11% عن V5).
  - **اختبار 200 تبديل تبويب متتالي (مقترن حيًا على `10.0.2.15:8765`، بدون تسجيل فيديو):**
    - `Total frames = 2,984` | `Janky = 69.60%` (انخفاض من `86.64%` على نفس المحاكي البرمجي SwiftShader).
    - `CPU+GPU`: **`P50 = 19ms`** | **`P90 = 29ms`** (-34%) | **`P95 = 34ms`** (-36%) | **`P99 = 42ms`** (**-63%** مقارنة بـ `113ms` في V5!).
    - `GPU`: **`P50 = 6ms`** | **`P90 = 14ms`** | **`P95 = 17ms`**.
    - **الذاكرة (`PSS`):** عند التبديل `0`: `82.27 MB` ← عند `50`: `82.32 MB` ← عند `100`: **`82.41 MB`** (`+0.14 MB` فقط!) ← عند `200`: `91.06 MB` | **0 crashes** في `logcat`.
  - **الاختبارات الآلية:** `STATIC_CHECKS 223/223` | `UNIT_TESTS 2/2` | `INTEGRATION_TESTS 4/4` | `coinstall_lite_full = true`.
  - **المخرجات المرئية (مُعايَنة بالكامل بصريًا):** 17 لقطة في `screenshots_v6/` (بما فيها `02_onboarding_landscape_ar.png`، `08_studio_landscape_workspace_16x9_ar.png`، `09_studio_fullscreen_preview_16x9_ar.png`، `10_tv_actual_home_0172.png`، `12_home_font_scale_2x_ar.png`، `13_home_720p_ar.png`، `14_home_en_ltr.png`، `15_studio_en_ltr.png`) وفيديوهان في `videos_v6/`.
  - **ملاحظة إمكانية الوصول الصريحة عند `font_scale = 2.0x`:** يعمل التطبيق بثبات وبدون أعطال (`12_home_font_scale_2x_ar.png`)؛ عند التكبير الأقصى `2.0x` يظهر ضغط محدود لنص بطاقة معاينة التلفزيون الثابتة (`136dp`) وتسميات الدوك، بينما `1.0x–1.3x` نظيفة تمامًا.
- **العوائق الخارجية الصريحة (غير مخفية):**
  - التلفزيون الفعلي `TV1` (`192.168.80.150:8765`) كان غير متصل أثناء الجولة.
  - تتوفر صورة نظام `API 30` فقط محليًا (لا تتوفر محاكيات `API 28` أو `API 31+` على الجهاز)، كما يعمل المحاكي برمجيًا عبر `SwiftShader` لعدم توفر تسريع عتادي في بيئة الطرفية.
  - `TV_RELEASE_URL` والنشر العام على GitHub والتوقيع بمفتاح إنتاجي متوقفة لحين موافقة صاحب المشروع الصريحة.


---

## دفعة 2026-12-19 — SIDRA Mobile V7 (Exact TV Visual Parity + 2.0x Font Scale + Official Identity `com.sidra.mobile` & `com.sidra.mobile.lite`)

- **الفرع:** `feat/java-native-migration` (Java Native 100% بدون WebView/HTML/CSS/JS).
- **1. الهوية الرسمية ومعرّفات الحزم المعتمدة (جاهزة لـ Google Play):**
  - **النسخة الأساسية (`SIDRA` / `سدرة`):** `applicationId = com.sidra.mobile` (و`com.sidra.mobile.debug` للـ Debug)، `versionName = 1.0.0`، `versionCode = 16`، **إزالة شارة `FULL` تمامًا من الواجهة**، APK رسمي: `dist/SIDRA-Mobile.apk` (**34.33 MiB**).
  - **النسخة الخفيفة (`SIDRA Lite` / `سدرة لايت`):** `applicationId = com.sidra.mobile.lite` (و`com.sidra.mobile.lite.debug` للـ Debug)، `versionName = 1.0.0`، `versionCode = 16`، الإبقاء على شارة **`LITE`** المحايدة فقط، APK رسمي: `dist/SIDRA-Mobile-Lite.apk` (**0.61 MiB** · `tv.bin = 0`).
  - **حزمة التلفزيون (`com.sidra.tv` بدون تغيير):** `dist/SIDRA-TV-compatible-release.apk` (`0.17.2-mobile-preview`, `vc = 1702`, `SHA-256 = e543780c...0d1b`).
  - إزالة كافة مسميات `buy`/`buy2` واللواحق التجريبية من Gradle وJava والاختبارات، وإضافة موارد `strings.xml` / `values-ar/strings.xml` لكل Flavor، والتحقق من تثبيت **الحزم الخمس معًا** (`com.sidra.tv`, `com.sidra.mobile`, `com.sidra.mobile.lite`, `com.sidra.mobile.debug`, `com.sidra.mobile.lite.debug`) دون تعارض.
  - **ترحيل البيانات:** التحديث من أي نسخة سابقة بمعرّف `com.sidra.mobile` يحتفظ بكامل `SidraPrefs` تلقائيًا؛ والانتقال من النسخة الداخلية القديمة `com.sidra.mobile.buy` يتطلب إدخال رمز الاقتران الرباعي مرة واحدة فقط بينما تبقى جميع إعدادات التلفزيون محفوظة على التلفزيون دون أي فقدان.
- **2. المطابقة البصرية الدقيقة مع التلفزيون (`TvLayoutEngine.java` + `CardStudioView.java` + `PhoneService.java`):**
  - نقل قواعد الإحداثيات الفعلية لـ SIDRA TV (`1280×720`، `MainActivity.place()`، `SIZES`، `Glass.TONES`، `StudioLayout`) إلى `TvLayoutEngine.java`.
  - رسم الواجهة الحقيقية 1:1 داخل المحرر (العمود الجانبي: الترحيب، الساعة الرقمية أو العقارب، التاريخ، كارت الطقس، كارت حالة الجهاز بالأشرطة الذهبية وزر `تنظيف` + كارت الصلاة بالأعمدة الـ5 وإطار الصلاة القادمة + كارت المصحف بشارة الصفحة والآية الحقيقية + كارت الأذكار بـ `StaticLayout` والنقاط + الدوك السفلي ببطاقات التطبيقات العريضة الملونة بأيقوناتها الحقيقية) مع دعم **Normal** و**Depth** و**Custom 11-Card Studio** وعكس RTL/LTR.
  - **مساحة عمل أفقية احترافية (Landscape Studio):** شريط أدوات مصنّف (6 أقسام: `الكروت`، `العناصر`، `الخلفية`، `الساعة`، `التطبيقات`، `المظهر`) + معاينة 16:9 عريضة تتوسع فعليًا عند إخفاء الأدوات (`ملء الشاشة`) + شريط سفلي (`تراجع` | `إعادة` | `تطبيق التغييرات`) + حفظ المسودة عبر التدوير وإعادة إنشاء Activity (`SidraPrefs.setStudioDraft`) + نافذة تأكيد عند الخروج بوجود تغييرات غير محفوظة (`تغييرات غير محفوظة`).
  - **إثبات حي على التلفزيون:** تبديل كارت الصلاة والمصحف من الموبايل وتأكيد التطبيق الفعلي على التلفزيون (`cards_order = 1`، مقارنة `01_tv_actual_home_before.png` و`04_studio_v7_fullscreen_expanded_ar.png` و`07_tv_actual_home_after_apply.png`).
- **3. إصلاح تكبير الخط `1.0x → 2.0x` والشاشات (`HomeScreen`, `SidraGlassDock`, `MainActivity`, `RemoteScreen`, `SidraProgressBar`):**
  - تحويل بطاقة التلفزيون الرئيسية إلى تدفق رأسي ديناميكي (`WRAP_CONTENT` + `minHeight = 142dp`) وحساب ارتفاع الدوك ديناميكيًا عبر `Paint.FontMetrics` + `AutoSizeText` لكل تبويب + تدرج تعتيم سفلي خلف الدوك (`134dp`) → **صفر تداخل أو قصّ حتى عند `font_scale = 2.0x`** (موثق في `screenshots_v7/08_home_font_scale_2x_ar.png`).
  - ضغط ارتفاعات الريموت ليظهر التحكم الأساسي كاملًا دون تمرير مع توحيد اتجاه شريط وأزرار الصوت (LTR) وأسماء التطبيقات بسطرين في الرئيسية (`09_remote_compact_ar.png` و`01b_home_v7_ar.png`).
- **4. نتائج التحقق والأداء النهائي (Release R8 على `emulator-5554` API 30 SwiftShader بدون `screenrecord`):**
  - `STATIC_CHECKS 326/326` | `UNIT_TESTS 2/2` | `INTEGRATION_TESTS 4/4` | `0 crashes` في `logcat`.
  - **الإقلاع البارد:** `SIDRA Lite = 718ms` | `SIDRA = 729ms`.
  - **100 تبديل تبويب متتالي (Release، بدون تسجيل فيديو):** الذاكرة **`70.81 → 72.13 MB`** (`+1.32 MB` فقط، أقل بـ `11.5 MB` عن Debug V6!) | `CPU+GPU P50 = 20ms`, `P90 = 32ms`, `P95 = 42ms`, `P99 = 48ms` | `GPU P50 = 6ms`, `P90 = 15ms`, `P95 = 21ms`.
  - **المخرجات:** 16 لقطة مقارنة وتحقق في `screenshots_v7/` وفيديوهان في `videos_v7/`.
  - **العوائق الخارجية الصريحة:** التلفزيون الفعلي `TV1` غير متصل؛ المحاكي المتاح `API 30` برمجي (`SwiftShader`)؛ رابط `TV_RELEASE_URL` والتوقيع الإنتاجي والنشر بانتظار موافقتك.


---

## دفعة 2026-12-19 — SIDRA Mobile V8 (Liquid Glass V8 Optical Specular + Unified SidraGlassDialog + Same-State TV Parity + Full 5-Tier Audit)

- **الفرع:** `feat/java-native-migration` (استكمالًا من `19402e4`، Java Native 100%، مع الحفاظ التام على الهوية الرسمية `com.sidra.mobile` / `com.sidra.mobile.lite` / `.debug` و`com.sidra.tv`).
- **1. محرك Liquid Glass V8 (`SidraGlassDrawable.java` + `SidraMotion.java` + `SidraGlassDock.java` + `SidraGlassButton.java`):**
  - استبدال الحدود الرمادية السميكة بلمعان زجاجي قطري حاد بالزوايا (`0.8dp` diagonal dual-corner specular rim) يلتقط الإضاءة عند الزاوية العلوية اليسرى والانعكاس الثانوي عند السفلية اليمنى، مع شفافية بصرية صافية تحاكي مرجع iOS 26 Liquid Glass.
  - تطوير عدسة الدوك النشطة `LENS` إلى كبسولة بلورية مضيئة بأيقونة بيضاء صافية (`0xFFFFFFFF`)، وإضافة حالات `pressed` / `selected` / `disabled` / `loading` متسقة، وتفعيل `.withLayer()` على حركات `SidraMotion` و`LAYER_TYPE_HARDWARE` على `SidraBackgroundView` (خفض `GPU P50` من `6ms` إلى **`4ms`** و`GPU P90` من `15ms` إلى **`13ms`**).
- **2. نظام النوافذ الموحد `SidraGlassDialog.java` + تحديث `SidraBottomSheet.java`:**
  - إزالة آخر استخدام لـ `AlertDialog` الخام واستبداله بنافذة زجاجية موحدة (`SidraGlassDialog` بخط Sidra Pro وRTL/LTR وزر `DESTRUCTIVE` زجاجي ياقوتي للتجاهل/الحذف وحركة ناعمة تحترم `reduceMotion`) — موثق في `screenshots_v8/05_v8_sidra_glass_dialog_unsaved.png`، وفحص آلي يضمن `raw_alert_dialogs = 0`.
- **3. ترقية TV Studio والمطابقة لنفس الحالة (`CardStudioView.java`):**
  - اختصار العنوان إلى **`محرر الشاشة`** / **`TV Studio`** وزر الحفظ إلى **`تطبيق`** / **`Apply`** في الوضع العمودي، وتكديس أزرار الشريط الجانبي الأفقي عموديًا لمنع أي قصّ (`03_studio_v8_landscape_sidebar.png`).
  - **ملء شاشة حقيقي (`True Fullscreen`):** إخفاء الهيدر والشريط السفلي بالكامل وعرض زر عائم صغير (`إظهار الأدوات`) لتوسيع معاينة 16:9 عبر كامل الشاشة (`04_studio_v8_true_fullscreen.png`).
  - **احترام لغة التلفزيون واتجاهه (`tvAr`) باستقلالية عن لغة الموبايل:** واجهة إنجليزية مع معاينة التلفزيون العربية الفعلية (`06_studio_v8_en_ui_ar_tv.png`).
  - إضافة مقابض التحديد بالزوايا وخطوط المحاذاة أثناء السحب، وتخزين `StaticLayout` و`RectF` مسبقًا (صفر تخصيصات ذاكرة في `onDraw()`).
  - **مقارنة مطابقة لنفس الحالة والخلفية:** `01_tv_actual_same_state.png` مقابل `04_studio_v8_true_fullscreen.png` (نفس خلفية الغروب الصحراوية، نفس الساعة والتاريخ والطقس وحالة الجهاز وكروت الصلاة والمصحف والأذكار وبطاقات الدوك الـ5).
- **4. المكتبة والتجاوب الشامل (`LibraryScreen.java` + `MainActivity.java`):**
  - إظهار جميع الـ **114 سورة** كاملة قابلة للتمرير والبحث (إزالة قيد 28 سورة)، وتوحيد مقاسات بطاقات القراء (`102×128dp`) بصورهم الحقيقية.
  - التحقق البصري عبر مصفوفة المقاسات والخطوط: هاتف ضيق `320dp` (`10`)، هاتف قياسي `393dp` (`07`)، تابلت `800dp` بعمود وسطي (`11`)، تكبير خط `1.5x` (`12`) و`2.0x` (`13`) بصفر تداخل أو قصّ.
- **5. الاختبارات والأداء النهائي (`emulator-5554` API 30 SwiftShader، بدون `screenrecord`):**
  - `STATIC_CHECKS 380/380` | `UNIT_TESTS 2/2` | `INTEGRATION_TESTS 4/4` | **Live E2E Integration 7/7 PASS** (`unauth`, `pair`, `stale conflict`, `design save`, `prayer offset roundtrip`, `quran bookmark roundtrip`, `backup ZIP PK`) | `0 crashes`.
  - الإقلاع البارد: `SIDRA Lite = 738ms` | `SIDRA = 775ms` | 100 تبديل تبويب (Release): الذاكرة `71.11 → 73.21 MB` (`+2.1 MB`) | `GPU P50 = 4ms`, `P90 = 13ms`, `P95 = 19ms` | `CPU+GPU P50 = 21ms`, `P95 = 42ms`.
  - **حالة الجاهزية الإنتاجية (صريحة):** لا يُعلَن الإطلاق الإنتاجي النهائي قبل التحقق الميداني على `TV1` وهاتف فعلي بـ GPU عتادي لـ 60 FPS، واعتماد مفتاح التوقيع الإنتاجي ورابط `TV_RELEASE_URL`.


---

## دفعة 2026-12-19 — Sidra Mobile V9 (Display Names + DeviceIdentityResolver + TV Scene Snapshot v2 + Liquid Glass V9 + Visual Swatches + Signing Audit)

- **الفرع:** `feat/java-native-migration` (استكمالًا من `cec1715`، Java Native 100% + Native Canvas، بدون WebView/HTML/CSS/JS).
- **1. توحيد أسماء العرض الرسمية (`versionCode = 17` · `versionName = 1.0.0`):**
  - `com.sidra.mobile` (`debug`: `com.sidra.mobile.debug`): **`Sidra`** / **`سدرة`** (بدون أي شارة `FULL`).
  - `com.sidra.mobile.lite` (`debug`: `com.sidra.mobile.lite.debug`): **`Sidra Lite`** / **`سدرة لايت`** (شارة `LITE` فقط).
  - الحفاظ على `com.sidra.tv` دون تغيير (`0.17.2-mobile-preview`, `vc = 1702`)، والتحقق عبر `aapt2 dump badging` وبناء حزم **AAB** (`app-full-release.aab` بحجم `34.41 MB` و`app-lite-release.aab` بحجم `604 KB`).
- **2. محرك اكتشاف الأجهزة وتنظيف الأسماء (`DeviceIdentityResolver.java` + `TvDiscovery.java` + `SidraPrefs.java` + `OnboardingView.java`):**
  - أولوية صارمة من 6 مستويات: (1) اسم المستخدم المخصص، (2) اسم سِدرة الموثّق، (3) الاسم الودّي في mDNS TXT (`fn`)، (4) الشركة المصنعة والموديل الموثقان (`md`/`mf` دون اختلاق)، (5) تنقية اسم الخدمة (`JAWWY-TV-2.0-84790ef5...` ← `Jawwy TV 2.0`، `Smart-TV-Pro-8d7a45b9...` ← `Smart TV Pro`، ورفض `adb-205A8F14338D` والـMAC والـIP الخام)، (6) الاسم المحلي العام (`تلفزيون Android` / `Android TV`).
  - دمج البروتوكولات المتعددة (`_androidtvremote2._tcp.`, `_googlecast._tcp.`, `_adb._tcp.`) في بطاقة جهاز واحدة بمعرّف ثابت (`hw:` / `ip:`) + حفظ قائمة التلفزيونات وتخصيص الاسم عبر `SidraGlassDialog.showInput()` + حالات التحديث والبحث وانتهاء المهلة والفراغ.
- **3. مطابقة شاشة التلفزيون الحية (`scene_snapshot_v = 2` + `CardStudioView.java` + `MainActivity.java`):**
  - ترقية `PhoneService.homeLive()` في `D:\TV\mobile-tv-preview` لقراءة النصوص المعروضة فعليًا من `MainActivity.front.cards` (`CardsRow`) مع صياغة الأرقام العربية للطقس والذاكرة والمساحة وعلامة `is_addons` على الدوك (`TV_SHA256 = 39387074...506222`).
  - رسم النقطتين الذهبيتين للساعة (`:`)، الأرقام والوحدات العربية الدقيقة (`٢٩°`، `١٫١ جيجا من ١٫٩ جيجا`)، أيقونة `+` على بطاقة `الإضافات`، واستخلاص اللون السائد من أيقونة كل تطبيق لخلفية بطاقته في الدوك.
  - شريط فئات أفقي 2×3 منظم داخل الشريط الجانبي الأفقي (`10_studio_landscape_sidebar_ar.png`) + **ملء شاشة حقيقي (Immersive)** يخفي أشرطة النظام (`WindowInsetsController`) + وضع **معاينة نقية (`Clean Preview`)** يخفي إطار ومقابض التحديد بالكامل (`11` و`12`) + إصلاح أسماء الأيقونات (`book_open_text`, `sun_horizon`, `users_three`).
- **4. Liquid Glass V9، الإعدادات، الرئيسية، والمكتبة (`SidraGlassDrawable.java`, `SidraBackgroundView.java`, `SettingsScreen.java`, `HomeScreen.java`, `LibraryScreen.java`):**
  - شفافية بلورية أنقى بدون رمادي معتم + عمق خلفي متعدد الطبقات (`SidraBackgroundView`) + دوك عائم داكن بعدسة بلورية مضيئة (`04`–`08`).
  - بطاقات صفوف منفصلة في الإعدادات + منتقي **مظهر التمييز الزجاجي** بـ 3 بطاقات متساوية مع دوائر الألوان (`كلاسيك` / `زمردي` / `ليلي`) واضحة بالكامل فوق الدوك (`06_settings_bottom_above_dock.png`).
  - زر تعديل مصغّر لاسم التلفزيون وتبديل الأجهزة في الرئيسية + تخطيط تابلت بعمودين عند العرض `≥ 780dp` + إزالة النص التقني `"بصورهم الحقيقية"` من المكتبة (`"تصفّح واختر من بين ٤٣ قارئًا"`).
  - مستمع ديناميكي لـ `WindowInsets` وارتفاع `dockSlot` يضمن بقاء آخر عنصر قابلًا للتمرير والتفاعل فوق الدوك في كل المقاسات وتكبير الخط.
- **5. مراجعة التوقيع والأمان وPlay Protect (صريحة وشفافة):**
  - فصل صريح للتوقيع الإنتاجي عبر متغيرات البيئة المحمية (`SIDRA_KEYSTORE_PATH/PASS`, `SIDRA_KEY_ALIAS/PASS`) أو `signing.properties` غير المتتبَّع (في `.gitignore`) مع علم `BuildConfig.IS_PRODUCTION_SIGNED = false` للنسخ المحلية الموقّعة بـ Debug keystore (شهادة `SHA-256: 10419283...8b890`). **هذه النسخ المحلية للتجربة فقط وليست موقّعة للتوزيع الإنتاجي.**
  - سبب تحذير Play Protect هو التثبيت الجانبي بتوقيع Debug لحزمة غير منشورة؛ الحل السليم الوحيد هو التوقيع بمفتاح الرفع الإنتاجي لصاحب المشروع والتوزيع عبر Google Play App Signing (دون أي محاولة التفاف).
  - فحص `AndroidManifest.xml`: صلاحيتان فقط (`INTERNET`, `ACCESS_NETWORK_STATE`)، `allowBackup="false"`، مكوّن مُصدَّر واحد (`MainActivity`)، و`TvApiClient.validIp()` يحصر HTTP المحلي في شبكات RFC1918 فقط.
- **6. نتائج الاختبارات والأداء المستقل (Release R8 على `emulator-5554` API 30 SwiftShader بدون `screenrecord`):**
  - `STATIC_CHECKS 392/392` | `UNIT_TESTS 2/2` (تشمل اختبارات Java فعلية لـ `DeviceIdentityResolver` والأسماء الـ3 الواقعية والدمج) | `INTEGRATION_TESTS 4/4` | `SIGNING_BADGING 17/17` (`apksigner` + `aapt2` للـ 5 APKs) | **`0 crashes`**.
  - **مقارنة الأداء V9 مقابل V8 (100 تبديل تبويب، بدون تسجيل فيديو):**
    - `CPU+GPU`: **`P50 = 18ms`** (مقابل `21ms`) | **`P90 = 23ms`** (مقابل `36ms`، تحسن **-36%**) | **`P95 = 28ms`** (مقابل `42ms`، تحسن **-33%**) | `P99 = 57ms`.
    - `GPU`: **`P50 = 3ms`** (مقابل `4ms`) | **`P90 = 10ms`** (مقابل `13ms`) | **`P95 = 13ms`** (مقابل `19ms`).
    - الذاكرة `PSS` بعد 100 تبديل: **`71.36 MB`** (مقابل `73.21 MB`) | الإقلاع البارد: `Lite = 793ms`، `Primary = 850ms`.
  - **المخرجات:** `screenshots_v9/` (18 لقطة مُعايَنة بصريًا) و`videos_v9/` (`v9_glass_navigation_demo.mp4` و`v9_studio_parity_demo.mp4`).
  - **العوائق الخارجية وبنود موافقة صاحب المشروع:** `TV1` غير متصل؛ المحاكي المتاح `API 30` برمجي (`SwiftShader`) دون GPU عتادي أو Android 9/12–15؛ التوقيع الإنتاجي ورابط `TV_RELEASE_URL` والنشر بانتظار قرار صاحب المشروع.


---

## دفعة 2026-12-19 — Sidra Mobile V10 (Serene Liquid Glass V10 + Compact Home Mini-TV Preview + Full Responsive Matrix + Synchronized Numerical TV Parity + Lifecycle Crash Fix)

- **الفرع:** `feat/java-native-migration` (استكمالًا من `a94bde8`، Java Native 100% + Native Canvas، `versionCode = 18`، `versionName = 1.0.0`).
- **1. Liquid Glass V10 الهادئ + الأداء (`SidraGlassDrawable.java`, `SidraIcons.java`, `SidraGlassDock.java`, `SidraGlassButton.java`):**
  - إزالة التدرجات الفضية/البلاستيكية الثقيلة نهائيًا واعتماد شفافية بلورية هادئة مع إضاءة شعاعية موضعية وحافة ضوئية عليا دقيقة على الأزرار الأساسية (`INTERACTIVE`) وزجاج شفاف هادئ جدًا على الكروت والأزرار الثانوية (`SURFACE`)، مع مسار fallback خفيف تلقائي لأجهزة RAM المنخفضة وإصدارات Android الأقدم.
  - إضافة كاش `ConstantState` و`ID_CACHE` داخل `SidraIcons` وكاش أيقونات داخل `CardStudioView.TvPreviewCanvas` (صفر استدعاءات `getIdentifier` أو تخصيص Drawables في `onDraw()`).
  - تفعيل `LAYER_TYPE_HARDWARE` على عدسة الدوك `lens` مع شادر بلوري أحادي التمريرة، وإصلاح `positionLensForWidth()` لمحاذاة العدسة فورًا عند تغيّر عرض الشاشة.
- **2. الرئيسية المدمجة V10 (`HomeScreen.java`):**
  - إضافة **`MiniTvPreviewView`** (معاينة مصغرة حية داخل كارت التلفزيون الرئيسي تعرض الخلفية الفعلية والساعة والطقس وكروت الصلاة والمصحف والأذكار وفق تخطيط التلفزيون الفعلي Normal/Depth).
  - اختصار أزرار الهيرو إلى زرين متجاورين (`تخصيص الشاشة` + `الأجهزة`) ينتقلان تلقائيًا إلى تكديس عمودي عند `< 350dp` أو `fontScale ≥ 1.45x` لمنع أي قصّ أو التفاف مشوّه.
  - عرض **كامل التطبيقات المفضلة** بترتيب التلفزيون دون حذف عشوائي مع أيقونة `+` لـ `الإضافات`، وتوحيد ارتفاع كروت التحكم والتخصيص في كل صف (`measureWithLargestChildEnabled = true`).
- **3. التجاوب الكامل وإصلاح عطل دورة الحياة (`MainActivity.java`, `TvApiClient.java`, `TvAssetLoader.java`, `OnboardingView.java`):**
  - اكتشاف وإصلاح عطل حقيقي (`RejectedExecutionException` عند إعادة إنشاء Activity أثناء تغيير `font_scale` أو `density`) بإضافة حارس `closed` وإزالة callbacks المعلقة في `shutdown()`، وإضافة `onSaveInstanceState` للحفاظ على الاتصال والتبويب الحالي.
  - إصلاح تجاوز العرض عند `600dp` في `resolveContentMaxWidth()`، وضبط احتواء نص كارت معاينة شاشة البداية على `320dp`.
  - التحقق البصري الكامل عبر جميع المقاسات واللغات بصفر أعطال: **`320dp`**, **`360dp`**, **`393dp`** (`1.0x`, `1.3x`, `1.5x`, `2.0x`), **`600dp`**, **`800dp` (2-Column Tablet)**، العربية RTL والإنجليزية LTR (`screenshots_v10/10..17`).
- **4. المطابقة البصرية الرقمية المتزامنة مع التلفزيون (`PhoneService.java` + `MainActivity.lastInstance` + `CardStudioView.java`):**
  - الاحتفاظ بآخر لقطة حية لـ `CardsRow` عبر `MainActivity.lastInstance` في `mobile-tv-preview`، وتنسيق أرقام السورة والمصدر بالعربية مع عرض `مرة واحدة` وسط أسفل كارت الأذكار.
  - مقارنة رقمية فعلية بين لقطة التلفزيون الحية (`01_tv_sync_home.png`) والمعاينة النقية المتزامنة (`09_studio_clean_preview_sync.png`) لنفس الآية (`سورة الأنبياء · ٨٣` + `اقرأ`) ونفس الذكر (`آية الكرسي` + `مرة واحدة`):
    - الإطار الكامل 16:9: تشابه ألوان **`90.80%`** (`MAE = 23.46`) · `SSIM = 0.6654`
    - عمود الساعة والطقس والجهاز: تشابه **`92.50%`** (`MAE = 19.14`) · **`SSIM = 0.7975`**
    - منطقة كروت الصلاة والمصحف والأذكار: تشابه **`92.93%`** (`MAE = 18.04`) · `SSIM = 0.5675`
    - شريط الدوك السفلي (5 بطاقات): تشابه **`89.32%`** (`MAE = 27.23`) · `SSIM = 0.6929`
    - الفروقات المسموح بها صراحةً: تغير دقيقتين بين الالتقاطين (`١١:٥٧ → ١١:٥٩`)، إطار تركيز الريموت على Chrome، خط المصحف `khatt` على التلفزيون مقابل `Sidra Pro` في المعاينة، وزر `إظهار الأدوات` العائم بالزاوية السفلية.
- **5. المكتبة والريموت (`LibraryScreen.java`, `RemoteScreen.java`, `SidraRemotePad.java`):**
  - ضغط ارتفاعات الريموت ليظهر التحكم الكامل (D-Pad/Swipe + التنقل + شريط وأزرار الصوت + المشغّل + `التطبيقات / الإذاعة / رسالة`) في شاشة واحدة دون تمرير (`03_remote_v10_ar.png`).
  - إضافة مشغّل صوتي مصغر متزامن أعلى المكتبة عند تشغيل القرآن أو الإذاعة على التلفزيون (`04_library_v10_ar.png`).
- **6. الأداء والاختبار الحي المصادق عليه وحزم V10 النهائية (⚠️ موقّعة بـ Debug Keystore محلي للاختبار فقط — `IS_PRODUCTION_SIGNED = false`):**
  - `STATIC_CHECKS 392/392` | `UNIT_TESTS 2/2` | `INTEGRATION_TESTS 4/4` | `SIGNING_BADGING 17/17` | **`0 crashes`**.
  - **تحسينات الأداء الختامية:** استبدال `clipPath` البرمجي في `MiniTvPreviewView` بقصّ عتادي `ViewOutlineProvider`، إزالة تخصيص طبقة FBO الكاملة في `SidraMotion.fadeIn`، الحفاظ على طبقة `LAYER_TYPE_HARDWARE` لعدسة الدوك ومنع تكرار `setActive` لنفس التبويب، وإبقاء التبويبات الـ4 الأساسية متصلة مع تبديل `VISIBLE/GONE` فقط في `MainActivity`.
  - **مقارنة الأداء V10 النهائي مقابل V9 (100 تبديل متصل على التبويبات الـ4، Release، بدون `screenrecord`، SwiftShader API 30):**
    - `CPU+GPU`: **`P50 = 17ms`** (V9 `18ms`، **-5.6%**) · **`P90 = 19ms`** (V9 `23ms`، **-17.4%**) · **`P95 = 20ms`** (V9 `28ms`، **-28.6%**) · **`P99 = 32ms`** (V9 `57ms`، **-43.9%**).
    - `GPU`: `P50 = 3ms` (V9 `3ms`) · `P90 = 11ms` (V9 `10ms`) · `P95 = 13ms` (V9 `13ms`).
    - الذاكرة `PSS` بعد 100 تبديل: **`69.61 MB`** (`71,285 KB` مقابل `71.36 MB` في V9، **-1.75 MB**) · `WebViews = 0` · `0 crashes`.
  - **الاختبار الحي المصادق عليه على `com.sidra.tv` (على المحاكي):**
    - رفض الطلب غير المصادق (`auth: true`) ← استخراج رمز PIN الحي من `SettingsActivity(page="phone")` عبر `ControlLayer → الهاتف` ← نجاح `/api/pair` ← نجاح `/api/home_live` (`scene_snapshot_v = 2` مع التقاط الآية والذكر) ← نجاح `/api/apps` (`24` تطبيقًا) و`/api/stations` و`/api/sound?read=1` و`/api/key?k=right` ← فتح إذن التخصيص والنسخ من التلفزيون ثم التحقق من رفض تعارض النسخة (`/api/design` ← `stale: true`) وحفظ واستعادة `cards_order`، وحفظ واستعادة فرق الصلاة `adj_0`، وحفظ واستعادة مظهر المصحف `mushaf_theme3`، وتنزيل نسخة احتياطية فعلية (`638 B`) ثم إعادة إغلاق أذونات التلفزيون لحالتها الآمنة.
  - **أحجام وبصمات SHA-256 للحزم النهائية (بناء نظيف):**
    - `SIDRA-Mobile.apk`: `36,037,378 B` · `SHA-256: c047a633f7eb8fcea10c88ef99e7286ef5e10bf5e5e3209ac5b452c102484abf`
    - `SIDRA-Mobile-Lite.apk`: **`678,575 B` (0.65 MiB < 1 MB)** · `SHA-256: 5ea1f0d7ec3ed009f18d072a76888eb766e8aa66c9bcbbe3fafdba682b41abf5`
    - `SIDRA-Mobile-debug.apk`: `36,290,692 B` · `SHA-256: 843d122a5e087257d1c5c6c39f0c695307936e21a77ceab2392117b6c5a6a922`
    - `SIDRA-Mobile-Lite-debug.apk`: `937,389 B` · `SHA-256: 0c5529fc14164594c62f4610b0f6febd8fb7920881767c2cfae5438fd79b6d63`
    - `SIDRA-TV-compatible-release.apk`: `35,358,025 B` · `SHA-256: 36188b3ce87de1cc3dd62e1f6f2fed382d61252986c5f4100c0f1770798d1343`
    - `app-full-release.aab`: `34,416,007 B` · `SHA-256: 37709c1ba30dcdf010370abb34d0e3e4aa650c94d644ed829c765e876a8511d0`
    - `app-lite-release.aab`: `609,485 B` · `SHA-256: 103674b6e8767a68fa9229c700984895695f9009d2edb47015f6b0ded93b4a9d`
  - **المخرجات:** `screenshots_v10/` (18 لقطة مُعايَنة بصريًا) و`videos_v10/` (`v10_glass_home_remote_demo.mp4` و`v10_studio_parity_demo.mp4`).
  - **العوائق الخارجية وبنود الموافقة:** `TV1` غير متصل؛ المحاكي المتاح برمجي API 30 دون GPU عتادي 60Hz؛ التوقيع الإنتاجي ورابط `TV_RELEASE_URL` والنشر بانتظار موافقة صاحب المشروع.

---

## دفعة 2026-12-19 — Sidra V11 Release Candidate (Final UI Polish + Unified 16:9 TV Preview + SIDRA Floating Cards + 1,000-Switch Zero-Leak Stability)

- **الفرع:** `feat/java-native-migration` (استكمالًا من `f0da2b9`، Java Native 100% + Native Canvas، `versionCode = 19`، `versionName = 1.0.0`، `com.sidra.tv 0.17.3-mobile-preview` `vc = 1703`).
- **1. التحسينات البصرية النهائية والاستقرار (`HomeScreen.java`, `SidraGlassDock.java`, `MainActivity.java`, `SidraBottomSheet.java`, `OnboardingView.java`, `SidraGlassSwitch.java`, `SidraToast.java`):**
  - تقليص المسافات الرأسية الزائدة في الرئيسية وتحسين التفاف أسماء التطبيقات المفضلة الطويلة (`82dp` × سطرين).
  - توسيط الدوك وتحديد عرضه عند `520dp` على التابلت (`≥ 600dp`) وتقليل سماكته على الشاشات الضيقة (`< 350dp`) والأفقية، مع مستمع `OnLayoutChangeListener` و`WindowInsets` في `MainActivity` و`SidraBottomSheet` لمنع حجب أي عنصر سفلي حتى `2.0x`.
  - إغلاق تسربات الخيوط والمحركات في `OnboardingView` (`installExec.shutdownNow()` + `main.removeCallbacksAndMessages(null)`)، و`SidraGlassSwitch` (`onDetachedFromWindow`)، و`SidraToast` (`clear()` في `onDestroy`)، وإلغاء حركات التبويبات المخفية عند `View.GONE`.
- **2. توحيد محرك معاينة التلفزيون 16:9 (`TvSceneState.java` + `TvSceneCanvasView.java`):**
  - استبدال `MiniTvPreviewView` التقريبي والـ`TvPreviewCanvas` المكرر بمحرك واحد مشترك 16:9 (`1280×720`) يقود **الرئيسية** و**محرر الشاشة (Normal + Depth + 11-Card Studio)** و**محرر الكروت العائمة** بنفس التخطيط والبيانات الحية وأيقونات الدوك وألوانها المستخلصة (`04`, `05`, `06`, `07`, `13`, `14`).
- **3. منظومة الكروت العائمة — SIDRA Floating Cards (تلفزيون + موبايل):**
  - **جانب التلفزيون (`D:\TV\mobile-tv-preview`):** `FloatingCardsConfig.java` (محفوظة في `sidra_device` فتدخل تلقائيًا في النسخ الاحتياطي والاستعادة الذرية في `Backup.java`)، `FloatingCardsService.java` عبر `WindowManager + TYPE_APPLICATION_OVERLAY` بعلامات `FLAG_NOT_FOCUSABLE | FLAG_NOT_TOUCHABLE | FLAG_NOT_TOUCH_MODAL | FLAG_LAYOUT_IN_SCREEN` (لا تعترض الريموت أو اللمس أو الصوت أو الفيديو، بدون Root أو Accessibility أو WakeLock دائم أو تحديث 60fps)، تدعم الأنواع الـ8 (الصلاة القادمة، مواقيت الصلاة، الساعة والتاريخ، الأذكار والآيات، الطقس، حالة الجهاز، النص المخصص، الكارت المركّب)، وأنماط الظهور الـ5 (دائم، قبل الصلاة، دوري، مجدول، عند الطلب)، وحماية OLED (تحريك طفيف ±4dp، إخفاء دوري 25ث، تعتيم سطوع)، وقواعد التطبيقات الاختيارية عبر `UsageStatsManager` الرسمي، وتعطيل افتراضي + كارت واحد عند التفعيل الأول + حد أقصى 3 كروت + إزالة فورية للنوافذ وإيقاف الخدمة عند التعطيل، مع صفحة إعدادات كاملة في `SettingsActivity` ومسار API كامل `domain=floating` في `PhoneControl`.
  - **جانب الموبايل (`FloatingCardsScreen.java`):** محرر تفاعلي متكامل فوق المعاينة الموحدة 16:9 (سحب الكروت مباشرة، 1–3 كروت، كل الأنواع والمركّب، الموضع والحجم والشفافية والخط والألوان والخلفية والمسافات، أنماط الظهور، حماية OLED، قواعد التطبيقات، الإظهار/الإخفاء عند الطلب، تراجع، حفظ ومزامنة، وإعادة ضبط).
- **4. نتائج الاختبارات الحية والأداء (API 30 SwiftShader، بدون `screenrecord`):**
  - `test_sidra_mobile.py`: **436/436 PASS** (`STATIC_CHECKS 413/413` · `UNIT_TESTS 2/2` · `INTEGRATION_TESTS 4/4` · `SIGNING_BADGING 17/17`).
  - **الاختبار الحي المصادق عليه للكروت العائمة والتلفزيون:** تعطيل افتراضي مؤكد (`active_windows=0`) ← تفعيل أول بكارت واحد (`+1.05 MB` PSS فقط على التلفزيون، `01_tv_floating_card_live.png`) ← 3 كروت مع مركّب ونص مخصص وتطبيق حد 3 كروت مع تعتيم OLED 85% (`02_tv_floating_3cards_composite.png`) ← إخفاء وإظهار عند الطلب ← التحقق من وجود `floating_cards_v1` داخل ملف `Sidra-backup.zip` (`1,129 B`) ← إيقاف نظيف (`service_running=false`, `active_windows=0`) ← رفض تعارض نسخة `/api/design` (`stale: true`) ← جولات حفظ واستعادة حية للصلاة والقرآن والمشاهد والريموت.
  - **اختبار الأداء والإجهاد (100 و1000 تبديل تبويب متصل):**
    - الإقلاع البارد: `Sidra Lite = 903ms` · `Sidra = 923ms`.
    - **1,000 تبديل متتالٍ (`12,781` إطار):** `CPU+GPU P50 = 18ms | P90 = 25ms | P95 = 31ms | P99 = 40ms` · `GPU P50 = 4ms | P90 = 6ms | P95 = 12ms` · الذاكرة `PSS`: `84,807 → 81,162 (100) → 82,264 (500) → 78,677 KB (1000)` (`delta = -2,485 KB` — **صفر تسرب وصفر أعطال**، `WebViews = 0`).
- **5. حزم V11 Release Candidate النهائية وبصمات SHA-256 (⚠️ موقّعة بـ Debug Keystore محلي للاختبار فقط — `IS_PRODUCTION_SIGNED = false`):**
  - `SIDRA-Mobile.apk`: `36,093,286 B` · `SHA-256: ee01e2f36640ad2bd344840c5e5ae2b1c8433a0026571ce259068c8348e7cb07`
  - `SIDRA-Mobile-Lite.apk`: **`719,163 B` (< 1 MB)** · `SHA-256: 0ea455befca0a1339e584a914f61dd25a5442a64f1e51e306a687a626832e257`
  - `SIDRA-Mobile-debug.apk`: `36,367,924 B` · `SHA-256: b3074c9fc42d601a6664e2cd0ab0138d340bfd23d533dc3b9c29295c86f01bdc`
  - `SIDRA-Mobile-Lite-debug.apk`: `999,309 B` · `SHA-256: d8fcded8c3693769066084dece41a628b62a258ce5d27991ce0a6e5331cdbad0`
  - `SIDRA-TV-compatible-release.apk`: `35,373,345 B` (`0.17.3-mobile-preview`, `vc=1703`) · `SHA-256: efeda75513af23f139229bbf736e43bc2b128eb1d7be322aef235b91ebb81d0f`
  - `app-full-release.aab`: `34,467,921 B` · `SHA-256: dd99074f4d662918cf68c46c4d852b0b8c3cf994d72928acc4b775bfa77e59eb`
  - `app-lite-release.aab`: `644,897 B` · `SHA-256: 824cf2c401cce59fb6de2fbbf6b2bf338caefb15e390fbd3e8095600ffd0259d`
- **6. ما لم يُختبر فعليًا محليًا (بشفافية تامة):**
  - اختبار التشغيل الممتد لساعة كاملة (1-hour continuous soak).
  - اختبار الكروت العائمة أثناء تشغيل فيديو 1080p و4K فعلي على تلفزيون عتادي (`TV1` غير متصل).
  - قياس هدف `P95 ≤ 16.67ms` على GPU عتادي 60Hz (المحاكي المتاح برمجي SwiftShader API 30 فقط دون صور Android 9/12–15).
  - التوقيع الإنتاجي (Release Keystore / Play App Signing)، ورابط `TV_RELEASE_URL`، والدفع إلى GitHub أو النشر على Google Play (بانتظار موافقة صاحب المشروع).

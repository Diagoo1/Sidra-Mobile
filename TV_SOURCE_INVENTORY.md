# فهرس عناصر التلفزيون من السورس

المرجع هو سورس نسخة التلفزيون المتوافقة في D:/TV/mobile-tv-preview. أرقام السطور تخص لقطة الجرد الحالية. الفهرس يضم مواضع بناء الصفوف والأزرار والتنقل والمفاتيح، بما فيها المعالجات المشتركة، وقد يظهر الخيار في أكثر من موضع. اقرأ جسم المعالج لتأكيد الشروط والقيم قبل الربط. لا تُحسب هذه المواضع كعدد خصائص فريدة.

## AddonPage.java

4 موضعًا في `AddonPage.java`

```java
  82  LinearLayout row() {
 100  b.setOnClickListener(v -> does.run());
 163  card.setOnClickListener(v -> does.run());
 197  line = row();
```

## Addons.java

34 موضعًا في `Addons.java`

```java
  29  static final Addon[] ALL = {
  30  new Addon("ramadan", "رمضان", "Ramadan", "إمساكية الشهر، والعد على الفطار والسحور", "The month's timetable, and the countdown to iftar and suhoor",
  32  new Addon("adhan", "أصوات الأذان", "Adhan voices", "اسمع الأصوات واختر ما يرفع وقت الصلاة", "Hear the voices and choose the one for prayer time",
  34  new Addon("live", "خلفيات متحركة", "Live wallpapers", "مشاهد حية خلف الشاشة الرئيسية", "Moving scenes behind the home screen",
  36  new Addon("adhkar", "أذكار وأحاديث", "Adhkar and hadith", "أذكار الصباح والمساء، وحديث اليوم بدرجة صحته", "Morning and evening adhkar, and a hadith of the day with its grade",
  38  new Addon("kids", "تحفيظ الأطفال", "Kids memorising", "اسمع الآية ثم ردّدها، من جزء عمّ", "Hear an ayah and say it back, from Juz Amma",
  40  new Addon("husn", "الأذكار الصوتية", "Adhkar to hear", "اسمع الذكر وردّده، من حصن المسلم", "Hear each dhikr and say it, from Hisn al-Muslim",
  42  new Addon("quran", "مكتبة القرآن", "Quran library", "كل القراء، سورة سورة، أونلاين أو على الجهاز", "Every reciter, surah by surah, online or on the TV",
  44  new Addon("ibtihal", "الابتهالات", "Ibtihalat", "مكتبة الشيوخ بمشغّل وقوائم وتنزيل", "The sheikhs' recordings, with a player, lists and downloads",
  46  new Addon("storage", "المساحة والتنظيف", "Storage and cleanup", "شوف إيه واخد المساحة وفضّيها", "See what takes the room, and free it",
  48  new Addon("majlis", "المجلس", "Family session", "قراءة وذكر وقصص ونتعلم ومسابقة مع أهل البيت", "Reading, dhikr, stories, lessons and a quiz together",
  50  new Addon("khatma", "ختمة البيت", "Household khatma", "وزّع الأجزاء على أهل البيت وتابعها", "Share the juz at home and follow them",
  52  new Addon("messages", "رسائل البيت", "House messages", "رسائل قصيرة من موبايلات البيت على التلفزيون", "Short notes from the family's phones",
  54  new Addon("phone", "الموبايل والتلفزيون", "Phone and TV", "ابعت رابط أو كلمة بحث، وافتح صفحة الموبايل", "Send a link or words from the phone",
  59  static final Addon STORE = new Addon("store", "الإضافات", "Add-ons", "", "", R.drawable.ic_plus, 0xFF4A4D58, 0xFF22242B);
  73  static boolean on(Context c, Addon a) { return Prefs.get(c, "addon_" + a.id, "0").equals("1"); }
  76  static boolean quranLibrary(Context c) { return Prefs.get(c, "addon_quran", "0").equals("1"); }
  79  Prefs.put(c, "addon_" + a.id, on ? "1" : "0");
  80  Prefs.bump(c);   // the home draws its apps again
  85  static boolean shortcut(Context c, Addon a) { return Prefs.get(c, "cc_" + a.id, "0").equals("1"); }
  92  Prefs.put(c, "cc_" + a.id, on ? "1" : "0");
  99  case "ramadan": return page("RamadanActivity");
 100  case "adhan": return page("AdhanActivity");
 101  case "adhkar": return page("AdhkarActivity");
 102  case "kids": return page("KidsActivity");
 103  case "husn": return page("HusnActivity");
 104  case "ibtihal": return page("IbtihalActivity");
 105  case "quran": return page("QuranLibActivity");
 106  case "storage": return page("StorageActivity");
 107  case "live": return page("GalleryActivity").putExtra("tab", 2);
 108  case "majlis": return page("MajlisActivity");
 109  case "khatma": return page("SettingsActivity").putExtra("page", "khatma");
 110  case "messages": return page("SettingsActivity").putExtra("page", "msgs");
 111  case "phone": return page("SettingsActivity").putExtra("page", "phone");
```

## AddonsActivity.java

4 موضعًا في `AddonsActivity.java`

```java
  50  line = row();
 139  card.setOnClickListener(v -> {
 140  if (Addons.on(this, a)) { startActivity(Addons.open(a.id)); return; }
 145  card.setOnLongClickListener(v -> {
```

## AdhanActivity.java

5 موضعًا في `AdhanActivity.java`

```java
  12  private static final int[] SOUNDS = {R.raw.adhan_madinah, R.raw.adhan_makkah, R.raw.adhan_egypt, R.raw.adhan_aqsa, R.raw.adhan_oman};
  31  LinearLayout more = row();
  33  Prefs.put(this, "alert_style", PrayerAlarm.fullScreen(this) ? "banner" : "full");
  42  startActivity(new Intent(this, AdhanScreen.class).putExtra("prayer", 1 + preview++ % 4));   // not Fajr, which has its own voice: the chosen one is heard
  58  Prefs.put(this, "adhan_voice", String.valueOf(i));
```

## AdhanScreen.java

1 موضعًا في `AdhanScreen.java`

```java
  82  close.setOnClickListener(v -> onClose.run());
```

## AdhkarActivity.java

3 موضعًا في `AdhkarActivity.java`

```java
  35  LinearLayout row = row();
  47  () -> startActivity(new android.content.Intent(this, BridgeActivity.class).putExtra("what", tab == HADITH ? "hadith" : "adhkar").putExtra("at", tab == HADITH ? at : tab == 1 ? 1 : 0))), far);
  56  sheet.setOnClickListener(v -> count());
```

## AppRepo.java

9 موضعًا في `AppRepo.java`

```java
  29  return new Intent(Intent.ACTION_MAIN).setComponent(new ComponentName(pkg, cls))
  34  private static final String[] POPULAR = {
  40  static String custom(Context c, String pkg) { return Prefs.get(c, "appname_" + pkg, ""); }
  45  if (name.isEmpty()) Prefs.remove(c, "appname_" + pkg); else Prefs.put(c, "appname_" + pkg, name);
  46  Prefs.bump(c);
  53  Set<String> hide = withHidden ? new HashSet<>() : Prefs.hidden(c);
  58  all.addAll(pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0));
  80  final String order = Prefs.get(c, "order", "");
 115  List<String> saved = Prefs.favourites(c);
```

## AtmosphereActivity.java

23 موضعًا في `AtmosphereActivity.java`

```java
  30  final String now = Atmosphere.now(this), picked = Prefs.get(this, "atmo_now", "");
  42  LinearLayout moods = row();
  48  LinearLayout parts = row();
  50  Prefs.put(this, "depth_home", "");
  51  Prefs.put(this, "depth_saver", "");
  52  Prefs.bump(this);
  57  part(parts, "glass", R.drawable.ic_tune, t("لون الزجاج", "Glass colour"), Prefs.get(this, "atmo_glass", "0").equals("1"), () -> flip("atmo_glass"));
  58  part(parts, "dim", R.drawable.ic_sun, t("الإضاءة", "Lighting"), Prefs.get(this, "atmo_dim", "0").equals("1"), () -> {
  62  part(parts, "accent", R.drawable.ic_heart, t("لون التمييز", "Accent"), Prefs.get(this, "atmo_accent", "0").equals("1"), () -> flip("atmo_accent"));
  63  part(parts, "weather", R.drawable.ic_globe, t("الطقس", "Weather"), Prefs.get(this, "atmo_weather", "0").equals("1"), () -> flip("atmo_weather"));
  64  part(parts, "sound", R.drawable.ic_volume, t("صوت الطبيعة", "Nature sound"), Prefs.get(this, "atmo_sound", "0").equals("1"), () -> flip("atmo_sound"));
  65  final String hours = Prefs.get(this, "atmo_mine_time", "");
  68  Prefs.put(this, "atmo_mine_time", Atmosphere.HOURS[(at + 1) % Atmosphere.HOURS.length]);
  80  for (String k : new String[] {"atmo", "bg_time", "atmo_glass", "atmo_dim", "atmo_accent", "atmo_weather", "atmo_sound", "atmo_mine_time", "atmo_now"}) Prefs.put(this, k, k.equals("atmo_mine_time") || k.equals("atmo_now") ? "" : "0");
  81  for (String id : Atmosphere.IDS) Prefs.put(this, "atmo_set_" + id, "");
  93  Prefs.put(this, key, Prefs.get(this, key, "0").equals("1") ? "0" : "1");
 100  getIntent().putExtra("focus", focused());
 147  boolean same = Prefs.get(this, "atmo_now", "").equals(id);
 148  Prefs.put(this, "atmo_now", same ? "" : id);
 149  if (!Atmosphere.on(this)) Prefs.put(this, "atmo", "1");
 154  g.setOnLongClickListener(v -> {
 158  Prefs.put(this, "atmo_set_" + id, at < all.size() ? all.get(at) : "");
 215  g.setOnClickListener(v -> does.run());
```

## AyahBar.java

1 موضعًا في `AyahBar.java`

```java
  79  b.setOnClickListener(v -> does.run());
```

## Backdrop.java

13 موضعًا في `Backdrop.java`

```java
  82  static String minutes(Context c) { return Prefs.get(c, "bg_every", "5"); }
  90  return depthUse != null && forced == null && "mix".equals(Prefs.get(getContext(), "depth_" + depthUse, ""));
 102  static String chosen(Context c) { return Prefs.get(c, "bg_source", "builtin"); }
 109  String custom=Prefs.get(getContext(),"sv_source","");
 130  String stamp = want + "#" + time + "#" + mood + own + "#" + Prefs.get(getContext(), "bg_stamp", "0");   // the stamp moves when photos are added or removed
 178  static boolean followsTime(Context c) { return Prefs.get(c, "bg_time", "0").equals("1"); }
 197  case "dawn": return new String[] {"cyt-ridgelines-01-first-light.jpg", "f5ZB0LHwi0s.jpg", "XDtzu1D2P8c.jpg"};
 198  case "day": return new String[] {"7vOpzRF33Zo.jpg", "cyt-twilight-02-coastal-train.jpg", "AGZgrNeq7Kg.jpg", "LAj90eAXOZA.jpg", "4q87Z96NBYg.jpg", "39n8YVSn0d4.jpg", "0rCJ-y3wx6g.jpg"};
 199  case "sunset": return new String[] {"-RlktmDy3Ec.jpg", "9hWJs7iblh8.jpg", "cyt-ridgelines-03-golden-hour.jpg"};
 285  if (!drift || !running || Access.reduced(getContext()) || "off".equals(Prefs.get(getContext(), "saver_zoom", "on"))) return;
 298  if (!running || "off".equals(Prefs.get(getContext(), "saver_zoom", "on"))) return;
 345  if(DepthScenes.SAVER.equals(depthUse)?"0".equals(Prefs.get(c,"sv_clock","1")):!Prefs.on(c,"clock"))deepClock.setVisibility(INVISIBLE);
 454  if ("list".equals(Prefs.get(getContext(), "bg_order", "random"))) pick = (last + 1) % files.size();
```

## Buttons.java

1 موضعًا في `Buttons.java`

```java
  78  if (MUSHAF.equals(pkg)) { c.startActivity(new Intent(c, MushafActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return; }
```

## CardStudio.java

14 موضعًا في `CardStudio.java`

```java
  15  private static final int[] ICON={R.drawable.ic_moon,R.drawable.ic_book,R.drawable.ic_sun,R.drawable.ic_heart,R.drawable.ic_clock,R.drawable.ic_photo_stack,
  71  String saved=Prefs.get(a,key(deep),"");
 279  setOnLongClickListener(v->{host.editStudio(id);return true;});
 280  setOnClickListener(v->{
 281  if(id==1)host.startActivity(new Intent(host,MushafActivity.class));
 282  else if(id==2)host.startActivity(new Intent(host,WeatherActivity.class));
 283  else if(id==5)host.startActivity(new Intent(host,PhotosActivity.class).putExtra("manage",true).putExtra("card",true));
 285  else if(id==RADIO)host.startActivity(new Intent(host,SettingsActivity.class).putExtra("page","radio"));
 288  else host.startActivity(new Intent(host,SettingsActivity.class).putExtra("page","quran"));
 533  @Override public boolean dispatchKeyEvent(KeyEvent e){
 535  return super.dispatchKeyEvent(e);
 722  layout.rect[selected]=new int[4];layout.row(selected).remove(Integer.valueOf(selected));selected=first();mode=SELECT;break;
 729  Prefs.put(host,key(deep),layout.encode());
 778  List<Integer> row=layout.row(selected);
```

## ControlLayer.java

21 موضعًا في `ControlLayer.java`

```java
  98  pill.setOnClickListener(v -> openPanel());
 321  card.setOnClickListener(v -> action.run());
 351  private LinearLayout row(LinearLayout into, float gapBelow) {
 366  try { getContext().startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException ignored) { }
 403  LinearLayout head = row(col, 12);
 412  LinearLayout r1 = row(col, 14);
 414  () -> { close(); c.startActivity(new Intent(c, MushafActivity.class)); });
 440  LinearLayout r2 = row(col, 14);
 443  r2.addView(new T(R.drawable.ic_timer, ar ? "النوم الهادئ" : "Calm sleep", ar ? "مؤقت وتعتيم" : "Timer and dimming", 0, PILL, 240, 113, () -> { close(); c.startActivity(new Intent(c, SleepActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }).card);
 445  LinearLayout r3 = row(col, 14);
 453  cog.card.setOnLongClickListener(v -> { close(); c.startActivity(new Intent(c, SettingsActivity.class)); return true; });
 458  LinearLayout r4 = row(col, 14);
 461  LinearLayout rb = row(col, 14);
 464  LinearLayout r5 = row(col, 14);
 472  LinearLayout r6 = row(col, 0);
 476  r6.addView(new T(R.drawable.ic_phone, ar ? "الهاتف" : "Phone", null, 0, ROUND, 113, 113, () -> { close(); c.startActivity(new Intent(c, SettingsActivity.class).putExtra("page", "phone").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }).card);
 493  T up = new T(R.drawable.ic_refresh, ar ? "تحديث جديد" : "New update", pinned ? null : L.digits(c, newer.replace("v", "")), Glass.GOLD, pinned ? ROUND : PILL, pinned ? 113 : 240, 113, () -> { close(); c.startActivity(new Intent(c, SettingsActivity.class).putExtra("page", "updates").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); });
 637  t.setOnClickListener(v -> openBright(0));
 762  card.setOnClickListener(v -> { if (!slides) change.accept(1); });
 868  item.setOnClickListener(v -> {
 869  Runnable page = () -> { close(); c.startActivity(new android.content.Intent(c, SettingsActivity.class).putExtra("page", "profile").putExtra("who", add ? Prefs.profile(c) : idx)); };
```

## DepthScenes.java

3 موضعًا في `DepthScenes.java`

```java
 122  String id = Prefs.get(c, "depth_" + use, "");
 135  static String mixMinutes(Context c) { return Prefs.get(c, "depth_mix_minutes", "5"); }
 158  try { return Integer.parseInt(Prefs.get(c, key, String.valueOf(def))); } catch (NumberFormatException e) { return def; }
```

## DevActivity.java

10 موضعًا في `DevActivity.java`

```java
 157  Intent m = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + MAIL));
 158  m.putExtra(Intent.EXTRA_SUBJECT, "Sidra");
 161  icon(icons, R.drawable.ic_globe, ar ? "موقع سِدرة" : "Website", () -> open(new Intent(Intent.ACTION_VIEW, Uri.parse(SITE))));
 196  sup.setOnClickListener(x -> open(new Intent(Intent.ACTION_VIEW, Uri.parse(PAYPAL))));
 230  startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + WHATSAPP)).setPackage(pkg));
 286  card.setOnClickListener(v -> hideCode());
 313  public void onBackPressed() {
 315  else super.onBackPressed();
 318  private void open(Intent i) { try { startActivity(i); } catch (RuntimeException e) { if (status != null) status.setText(ar ? "لا يوجد تطبيق لفتحه" : "No app to open it"); } }
 350  col.setOnClickListener(x -> click.run());
```

## DeviceStatus.java

3 موضعًا في `DeviceStatus.java`

```java
  52  try { c.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); return true; } catch (RuntimeException e) { return false; }
  73  try { c.startActivity(other.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK | android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)); return; } catch (RuntimeException ignored) { }
  75  c.startActivity(new android.content.Intent(c, SettingsActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
```

## DnsActivity.java

11 موضعًا في `DnsActivity.java`

```java
  56  card.addView(line(44, 0xFFFFFFFF, Fonts.bold(this), t("DNS مخصّص", "Custom DNS")), row(0));
  57  card.addView(line(23, 0xB3FFFFFF, Fonts.regular(this), t("اسم خادم «DNS الخاص» كما يعطيه لك المزوّد. أندرويد يقبل اسماً لا أرقام IP.", "The Private DNS hostname your provider gives you. Android takes a name, not IP numbers.")), row(12));
  65  card.addView(field, row(22));
  67  card.addView(status, row(12));
  78  card.addView(r, row(10));
  82  card.addView(ends, row(10));
  86  card.addView(acts, row(20));
  99  public boolean onKeyDown(int code, KeyEvent e) {
 103  return super.onKeyDown(code, e);
 168  k.setOnClickListener(v -> click.run());
 185  private LinearLayout.LayoutParams row(int gap) {
```

## FixActivity.java

15 موضعًا في `FixActivity.java`

```java
 108  try { startActivity(f.open); }
 125  LinearLayout tools = row();
 126  final boolean holds = Prefs.get(this, "brain_messages", "1").equals("1");
 146  Prefs.put(this, "brain_messages", holds ? "0" : "1");
 200  g.setOnClickListener(v -> does.run());
 268  case "home": return R.drawable.ic_h_home;
 269  case "overlay": return R.drawable.ic_bell;
 270  case "alarms": return R.drawable.ic_clock;
 271  case "install": return R.drawable.ic_download;
 272  case "phone": return R.drawable.ic_phone;
 273  case "network": return R.drawable.ic_wifi;
 274  case "dns": return R.drawable.ic_globe;
 275  case "storage": return R.drawable.ic_folder;
 276  case "muted": return R.drawable.ic_volume;
 277  case "update": return R.drawable.ic_refresh;
```

## GalleryActivity.java

56 موضعًا في `GalleryActivity.java`

```java
 169  boolean h = sc.id.equals(Prefs.get(this, "depth_home", "")), s2 = sc.id.equals(Prefs.get(this, "depth_saver", ""));
 173  c.setOnClickListener(v -> pickDepth(c, sc, DepthScenes.HOME));
 174  c.setOnLongClickListener(v -> { pickDepth(c, sc, DepthScenes.SAVER); return true; });
 180  boolean inHome = "mix".equals(Prefs.get(this, "depth_home", ""));
 181  boolean inSaver = "mix".equals(Prefs.get(this, "depth_saver", ""));
 187  mix.setOnClickListener(v -> pickDepth(mix, "mix", deep, DepthScenes.HOME));
 195  () -> DepthScenes.mixMinutes(this), v -> Prefs.put(this, "depth_mix_minutes", v)));
 198  () -> Prefs.get(this, "depth_cards", "prayer,verse"), v -> Prefs.put(this, "depth_cards", v)));
 203  () -> Prefs.get(this, "depth_" + clockFor + "_size", "100"), v -> Prefs.put(this, "depth_" + clockFor + "_size", v)));
 205  () -> Prefs.get(this, "depth_" + clockFor + "_dy", "0"), v -> Prefs.put(this, "depth_" + clockFor + "_dy", v)));
 209  () -> Prefs.get(this, "depth_" + clockFor + "_dx", "0"), v -> Prefs.put(this, "depth_" + clockFor + "_dx", v)));
 217  () -> Backdrop.minutes(this), v -> Prefs.put(this, "bg_every", v)),
 219  () -> Prefs.get(this, "bg_order", "random"), v -> Prefs.put(this, "bg_order", v))), null)));
 227  more.setOnClickListener(v -> { picking = true; startActivity(new Intent(this, PhotosActivity.class)); });
 237  c.setOnClickListener(v -> choose(key));
 238  c.setOnLongClickListener(v -> {
 240  startActivity(new Intent(this, SetActivity.class).putExtra("id", id));
 247  make.setOnClickListener(v -> { picking = true; startActivity(new Intent(this, SetActivity.class)); });
 266  add.setOnClickListener(v -> { picking = true; startActivity(new Intent(this, PhotosActivity.class).putExtra("video", true)); });
 272  own.setOnClickListener(v -> choose("video"));
 273  own.setOnLongClickListener(v -> {
 275  if ("video".equals(Backdrop.chosen(this))) Prefs.put(this, "bg_source", "builtin");
 291  c.setOnClickListener(v -> openScene(cat, s, c));
 301  c.setOnClickListener(v -> {
 307  c.setOnLongClickListener(v -> { Library.file(this, l.optString("file")).delete(); removed(); return true; });
 328  b.setOnClickListener(v -> { d.dismiss(); if (use) take.run(); });
 384  private interface Pick { void pick(String value); }
 409  c.setOnClickListener(v -> { pick.pick(value); paint.run(); });
 433  final java.util.function.Supplier<String> mode = () -> Prefs.get(this, key, usual);
 435  all.add(new Setting(t("الصوت", "Sound"), modes, names, mode, m -> Prefs.put(this, key, m)));
 441  String want = Prefs.get(this, "saver_station", "");
 443  }, v -> Prefs.put(this, "saver_station", v));
 456  startActivity(Addons.quranLibrary(this) ? new Intent(this, QuranLibActivity.class).putExtra("saver", true) : new Intent(this, SettingsActivity.class).putExtra("page", SettingsActivity.SAVERREC));
 460  String m = Prefs.get(this, scene ? "scene_sound" : "saver_sound", "");
 461  if (m.equals(SaverSound.MIX) && MixPlayer.saved(this).isEmpty()) startActivity(new Intent(this, MixerActivity.class));   // nothing mixed yet
 515  g.setOnClickListener(v -> panel(title, note, settings.get(), closed));
 571  Prefs.bump(this);
 576  row.setOnClickListener(v -> {
 675  c.setOnClickListener(v -> {
 678  if (f == null || f.length == 0) { startActivity(new Intent(this, SettingsActivity.class).putExtra("page", "phone")); return; }
 685  if (photos != null) c.setOnLongClickListener(v -> { Library.deleteSection(this, id); removed(); return true; });
 686  if (key.equals("mine")) c.setOnLongClickListener(v -> {
 688  startActivity(new Intent(this, PhotosActivity.class).putExtra("manage", true));
 930  if (id.equals(Prefs.get(this, key, ""))) {
 931  Prefs.put(this, key, "");
 932  if (mix && id.equals(Prefs.get(this, "depth_saver", ""))) Prefs.put(this, "depth_saver", "");
 933  Prefs.bump(this); refresh(); return;
 937  Prefs.put(this, "depth_home", id);
 938  Prefs.put(this, "depth_saver", id);
 940  Prefs.put(this, key, id);
 942  Prefs.bump(this);
 966  Prefs.put(this, "bg_source", key);
 978  private void stamp() { Prefs.put(this, "bg_stamp", String.valueOf(System.currentTimeMillis())); Prefs.bump(this); }
 989  if (!"scene".equals(Prefs.get(this, "scene_sound", "scene"))) {   // the person's own sound: the scene's files are not needed
 994  startActivity(new Intent(this, SaverPreview.class).putExtra("source", "cat:" + section)
 995  .putExtra("mix", mix == null ? "{}" : mix.toString()).putExtra("radio", scene.optBoolean("radio")));
```

## GateActivity.java

1 موضعًا في `GateActivity.java`

```java
  19  Dialog pad = Guard.ask(this, () -> { try { startActivity(app); } catch (RuntimeException ignored) { } });
```

## GatheringActivity.java

13 موضعًا في `GatheringActivity.java`

```java
  17  private static final String[][] STAGES = {
  24  private static final int[] EVERY = {0, 5, 10};
  67  @Override public void onBackPressed() {
  68  if (pausing == this) { pausing = null; show(); } else super.onBackPressed();
 102  int at = Integer.parseInt(Prefs.get(this, "gathering_story", "0"));
 106  private int every() { return Integer.parseInt(Prefs.get(this, "gathering_every", "0")); }
 117  Prefs.put(this, "gathering_story", String.valueOf((Integer.parseInt(Prefs.get(this, "gathering_story", "0")) + 1) % MajlisActivity.STORIES.length));
 133  Prefs.put(this, "gathering_every", String.valueOf(EVERY[(at + 1) % EVERY.length]));
 151  if (stage == 0) to = new Intent(this, MushafActivity.class).putExtra("surah", (Integer) s[3]).putExtra("from", (Integer) s[4]).putExtra("to", (Integer) s[5]).putExtra("listen", true);
 153  else to = new Intent(this, StoryActivity.class).putExtra("id", (String) s[0]).putExtra("name", t((String) s[1], (String) s[2]))
 154  .putExtra("surah", (Integer) s[3]).putExtra("from", (Integer) s[4]).putExtra("to", (Integer) s[5]).putExtra("ayat", stage == 2);
 157  startActivity(to);
 204  g.setOnClickListener(v -> does.run());
```

## Guard.java

10 موضعًا في `Guard.java`

```java
  61  static boolean isLocked(Context c, String pkg) { return hasPin(c) && (locked(c).contains(pkg) || appState(c, Prefs.profile(c), pkg) == ASK_PIN); }
  92  static Set<String> blocked(Context c) { int p = Prefs.profile(c); return hasPin(c) && p > 0 ? csv(c, "p" + p + "_block") : new LinkedHashSet<>(); }
 101  static boolean settingsNeedPin(Context c) { return hasPin(c) && (Scenes.guests(c) || !settingsOpen(c, Prefs.profile(c))); }
 108  int now = Prefs.profile(c);
 109  Runnable go = () -> { Prefs.setProfile(c, to); Brain.profileChanged(c); done.run(); };
 114  Runnable go = () -> { Prefs.addProfile(c); Brain.profileChanged(c); done.run(); };   // the new profile is the one in use: its alarms are set, not the old one's
 115  if (limited(c, Prefs.profile(c))) ask(c, go); else go.run();
 143  Runnable go = () -> { Prefs.used(c, pkg); try { c.startActivity(app); } catch (RuntimeException ignored) { } };
 148  else try { c.startActivity(new Intent(c, GateActivity.class).putExtra("pkg", pkg).putExtra("app", app).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException ignored) { }
 246  b.setOnClickListener(v -> {
```

## GuestWifiActivity.java

3 موضعًا في `GuestWifiActivity.java`

```java
  29  final String name = Prefs.get(this, "guest_wifi_name", ""), pass = Prefs.get(this, "guest_wifi_pass", "");
  54  Prefs.put(this, pref, value);
  93  g.setOnClickListener(x -> {
```

## Health.java

1 موضعًا في `Health.java`

```java
  91  ar ? "افتح التحديثات" : "Open updates", new Intent(c, SettingsActivity.class).putExtra("page", "updates"), null));
```

## HusnActivity.java

13 موضعًا في `HusnActivity.java`

```java
  26  private static final int[] FIRST = {27, 28, 25};
  40  pick(FIRST[0]);
  43  private boolean listenOnly() { return Prefs.get(this, "husn_listen", "0").equals("1"); }
  46  private void pick(int focus) {
  63  TextView again = button(t("حاول مرة أخرى", "Try again"), false, () -> pick(focus));
  69  pick(focus);
  74  LinearLayout top = row();
  97  line = row();
 155  LinearLayout buttons = row();
 171  Prefs.put(this, "husn_listen", listenOnly() ? "0" : "1");
 355  @Override public void onBackPressed() {
 356  if (chapter != null) pick(chapter.id);
 357  else super.onBackPressed();
```

## IbtihalActivity.java

17 موضعًا في `IbtihalActivity.java`

```java
 116  LinearLayout tabs = row();
 179  line = row();
 225  card.setOnClickListener(v -> {
 303  LinearLayout head = row();
 341  LinearLayout line = row();
 534  dock = row();
 593  LinearLayout middle = row();
 621  LinearLayout time = row();
 633  LinearLayout main3 = row();
 645  LinearLayout two = row();
 684  shade.setOnClickListener(v -> closeDrawer());
 727  LinearLayout tabs = row();
 758  LinearLayout line = row();
 891  @Override public boolean dispatchKeyEvent(android.view.KeyEvent e) {
 913  return super.dispatchKeyEvent(e);
 916  @Override public void onBackPressed() {
 921  else super.onBackPressed();
```

## KidsActivity.java

17 موضعًا في `KidsActivity.java`

```java
  23  private static final String[][] SHEIKHS = {
  55  pick(114);
  59  try { return Integer.parseInt(Prefs.get(this, "kids_repeat", "3")); } catch (NumberFormatException e) { return 3; }
  63  String id = Prefs.get(this, "kids_sheikh", SHEIKHS[0][0]);
 130  private boolean done(int s) { return Prefs.get(this, "kids_done_" + s, "0").equals("1"); }
 133  private void pick(int focus) {
 143  LinearLayout voices = row();
 146  Prefs.put(this, "kids_sheikh", who[0]);
 147  pick(surah == 0 ? focus : surah);
 172  line = row();
 178  b.setOnLongClickListener(v -> { fetch(s); return true; });
 221  LinearLayout buttons = row();
 232  Prefs.put(this, "kids_repeat", String.valueOf(r == 3 ? 5 : r == 5 ? 7 : 3));
 325  Prefs.put(this, "kids_done_" + surah, "1");
 355  @Override public void onBackPressed() {
 356  if (surah != 0) pick(surah);
 357  else super.onBackPressed();
```

## LearnActivity.java

4 موضعًا في `LearnActivity.java`

```java
  94  @Override public boolean onKeyDown(int code, KeyEvent e) {
 100  return super.onKeyDown(code, e);
 103  @Override public void onBackPressed() {
 104  if (pages != null) { pages = null; show(); } else super.onBackPressed();
```

## MainActivity.java

92 موضعًا في `MainActivity.java`

```java
  36  private static final int[][] SIZES = {
  53  try { int n = Integer.parseInt(Prefs.get(c, "columns", "0")); return n >= 4 && n <= 8 ? n : 0; }
  58  return Prefs.on(c,"dock")?designShelf(size):632;
  64  String s = Prefs.get(this, "tiles", "m");
  66  int places=Prefs.number(this,"dock_count",0,0,12);
 100  int edge = designEdge(this,Prefs.get(this,"tiles","m"));
 120  if (Guard.settingsNeedPin(this) || (Guard.hasPin(this) && !Guard.mayEdit(this, Prefs.profile(this)))) Guard.ask(this, open);
 243  if (welcome) startActivity(new Intent(this, WelcomeActivity.class).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION));
 253  IntentFilter apps = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
 254  apps.addAction(Intent.ACTION_PACKAGE_REMOVED);
 255  apps.addAction(Intent.ACTION_PACKAGE_CHANGED);
 273  if (Intent.ACTION_PACKAGE_REMOVED.equals(i.getAction()) && i.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return;
 285  builtRev = Prefs.rev(this);
 423  if (!Scenes.guests(this)) return Prefs.on(this, key);
 471  Prefs.put(this, "smart_place", cardAt[0] + "," + cardAt[1] + "," + cardAt[2] + "," + cardAt[3]);
 543  final boolean dial = !deep && show("clock") && "analog".equals(Prefs.get(this, "home_clock", "digital"));
 544  final float across = 110 * Prefs.number(this, "home_clock_size", 100, 80, 200) / 100f;
 624  boolean custom = !Scenes.guests(this) && !Prefs.get(this, CardStudio.key(deep), "").isEmpty();
 636  card.setOnLongClickListener(x -> { editCard(); return true; });
 644  for (String k : Prefs.get(this, "depth_cards", "prayer,verse").split(",")) {
 660  try { order = Integer.parseInt(Prefs.get(this, "cards_order", "0")); } catch (NumberFormatException ignored) { }
 687  clean.setOnClickListener(x -> {
 736  legacy[i].setOnLongClickListener(vw -> { editStudio(id); return true; });
 739  legacy[i].setOnClickListener(vw -> editStudio(id));
 857  find.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
 894  builtRecent = android.text.TextUtils.join(",", Prefs.recent(this));
 895  if (!Prefs.on(this, "recent")) return;
 897  for (String pkg : Prefs.recent(this)) for (AppRepo.App a : apps) if (a.pkg.equals(pkg) && found.size() < perRow) found.add(a);
 923  t.setOnClickListener(v -> {
 925  if (a.pkg.equals(getPackageName())) startActivity(new Intent(this, SettingsActivity.class));
 929  t.setOnLongClickListener(v -> { appMenu(a); return true; });
 954  String own = Prefs.get(this, "appcolor_" + pkg, "");
 976  if (Guard.hasPin(this) && (!Guard.mayEdit(this, Prefs.profile(this)) || Guard.isLocked(this, app.pkg))) Guard.ask(this, () -> showMenu(app, from, true));
 985  shade.setOnClickListener(v -> dlg.dismiss());
1029  View first = from instanceof AppTile && (gridTiles.contains(from) || inDock) ? menuRow(box, dlg, R.drawable.ic_shuffle, ar ? "نقل" : "Move", () -> startMove((AppTile) from)) : null;
1031  if (favs.subList(0, Math.min(places, favs.size())).contains(app.pkg)) dockRow = menuRow(box, dlg, R.drawable.ic_remove, ar ? "إزالة من الدوك" : "Remove from the dock", () -> { favs.remove(app.pkg); Prefs.setFavourites(this, favs); refreshHome(inDock ? null : app.pkg); });
1032  else dockRow = menuRow(box, dlg, R.drawable.ic_plus, favs.size() < places ? (ar ? "إضافة إلى الدوك" : "Add to the dock") : (ar ? "استبدال آخر تطبيق في الدوك" : "Replace the last dock app"), () -> {
1035  Prefs.setFavourites(this, favs);
1041  menuRow(box, dlg, R.drawable.ic_lock, lk ? (ar ? "فتح القفل" : "Unlock") : (ar ? "قفل بالرمز" : "Lock with a PIN"), () -> {
1048  if (!Addons.is(app.pkg)) menuRow(box, dlg, R.drawable.ic_h_info2, ar ? "معلومات التطبيق" : "App details", () -> showInfo(app, trusted));
1049  if (!Addons.is(app.pkg)) menuRow(box, dlg, R.drawable.ic_h_edit, ar ? "تغيير الاسم" : "Rename", () -> guarded(trusted, () ->
1051  if (!Addons.is(app.pkg)) menuRow(box, dlg, R.drawable.ic_h_edit, ar ? "لون البطاقة: " + AppIcons.COLOUR_NAMES[colourAt(app.pkg)][0] : "Tile colour: " + AppIcons.COLOUR_NAMES[colourAt(app.pkg)][1], () -> guarded(trusted, () -> {
1053  if (next == 0) Prefs.remove(this, "appcolor_" + app.pkg); else Prefs.put(this, "appcolor_" + app.pkg, AppIcons.COLOURS[next]);
1058  if (!Addons.is(app.pkg)) menuRow(box, dlg, R.drawable.ic_h_edit, Prefs.get(this, "appicon_" + app.pkg, "").equals("1") ? (ar ? "رجّع الصورة الأصلية" : "Use its own picture") : (ar ? "الأيقونة بدل الصورة العريضة" : "Icon instead of the wide picture"), () -> guarded(trusted, () -> {
1059  if (Prefs.get(this, "appicon_" + app.pkg, "").equals("1")) Prefs.remove(this, "appicon_" + app.pkg); else Prefs.put(this, "appicon_" + app.pkg, "1");
1064  if (!Addons.is(app.pkg)) menuRow(box, dlg, R.drawable.ic_h_edit, Prefs.get(this, "appimg_" + app.pkg, "").isEmpty() ? (ar ? "صورة من صوري" : "A picture from my photos") : (ar ? "الصورة التالية من صوري" : "Next photo of mine"), () -> guarded(trusted, () -> {
1068  int at = mine.indexOf(Prefs.get(this, "appimg_" + app.pkg, ""));
1069  if (at + 1 < mine.size()) Prefs.put(this, "appimg_" + app.pkg, mine.get(at + 1)); else Prefs.remove(this, "appimg_" + app.pkg);
1074  if (!Addons.is(app.pkg) && !AppRepo.custom(this, app.pkg).isEmpty()) menuRow(box, dlg, R.drawable.ic_remove, ar ? "الاسم الأصلي" : "Original name", () -> guarded(trusted, () -> { AppRepo.rename(this, app.pkg, ""); refreshHome(app.pkg); refocus(app.pkg); }));
1075  menuRow(box, dlg, R.drawable.ic_h_hide, ar ? "إخفاء من القائمة" : "Hide from the list", () -> guarded(trusted, () -> {
1076  java.util.Set<String> h = Prefs.hidden(this);
1078  Prefs.setHidden(this, h);
1080  Prefs.setFavourites(this, favs);
1083  if (user && !app.pkg.equals(getPackageName())) menuRow(box, dlg, R.drawable.ic_bin, ar ? "إلغاء التثبيت" : "Uninstall", () -> guarded(trusted, () -> {
1084  try { startActivity(new Intent(Intent.ACTION_DELETE, android.net.Uri.parse("package:" + app.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException ignored) { }
1108  View first = menuRow(box, dlg, R.drawable.ic_h_gear2, ar ? "الأذونات والتخزين" : "Permissions and storage", () -> guarded(trusted, () -> {
1109  try { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + app.pkg)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); } catch (RuntimeException ignored) { }
1167  for (String p : Prefs.favourites(this)) if (!whole.contains(p)) whole.add(p);
1168  Prefs.setFavourites(this, whole);
1169  } else Prefs.put(this, "order", android.text.TextUtils.join(",", order));
1192  private View menuRow(LinearLayout into, final android.app.Dialog dlg, int iconRes, String label, final Runnable action) {
1215  r.setOnClickListener(v -> { dlg.dismiss(); action.run(); });
1231  String key = now.getTimeInMillis() / 60_000L + "|" + Prefs.rev(this) + "|" + Scenes.guests(this) + "|" + L.lang(this);
1252  greeting.setText(Scenes.guests(this) ? hello : Prefs.greet(this, hello));
1267  v.setOnClickListener(x -> startActivity(new Intent(this, MushafActivity.class)));
1280  v.setOnClickListener(x -> startActivity(new Intent(this, WeatherActivity.class)));
1291  final boolean card = Prefs.on(this, "adhkar") && !"adhkar".equals(Weather.thirdCard(this));
1411  if (builtRev != Prefs.rev(this) || !builtLang.equals(L.lang(this))) { recreate(); return; }
1417  if (recentBox != null && recentBox.getChildCount() == 0 && !Prefs.on(this, "recent")) builtRecent = android.text.TextUtils.join(",", Prefs.recent(this));   // the row is off: nothing to fill, so the apps are not read again
1418  if (!builtRecent.equals(android.text.TextUtils.join(",", Prefs.recent(this)))) {
1424  registerReceiver(tick, new IntentFilter(Intent.ACTION_TIME_TICK));
1426  if (Prefs.get(this, "phone", "0").equals("1") && !PhoneService.running) PhoneService.start(this);
1491  startActivity(new Intent(this, SaverPreview.class).putExtra("mins", run));
1502  int calm = Prefs.number(this, "pure_after", 0, 0, 10);
1513  if (Prefs.get(this, "pure_keep", "1").equals("1")) {
1585  if (Atmosphere.on(this) && Prefs.get(this, "atmo_sound", "0").equals("1") && !SleepActivity.slept && QuranPlayer.playing == 0 && !IbtihalPlayer.active()) {
1597  startActivity(new Intent(this,SettingsActivity.class).putExtra("page","phone"));
1600  if (active && "1".equals(Prefs.get(this, "studio_edit", "0"))) {
1601  Prefs.put(this, "studio_edit", "0");
1604  if (Prefs.get(this, "smart_edit", "0").equals("1")) {   // asked for in the settings: once the page has settled
1605  Prefs.put(this, "smart_edit", "0");
1631  for (android.content.pm.ResolveInfo ri : pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat), 0)) now.add(ri.activityInfo.packageName);
1668  ok.setOnClickListener(v -> news.dismiss());
1699  public boolean dispatchKeyEvent(KeyEvent e) {
1706  if (e.getAction() == KeyEvent.ACTION_UP && !(Scenes.guests(this) && Guard.hasPin(this))) startActivity(new Intent(this, SearchActivity.class));
1716  return super.dispatchKeyEvent(e);
1720  Intent home=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
1735  if(choices.size()==1){startActivity(choices.get(0));return;}
1738  chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS,choices.toArray(new Intent[0]));
1739  startActivity(chooser);return;
1746  public void onBackPressed() {
1751  }else if(!Scenes.guests(this)&&!Guard.settingsNeedPin(this)&&Guard.mayEdit(this,Prefs.profile(this))&&"1".equals(Prefs.get(this,"back_home","0"))){
```

## MajlisActivity.java

10 موضعًا في `MajlisActivity.java`

```java
  16  private static final int[] MINUTES = {5, 10, 15};
  20  static final Object[][] STORIES = {
  72  LinearLayout times = row();
  78  put(times, button(t("مجلس متكامل", "Guided sitting"), false, () -> startActivity(new Intent(this, GatheringActivity.class))), 300);
  82  cards.add(card("cards/husn", R.drawable.ic_volume, t("نتدبر معًا", "Reflect together"), t("تلاوة ثم تفسير", "Recitation, then tafsir"), () -> start(new Intent(this, MushafActivity.class).putExtra("listen", true))));
  86  cards.add(card("cards/ramadan", R.drawable.ic_tick, t("سؤال وجواب", "Questions and answers"), t("مسابقة أهل البيت", "A family quiz"), () -> startActivity(new Intent(this, QuizActivity.class))));
  91  () -> start(new Intent(this, StoryActivity.class).putExtra("id", (String) s[0]).putExtra("name", t((String) s[1], (String) s[2])).putExtra("surah", (Integer) s[3]).putExtra("from", (Integer) s[4]).putExtra("to", (Integer) s[5]))));
 129  startActivity(what);
 140  @Override public void onBackPressed() {
 141  if (stories) { stories = false; show(); } else super.onBackPressed();
```

## Messages.java

2 موضعًا في `Messages.java`

```java
  75  PendingIntent later = PendingIntent.getBroadcast(c, id, new Intent(c, MessageReceiver.class).putExtra("id", id), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
 164  ((AlarmManager) c.getSystemService(Context.ALARM_SERVICE)).cancel(PendingIntent.getBroadcast(c, id, new Intent(c, MessageReceiver.class).putExtra("id", id), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
```

## MixerActivity.java

8 موضعًا في `MixerActivity.java`

```java
 182  String mine = Prefs.get(this, "mix_mine", "");
 190  boolean first = Prefs.get(this, "mix_mine", "").isEmpty();
 191  Prefs.put(this, "mix_mine", new JSONObject(mix).toString());
 209  t.setOnClickListener(v -> run.run());
 290  setOnClickListener(v -> toggle());
 345  public boolean onKeyDown(int key, KeyEvent e) {
 349  if (!up && now == 0) return super.onKeyDown(key, e);   // nothing to lower: the arrow crosses to the ready mixes
 353  return super.onKeyDown(key, e);
```

## MixPlayer.java

2 موضعًا في `MixPlayer.java`

```java
  46  static Map<String, Integer> saved(Context c) { return parse(Prefs.get(c, "mix", "{}")); }
  48  static void save(Context c, Map<String, Integer> m) { Prefs.put(c, "mix", new JSONObject(m).toString()); }
```

## Moments.java

6 موضعًا في `Moments.java`

```java
  85  go = new Intent(c, MushafActivity.class).putExtra("surah", 18);
  89  go = new Intent(c, AdhkarActivity.class).putExtra("tab", Dates.morning(Place.calendar(c)) ? 0 : 1);
  93  go = new Intent(c, AdhkarActivity.class).putExtra("tab", 0);
  97  go = new Intent(c, AdhkarActivity.class).putExtra("tab", 0);
 101  go = new Intent(c, AdhkarActivity.class).putExtra("tab", 1);
 103  return new One(L.digits(c, line), go.putExtra(EXTRA, which));
```

## MushafActivity.java

38 موضعًا في `MushafActivity.java`

```java
  44  private static final String[][] RECITERS = {
  60  private static final String[] SHORT = {"الحصري", "المنشاوي", "عبد الباسط", "العفاسي", "السديس", "المعيقلي", "الشريم", "الشاطري", "الحذيفي", "العجمي", "محمد أيوب", "جبريل", "الحصري المجوّد"};
  61  private static final int[] REPEATS = {1, 3, 5, 10};
  62  private static final int[] SLEEPS = {0, 15, 30, 60};
 126  single = "single".equals(Prefs.get(this, "mushaf_view", ""));
 127  flat = "flat".equals(Prefs.get(this, "mushaf_turn", weak() ? "flat" : ""));
 173  reciteToggle.setOnClickListener(v -> toggle());
 185  recite.addView(barButton(ar ? "تغيير" : "Change", this::pickReciter), change);
 191  recite.addView(barButton(ar ? "التفسير" : "Tafsir", this::openTafsir), explain);
 202  options.add(R.drawable.ic_np_play, ar ? "استماع" : "Listen", () -> { closeOptions(); toggle(); });
 203  options.add(R.drawable.ic_q_repeat, ar ? "تكرار" : "Repeat", () -> { closeOptions(); repeatAyah(); });
 204  options.add(R.drawable.ic_book, ar ? "التفسير" : "Tafsir", () -> { closeOptions(); openTafsir(); });
 205  options.add(R.drawable.ic_q_words, ar ? "المعاني" : "Words", () -> { closeOptions(); openWords(); });
 206  options.add(R.drawable.ic_q_mark, ar ? "علامة" : "Bookmark", () -> { closeOptions(); bookmark(); });
 223  String look = Prefs.get(this, "mushaf_style", "");
 337  int v = Integer.parseInt(Prefs.get(this, key, String.valueOf(fallback)));
 367  private TextView barButton(String text, Runnable does) {
 381  b.setOnClickListener(v -> does.run());
 489  try { return Integer.parseInt(Prefs.get(this, "mushaf_mark", "0")); } catch (NumberFormatException e) { return 0; }
 500  Prefs.put(this, "mushaf_mark", "0");
 507  Prefs.put(this, "mushaf_mark", String.valueOf(key));
 600  Prefs.put(this, "mushaf_view", one ? "single" : "");
 611  Prefs.put(this, "mushaf_page", String.valueOf(right));
 612  Prefs.put(this, "mushaf_ayah", String.valueOf(chosen));
 655  @Override public boolean dispatchKeyEvent(KeyEvent e) {
 656  if (mushaf == null) return super.dispatchKeyEvent(e);
 661  if (k != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
 670  return super.dispatchKeyEvent(e);
 677  if (k != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
 706  else return super.dispatchKeyEvent(e);
 716  else return super.dispatchKeyEvent(e);
 729  if (inBar && (k == KeyEvent.KEYCODE_DPAD_UP || k == KeyEvent.KEYCODE_DPAD_DOWN)) return super.dispatchKeyEvent(e);
 756  return super.dispatchKeyEvent(e);
 840  Prefs.put(this, "mushaf_reciter", String.valueOf(i));
1028  row.setOnClickListener(v -> pick.accept(at));
1088  does.add(() -> { closeMenu(); startActivity(new android.content.Intent(this, BridgeActivity.class).putExtra("what", "mushaf").putExtra("at", lit ? mushaf.pageOf(chosen) : right).putExtra("ayah", lit ? chosen : 0)); });
1114  Prefs.put(this, "mushaf_theme3", String.valueOf(choice));
1126  Prefs.put(this, "mushaf_turn", flat ? "flat" : "curl");
```

## MushafChooser.java

6 موضعًا في `MushafChooser.java`

```java
  95  Prefs.put(activity, "mushaf_style", "print");
 105  Prefs.put(activity, "mushaf_style", "plain");
 114  View wanted = "plain".equals(Prefs.get(activity, "mushaf_style", "")) ? plain : best;
 166  card.setOnClickListener(v -> pick.run());
 248  Prefs.put(activity, "mushaf_style", "plain");
 268  t.setOnClickListener(v -> does.run());
```

## MushafIndex.java

5 موضعًا في `MushafIndex.java`

```java
  34  private static final int[] MADANI = {2, 3, 4, 5, 8, 9, 13, 22, 24, 33, 47, 48, 49, 55, 57, 58, 59, 60, 61, 62, 63, 64, 65, 66, 76, 98, 99, 110};
  94  resume.setOnClickListener(v -> pick.resume());
 114  ribbon.setOnClickListener(v -> pick.mark());
 134  tabs[i].setOnClickListener(v -> show(at));
 240  cell.setOnClickListener(v -> {
```

## MushafPrint.java

3 موضعًا في `MushafPrint.java`

```java
  41  private static final String[] SUMS = {
  46  private static final long[] BYTES = {35127345, 34208747, 34535863, 34013923};
  70  static boolean worn(Context c) { return "print".equals(Prefs.get(c, "mushaf_style", "")) && ready(c); }
```

## NowPlaying.java

5 موضعًا في `NowPlaying.java`

```java
 103  title.setOnClickListener(v -> open());
 110  ? new Intent(getContext(), t.sheikh.startsWith(QuranLib.PREFIX) ? QuranLibActivity.class : IbtihalActivity.class).putExtra("player", true)
 111  : new Intent(getContext(), SettingsActivity.class).putExtra("page", "quran");
 112  getContext().startActivity(i);
 136  b.setOnClickListener(v -> action.run());
```

## PhoneDesign.java

44 موضعًا في `PhoneDesign.java`

```java
   8  private static final String[] KEYS={"studio_home","studio_depth","depth_home","depth_saver","depth_mix_minutes","saver_sound","saver_station","saver_clock","saver_clock_size","saver_layout","saver_zoom","tiles"};
   9  private static final String[] DEFAULTS={"","","","","5","off","","digital","80","","on","m"};
  44  int profile=Prefs.profile(c);
  46  for(int i=0;i<KEYS.length;i++)values.put(KEYS[i],Prefs.get(c,KEYS[i],DEFAULTS[i]));
  63  for(Object[] part:Prefs.PARTS){
  65  switches.add(k);values.put(k,Prefs.on(c,(String)part[0])?"1":"0");
  69  switches.add(k);values.put(k,Prefs.get(c,k,"1"));
  89  values.put("saver_reciter",Prefs.get(c,"saver_reciter",""));
  90  values.put("bg_source",Backdrop.chosen(c)).put("bg_order",Prefs.get(c,"bg_order","random")).put("bg_every",Backdrop.minutes(c));
  91  values.put("sv_source",Prefs.get(c,"sv_source",""));
  92  values.put("home_clock",Prefs.get(c,"home_clock","digital")).put("home_clock_size",Prefs.get(c,"home_clock_size","100"));
  93  values.put("theme",Prefs.get(c,"theme","gold")).put("glass_blur",Prefs.get(c,"glass_blur","1"));
  95  for(String part:new String[]{"size","dx","dy"})values.put(prefix+part,Prefs.get(c,prefix+part,part.equals("size")?"100":"0"));
  97  values.put("photo_rotation",Prefs.get(c,"photo_rotation","slide"));
  98  values.put("photo_columns",Prefs.get(c,"photo_columns","3"));
  99  values.put("dock_count",Prefs.get(c,"dock_count","0"));
 100  String revision=profile+"-"+Prefs.rev(c)+"-"+values.toString().hashCode();
 109  case "studio_home":case "studio_depth":ok=true;break;
 110  case "depth_home":case "depth_saver":ok=ready.contains(v);break;
 111  case "depth_mix_minutes":ok=v.matches("1|3|5|10|15|30|60");break;
 112  case "saver_sound":ok=v.matches("off|nature|mix|radio|reciter|tasbeeh|salat")||sounds.has(v);break;
 113  case "saver_reciter":ok=readers.has(v);break;
 114  case "bg_source":ok=sources.has(v);break;
 115  case "sv_source":ok=v.isEmpty()||sources.has(v);break;
 116  case "bg_order":ok=v.matches("random|list");break;
 117  case "bg_every":ok=v.matches("1|3|5|10|15|30|60");break;
 118  case "saver_station":ok=radio.contains(v);break;
 119  case "depth_home_size":case "depth_saver_size":ok=v.matches("80|100|120");break;
 120  case "depth_home_dx":case "depth_saver_dx":ok=v.matches("-10|0|10");break;
 121  case "depth_home_dy":case "depth_saver_dy":ok=v.matches("-4|0|4");break;
 122  case "glass_blur":ok=v.matches("[01]");break;
 123  case "theme":ok=Arrays.asList(Glass.THEMES).contains(v);break;
 124  case "home_clock_size":ok=v.matches("80|100|120|140|160|180|200");break;
 125  case "home_clock":case "saver_clock":ok=v.matches("analog|digital");break;
 126  case "saver_clock_size":ok=v.matches("[5-9]0|1[0-4]0");break;
 127  case "saver_zoom":ok=v.matches("on|off");break;
 128  case "saver_layout":ok=v.isEmpty()||v.matches("stack|left|right");break;
 129  case "photo_rotation":ok=v.matches("one|group|slide|still");break;
 130  case "photo_columns":ok=v.matches("[1-5]");break;
 131  case "dock_count":ok=v.matches("0|[4-9]|1[012]");break;
 132  case "tiles":ok=v.matches("s|m|l");break;
 143  if(!PhoneService.layoutOpen(c)||profile!=Prefs.profile(c))return locked;
 144  Prefs.applyDesign(c,edits);
 152  if(!PhoneService.layoutOpen(c)||profile!=Prefs.profile(c))return locked;
```

## PhoneService.java

26 موضعًا في `PhoneService.java`

```java
  55  owner=open?Prefs.profile(c):-1;
  59  return android.os.SystemClock.elapsedRealtime()<layoutUntil&&owner==Prefs.profile(c)
  76  int profile=Prefs.profile(this);
  85  Set<String> hidden=new HashSet<>(Prefs.hidden(this));
  95  if(!layoutOpen(this)||Prefs.profile(this)!=profile)return locked;
  98  Prefs.setHidden(this,hidden);
  99  Prefs.bump(this);
 217  case "/api/admin": break;
 218  case "/api/backup": backup(out); return;
 219  case "/api/restore": if (!p[0].equals("POST") || !receive(in, length)) body = "{\"ok\":false}"; break;
 220  case "/api/photo": if (!p[0].equals("POST") || !photo(in, length)) body = "{\"ok\":false}"; break;
 221  case "/api/key":
 224  case "/api/vol": body=vol(a.get("d")); break;
 225  case "/api/sound": body=vol("read");break;
 226  case "/api/launch": launch(a.get("pkg")); break;
 227  case "/api/radio": radio(a.get("i")); break;
 228  case "/api/stop": QuranPlayer.stop(this); break;
 229  case "/api/send": body = p[0].equals("POST") ? sent(in, length) : "{\"ok\":false}"; break;
 230  case "/api/message": {
 239  case "/api/design":
 242  case "/api/layout": try { body=layout(p[0],in,length); } catch(Exception invalid){ body="{}"; } break;
 243  case "/api/apps": body = apps(); break;
 244  case "/api/stations": body = stations(); break;
 329  Prefs.put(this, "bg_stamp", String.valueOf(System.currentTimeMillis()));
 330  Prefs.bump(this);
 357  try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));return true;}
```

## PhotosActivity.java

27 موضعًا في `PhotosActivity.java`

```java
  95  columns=Prefs.number(this,"photo_columns",3,1,5);
  96  rotation=Prefs.get(this,"photo_rotation","slide");
 113  add.setOnClickListener(v -> { if(card)saveCard();else if (manage) remove(); else copy(); });
 119  all.setOnClickListener(v -> {
 136  browse.setOnClickListener(v->importPhotos());
 149  pin.setOnClickListener(v->{columns=columns%5+1;columnLabel();});
 150  }else pin.setOnClickListener(v->startActivity(new android.content.Intent(this,PhotosActivity.class)
 151  .putExtra("manage",true).putExtra("card",true)));
 163  rotationButton.setOnClickListener(v->{
 309  startActivityForResult(new android.content.Intent(this,PhotosActivity.class)
 310  .putExtra("album_only",true), 42);
 323  String value=Prefs.get(this,"photo_selection","");
 408  link.setOnClickListener(v->{offset+=direction*PAGE_SIZE;shownNo++;grid(null);});
 449  card.setOnClickListener(v -> browse(p.at, null));
 455  public void onBackPressed() {
 456  if (manage || dir == null || copying) super.onBackPressed();
 498  tile.setOnClickListener(v -> {
 533  Prefs.put(this, "bg_source", "video");
 534  Prefs.put(this, "bg_stamp", String.valueOf(System.currentTimeMillis()));
 535  Prefs.bump(this);
 567  if(Scenes.guests(this)||!Guard.mayEdit(this,Prefs.profile(this)))return;
 575  Prefs.applyDesign(this,edits);
 586  Prefs.put(this, "bg_stamp", String.valueOf(System.currentTimeMillis()));
 587  Prefs.bump(this);
 641  Prefs.put(this, "bg_source", "mine");
 642  Prefs.put(this, "bg_stamp", String.valueOf(System.currentTimeMillis()));
 643  Prefs.bump(this);
```

## PrayerAlarm.java

1 موضعًا في `PrayerAlarm.java`

```java
  84  Intent i = new Intent(c, PrayerReceiver.class).setAction("com.sidra.tv.PRAYER").putExtra("prayer", prayer).putExtra("at", at).putExtra("kind", kind);
```

## PrayerBanner.java

3 موضعًا في `PrayerBanner.java`

```java
  56  startActivity(new Intent(this, AdhanScreen.class).putExtra("prayer", prayer).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  79  @Override public boolean dispatchKeyEvent(android.view.KeyEvent e) {
  80  if (e.getKeyCode() != android.view.KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e);
```

## PrayerReceiver.java

1 موضعًا في `PrayerReceiver.java`

```java
  15  try { c.startForegroundService(new Intent(c, PrayerBanner.class).putExtra("prayer", i.getIntExtra("prayer", 0)).putExtra("kind", i.getIntExtra("kind", 0))); } catch (RuntimeException ignored) { }
```

## Prefs.java

3 موضعًا في `Prefs.java`

```java
  20  static final Object[][] PARTS = {
  36  static final String[][] LAYOUTS = {
 126  static final int[] FACES = {R.drawable.ic_person, R.drawable.av_smile, R.drawable.av_face, R.drawable.ic_heart, R.drawable.av_star, R.drawable.ic_moon,
```

## QuizActivity.java

3 موضعًا في `QuizActivity.java`

```java
  25  private static final int[] SECONDS = {0, 10, 20, 30};   // off, quick, the usual quiz-show twenty, easy
  26  private static final String[] PRAISE = {"ما شاء الله!", "أحسنت!", "بارك الله فيك!"};
  27  private static final String[] KIND = {"قربت، المرة الجاية إن شاء الله 🙂", "محاولة طيبة 🙂", "ولا يهمك، اتعلمنا حاجة جديدة 🙂"};
```

## QuranLib.java

3 موضعًا في `QuranLib.java`

```java
 184  String id = Prefs.get(c, "saver_reciter", ""), server = Prefs.get(c, "reciter_server", "");
 199  Prefs.put(c, "saver_reciter", s.id);
 200  Prefs.put(c, "saver_sound", SaverSound.RECITER);
```

## QuranLibActivity.java

5 موضعًا في `QuranLibActivity.java`

```java
  41  String server = Prefs.get(this, "reciter_server", "");
  53  return grid(330, 440, open != null ? open.id : forSaver() ? Prefs.get(this, "saver_reciter", "") : "", this::reciter);
  83  card.setOnClickListener(v -> {
  96  boolean is = SaverSound.mode(this).equals(SaverSound.RECITER) && s.id.equals(Prefs.get(this, "saver_reciter", ""));
 111  android.widget.LinearLayout line = row();
```

## QuranPlayer.java

9 موضعًا في `QuranPlayer.java`

```java
  28  c.startService(new Intent(c, QuranPlayer.class).putExtra("toggle", true).putExtra("brain", true));
  36  c.startService(new Intent(c, QuranPlayer.class).putExtra("toggle", true).putExtra("brain", true));
  46  static void start(Context c, int surah) { IbtihalPlayer.stop(c); c.startForegroundService(new Intent(c, QuranPlayer.class).putExtra("surah", surah)); }
  51  return Prefs.get(c, "reciter_name", "") + (playing > 0 && playing <= n.length ? " · " + n[playing - 1] : "");
  56  static void radio(Context c, String name, String url) { c.startForegroundService(new Intent(c, QuranPlayer.class).putExtra("url", url).putExtra("name", name)); }
  63  static void toggle(Context c) { if (active()) c.startService(new Intent(c, QuranPlayer.class).putExtra("toggle", true)); }
  82  Notification n = new Notification.Builder(this, "quran").setSmallIcon(R.drawable.ic_book).setContentTitle(i != null && i.hasExtra("name") ? i.getStringExtra("name") : Prefs.get(this, "reciter_name", "")).build();
  92  String server = Prefs.get(this, "reciter_server", "");
  96  Prefs.put(this, "surah", String.valueOf(surah));
```

## RamadanActivity.java

4 موضعًا في `RamadanActivity.java`

```java
  41  LinearLayout page = row();
  86  LinearLayout names = row();
 100  week = row();
 190  private void open(String page) { startActivity(new android.content.Intent(this, SettingsActivity.class).putExtra("page", page)); }
```

## RemoteAccess.java

1 موضعًا في `RemoteAccess.java`

```java
  63  c.startActivity(new android.content.Intent(action).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
```

## Routines.java

2 موضعًا في `Routines.java`

```java
  32  Intent i = new Intent(c, Routines.class).setAction("com.sidra.tv.ROUTINE").putExtra("kind", kind).putExtra("at", at);
 145  else c.startActivity(new Intent(c, AdhkarActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
```

## SaverPreview.java

1 موضعًا في `SaverPreview.java`

```java
  37  @Override public boolean onKeyDown(int k, KeyEvent e) { if (Volume.is(k)) return super.onKeyDown(k, e); finish(); return true; }
```

## SaverSettings.java

4 موضعًا في `SaverSettings.java`

```java
   7  static final int[] AFTER = {0, 5, 10, 15, 30};   // 0: never
   8  static final int[] RUN = {5, 15, 30, 60, 120, 0};   // 0: always, for as long as it is showing
  15  try { int v = Integer.parseInt(Prefs.get(c, k, "" + def)); for (int o : ok) if (o == v) return v; } catch (NumberFormatException ignored) { }
  22  Prefs.put(c, k, "" + ok[(i + 1) % ok.length]);
```

## SaverSound.java

7 موضعًا في `SaverSound.java`

```java
  18  static String mode(Context c) { return Prefs.get(c, "saver_sound", OFF); }
  25  case "tasbeeh":return ar?"تسبيح وتهليل":"Dhikr";
  26  case "salat":return ar?"الصلاة على النبي":"Salawat";
  62  case "tasbeeh":s.loopRaw(c,R.raw.dhikr_tasbeeh);return modeName(c,m);
  63  case "salat":s.loopRaw(c,R.raw.dhikr_salat);return modeName(c,m);
  73  String want = Prefs.get(c, "saver_station", "");
  84  int from = 0, surah = Integer.parseInt(Prefs.get(c, "surah", "1"));
```

## SaverView.java

6 موضعًا في `SaverView.java`

```java
 121  analog = Prefs.get(getContext(), "saver_clock", "digital").equals("analog");
 123  String order = Prefs.get(getContext(), "saver_layout", "");
 124  int size = Prefs.number(getContext(), "saver_clock_size", 80, 50, 140);
 222  if("0".equals(Prefs.get(getContext(),"sv_"+key,"1")))
 288  getContext().registerReceiver(tick, new IntentFilter(Intent.ACTION_TIME_TICK));
 296  String own = Prefs.get(app, "scene_sound", "scene");   // "scene", or one of the app's sounds over these photos
```

## Scenes.java

7 موضعًا في `Scenes.java`

```java
  50  Prefs.bump(c);
  60  Prefs.bump(c);
  65  c.startActivity(new Intent(c, SleepActivity.class).putExtra("now", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  70  if (!Prefs.get(c, "reciter_server", "").isEmpty()) {
  72  try { surah = Math.max(1, Math.min(114, Integer.parseInt(Prefs.get(c, "surah", "1")))); } catch (NumberFormatException ignored) { }
  81  for (Reciters.Station s : all) if (s.name.equals(Prefs.get(c, "saver_station", ""))) pick = s;
  84  c.startActivity(new Intent(c, SaverPreview.class).putExtra("quiet", true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
```

## SearchActivity.java

11 موضعًا في `SearchActivity.java`

```java
  28  private static final String[][] NAMES = {
  78  for (int i = 0; i < 2; i++) names[i] = Prefs.get(this, nameKeys[i], "");
 163  k.setOnClickListener(v -> press.run());
 186  box.setOnClickListener(v -> choose(which));
 223  for (int i = 0; i < 2; i++) Prefs.put(this, nameKeys[i], names[i].trim());
 224  Prefs.bump(this);
 254  public boolean dispatchKeyEvent(KeyEvent e) {
 264  return super.dispatchKeyEvent(e);
 330  t.setOnClickListener(v -> { setResult(RESULT_OK, new Intent().putExtra("entry", i)); finish(); });
 365  t.setOnClickListener(v -> {
 366  if (a.pkg.equals(getPackageName())) startActivity(new Intent(this, SettingsActivity.class));
```

## SeekLine.java

4 موضعًا في `SeekLine.java`

```java
  53  @Override public boolean onKeyDown(int key, KeyEvent e) {
  68  return super.onKeyDown(key, e);
  71  @Override public boolean onKeyUp(int key, KeyEvent e) {
  76  return super.onKeyUp(key, e);
```

## Send.java

2 موضعًا في `Send.java`

```java
  43  Intent i = new Intent(c, SendActivity.class).putExtra("address", address).putExtra("typed", typed)
  45  try { (from != null ? from : c).startActivity(i); } catch (RuntimeException e) { return false; }
```

## SendActivity.java

2 موضعًا في `SendActivity.java`

```java
  79  Intent view = new Intent(Intent.ACTION_VIEW, Uri.parse(address)).addCategory(Intent.CATEGORY_BROWSABLE);
 138  t.setOnClickListener(v -> run.run());
```

## SetActivity.java

8 موضعًا في `SetActivity.java`

```java
 115  name.setOnClickListener(v -> TextSheet.ask(this, t("اسم المجموعة", "Name of the set"), new String[] {""}, new String[] {name.getText().toString()}, false, 24,
 125  save.setOnClickListener(v -> save());
 129  drop.setOnClickListener(v -> {
 132  if (("set:" + id).equals(Backdrop.chosen(this))) Prefs.put(this, "bg_source", "builtin");
 186  c.setOnClickListener(v -> { section = key; fill(); paint(); scroll.scrollTo(0, 0); });
 260  tile.setOnClickListener(v -> {
 324  Prefs.put(this, "bg_source", "set:" + id);
 332  private void stamp() { Prefs.put(this, "bg_stamp", String.valueOf(System.currentTimeMillis())); Prefs.bump(this); }
```

## SettingsActivity.java

443 موضعًا في `SettingsActivity.java`

```java
  43  private void pick(String title, String[] names, int cur, java.util.function.IntConsumer onPick) {
  54  private static final String[][] SECTION_NAMES = {{"المشاهد والخلفيات", "Scenes and backgrounds"}, {"الأصوات", "Sounds"}, {"شاشة التوقف", "Screen Saver"},
  58  private static final String[][] SECTION_ABOUT = {
 121  find.setOnClickListener(v -> startActivityForResult(new Intent(this, SearchActivity.class).putExtra("settings", true), FIND));
 206  private View row(final int iconRes, String label, String value, final String about, boolean chevron, boolean ticked, final Runnable click) {
 259  r.setOnClickListener(x -> { if (page.equals(SECTION)) opened = label; click.run(); });
 279  Prefs.bump(this);
 289  final LinearLayout r = (LinearLayout) row(icon, name, shown, about, false, false, () -> { });
 316  for (final Object[] p : Prefs.PARTS) {
 319  final boolean on = Prefs.on(this, key);
 320  row(R.drawable.ic_h_layout, name, on ? (ar ? "ظاهر" : "Shown") : (ar ? "مخفي" : "Hidden"), ar ? "اضغط لإظهار العنصر أو إخفائه" : "Select to show or hide this element", false, on, () -> {
 321  Prefs.set(this, key, !Prefs.on(this, key));
 322  Prefs.bump(this);
 370  hero.setImageResource(Prefs.FACES[editWho % Prefs.FACES.length]);
 383  try { startForegroundService(new Intent(this, PrayerBanner.class).putExtra("prayer", prayer).putExtra("kind", kind)); } catch (RuntimeException ignored) { }
 395  row(R.drawable.ic_bell, sl, SaverSound.modeName(this, SaverSound.mode(this)), ar ? "ما يُسمع أثناء شاشة التوقف: أصوات الطبيعة أو إذاعة القرآن أو تلاوة قارئ. يتوقف عند انتهائها" : "What plays under the screen saver: nature sounds, a Quran radio or a reciter. It stops when the saver does", true, false, () -> {
 400  pick(sl, nm, cu, i -> {
 401  Prefs.put(this, "saver_sound", ms[i]);
 407  String cur = Prefs.get(this, "saver_station", "");
 408  row(R.drawable.ic_h_globe2, ar ? "محطة شاشة التوقف" : "Screen saver station", cur.isEmpty() ? (ar ? "الأولى" : "First") : cur, ar ? "اختر الإذاعة" : "Choose the station", true, false, () -> go(SAVERST));
 410  row(R.drawable.ic_h_person2, ar ? "قارئ شاشة التوقف" : "Screen saver reciter", QuranLib.saverName(this).isEmpty() ? (ar ? "اختر القارئ" : "Choose the reciter") : QuranLib.saverName(this), ar ? "قارئ شاشة التوقف يظل ثابتاً حتى لو سمعت غيره" : "The saver keeps this reciter even when you listen to another", true, false, this::pickSaverReciter);
 416  row(R.drawable.ic_h_photos, name, "", about, true, false, () -> startActivity(new Intent(this, GalleryActivity.class).putExtra("tab", tab)));
 421  if (Addons.quranLibrary(this)) startActivity(new Intent(this, QuranLibActivity.class).putExtra("saver", true));
 447  View c = row(icons[i], sectionName(i), i == DEVICE && waits != null ? (ar ? "● جديد" : "● New") : "", SECTION_ABOUT[i][ar ? 0 : 1], true, false, () -> { section = k; opened = null; go(k == SECTION_NAMES.length - 1 ? ABOUT : k == SCREEN ? SAVER : SECTION); });
 459  for (Object[] p : Prefs.PARTS) if (Prefs.on(this, (String) p[0])) shown++;
 460  row(R.drawable.ic_h_layout, ar ? "الشاشة الرئيسية" : "Home Screen", L.digits(this, shown + (ar ? " من " : " of ") + Prefs.PARTS.length), ar ? "القالب وترتيب البطاقات وما يظهر منها" : "Layout, colour, app size, card order and which cards appear", true, false, () -> go(CARDS));
 464  row(R.drawable.ic_image, col, colours[colour], ar ? "بيغيّر لون التحية والساعة والأشرطة في البرنامج كله" : "Recolours the greeting, the clock and the bars everywhere", true, false,
 465  () -> pick(col, colours, colour, i -> { Prefs.put(this, "theme", Glass.THEMES[i]); Glass.paint(this); Prefs.bump(this); }));
 467  row(R.drawable.ic_image, bl, GlassCard.blurOn(this) ? (ar ? "مفعّلة" : "On") : (ar ? "متوقفة" : "Off"), ar ? "مفعّلة: زجاج مصنفر يغبّش الصورة خلفه. متوقفة: زجاج شفاف تظهر الصورة من خلاله كما هي" : "On: frosted glass that blurs the photo behind it. Off: clear glass, the photo shows through as it is", false, false, () -> {
 468  Prefs.put(this, "glass_blur", GlassCard.blurOn(this) ? "0" : "1");
 469  Prefs.bump(this);
 472  row(R.drawable.ic_h_photos, ar ? "شاشة الترحيب" : "Welcome screen", Prefs.get(this, "welcome_on", "1").equals("1") ? (ar ? "مفعّلة" : "On") : (ar ? "متوقفة" : "Off"), ar ? "صورتك وكلامك أول ما التلفزيون يشتغل" : "Your picture and words when the TV starts", true, false, () -> go("welcome"));
 478  row(R.drawable.ic_shapes, ar ? "أجواء حية" : "Atmosphere", Atmosphere.on(this) ? Atmosphere.name(this, Atmosphere.now(this)) : (ar ? "متوقفة" : "Off"), ar ? "خلفية وزجاج وإضاءة تتغير مع الوقت والمناسبة، وكل واحد بزراره" : "Background, glass and lighting that follow the hour and the occasion, each with its own switch", true, false, () -> startActivity(new Intent(this, AtmosphereActivity.class)));
 479  row(R.drawable.ic_clock, ar ? "الخلفية تتبع الوقت" : "Background follows the time", "", ar ? "صور من التطبيق للفجر والنهار والغروب والليل، بدل اختيارك ما دامت مفعّلة" : "The app's own photos for dawn, day, sunset and night, in place of your choice while on", false, Backdrop.followsTime(this), () -> { Prefs.put(this, "bg_time", Backdrop.followsTime(this) ? "0" : "1"); Prefs.bump(this); render(ar ? "الخلفية تتبع الوقت" : "Background follows the time"); });
 481  row(R.drawable.ic_h_globe2, ar ? "إذاعات القرآن" : "Quran Radio", QuranPlayer.playing != 0 ? QuranPlayer.station : "", ar ? "شغّل إذاعة الآن" : "Play a station now", true, false, () -> { radioDirect = true; go(RADIO); });
 482  row(R.drawable.ic_book, ar ? "تشغيل قارئ أو سورة" : "Play a reciter or a surah", "", ar ? "شغّل تلاوة الآن" : "Start a recitation now", true, false, () -> go(QURAN));
 485  row(R.drawable.ic_volume, stop, "", ar ? "يوقف ما يعمل الآن" : "Stops what is playing now", false, false, () -> { QuranPlayer.stop(this); list.postDelayed(() -> render(null), 600); });
 488  row(R.drawable.ic_bell, ar ? "خلطة الأصوات" : "Sound mixer", "", ar ? "اخلط المطر والبحر والطيور والنار على ذوقك" : "Blend rain, sea, birds and fire the way you like", true, false, () -> startActivity(new Intent(this, MixerActivity.class)));
 489  row(R.drawable.ic_moon, ar ? "النوم الهادئ" : "Calm sleep", "", ar ? "صوت هادئ يخفت وشاشة تعتم تدريجياً حتى تنام" : "A quiet sound that fades and a screen that darkens while you fall asleep", true, false, () -> startActivity(new Intent(this, SleepActivity.class)));
 491  row(R.drawable.ic_h_pin2, ar ? "الصلاة" : "Prayer", Place.name(this), ar ? "المدينة وطريقة حساب المواقيت وتنبيه الصلاة" : "City, prayer-time method and the prayer reminder", true, false, () -> go(PLACE));
 492  row(R.drawable.ic_moon, ar ? "أذكار منبّهة" : "Dhikr Reminders", DhikrAlarm.enabled(this) ? (ar ? "كل " + L.digits(this, String.valueOf(DhikrAlarm.every(this))) + " د" : "every " + DhikrAlarm.every(this) + " min") : (ar ? "متوقفة" : "Off"), ar ? "تسبيح وتهليل وصلاة على النبي في إشعار خفيف أعلى الشاشة" : "A light notch with a dhikr or blessings on the Prophet", true, false, () -> go(DHIKR));
 493  row(R.drawable.ic_moon, ar ? "الأوضاع الخاصة" : "Special Modes", ar ? "الجمعة ورمضان والعيد" : "Friday, Ramadan and Eid", ar ? "تغييرات تلقائية في الشاشة الرئيسية يوم الجمعة وفي رمضان" : "Automatic changes to the home on Fridays and in Ramadan", true, false, () -> go(MODES));
 494  row(R.drawable.ic_shapes, ar ? "قواعد جاهزة" : "Ready rules", "", ar ? "قواعد بسيطة تشغّلها أو تطفيها: متى، وإيه اللي يحصل" : "Simple rules to switch on or off: when, and what happens", true, false, () -> go(RECIPES));
 495  row(R.drawable.ic_clock, ar ? "الروتين اليومي" : "Daily routines", "", ar ? "أذكار أو قرآن أو نوم هادئ في وقت تختاره كل يوم" : "Adhkar, Quran or calm sleep at a time you choose, every day", true, false, () -> go(ROUTINES));
 497  row(R.drawable.ic_book, ar ? "المصحف الشريف" : "The Mushaf", "", ar ? "افتح المصحف وكمّل من آخر صفحة" : "Open the Mushaf where you left it", true, false, () -> startActivity(new Intent(this, MushafActivity.class)));
 498  row(R.drawable.ic_h_person2, ar ? "ختمة البيت" : "Household khatma", Khatma.running(this) ? L.digits(this, Khatma.title(this, Khatma.cur(this)) + " · " + Khatma.finished(this) + (ar ? " من ٣٠" : " of 30")) : "", ar ? "ختمة للبيت أو لشخص، وأرشيف للختمات" : "Share the juz among the family and mark what was read", true, false, () -> go(KHATMA));
 499  row(R.drawable.ic_h_person2, ar ? "المجلس" : "The family session", "", ar ? "قراءة وتدبر وذكر وقصص وسؤال وجواب مع أهل البيت" : "Reading, reflection, dhikr, stories and a quiz together", true, false, () -> startActivity(new Intent(this, MajlisActivity.class)));
 500  row(R.drawable.ic_clock, ar ? "اللحظات" : "Moments", "", SmartCard.on(this) ? (ar ? "سطر في الكارت الذكي قرب المغرب وبعد الفجر ويوم الجمعة، ومش بيشتغل غير بضغطك" : "A line in the smart card near Maghrib, after Fajr and on Friday; nothing starts unless you press") : (ar ? "بيظهر في الكارت الذكي: اختاره من «كروت الرئيسية» الأول" : "Shown in the smart card: choose it under Home cards first"), false, Moments.on(this), () -> { Prefs.put(this, "moments", Moments.on(this) ? "0" : "1"); Prefs.bump(this); render(ar ? "اللحظات" : "Moments"); });
 503  for (String[] k : kinds) row(R.drawable.ic_clock, ar ? k[1] : k[2], "", "", false, Moments.allows(this, k[0]), () -> { Moments.set(this, k[0], !Moments.allows(this, k[0])); render(ar ? "اللحظات" : "Moments"); });
 505  row(R.drawable.ic_book, ar ? "التلاوة" : "Recitation", Addons.quranLibrary(this) ? (ar ? "مكتبة القرآن" : "Quran library") : Prefs.get(this, "reciter_name", "").isEmpty() ? (ar ? "اختر قارئاً" : "Choose a reciter") : Prefs.get(this, "reciter_name", ""), ar ? "استمع إلى القرآن الكريم من الإنترنت بصوت القارئ الذي تختاره" : "Listen to the Quran, streamed in the voice of the reciter you pick", true, false, () -> go(QURAN));
 507  row(R.drawable.ic_shapes, ar ? "الإضافات" : "Add-ons", "", ar ? "رمضان والأذان والمكتبة وغيرها" : "Ramadan, adhan voices, the library and more", true, false, () -> startActivity(new Intent(this, AddonsActivity.class)));
 510  final int size = Math.max(0, java.util.Arrays.asList(sizeKeys).indexOf(Prefs.get(this, "tiles", "m")));
 512  row(R.drawable.ic_h_layout, siz, sizeNames[size], ar ? "حجم أيقونات التطبيقات في الشاشة الرئيسية" : "How big the app tiles are on the home screen", true, false,
 513  () -> pick(siz, sizeNames, size, i -> { Prefs.put(this, "tiles", sizeKeys[i]); Prefs.bump(this); }));
 519  int currentDock=Math.max(0,java.util.Arrays.asList(capacities).indexOf(Prefs.get(this,"dock_count","0")));
 520  row(R.drawable.ic_h_layout,dockCount,captions[currentDock],ar?"اختر عدد الأماكن، وأضف التطبيقات من قائمة كل تطبيق":"Choose the number of slots, then pin apps from their menus",true,false,
 521  ()->pick(dockCount,captions,currentDock,i->{Prefs.put(this,"dock_count",capacities[i]);Prefs.bump(this);}));
 529  row(R.drawable.ic_h_layout, per, countNames[count], ar ? "عدد الأعمدة في قايمة كل التطبيقات" : "Columns in the list of all apps", true, false,
 530  () -> pick(per, countNames, count, i -> { Prefs.put(this, "columns", String.valueOf(counts[i])); Prefs.bump(this); }));
 531  row(R.drawable.ic_h_hide, ar ? "التطبيقات المخفية" : "Hidden Apps", L.digits(this, String.valueOf(Prefs.hidden(this).size())), ar ? "التطبيقات التي أخفيتها من القائمة" : "Apps you hid from the list", true, false, () -> go(HIDDEN));
 532  row(R.drawable.ic_h_gear2, ar ? "التطبيقات المثبتة" : "Installed apps", "", ar ? "معلومات التطبيق ومساحته وحذفه، من إعدادات التلفزيون" : "An app's details, storage and removal, in the TV's settings", true, false, () -> asManager(() -> { try { startActivity(new Intent(Settings.ACTION_APPLICATION_SETTINGS)); } catch (RuntimeException ignored) { } }));
 534  row(R.drawable.ic_h_person2, ar ? "الملفات الشخصية" : "Profiles", Prefs.profiles(this).get(Prefs.profile(this)), ar ? "لكل ملف بطاقاته وتفضيلاته" : "Each profile keeps its own cards and choices", true, false, () -> go(PROFILES));
 535  row(R.drawable.ic_lock, ar ? "الرقابة الأبوية" : "Parental Control", Guard.hasPin(this) ? (ar ? "مفعّلة" : "On") : (ar ? "متوقفة" : "Off"), ar ? "رمز سري يقفل تطبيقات تختارها والإعدادات" : "A PIN that locks the apps you choose, and the settings", true, false, () -> { if (proven) go(PARENT); else Guard.ask(this, () -> { proven = true; go(PARENT); }); });
 536  row(R.drawable.ic_h_person2, ar ? "تطبيقات الضيوف" : "Apps for guests", L.digits(this, "" + Scenes.guestApps(this).size()), ar ? "ما يظهر للضيف في وضع الضيوف. الباقي يختفي، ومع رمز المدير لا يُفتح إلا به" : "What guests see in Guests mode. The rest is put away, and with a PIN opens only with it", true, false, () -> go(GUEST));
 538  row(R.drawable.ic_bin, cl, "", ar ? "يمسح قايمة التطبيقات المستخدمة مؤخراً لهذا الملف" : "Empties this profile's list of recently used apps", false, false, () -> {
 539  Prefs.put(this, "recent", ""); Prefs.bump(this); say(ar ? "اتمسحت" : "Cleared"); });
 541  row(R.drawable.ic_h_layout, ar ? "ترتيب مركز التحكم" : "Arrange the control centre", "", ar ? "انقل الصفوف أو أخفها، وارجع للأصل وقت ما تحب" : "Move or hide its rows, and go back to the original any time", true, false, () -> go(PANEL));
 542  row(R.drawable.ic_h_gear2, ar ? "أزرار الريموت" : "Remote buttons", "", ar ? "ماذا تفتح أزرار Netflix وYouTube وغيرها" : "What the Netflix, YouTube and other buttons open", true, false, () -> go(BUTTONS));
 543  row(R.drawable.ic_phone, ar ? "التحكم من الهاتف" : "Phone Remote", PhoneService.running ? (ar ? "يعمل" : "On") : (ar ? "متوقف" : "Off"), ar ? "استخدم هاتفك كريموت: صفحة تُفتح من المتصفح بلا تطبيق" : "Use your phone as a remote: a web page, no app to install", true, false, () -> go(PHONE));
 544  if (Prefs.on(this, "quick")) {
 550  final int kind = Math.min(kinds.length - 1, Math.max(0, java.util.Arrays.asList(keys).indexOf(Prefs.get(this, "gear", ""))));
 551  row(R.drawable.ic_gear, cog, kinds[kind], ar ? "اختر ما يفتحه بالضغط. والضغط المطوّل يفتح إعدادات سِدرة دائماً" : "What a press opens. Holding it always opens Sidra's settings", true, false,
 552  () -> pick(cog, kinds, kind, i -> Prefs.put(this, "gear", keys[i])));
 556  row(R.drawable.ic_h_globe2, lang, ar ? "العربية" : "English", ar ? "لغة سِدرة كلها" : "The language of all of Sidra", true, false,
 557  () -> pick(lang, new String[] {"العربية", "\u200fEnglish"}, L.ar(this) ? 0 : 1, i -> {
 560  Prefs.bump(this);
 564  row(R.drawable.ic_clock, clk, L.digits(this, Dates.h24(this) ? (ar ? "٢٤ ساعة" : "24-hour") : (ar ? "١٢ ساعة" : "12-hour")), ar ? "يظهر في الساعة الكبيرة ومركز التحكم والمواقيت وشاشة التوقف" : "Used on the home clock, control centre, prayer times and the screen saver", true, false, () -> pick(clk, new String[] {L.digits(this, ar ? "١٢ ساعة" : "12-hour"), L.digits(this, ar ? "٢٤ ساعة" : "24-hour")}, Dates.h24(this) ? 1 : 0, i -> Prefs.put(this, "clock24", i == 1 ? "1" : "0")));
 567  row(R.drawable.ic_clock, num, L.western(this) ? "123" : "١٢٣", "الواجهة تبقى عربية، وتختار أنت شكل الأرقام في الساعة والتاريخ والمواقيت", true, false, () -> pick(num, new String[] {"عربية  ١٢٣", "إنجليزية  123"}, L.western(this) ? 1 : 0, i -> { Prefs.put(this, "digits", i == 1 ? "en" : ""); Prefs.bump(this); }));
 569  row(R.drawable.ic_h_pin2, ar ? "الموقع" : "Location", Place.name(this), ar ? "المدينة للمواقيت والطقس" : "The city for prayer times and weather", true, false, () -> go(PLACE));
 570  if (Prefs.on(this, "weather"))
 571  row(R.drawable.ic_sun, ar ? "شكل الطقس" : "Weather look", "", ar ? "أيقونات الطقس وحركتها" : "The weather pictures and their movement", true, false, () -> go(WEATHER));
 576  row(R.drawable.ic_h_layout, nav, ways[way], ar ? "الكبسولة المتحركة: لوح زجاجي ينزلق بين التطبيقات والصفحة تنساب. تقليدي: إطار على التطبيق المحدد من غير حركة انتقال" : "Gliding capsule: a glass plate slides between apps and the page flows. Classic: a frame on the chosen app, with no travelling motion", true, false,
 577  () -> pick(nav, ways, way, i -> { Prefs.put(this, "nav_motion", i == 0 ? "1" : "0"); Prefs.bump(this); }));
 579  row(R.drawable.ic_h_layout, calm, "", ar ? "الكلمات تتغير فوراً، والصورة ثابتة، ومفيش حاجة بتتحرك لوحدها" : "Words change at once, the photo stays still, nothing moves on its own", false, Prefs.get(this, "reduce_motion", "0").equals("1"), () -> { Prefs.put(this, "reduce_motion", Prefs.get(this, "reduce_motion", "0").equals("1") ? "0" : "1"); Prefs.bump(this); render(calm); });
 581  row(R.drawable.ic_h_layout, strong, "", ar ? "زجاج أغمق خلف الكلام علشان يبان أكتر" : "Darker glass behind the words so they stand out", false, Access.contrast(this), () -> { Prefs.put(this, "high_contrast", Access.contrast(this) ? "0" : "1"); Prefs.bump(this); render(strong); });
 583  row(R.drawable.ic_h_gear2, ar ? "إعداد تلفزيوني" : "TV setup", "", ar ? "يجهّز سِدرة من التلفزيون نفسه: الصلاحيات، الأسهم، الشاشة الرئيسية، التسريع، وتنظيف التطبيقات" : "Sets Sidra up from the TV itself: permissions, arrows, home screen, speed-up and cleaning up apps", true, false, () -> startActivity(new Intent(this, SetupActivity.class)));
 584  row(R.drawable.ic_refresh, ar ? "المساحة والتنظيف" : "Storage and cleanup", "", ar ? "شوف إيه واخد المساحة، وامسح المؤقت والمنزّلات والتطبيقات اللي مش محتاجها" : "See what takes the room; remove temporary files, downloads and apps you do not need", true, false, () -> asManager(() -> startActivity(new Intent(this, StorageActivity.class))));
 585  row(R.drawable.ic_download, ar ? "النسخ الاحتياطي" : "Backup", Backup.saved(this).exists() ? when(Backup.saved(this)) : "", ar ? "احفظ كل إعداداتك واسترجعها، أو انقلها إلى تلفزيون آخر" : "Save all your settings and bring them back, or move them to another TV", true, false, () -> asManager(() -> go(BACKUP)));
 586  row(R.drawable.ic_h_home, ar ? "الشاشة الرئيسية الافتراضية" : "Default Home", isDefaultHome() ? (ar ? "سِدرة" : "Sidra") : (ar ? "ليست سِدرة" : "Not Sidra"), ar ? "اجعل سِدرة هي الشاشة التي يفتحها زر الرئيسية" : "Make Sidra the screen the Home button opens", false, false, () -> makeDefaultHome());
 588  boolean returnHome="1".equals(Prefs.get(this,"back_home","0"));
 589  row(R.drawable.ic_h_home,backHome,"",ar?"من أعلى الرئيسية، زر الرجوع يفتح لانشر آخر بدون تغيير الافتراضي. يتوقف في الضيافة وعند قفل الإعدادات.":"At the top of Home, Back opens another launcher without changing the default. Disabled in guest mode and while settings are locked.",false,returnHome,()->{
 590  Prefs.put(this,"back_home",returnHome?"0":"1");render(backHome);
 598  row(R.drawable.ic_globe, ads, using < 0 ? (ar ? "سيرفر تاني" : "Another server") : using == 0 ? (ar ? "غير مفعّل" : "Off") : AdDns.HOSTS[using].contains("adguard") ? "AdGuard" : dns[using].replace("\u200f", "").split("[ ,]")[0],
 600  if (AdDns.allowed(this)) pick(ads, dns, using < 0 ? AdDns.HOSTS.length : using, i -> {
 601  if (i < AdDns.HOSTS.length) AdDns.set(this, i); else startActivity(new Intent(this, DnsActivity.class));
 606  row(R.drawable.ic_h_gear2, ar ? "النظام" : "System", "", ar ? "إعدادات التلفزيون: الشبكة والصوت والصورة" : "TV settings: network, sound and picture", true, false, () -> {
 607  try { startActivity(new Intent(Settings.ACTION_SETTINGS)); } catch (RuntimeException ignored) { }
 609  row(R.drawable.ic_lock, ar ? "الصلاحيات" : "Permissions", "", ar ? "ما المسموح لسِدرة وما الناقص" : "What Sidra is allowed and what is missing", true, false, () -> go(PERMIT));
 610  row(R.drawable.ic_check, ar ? "صلّحها" : "Fix it", needs(), ar ? "يفحص سِدرة ويصلّح الناقص، وآخر ما فعله العقل" : "Checks Sidra, puts right what it can, and shows what it did", true, false, () -> startActivity(new Intent(this, FixActivity.class)));
 611  row(R.drawable.ic_h_info2, ar ? "التشخيص" : "Diagnostics", "", ar ? "معلومات الجهاز وسِدرة، لما يكون فيه مشكلة" : "About this TV and Sidra, for when something is wrong", true, false, () -> go(DIAG));
 612  row(R.drawable.ic_book, ar ? "المساعدة" : "Help", "", ar ? "إزاي تستخدم سِدرة بالريموت" : "How to use Sidra with the remote", true, false, () -> go(HELP));
 614  row(R.drawable.ic_refresh, ar ? "التحديثات" : "Updates", waits == null ? BuildConfig.VERSION_NAME : (ar ? "● جديد " : "● New ") + waits.replace("v", ""), ar ? "ابحث عن إصدار جديد وثبّته" : "Look for a new version and install it", true, false, () -> go(UPDATES));
 623  row(R.drawable.ic_h_layout, ar ? "الشكل" : "Look", "", ar ? "الزجاج وطريقة التنقل وشكل الطقس وأحجام التطبيقات" : "Glass, moving around, weather look and app sizes", true, false, () -> go("look"));
 624  row(R.drawable.ic_shapes, ar ? "عناصر الشاشة" : "Screen elements", "", ar ? "القالب الجاهز والكروت والساعة والتحية والطقس والدوك" : "Ready layout, cards, clock, greeting, weather and the dock", true, false, () -> go("shown"));
 628  final int dial = "analog".equals(Prefs.get(this, "home_clock", "digital")) ? 1 : 0;
 629  row(R.drawable.ic_clock, hc, looks[dial], ar ? "الساعة أعلى الشاشة الرئيسية: أرقام أو عقارب" : "The clock at the top of the home screen: digits or a dial", true, false,
 630  () -> pick(hc, looks, dial, i -> { Prefs.put(this, "home_clock", i == 1 ? "analog" : "digital"); Prefs.bump(this); }));
 633  Prefs.number(this, "home_clock_size", 100, 80, 200), 80, 200, 20, v -> { Prefs.put(this, "home_clock_size", "" + v); Prefs.bump(this); });
 636  final int layout = Prefs.layout(this);
 638  row(R.drawable.ic_h_layout, lay, layout < 0 ? (ar ? "مخصص" : "Custom") : layouts[layout], ar ? "كامل: كل شيء. إسلامي: المواقيت والآية والأذكار. هادئ: الساعة والطقس والتطبيقات فقط" : "Everything; Islamic: prayer, verse and adhkar; Calm: clock, weather and apps only", true, false,
 639  () -> pick(lay, layouts, layout, i -> Prefs.useLayout(this, i)));
 640  row(R.drawable.ic_h_layout, ar ? "كروت الرئيسية" : "Home cards", SmartCard.on(this) ? (ar ? "الكارت الذكي" : "Smart card") : (ar ? "الكروت التلاتة" : "Three cards"),
 645  if (Prefs.on(this, "greeting")) {
 646  final String myName = Prefs.get(this, ar ? "name_ar" : "name_en", Prefs.get(this, ar ? "name_en" : "name_ar", ""));
 647  row(R.drawable.ic_h_person2, ar ? "اسمك في التحية" : "Your name in the greeting", myName, ar ? "فتظهر التحية: صباح الخير يا … اكتبه بالعربي والإنجليزي" : "So the greeting reads: Good morning, … Write it in Arabic and in English", true, false, () -> { named = true; startActivity(new Intent(this, SearchActivity.class).putExtra("name", true)); });
 659  final boolean on = Prefs.get(this, "welcome_on", "1").equals("1");
 661  row(R.drawable.ic_h_photos, t, on ? (ar ? "مفعّلة" : "On") : (ar ? "متوقفة" : "Off"), ar ? "بعد تشغيل التلفزيون أو بعد نوم ساعة أو أكتر. زر OK أو الرجوع يتخطاها" : "After the TV starts or wakes from an hour's sleep. OK or Back skips it", false, false, () -> {
 662  Prefs.put(this, "welcome_on", on ? "0" : "1");
 665  row(R.drawable.ic_image, ar ? "صورة الخلفية" : "Background", WelcomeActivity.picture(this).exists() ? (ar ? "صورتك" : "Yours") : (ar ? "الأساسية" : "Default"), ar ? "من فلاشة أو ذاكرة التلفزيون أو الموبايل" : "From a stick, the TV or the phone", true, false,
 666  () -> { named = true; startActivity(new Intent(this, WelcomeActivity.class).putExtra("pick", true)); });
 667  row(R.drawable.ic_book, ar ? "النص الأساسي" : "Main line", WelcomeActivity.words(this, 1), "", true, false,
 668  () -> { named = true; startActivity(new Intent(this, SearchActivity.class).putExtra("welcome", true).putExtra("line", 1)); });
 669  row(R.drawable.ic_book, ar ? "النص الثانوي" : "Second line", WelcomeActivity.words(this, 2), "", true, false,
 670  () -> { named = true; startActivity(new Intent(this, SearchActivity.class).putExtra("welcome", true).putExtra("line", 2)); });
 674  row(R.drawable.ic_h_photos, f[1], yes ? (ar ? "مفعّل" : "On") : (ar ? "متوقف" : "Off"), "", false, false, () -> {
 675  Prefs.put(this, f[0], yes ? "0" : "1");
 685  row(R.drawable.ic_clock, dl, sn[cur], "", true, false, () -> pick(dl, sn, cur, i -> Prefs.put(this, "welcome_secs", String.valueOf(secs[i]))));
 686  row(R.drawable.ic_h_layout, ar ? "أماكن العناصر" : "Positions", "", ar ? "حرّك الشعار والنصوص بالريموت وشوف النتيجة" : "Move the logo and the lines with the remote", true, false,
 687  () -> startActivity(new Intent(this, WelcomeActivity.class).putExtra("arrange", true)));
 688  row(R.drawable.ic_h_photos, ar ? "معاينة" : "Preview", "", ar ? "شوفها دلوقتي على الشاشة كلها" : "Full screen, now", false, false, () -> startActivity(new Intent(this, WelcomeActivity.class)));
 690  row(R.drawable.ic_h_photos, back, "", ar ? "الخلفية والنصوص والأماكن والمدة ترجع زي الأول" : "Background, lines, places and duration as they were", false, false, () -> {
 697  row(R.drawable.ic_h_layout, ar ? "تخصيص الكروت" : "Card studio", ar ? "موصى به" : "Recommended",
 699  Prefs.put(this, "studio_edit", "1");
 700  startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
 703  if (!Prefs.get(this, studioKey, "").isEmpty()) {
 704  row(R.drawable.ic_h_layout, ar ? "العودة للتخطيط السابق" : "Restore previous layout", "",
 706  Prefs.put(this, studioKey, "");
 707  Prefs.bump(this);
 715  row(R.drawable.ic_h_layout, kindLabel, kindNames[one ? 1 : 0], ar ? "الكروت التلاتة: الصلاة والآية والأذكار. الكارت الذكي: كارت واحد يقلّب بين ما تختاره" : "Three cards: prayer, verse, adhkar. Smart card: one card that takes turns", true, false,
 716  () -> pick(kindLabel, kindNames, one ? 1 : 0, i -> { Prefs.put(this, "smart_on", i == 1 ? "1" : "0"); Prefs.bump(this); }));
 722  for (String k : new String[] {"prayer", "verse", "adhkar"}) if (Prefs.on(this, k)) shown++;
 727  try { o = Integer.parseInt(Prefs.get(this, "cards_order", "0")) & 3; } catch (NumberFormatException ignored) { }
 730  row(R.drawable.ic_h_layout, ord, "", ar ? "أماكن بطاقة الآية والصلاة والأذكار" : "Where the verse, prayer and adhkar cards sit", true, false,
 731  () -> pick(ord, orders, order, i -> { Prefs.put(this, "cards_order", String.valueOf(i)); Prefs.bump(this); }));
 733  if (Prefs.on(this, "adhkar")) {
 737  row(R.drawable.ic_h_layout, cl, cardName(keys[cur3]), ar ? "الأذكار، أو طقس سبعة أيام، أو الاثنين بالتناوب" : "Adhkar, the week's weather, or both in turn", true, false,
 738  () -> pick(cl, new String[] {cardName("adhkar"), cardName("weather"), cardName("both")}, cur3, i -> { Prefs.put(this, "card3", keys[i]); Prefs.bump(this); }));
 744  row(R.drawable.ic_h_layout, name, SmartCard.shows(this, k[0]) ? on : off, ar ? "يأخذ دوره في التقليب" : "Takes its turn in the card", false, false, () -> {
 748  Prefs.put(this, "smart_" + k[0], SmartCard.shows(this, k[0]) ? "0" : "1");
 749  Prefs.bump(this);
 758  row(R.drawable.ic_clock, ev, names[at], ar ? "المدة التي يبقى فيها كل شيء" : "How long each one stays", true, false,
 759  () -> pick(ev, names, at, i -> { Prefs.put(this, "smart_every", String.valueOf(SmartCard.EVERY[i])); Prefs.bump(this); }));
 760  row(R.drawable.ic_h_layout, ar ? "المكان والحجم" : "Position and size", "", ar ? "حرّكه وكبّره بالريموت وأنت تراه على الشاشة الرئيسية" : "Move and size it with the remote, watching it on the home", true, false, () -> {
 761  Prefs.put(this, "smart_edit", "1");
 762  startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
 765  row(R.drawable.ic_h_layout, ar ? "المكان والحجم الأصليان" : "Original position and size", "", ar ? "يرجع الكارت إلى مكانه الأول" : "Puts the card back where it started", false, false, () -> {
 766  Prefs.put(this, "smart_place", "");
 767  Prefs.bump(this);
 775  List<String> names = Prefs.profiles(this);
 778  View c = row(Prefs.FACES[i % Prefs.FACES.length], names.get(i), i == Prefs.profile(this) ? (ar ? "الحالي" : "Current") : "", ar ? "الدخول والاسم والصلاحيات" : "Enter, name and permissions", true, false, () -> { editWho = idx; sure = ""; go("profile"); });
 779  if (first == null || idx == Prefs.profile(this)) first = c;
 781  if (names.size() < Prefs.FACES.length) row(R.drawable.ic_plus, ar ? "إضافة ملف" : "Add Profile", "", ar ? "ملف جديد بإعداداته الخاصة" : "A new profile with its own settings", false, false, () -> Guard.addProfile(this, () -> { editWho = Prefs.profile(this); Prefs.bump(this); go("profile"); }));
 783  final List<String> names = Prefs.profiles(this);
 787  final boolean here = editWho == Prefs.profile(this);
 788  first = row(R.drawable.ic_person, ar ? "دخول" : "Enter", here ? (ar ? "أنت هنا" : "You are here") : "", ar ? "التبديل إلى هذا الملف" : "Switch to this profile", false, false,
 789  () -> Guard.switchProfile(this, editWho, () -> { Prefs.bump(this); if (outside) finish(); else render(null); }));
 791  row(R.drawable.ic_h_person2, ren, "", ar ? "اختر اسماً جاهزاً أو اكتب اسماً" : "Pick a ready name or type one", true, false, () -> manager(() -> {
 793  pick(ren, ready, -1, i -> { if (i == 0) typeName(editWho); else Prefs.renameProfile(this, editWho, ready[i]); });
 796  row(R.drawable.ic_lock, ar ? "المدير" : "Manager", Guard.hasPin(this) ? (ar ? "كل الصلاحيات، ودخوله برمز" : "Everything, entered by PIN") : (ar ? "بدون رمز" : "No PIN yet"), ar ? "الرمز السري للمدير من الرقابة الأبوية" : "The manager's PIN, under parental control", true, false, () -> manager(() -> go(PARENT)));
 798  row(R.drawable.ic_lock, ar ? "الصلاحيات" : "Permissions", ar ? "اعمل رمز أولاً" : "Set a PIN first", ar ? "من غير رمز للمدير الصلاحيات مش هتمنع حاجة" : "Without the manager's PIN, limits hold nothing back", true, false, () -> go(PARENT));
 803  row(R.drawable.ic_shapes, a1, n == 0 ? (ar ? "كلها مفتوحة" : "All free") : L.digits(this, n + (ar ? " مقيّدة" : " limited")), ar ? "لكل تطبيق: مسموح، أو برمز، أو مخفي" : "Each app: allowed, behind the PIN, or hidden", true, false, () -> manager(() -> { permWho = editWho; appsBack = "profile"; go(PERMAPPS); }));
 804  row(R.drawable.ic_h_gear2, s1, Guard.settingsOpen(this, editWho) ? free : pin, ar ? "هل يفتح الإعدادات بلا رمز؟" : "Can it open the settings without the PIN?", false, false, () -> manager(() -> { Guard.setSettingsOpen(this, editWho, !Guard.settingsOpen(this, editWho)); render(s1); }));
 805  row(R.drawable.ic_h_layout, e1, Guard.mayEdit(this, editWho) ? free : pin, ar ? "الضغط المطوّل: النقل والإخفاء وإلغاء التثبيت" : "Holding OK: moving, hiding and uninstalling", false, false, () -> manager(() -> { Guard.setMayEdit(this, editWho, !Guard.mayEdit(this, editWho)); render(e1); }));
 806  row(R.drawable.ic_lock, in1, Guard.entryLocked(this, editWho) ? (ar ? "مفعّل" : "On") : (ar ? "متوقف" : "Off"), ar ? "يطلب الرمز عند التبديل إلى هذا الملف" : "Ask for the PIN when switching to this profile", false, false, () -> manager(() -> { Guard.setEntryLocked(this, editWho, !Guard.entryLocked(this, editWho)); render(in1); }));
 811  row(R.drawable.ic_bin, del, armed ? (ar ? "اضغط ثانية للتأكيد" : "Press again") : "", ar ? "تُحذف إعدادات هذا الملف وصلاحياته. لا يمكن التراجع" : "Its settings and limits are removed. This cannot be undone", false, armed, () -> manager(() -> {
 814  Prefs.deleteProfile(this, editWho);
 821  List<String> names = Prefs.profiles(this);
 824  View c = row(R.drawable.ic_person, names.get(i), "", "", true, false, () -> { editWho = who; sure = ""; go(EDITONE); });
 828  final List<String> names = Prefs.profiles(this);
 831  first = row(R.drawable.ic_h_person2, ren, "", ar ? "اختر اسماً جاهزاً أو اكتب اسماً" : "Pick a ready name or type one", true, false, () -> {
 833  pick(ren, ready, -1, i -> { if (i == 0) typeName(editWho); else Prefs.renameProfile(this, editWho, ready[i]); });
 838  row(R.drawable.ic_bin, del, armed ? (ar ? "اضغط ثانية للتأكيد" : "Press again") : "", ar ? "تُحذف إعدادات هذا الملف وصلاحياته. لا يمكن التراجع" : "Its settings and limits are removed. This cannot be undone", false, armed, () -> {
 841  Prefs.deleteProfile(this, editWho);
 850  first = row(R.drawable.ic_download, save, mine.exists() ? when(mine) : "", ar ? "كل الملفات والإعدادات والصلاحيات وأزرار الريموت و«صوري». الرمز السري لا يُحفظ فيها" : "Every profile, setting, limit, remote button and My photos. The PIN is not stored in it", false, false, () -> {
 857  row(R.drawable.ic_phone, ar ? "عبر الهاتف" : "Through your phone", "", ar ? "من صفحة الهاتف تنزّل النسخة وتحتفظ بها، أو ترسل نسخة إلى هذا التلفزيون أو تلفزيون آخر" : "From the phone page, download the copy to keep, or send one to this TV or another", true, false, () -> go(PHONE));
 861  View r = row(R.drawable.ic_input, String.valueOf(in.loadLabel(this)), "", ar ? "اضغط للانتقال إلى هذا المدخل" : "Press to switch to this input", true, false, () -> { Sources.switchTo(this, in); finish(); });
 867  first = row(R.drawable.ic_info, ar ? "فعّل خدمة سِدرة أولاً" : "Switch on Sidra's service first", "", ar ? "من إعدادات إمكانية الوصول، أو من «إعداد تلفزيوني»" : "In the accessibility settings, or through TV setup", true, false, () -> {
 872  first = row(R.drawable.ic_plus, waiting ? (ar ? "اضغط الزر الآن…" : "Press the button now…") : (ar ? "إضافة زر" : "Add a button"), "",
 882  row(R.drawable.ic_h_gear2, name, (ar ? "زر " : "button ") + L.digits(this, String.valueOf(scan)), ar ? "اضغط لتغيير ما يفتحه هذا الزر" : "Press to change what this button opens", true, false, () -> chooseApp(scan));
 887  java.util.Set<String> hid = Prefs.hidden(this);
 888  if (hid.isEmpty()) first = row(R.drawable.ic_info, ar ? "لا يوجد تطبيقات مخفية" : "No hidden apps", "", ar ? "اضغط مطولاً على تطبيق في الشاشة الرئيسية لإخفائه" : "Long-press an app on the home screen to hide it", false, false, () -> { });
 892  View c = row(R.drawable.ic_shapes, label, ar ? "إظهار" : "Show", ar ? "اضغط لإظهار التطبيق في القائمة" : "Select to bring the app back", false, false, () -> {
 893  java.util.Set<String> h = Prefs.hidden(this);
 895  Prefs.setHidden(this, h);
 896  Prefs.bump(this);
 904  first = row(R.drawable.ic_h_pin2, ar ? "المدينة" : "City", Place.name(this), ar ? "المدينة التي تُحسب لها المواقيت والطقس" : "The city the prayer times and the weather are for", true, false, () -> go(CITY));
 905  row(R.drawable.ic_bell, ar ? "طريقة الحساب" : "Method", (Place.autoMethod(this) ? (ar ? "تلقائي · " : "Auto · ") : "") + (ar ? cm.ar : cm.en), cm.note, true, false, () -> go(METHOD));
 909  row(R.drawable.ic_bell, al, schools[school], ar ? "الجمهور: ظل الشيء مثله. الحنفي: ظل الشيء مثلاه" : "Standard: a shadow of one height. Hanafi: two", true, false,
 910  () -> pick(al, schools, school, i -> { Prefs.put(this, "asr", i == 1 ? "2" : "1"); retime(); }));
 911  row(R.drawable.ic_clock, ar ? "تعديل المواقيت" : "Adjust the times", "", ar ? "زوّد أو قلّل دقايق على كل صلاة لتطابق مسجدك" : "Add or take minutes so each prayer matches your mosque", true, false, () -> go(OFFSETS));
 915  row(R.drawable.ic_clock, hj, shifts[at], ar ? "لو رؤية الهلال في بلدك مختلفة عن الحساب" : "Where the moon's sighting differs from the calculation", true, false,
 916  () -> pick(hj, shifts, at, i -> { Prefs.put(this, "hijri_adj", "" + (i - 2)); retime(); }));
 917  row(R.drawable.ic_bell, ar ? "تنبيه الصلاة" : "Prayer Reminder", PrayerAlarm.enabled(this) ? (ar ? "مفعّل" : "On") : (ar ? "متوقف" : "Off"), ar ? "إشعار في أعلى الشاشة عند دخول وقت الصلاة" : "A banner at the top of the screen when a prayer is due", true, false, () -> go(ALERT));
 921  row(R.drawable.ic_h_person2, ar ? "صور القراء" : "Reciters' photographs", L.digits(this, "" + Credits.PHOTOS.length), ar ? "رخصة كل صورة ومصدرها" : "Each picture's licence and source", true, false, () -> go(CREDITS_PHOTOS));
 922  row(R.drawable.ic_h_photos, ar ? "مكتبة الصور والأصوات" : "Picture and sound library", L.digits(this, "" + Credits.LIBRARY.length), ar ? "المؤلف والرخصة والمصدر لكل ملف" : "Author, licence and source of each file", true, false, () -> go(CREDITS_LIBRARY));
 941  v -> { Prefs.put(this, "adj_" + k, "" + v); retime(); });
 953  View r = row(R.drawable.ic_shapes, ap.label, "", ar ? "اضغط لإظهاره للضيوف أو إخفائه" : "Press to show it to guests or put it away", false, on, () -> {
 963  View r = row(R.drawable.ic_shapes, name, "", Recipes.about(this, id), false, Recipes.on(this, id), () -> { Recipes.set(this, id, !Recipes.on(this, id)); render(name); });
 967  View mr = row(R.drawable.ic_shapes, mine, L.digits(this, String.valueOf(MyRules.all(this).size())), ar ? "اكتب قاعدتك: وقت، وأيام، وإيه اللي يحصل" : "Write your own: a time, the days, and what happens", true, false, () -> go(MYRULES));
 976  View r = row(R.drawable.ic_clock, MyRules.doesName(ar, one.does), when, ar ? "اضغط للتعديل أو الحذف" : "Press to change or delete", true, false, () -> { ruleAt = at; go(RULE); });
 981  View r = row(R.drawable.ic_plus, add, "", ar ? "بحد أقصى " + L.digits(this, "" + MyRules.MAX) + " قواعد. تحتاج إذن «الظهور فوق التطبيقات» زي الروتين اليومي" : "Up to " + MyRules.MAX + " rules. They need Display over apps, like the daily routines", false, false, () -> {
 996  first = row(R.drawable.ic_shapes, wl, MyRules.doesName(ar, one.does), ar ? "اللي يشتغل في الوقت ده" : "What starts at that time", true, false, () -> {
1000  pick(wl, nm, cu, i -> mutate(o -> o.does = MyRules.DOES[i]));
1004  row(R.drawable.ic_h_layout, dl, MyRules.daysName(ar, one.days), "", true, false, () -> {
1008  pick(dl, nm, cu, i -> mutate(o -> o.days = MyRules.DAY_SETS[i]));
1010  row(R.drawable.ic_bin, ar ? "حذف القاعدة" : "Delete the rule", "", "", false, false, () -> {
1035  View r = row(R.drawable.ic_h_layout, name, PanelLayout.hidden(this, i) ? (ar ? "مخفي" : "Hidden") : (ar ? "ظاهر" : "Shown"),
1051  View r = row(a.icon, name, Addons.shortcut(this, a) ? (ar ? "ظاهر" : "Shown") : (ar ? "مخفي" : "Hidden"), ar ? "زر صغير في مركز التحكم، اتنين بالكتير" : "A small button in the control centre, two at most", false, false, () -> {
1057  row(R.drawable.ic_h_gear2, ar ? "رجّع الترتيب الأصلي" : "Restore the original", "", ar ? "كل الصفوف ظاهرة وبترتيبها الأول" : "Every row shown, in its first order", false, false, () -> { PanelLayout.restore(this); render(null); });
1061  first = row(R.drawable.ic_bell, on, "", ar ? "رسالة قصيرة من موبايل مسموح له، تظهر وتختفي لوحدها" : "A short line from an allowed phone; it shows and goes by itself", false, Messages.on(this), () -> { Prefs.put(this, "messages", Messages.on(this) ? "0" : "1"); render(on); });
1064  row(R.drawable.ic_h_person2, who, "", ar ? "اضغط علشان تسمح أو تمنع. الموبايل بيظهر هنا بعد أول رسالة" : "Press to allow or stop. A phone appears here after its first message", false, Messages.allowed(this, t), () -> { Messages.allow(this, t, !Messages.allowed(this, t)); render(who); });
1069  row(R.drawable.ic_clock, lbl, "", m.text + (ar ? "  (اضغط علشان تلغيها)" : "  (press to cancel)"), true, false, () ->
1070  pick(lbl, new String[] {ar ? "إلغاء الرسالة" : "Cancel the message"}, -1, i -> Messages.cancel(this, m.id)));
1076  row(R.drawable.ic_bell, h[0] + " · " + L.digits(this, day.format(new java.util.Date(Long.parseLong(h[3])))), st, h[1], false, false, () -> { });
1087  int cur = Math.max(1, Math.min(114, Integer.parseInt(Prefs.get(this, "surah", "1"))));
1088  final boolean has = !Prefs.get(this, "reciter_server", "").isEmpty();
1092  first = row(R.drawable.ic_book, ar ? "مكتبة القرآن" : "Quran library", "", ar ? "كل القراء: استمع أونلاين أو نزّل على التلفزيون" : "Every reciter: listen online or download", true, false, () -> startActivity(new Intent(this, QuranLibActivity.class)));
1094  first = row(R.drawable.ic_h_person2, ar ? "القارئ" : "Reciter", Prefs.get(this, "reciter_name", ""), ar ? "اختر القارئ" : "Choose the reciter", true, false, () -> go(RECITER));
1095  row(R.drawable.ic_book, ar ? "السورة" : "Surah", names.length > 0 ? names[cur - 1] : "", ar ? "اختر السورة لتبدأ التلاوة" : "Pick a surah to start", true, false, () -> go(SURAH));
1097  row(R.drawable.ic_h_globe2, ar ? "إذاعات القرآن" : "Quran Radio", "", ar ? "بث مباشر من الإنترنت: إذاعات رسمية وقرّاء" : "Live from the internet: official stations and reciters", true, false, () -> { radioDirect = false; go(RADIO); });
1100  row(R.drawable.ic_h_photos, playLabel, now ? (QuranPlayer.playing > 0 && QuranPlayer.playing <= names.length ? names[QuranPlayer.playing - 1] : QuranPlayer.station) : "", ar ? "تُكمل السورة التالية تلقائياً حتى تُوقفها" : "Continues with the next surah until you stop it", false, false, () -> {
1111  first = row(R.drawable.ic_sun, pl, Weather.pictures(this) ? on : off, ar ? "أيقونة ملوّنة ودرجة الحرارة بخط كبير أعلى الشاشة. متوقفة: سطر نصي بسيط" : "A coloured picture and a large temperature at the top. Off: a plain line of text", false, false, () -> {
1112  Prefs.put(this, "wx_icons", Weather.pictures(this) ? "0" : "1");
1113  Prefs.bump(this);
1117  if (Weather.pictures(this)) row(R.drawable.ic_h_photos, ml, Weather.motion(this) ? on : off, ar ? "دوران أشعة الشمس وحركة السحب وسقوط المطر" : "The sun's rays turn, clouds drift and rain falls", false, false, () -> {
1118  Prefs.put(this, "wx_motion", Weather.motion(this) ? "0" : "1");
1119  Prefs.bump(this);
1125  first = row(R.drawable.ic_refresh, ck, updateText == null ? "" : updateText, ar ? "يبحث عن إصدار جديد، وإن وجده ينزّله ويثبّته فوق الحالي دون مسح إعداداتك" : "Looks for a new version, downloads it and installs it over this one; your settings stay", false, false, () -> {
1139  row(R.drawable.ic_h_info2, ar ? "الإصدار الحالي" : "Current version", BuildConfig.VERSION_NAME, ar ? "النسخة المثبّتة على هذا الجهاز" : "The version on this device", false, false, () -> { });
1140  row(R.drawable.ic_download, ar ? "كل الإصدارات" : "All releases", "GitHub", ar ? "صفحة الإصدارات وما الجديد في كل منها" : "The releases page and what changed in each", true, false, () -> {
1141  try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://github.com/Diagoo1/Sidra-TV/releases"))); }
1148  View c = row(R.drawable.ic_check, pickNames[i], "", "", false, i == pickCur, () -> { pickDo.accept(k); page = pickBack; render(pickLabel); });
1155  first = row(R.drawable.ic_moon, t1, DhikrAlarm.enabled(this) ? on : off, ar ? "متوقف = لا شيء يعمل ولا استهلاك. مفعّل = إشعار خفيف كل فترة فوق أي تطبيق" : "Off = nothing runs. On = a light notch every so often, over any app", false, false, () -> {
1156  Prefs.put(this, "dhikr_on", DhikrAlarm.enabled(this) ? "0" : "1");
1159  try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()))); } catch (RuntimeException ignored) { }
1164  row(R.drawable.ic_h_gear2, ar ? "السماح بالظهور فوق التطبيقات" : "Allow display over apps", off, ar ? "مطلوب كي يظهر الإشعار فوق أي تطبيق" : "Needed so the notch can show over any app", false, false, () -> {
1165  try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()))); } catch (RuntimeException ignored) { }
1168  row(R.drawable.ic_h_photos, ar ? "معاينة" : "Preview", "", ar ? "اعرض إشعار الذكر الآن" : "Show a dhikr notice now", false, false, () -> {
1170  try { startForegroundService(new Intent(this, DhikrBanner.class).putExtra("preview", true)); } catch (RuntimeException ignored) { }
1173  row(R.drawable.ic_clock, t2, ar ? L.digits(this, DhikrAlarm.every(this) >= 60 ? (DhikrAlarm.every(this) / 60) + " ساعة" : DhikrAlarm.every(this) + " دقيقة") : (DhikrAlarm.every(this) >= 60 ? (DhikrAlarm.every(this) / 60) + " h" : DhikrAlarm.every(this) + " min"), ar ? "الفاصل بين الإشعارات" : "The gap between reminders", true, false, () -> {
1178  pick(t2, nm, cu, i -> { Prefs.put(this, "dhikr_every", String.valueOf(ev[i])); DhikrAlarm.schedule(this); });
1181  row(R.drawable.ic_clock, t3, L.digits(this, DhikrAlarm.seconds(this) + (ar ? " ثوانٍ" : " s")), ar ? "كم ثانية يبقى الإشعار قبل أن يصعد" : "How long the notch stays before it goes back up", true, false, () -> {
1186  pick(t3, nm, cu, i -> Prefs.put(this, "dhikr_secs", String.valueOf(sc[i])));
1189  row(R.drawable.ic_bell, t4, DhikrAlarm.sound(this) ? on : off, ar ? "مقطع قصير مع الإشعار (صلاة على النبي أو تسبيح)" : "A short clip with the notch (blessings or tasbeeh)", false, false, () -> {
1190  Prefs.put(this, "dhikr_sound", DhikrAlarm.sound(this) ? "0" : "1");
1194  row(R.drawable.ic_moon, t5, DhikrAlarm.salatOn(this) ? on : off, ar ? "اللهم صلِّ وسلِّم على نبينا محمد" : "Salawat among the reminders", false, false, () -> {
1195  Prefs.put(this, "dhikr_salat", DhikrAlarm.salatOn(this) ? "0" : "1");
1199  row(R.drawable.ic_moon, t6, DhikrAlarm.tasbeehOn(this) ? on : off, ar ? "سبحان الله، الحمد لله، لا إله إلا الله، الله أكبر، اذكر الله" : "Subhan Allah, Alhamdulillah, La ilaha illa Allah, Allahu Akbar", false, false, () -> {
1200  Prefs.put(this, "dhikr_tasbeeh", DhikrAlarm.tasbeehOn(this) ? "0" : "1");
1204  final int dm = Media.index(Prefs.get(this, "dhikr_media", "silent"));
1205  row(R.drawable.ic_image, t7, Media.names(ar)[dm], ar ? "لو فيديو أو صوت شغال، زي يوتيوب. بعض التطبيقات مش بتقف لما يتطلب منها" : "When a video or audio is playing. Not every app pauses when asked", true, false,
1206  () -> pick(t7, Media.names(ar), dm, i -> Prefs.put(this, "dhikr_media", Media.KEYS[i])));
1210  first = row(R.drawable.ic_phone, tl, PhoneService.running ? (ar ? "مفعّل" : "On") : (ar ? "متوقف" : "Off"), ar ? "يشغّل خادماً صغيراً على شبكة البيت ما دام مفعّلاً. وهو متوقف تماماً ولا يستهلك شيئاً إذا أُوقف" : "Runs a small server on the home network while on. When off it is fully stopped and costs nothing", false, false, () -> {
1211  if (PhoneService.running) { Prefs.put(this, "phone", "0"); PhoneService.stop(this); } else { Prefs.put(this, "phone", "1"); PhoneService.start(this); }
1215  row(R.drawable.ic_access, axl, RemoteAccess.live != null ? (ar ? "مفعّل" : "On") : (ar ? "متوقف" : "Off"), ar ? "يفتح إعدادات الإتاحة لتشغيل «سِدرة». يسمح للهاتف بتحريك التحديد والضغط والرجوع داخل أي تطبيق. لا يقرأ شيئاً" : "Opens accessibility settings to switch Sidra on, so the phone can move, press and go back inside any app. It reads nothing", false, false, () -> {
1219  row(R.drawable.ic_globe, ar ? "العنوان" : "Address", PhoneService.address().replace("http://", ""), ar ? "افتح هذا العنوان في متصفح الهاتف (نفس شبكة الواي فاي)" : "Open this address in the phone's browser (same Wi-Fi)", false, false, () -> { });
1221  row(R.drawable.ic_lock,layoutLabel,PhoneService.layoutOpen(this)?(ar?"مفتوح":"Open"):(ar?"مقفول":"Locked"),
1229  row(R.drawable.ic_lock, al, open > 0 ? L.digits(this, ar ? "مسموح " + open + " د" : "Open " + open + " min") : (ar ? "مقفول" : "Locked"),
1235  row(R.drawable.ic_lock, ar ? "رمز الاقتران" : "Pairing code", L.digits(this, PhoneService.code), ar ? "اكتبه مرة واحدة في الهاتف" : "Type it once on the phone", false, false, () -> { });
1237  row(R.drawable.ic_book, ar ? "جسر سِدرة" : "Sidra bridge", "", ar ? "رمز تصوّره بالموبايل تكمّل عليه الأذكار" : "A code for the phone's camera: carry the adhkar on there", true, false, () -> startActivity(new android.content.Intent(this, BridgeActivity.class).putExtra("what", "adhkar")));
1238  row(R.drawable.ic_globe, ar ? "واي فاي الضيوف" : "Guest Wi-Fi", Prefs.get(this, "guest_wifi_name", ""), ar ? "رمز على الشاشة يتصل بيه موبايل الضيف بشبكة الضيوف" : "A code on screen that joins a guest's phone to the guest network", true, false, () -> startActivity(new android.content.Intent(this, GuestWifiActivity.class)));
1239  row(R.drawable.ic_bell, ar ? "رسائل البيت" : "House messages", "", ar ? "رسائل قصيرة من موبايلات البيت المسموح لها" : "Short messages from the phones you allow", true, false, () -> go(MSGS));
1241  row(R.drawable.ic_phone, sl, Send.on(this) ? (ar ? "مفعّل" : "On") : (ar ? "متوقف" : "Off"), ar ? "من صفحة الموبايل تبعت رابط أو كلمة بحث (تتفتح في YouTube). التلفزيون بيسأل دايماً قبل الفتح" : "Send a link or words (searched on YouTube) from the phone page. The TV always asks before opening", false, false, () -> {
1242  Prefs.put(this, "send", Send.on(this) ? "0" : "1");
1248  row(R.drawable.ic_bin, off, armed ? (ar ? "اضغط ثانية للتأكيد" : "Press again") : "", ar ? "كل موبايل اتربط قبل كده لازم يكتب الرمز من جديد" : "Every phone paired before must type the code again", false, armed, () -> {
1257  first = row(R.drawable.ic_h_photos, ar ? "معاينة" : "Preview", "", ar ? "شاهد شاشة التوقف الآن بصوتها" : "See the screen saver now, with its sound", false, false, () -> startActivity(new Intent(this, SaverPreview.class)));
1258  row(R.drawable.ic_h_gear2, ar ? "تفعيلها كشاشة توقف للتلفزيون" : "Use as the TV's screen saver", "", ar ? "يفتح إعدادات شاشة التوقف في النظام لاختيار سِدرة" : "Opens the system screen saver settings so you can pick Sidra", false, false, () -> {
1259  try { startActivity(new Intent(Settings.ACTION_DREAM_SETTINGS)); } catch (RuntimeException e) { try { startActivity(new Intent(Settings.ACTION_DISPLAY_SETTINGS)); } catch (RuntimeException ignored) { } }
1263  final int f0 = Prefs.get(this, "saver_clock", "digital").equals("analog") ? 1 : 0;
1264  row(R.drawable.ic_clock, face, faces[f0], ar ? "الساعة اللي في نص شاشة التوقف" : "The clock in the middle of the screen saver", true, false,
1265  () -> pick(face, faces, f0, i -> Prefs.put(this, "saver_clock", i == 1 ? "analog" : "digital")));
1268  Prefs.number(this, "saver_clock_size", 80, 50, 140), 50, 140, 10, v -> Prefs.put(this, "saver_clock_size", "" + v));
1273  final int at = Math.max(0, java.util.Arrays.asList(keys).indexOf(Prefs.get(this, "saver_layout", "")));
1274  row(R.drawable.ic_h_layout, pl, places[at], ar ? "تلقائي: الساعة الكبيرة والآية جنب بعض، والصغيرة فوق الآية" : "Automatic: a large dial and the verse side by side, a small one above it", true, false,
1275  () -> pick(pl, places, at, i -> Prefs.put(this, "saver_layout", keys[i])));
1279  final int pureNow = Prefs.number(this, "pure_after", 0, 0, 10);
1280  row(R.drawable.ic_h_home, pa, SaverSettings.label(ar, pureNow), ar ? "تختفي الرئيسية بهدوء وتبقى الخلفية، وأول ضغطة ترجّعها من غير ما تفتح شيء" : "The home fades away and only the picture stays; the first press brings it back without opening anything", true, false, () -> {
1284  pick(pa, nm, cu, i -> Prefs.put(this, "pure_after", String.valueOf(pv[i])));
1288  final boolean keep = Prefs.get(this, "pure_keep", "1").equals("1");
1289  row(R.drawable.ic_clock, pk, keep ? (ar ? "تبقى ظاهرة" : "Stays") : (ar ? "تختفي" : "Hidden"), ar ? "الساعة والتاريخ يبقوا على الخلفية أو يختفوا معاها" : "Keep the time and date on the picture, or hide them too", true, false, () ->
1290  pick(pk, new String[] {ar ? "تبقى ظاهرة" : "Stays", ar ? "تختفي" : "Hidden"}, keep ? 0 : 1, i -> Prefs.put(this, "pure_keep", i == 0 ? "1" : "0")));
1293  row(R.drawable.ic_h_gear2, af, SaverSettings.label(ar, SaverSettings.afterMins(this)), ar ? "تبدأ من الشاشة الرئيسية بعد هذه المدة بلا لمس" : "Starts from the home after this long untouched", true, false, () -> {
1298  pick(af, nm, cu, i -> Prefs.put(this, "saver_after", String.valueOf(aa[i])));
1301  row(R.drawable.ic_h_gear2, rn, SaverSettings.runLabel(ar, SaverSettings.runMins(this)), ar ? "بعدها تنتهي وتُترك الشاشة للنوم العادي. «دائم» تبقى ما دامت شاشة التوقف ظاهرة" : "Then it ends and the TV is left to sleep as usual. Always keeps it on for as long as it shows", true, false, () -> {
1306  pick(rn, nm, cu, i -> Prefs.put(this, "saver_run", String.valueOf(rr[i])));
1309  final boolean moving = !"off".equals(Prefs.get(this, "saver_zoom", "on"));
1310  row(R.drawable.ic_h_photos, zl, moving ? (ar ? "تقريب بطيء" : "Slow zoom") : (ar ? "ثابتة" : "Still"), ar ? "الصورة تقترب ببطء شديد ثم تعود" : "The photo comes closer very slowly, then goes back", true, false, () ->
1311  pick(zl, new String[] {ar ? "تقريب بطيء" : "Slow zoom", ar ? "ثابتة" : "Still"}, moving ? 0 : 1, i -> Prefs.put(this, "saver_zoom", i == 0 ? "on" : "off")));
1312  row(R.drawable.ic_bell, ar ? "الصوت" : "Sound", SaverSound.modeName(this, SaverSound.mode(this)), ar ? "يتغيّر من قسم «الأصوات»" : "Changed under Sounds", true, false,
1316  String cur = Prefs.get(this, "saver_reciter", "");
1319  View c = row(R.drawable.ic_h_person2, r.name, "", ar ? "اضغط لاختيار هذا القارئ" : "Select this reciter", false, sel, () -> {
1320  Prefs.put(this, "saver_reciter", QuranLib.PREFIX + r.id);
1327  String cur = Prefs.get(this, "saver_station", "");
1329  View c = row(R.drawable.ic_h_globe2, st.name, "", ar ? "اضغط لاختيار هذه الإذاعة" : "Select this station", false, st.name.equals(cur), () -> { Prefs.put(this, "saver_station", st.name); toSection(); });
1336  first = row(R.drawable.ic_h_home, fl, names[java.util.Arrays.asList(Modes.AUTO, Modes.ON, Modes.OFF).indexOf(Modes.state(this, "friday"))], ar ? "تحية الجمعة، «الجمعة» بدل الظهر، آيات من سورة الكهف، والصلاة على النبي. تلقائي = يوم الجمعة فقط" : "Friday greeting, Jumu'ah in place of Dhuhr, Al-Kahf verses and salawat. Automatic = on Fridays only", true, false, () -> {
1338  pick(fl, names, st.indexOf(Modes.state(this, "friday")), i -> { Prefs.put(this, "mode_friday", st.get(i)); Prefs.bump(this); PrayerAlarm.schedule(this); });
1340  row(R.drawable.ic_moon, rl, names[java.util.Arrays.asList(Modes.AUTO, Modes.ON, Modes.OFF).indexOf(Modes.state(this, "ramadan"))], ar ? "عدّاد الإفطار والإمساك، تحية رمضان، أدعية الإفطار وليلة القدر. تلقائي = في شهر رمضان فقط" : "Iftar and imsak countdown, Ramadan greeting, iftar and Laylat al-Qadr duas. Automatic = in the month of Ramadan only", true, false, () -> {
1342  pick(rl, names, st.indexOf(Modes.state(this, "ramadan")), i -> { Prefs.put(this, "mode_ramadan", st.get(i)); Prefs.bump(this); PrayerAlarm.schedule(this); });
1346  row(R.drawable.ic_bell, sl, Modes.suhoorAlert(this) ? (ar ? "مفعّل" : "On") : (ar ? "متوقف" : "Off"), ar ? "إشعار قبل الفجر بنصف ساعة في رمضان. يتبع تنبيه الصلاة والفجر" : "A banner 30 minutes before Fajr in Ramadan. Follows the prayer reminder and Fajr", false, false, () -> {
1347  Prefs.put(this, "suhoor_alert", Modes.suhoorAlert(this) ? "0" : "1");
1351  row(R.drawable.ic_h_photos, ar ? "معاينة تنبيه السحور" : "Preview the suhoor reminder", "", ar ? "اعرض الإشعار الآن" : "Show the notice now", false, false, () -> previewPrayer(5, PrayerAlarm.ADHAN));
1355  first = row(R.drawable.ic_lock, ar ? "تعيين رمز" : "Set a PIN", "", ar ? "رمز من ٤ أرقام. بعده تقفل التطبيقات والإعدادات" : "A 4-digit PIN. Then you can lock apps and the settings", false, false, () -> Guard.create(this, pin -> { Guard.setPin(this, pin); proven = true; render(null); }));
1357  first = row(R.drawable.ic_shapes, ar ? "التطبيقات المقفلة" : "Locked apps", L.digits(this, String.valueOf(Guard.locked(this).size())), ar ? "اختر التطبيقات التي تطلب الرمز قبل فتحها" : "Choose the apps that ask for the PIN", true, false, () -> go(LOCKED));
1358  row(R.drawable.ic_h_person2, ar ? "صلاحيات المستخدمين" : "What each profile may do", L.digits(this, String.valueOf(Prefs.profiles(this).size() - 1)), ar ? "لكل ملف: ما يفتحه، وما يُطلب له الرمز، وما لا يظهر له" : "For each profile: what it may open, what asks for the PIN and what it never sees", true, false, () -> go(PERMS));
1359  row(R.drawable.ic_lock, ar ? "تغيير الرمز" : "Change the PIN", "", ar ? "اكتب الرمز الحالي ثم الجديد" : "Type the current PIN, then the new one", false, false, () -> Guard.ask(this, () -> Guard.create(this, pin -> { Guard.setPin(this, pin); render(null); })));
1360  row(R.drawable.ic_bin, ar ? "إيقاف الرقابة" : "Turn off", "", ar ? "يمسح الرمز ويفتح كل التطبيقات" : "Removes the PIN and unlocks every app", false, false, () -> Guard.ask(this, () -> { Guard.clear(this); render(null); }));
1366  View c = row(R.drawable.ic_lock, ap.label, lk ? (ar ? "مقفل" : "Locked") : "", ar ? "اضغط للقفل أو الفتح" : "Select to lock or unlock", false, lk, () -> {
1374  List<String> names = Prefs.profiles(this);
1378  View c = row(R.drawable.ic_person, names.get(i), n == 0 ? "" : L.digits(this, String.valueOf(n)), ar ? "الملف الأول «" + names.get(0) + "» هو المدير وله كل شيء" : "The first profile, " + names.get(0) + ", is the manager and may do everything", true, false, () -> { permWho = who; go(PERMUSER); });
1381  if (names.size() < Prefs.FACES.length) {
1382  View c = row(R.drawable.ic_plus, ar ? "إضافة ملف (للأطفال مثلاً)" : "Add a profile (for a child, say)", "", ar ? "ملف جديد تحدد له صلاحياته" : "A new profile, with the limits you choose", false, false, () -> { int cur = Prefs.profile(this); Prefs.addProfile(this); permWho = Prefs.profile(this); Prefs.setProfile(this, cur); go(PERMUSER); });
1386  title.setText(Prefs.profiles(this).get(permWho));
1390  first = row(R.drawable.ic_shapes, a, n == 0 ? (ar ? "كلها مفتوحة" : "All free") : L.digits(this, String.valueOf(n)), ar ? "لكل تطبيق: مسموح، أو برمز، أو مخفي" : "Each app: allowed, behind the PIN, or hidden", true, false, () -> go(PERMAPPS));
1391  row(R.drawable.ic_h_gear2, s, Guard.settingsOpen(this, permWho) ? free : pin, ar ? "هل يفتح الإعدادات بلا رمز؟" : "Can it open the settings without the PIN?", false, false, () -> { Guard.setSettingsOpen(this, permWho, !Guard.settingsOpen(this, permWho)); render(s); });
1392  row(R.drawable.ic_h_layout, e, Guard.mayEdit(this, permWho) ? free : pin, ar ? "الضغط المطوّل: النقل والإخفاء وإلغاء التثبيت" : "Holding OK: moving, hiding and uninstalling", false, false, () -> { Guard.setMayEdit(this, permWho, !Guard.mayEdit(this, permWho)); render(e); });
1393  row(R.drawable.ic_lock, in, Guard.entryLocked(this, permWho) ? pin : free, ar ? "هل يُطلب الرمز عند التبديل إلى هذا الملف؟" : "Ask for the PIN when switching to this profile?", false, false, () -> { Guard.setEntryLocked(this, permWho, !Guard.entryLocked(this, permWho)); render(in); });
1400  View c = row(now == Guard.GONE ? R.drawable.ic_h_hide : now == Guard.ASK_PIN ? R.drawable.ic_lock : R.drawable.ic_check, ap.label, states[now], ar ? "اضغط للتبديل: مسموح، برمز، مخفي" : "Press to change: allowed, PIN, hidden", false, now != Guard.FREE, () -> {
1402  Prefs.bump(this);
1410  View c = row(R.drawable.ic_h_globe2, st.name, "", ar ? "اضغط للاستماع المباشر" : "Select to listen live", false, st.name.equals(QuranPlayer.station), () -> {
1420  first = row(R.drawable.ic_h_person2, lbl, "", ar ? "القرآن يُبثّ من الإنترنت" : "The Quran streams from the internet", false, false, () -> { });
1427  if (rs.isEmpty()) { f = row(R.drawable.ic_h_person2, ar ? "تعذّر التحميل" : "Could not load", "", ar ? "تحقق من الإنترنت ثم أعد المحاولة" : "Check the internet and try again", false, false, () -> go(RECITER)); }
1428  String cur = Prefs.get(this, "reciter_id", "");
1431  View c = row(R.drawable.ic_h_person2, r.name, "", ar ? "اضغط لاختيار هذا القارئ" : "Select this reciter", false, sel, () -> {
1432  Prefs.put(this, "reciter_id", r.id);
1433  Prefs.put(this, "reciter_name", r.name);
1434  Prefs.put(this, "reciter_server", r.server);
1445  int cur = Integer.parseInt(Prefs.get(this, "surah", "1"));
1448  View c = row(R.drawable.ic_book, L.digits(this, n + ".  ") + names[i], "", ar ? "اضغط لتشغيل هذه السورة" : "Select to play this surah", false, n == cur, () -> {
1449  if (Prefs.get(this, "reciter_server", "").isEmpty()) { android.widget.Toast.makeText(this, ar ? "اختر قارئاً أولاً" : "Choose a reciter first", android.widget.Toast.LENGTH_SHORT).show(); return; }
1450  Prefs.put(this, "surah", String.valueOf(n));
1462  row(R.drawable.ic_bell, ar ? "تفعيل التنبيه" : "Reminder", PrayerAlarm.enabled(this) ? on : off, ar ? "متوقف = لا خدمة ولا استهلاك. مفعّل = منبّه واحد فقط للصلاة القادمة" : "Off = nothing runs. On = a single alarm for the next prayer", false, false, () -> {
1463  Prefs.put(this, "alert_on", PrayerAlarm.enabled(this) ? "0" : "1");
1466  try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()))); } catch (RuntimeException ignored) { }
1471  row(R.drawable.ic_h_gear2, ar ? "السماح بالظهور فوق التطبيقات" : "Allow display over apps", off, ar ? "مطلوب كي يظهر الإشعار فوق أي تطبيق يعمل" : "Needed so the banner can show over any running app", true, false, () -> {
1472  try { startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, android.net.Uri.parse("package:" + getPackageName()))); } catch (RuntimeException ignored) { }
1477  row(R.drawable.ic_image, styleLabel, styles[PrayerAlarm.fullScreen(this) ? 1 : 0], ar ? "الشاشة الكاملة: مسجد في الخلفية والأذان كاملاً، وتوقف ما يعمل حتى تغلقها" : "The whole screen: a mosque behind and the full adhan; it pauses what is playing until you close it", true, false, () -> {
1478  pick(styleLabel, styles, PrayerAlarm.fullScreen(this) ? 1 : 0, i -> Prefs.put(this, "alert_style", i == 1 ? "full" : "banner"));
1482  row(R.drawable.ic_image, clear, how[Glass.noticeClarity(this)], ar ? "لكل الإشعارات: الصلاة والأذكار والرسائل والروابط" : "For every notice: prayer, dhikr, messages and links", true, false,
1483  () -> pick(clear, how, Glass.noticeClarity(this), k -> Prefs.put(this, "notice_glass", String.valueOf(k))));
1485  row(R.drawable.ic_sun, shine, "", ar ? "لكل الإشعارات" : "For every notice", false, Glass.noticeLight(this), () -> { Prefs.put(this, "notice_light", Glass.noticeLight(this) ? "0" : "1"); render(shine); });
1488  if (banners) row(R.drawable.ic_h_layout, secLabel, L.digits(this, PrayerAlarm.seconds(this) + (ar ? " ثانية" : " s")), ar ? "كم ثانية يبقى الإشعار. لو الصوت أطول، يفضل لحد ما يخلص" : "How long the banner stays; it waits for its sound to end", true, false, () -> {
1493  pick(secLabel, nm, cu, i -> Prefs.put(this, "alert_secs", String.valueOf(opts[i])));
1497  row(R.drawable.ic_image, mdl, Media.names(ar)[am], ar ? "للأذان والتذكيرين. بعض التطبيقات مش بتقف لما يتطلب منها" : "For the adhan and both reminders. Not every app pauses when asked", true, false,
1498  () -> pick(mdl, Media.names(ar), am, i -> Prefs.put(this, "alert_media", Media.KEYS[i])));
1502  row(R.drawable.ic_bell, sndLabel, modes[PrayerAlarm.soundMode(this)], ar ? "إن كان هناك شيء يعمل أصلاً يظهر الإشعار بلا صوت. الأذان داخل التطبيق بلا إنترنت" : "If something is already playing the banner comes without sound. The adhan is inside the app, no internet needed", true, false, () -> {
1503  pick(sndLabel, modes, PrayerAlarm.soundMode(this), i -> Prefs.put(this, "alert_sound", String.valueOf(i)));
1506  row(R.drawable.ic_h_person2, vLabel, (ar ? PrayerAlarm.VOICES_AR : PrayerAlarm.VOICES_EN)[PrayerAlarm.voice(this)], ar ? "الأذان محفوظ داخل التطبيق. الفجر له تسجيله الخاص" : "Kept inside the app. Fajr has its own recording", true, false, () -> {
1507  pick(vLabel, ar ? PrayerAlarm.VOICES_AR : PrayerAlarm.VOICES_EN, PrayerAlarm.voice(this), i -> Prefs.put(this, "adhan_voice", String.valueOf(i)));
1511  row(R.drawable.ic_volume, rvLabel, reminders[PrayerAlarm.jazi(this) ? 0 : 1], ar ? "يستخدم لما طول الأذان يكون قصير" : "Used when the adhan length is short", true, false, () -> {
1512  pick(rvLabel, reminders, PrayerAlarm.jazi(this) ? 0 : 1, i -> Prefs.put(this, "reminder_voice", i == 0 ? "jazi" : "short"));
1515  row(R.drawable.ic_clock, lenLabel, PrayerAlarm.shortAdhan(this) ? (ar ? "قصير (تذكير)" : "Short (reminder)") : (ar ? "كامل" : "Full"), ar ? "كامل: الأذان بصوت المؤذن المختار. قصير: تسجيل تذكير مدته نحو ٢٠ ثانية" : "Full: the adhan in the chosen voice. Short: a reminder recording of about 20 seconds", true, false, () -> {
1516  pick(lenLabel, new String[] {ar ? "كامل" : "Full", ar ? "قصير (تذكير)" : "Short (reminder)"}, PrayerAlarm.shortAdhan(this) ? 1 : 0, i -> Prefs.put(this, "adhan_len", i == 1 ? "short" : "full"));
1523  row(R.drawable.ic_bell, en, active ? on : off, pre ? (ar ? "إشعار قبل دخول الوقت" : "A banner before the time") : (ar ? "إشعار عند وقت الإقامة" : "A banner when the iqama is due"), false, false, () -> {
1524  Prefs.put(this, key, active ? "0" : pre ? "10" : "1");
1530  final int now = pre ? PrayerAlarm.preMinutes(this) : Integer.parseInt(Prefs.get(this, "alert_iqama_min", "0"));
1538  if (active) row(R.drawable.ic_clock, when, !pre && now == 0 ? (ar ? "المعتاد" : "Usual") : whens[wat], "", true, false,
1539  () -> pick(when, whens, wat, i -> { Prefs.put(this, pre ? "alert_pre" : "alert_iqama_min", String.valueOf(mins[i])); PrayerAlarm.schedule(this); }));
1544  if (active) row(R.drawable.ic_volume, snd, sounds[sat], "", true, false, () -> pick(snd, sounds, sat, i -> Prefs.put(this, key + "_sound", keys[i])));
1551  if (active) row(R.drawable.ic_h_layout, dur, nm[cat], ar ? "لو الصوت أطول، يفضل لحد ما يخلص" : "It waits for its sound to end", true, false, () -> pick(dur, nm, cat, i -> Prefs.put(this, key + "_secs", String.valueOf(opts[i]))));
1552  if (active) row(R.drawable.ic_h_photos, ar ? "معاينة" : "Preview", "", "", false, false, () -> previewPrayer(1, kind));
1557  row(R.drawable.ic_h_pin2, nm, PrayerAlarm.prayerOn(this, i) ? on : off, ar ? "تنبيه عند دخول وقت هذه الصلاة" : "Remind at the time of this prayer", false, false, () -> {
1558  Prefs.put(this, PrayerAlarm.KEYS[k], PrayerAlarm.prayerOn(this, k) ? "0" : "1");
1564  row(R.drawable.ic_bell, ar ? "التنبيه" : "Notice", PrayerAlarm.enabled(this) ? on : off, ar ? "التفعيل وشكل التنبيه عند الأذان" : "On or off, and its look at the adhan", true, false, () -> go("alertgen"));
1565  row(R.drawable.ic_volume, ar ? "الصوت" : "Sound", "", ar ? "صوت الأذان والمؤذن" : "The adhan and the muezzin", true, false, () -> go("alertsnd"));
1566  row(R.drawable.ic_clock, ar ? "تذكير قبل الأذان" : "Before the adhan", PrayerAlarm.preMinutes(this) > 0 ? on : off, ar ? "تفعيله وموعده وصوته ومدته" : "Its switch, time, sound and length", true, false, () -> go("alertpre"));
1567  row(R.drawable.ic_clock, ar ? "تذكير الإقامة" : "Iqama reminder", PrayerAlarm.iqamaAlert(this) ? on : off, ar ? "تفعيله وموعده وصوته ومدته" : "Its switch, time, sound and length", true, false, () -> go("alertiq"));
1568  row(R.drawable.ic_bell, ar ? "جرّب الأذان" : "Try the adhan", "", ar ? "بعد نصف دقيقة بالمنبّه الحقيقي. افتح أي فيديو وانتظر" : "In half a minute, by the real alarm. Open a video and wait", false, false, () -> {
1574  row(R.drawable.ic_h_pin2, ar ? "الصلوات الخمس" : "The five prayers", "", ar ? "اختر الصلوات التي تنبّهك" : "Which prayers remind you", true, false, () -> go("alertfive"));
1581  row(R.drawable.ic_h_photos, view, "", ar ? "شاهد التنبيه كما سيظهر" : "See a notice as it will look", true, false,
1582  () -> pick(view, names.toArray(new String[0]), -1, k -> previewPrayer(1, kinds.get(k))));
1587  boolean found = Place.custom(this) && !Prefs.get(this, "city_en", "").isEmpty(), typed = Place.custom(this) && !found;
1590  first = row(R.drawable.ic_h_pin2, ar ? "اختر البلد" : "Choose the country", Place.name(this),
1592  row(R.drawable.ic_h_pin2, ar ? "ابحث بالاسم" : "Search by name", "", ar ? "اكتب اسم المدينة بالعربي أو الإنجليزي" : "Type the city's name in Arabic or English", true, false, this::searchCity);
1594  first = row(R.drawable.ic_h_pin2, ar ? "تنزيل مدن العالم" : "Download the world's cities", fetching ? (ar ? "جارٍ التنزيل" : "Downloading") : (ar ? "أقل من ١ ميجا" : "Under 1 MB"),
1597  row(R.drawable.ic_h_pin2, ar ? "موقع بالإحداثيات" : "My own coordinates", typed ? Prefs.get(this, "lat", "") + " , " + Prefs.get(this, "lng", "") : "",
1601  View c = row(R.drawable.ic_h_pin2, ar ? k.ar : k.en, ar ? k.en : k.ar, ar ? "اضغط لاختيار المدينة" : "Select to use this city", false, i == cur, () -> {
1602  Prefs.put(this, "city", k.id);
1603  Prefs.bump(this);
1612  View c = row(R.drawable.ic_h_pin2, Cities.country(cc, ar), "", ar ? "محافظاته ومناطقه" : "Its governorates and regions", true, false, () -> openRegions(cc));
1618  View c = row(R.drawable.ic_h_pin2, ar ? g.ar : g.en, "", ar ? "مدنها" : "Its cities", true, false, () -> { pickRegion = g; openTowns(g.code); });
1624  View c = row(R.drawable.ic_h_pin2, ar ? k.ar : k.en, "", ar ? "اضغط لاختيار المدينة" : "Select to use this city", false, false, () -> useCity(k));
1629  first = row(R.drawable.ic_h_pin2, ar ? "بحث جديد" : "Search again", cityTyped,
1634  View c = row(R.drawable.ic_h_pin2, ar ? k.ar : k.en, Cities.country(k.cc, ar), ar ? "اضغط لاختيار المدينة" : "Select to use this city", false, false, () -> useCity(k));
1639  first = row(R.drawable.ic_bell, ar ? "تلقائي" : "Automatic", (ar ? Place.METHODS[Place.city(this).method].ar : Place.METHODS[Place.city(this).method].en), ar ? "الطريقة المتبعة في مدينتك" : "The method your city's authorities use", false, Place.autoMethod(this), () -> {
1640  Prefs.put(this, "method", "auto");
1641  Prefs.bump(this);
1649  View c = row(R.drawable.ic_bell, ar ? m.ar : m.en, "", m.note, false, sel, () -> {
1650  Prefs.put(this, "method", String.valueOf(idx));
1651  Prefs.bump(this);
1659  first = row(ar ? R.drawable.logo_card_ar : R.drawable.logo_card_en, ar ? "سِدرة" : "Sidra", BuildConfig.VERSION_NAME, ar ? "تطبيق أصلي بلا ودجات" : "A native launcher with no widgets", false, false, () -> { });
1660  row(R.drawable.ic_person, ar ? "المطوّر" : "Developer", ar ? "طارق صادق" : "Tarek Sadek", ar ? "صُنع بكل حب بواسطة طارق صادق" : "Made with love by Tarek Sadek", true, false, () -> startActivity(new Intent(this, DevActivity.class)));
1661  row(R.drawable.ic_h_info2, ar ? "المصادر والتراخيص" : "Sources and licences", "", ar ? "من أين جاء كل شيء، وبأي رخصة" : "Where everything comes from, and under what licence", true, false, () -> go(CREDITS));
1662  row(R.drawable.ic_book, ar ? "الخطوط" : "Fonts", "Sidra Pro · KFGQPC", ar ? "سدرة برو وخط المصحف العثماني (حفص)" : "Sidra Pro and the Uthmanic Hafs Quran font", false, false, () -> { });
1663  row(R.drawable.ic_shapes, ar ? "مبني على" : "Built on", "APL Launcher", ar ? "تصميم APL Launcher (MIT، Knikt)" : "Design from APL Launcher (MIT, Knikt)", false, false, () -> { });
1664  row(R.drawable.ic_image, ar ? "الخلفية" : "Background", "designed by Freepik", ar ? "خلفية شاشة الترحيب" : "The welcome screen's background", false, false, () -> { });
1672  Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
1682  startActivityForResult(rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME), 77);
1686  try { startActivity(new Intent(Settings.ACTION_HOME_SETTINGS)); } catch (RuntimeException e) {
1703  row(R.drawable.ic_refresh, label, armed ? (ar ? "اضغط ثانية للتأكيد" : "Press again") : value, ar ? "تحل محل كل الإعدادات الحالية و«صوري»" : "Replaces all current settings and My photos", false, armed, () -> {
1722  Prefs.bump(this);
1773  Prefs.put(this, "lat", "" + k.lat);
1774  Prefs.put(this, "lng", "" + k.lng);
1775  Prefs.put(this, "city_ar", k.ar);
1776  Prefs.put(this, "city_en", k.en);
1777  Prefs.put(this, "city_cc", k.cc);
1778  Prefs.put(this, "city_zone", k.zone);
1779  Prefs.put(this, "city", "custom");
1795  String[] now = Place.custom(this) ? new String[] {Prefs.get(this, "lat", ""), Prefs.get(this, "lng", "")} : new String[] {"", ""};
1800  Prefs.put(this, "lat", "" + lat);
1801  Prefs.put(this, "lng", "" + lng);
1802  for (String k : new String[] {"city_ar", "city_en", "city_cc", "city_zone"}) Prefs.put(this, k, "");
1803  Prefs.put(this, "city", "custom");
1832  View r = row(R.drawable.ic_h_info2, name, value, ar ? "صوّر الصفحة دي لو بتبلّغ عن مشكلة" : "Take a picture of this page when reporting a problem", false, false, () -> { });
1846  View r = row(R.drawable.ic_book, h[ar ? 0 : 1], "", h[ar ? 2 : 3], false, false, () -> { });
1872  View r = row(has ? R.drawable.ic_check : R.drawable.ic_lock, name, has ? (ar ? "مسموح" : "Granted") : (ar ? "ناقص" : "Missing"), about, true, false, () -> {
1873  try { startActivity(open); }
1880  TextSheet.ask(this, ar ? "اسم الملف" : "Profile name", new String[] {""}, new String[] {Prefs.profiles(this).get(who)}, false, 24,
1881  typed -> { Prefs.renameProfile(this, who, typed[0]); render(null); });
1892  row(icon, label, names[st.indexOf(Modes.state(this, which))], about, true, false, () ->
1893  pick(label, names, st.indexOf(Modes.state(this, which)), i -> { Prefs.put(this, "mode_" + which, st.get(i)); Prefs.bump(this); }));
1898  return row(R.drawable.ic_book, ar ? "ابدأ ختمة" : "Start a khatma", "", ar ? "ختمة للبيت توزَّع أجزاؤها على أهله، أو ختمة لشخص واحد" : "A household khatma shared among the family, or one for a single person", true, false, this::newKhatma);
1907  View first = row(R.drawable.ic_check, top, L.digits(this, read + (ar ? " من ٣٠" : " of 30")), read == Khatma.JUZ ? (ar ? "تمت الختمة، تقبل الله منكم" : "The khatma is complete") : L.digits(this, when.isEmpty() ? (ar ? "الأجزاء اللي اتقرت" : "Juz read so far") : when), false, false, () -> { });
1911  View r = row(R.drawable.ic_book, name, Khatma.done(this, juz) ? (ar ? "تمت" : "Read") : "", mine ? (ar ? "اضغط علشان تأكد القراءة" : "Press to confirm it was read") : (ar ? "اضغط علشان تأكد القراءة أو تغيّر القارئ" : "Press to confirm it was read, or give it to someone else"), true, Khatma.done(this, juz), () -> {
1916  pick(L.digits(this, (ar ? "الجزء " : "Juz ") + juz), choices, -1, i -> {
1924  row(R.drawable.ic_h_person2, other, L.digits(this, Khatma.running(this, false) + (ar ? " جارية" : " running") + (Khatma.running(this, true) > 0 ? (ar ? "، " + Khatma.running(this, true) + " في الأرشيف" : ", " + Khatma.running(this, true) + " archived") : "")), ar ? "اختر ختمة تانية، أو شوف الأرشيف" : "Choose another one, or look in the archive", true, false, () -> {
1928  pick(other, labels, all.indexOf(id), i -> Khatma.select(this, all.get(i)));
1930  row(R.drawable.ic_h_person2, ar ? "ختمة جديدة" : "New khatma", "", ar ? "ختمة تانية بجانب اللي موجودة، من غير ما تتمسح" : "Another one beside these; nothing is cleared", true, false, this::newKhatma);
1931  row(R.drawable.ic_check, shelved ? (ar ? "إرجاع من الأرشيف" : "Bring back from the archive") : (ar ? "أرشفة هذه الختمة" : "Archive this khatma"), "", shelved ? (ar ? "ترجع للختمات الجارية" : "Back among the running ones") : (ar ? "تروح للأرشيف وتفضل محفوظة" : "Goes to the archive and stays saved"), false, false, () -> Khatma.archive(this, !shelved));
1934  View last = row(R.drawable.ic_bin, drop, armed ? (ar ? "اضغط ثانية للتأكيد" : "Press again") : "", ar ? "تمسح هذه الختمة وحدها، والباقي كما هو" : "Removes this one only; the others stay", false, false, () -> {
1947  pick(ar ? "نوع الختمة" : "Kind of khatma", kinds, 0, i -> {
1955  for (String[] c : all) row(R.drawable.ic_h_info2, (ar ? "\u200F" : "") + c[ar ? 0 : 1], c[ar ? 2 : 3], c[ar ? 4 : 5], false, false, () -> { });
1984  pick(ar ? "ماذا يفتح هذا الزر؟" : "What should this button open?", names, packages.indexOf(Buttons.all(this).get(scan)) + 1,
1998  public void onBackPressed() {
```

## SetupActivity.java

9 موضعًا في `SetupActivity.java`

```java
  86  @Override public void onBackPressed() { if (busy) return; finish(); }
 275  String ledger = Prefs.get(this, LEDGER, "");
 276  Prefs.put(this, LEDGER, (ledger.isEmpty() ? "" : ledger + ",") + android.text.TextUtils.join(",", off));   // so Undo brings them back
 299  String ledger = Prefs.get(this, LEDGER, "");
 302  Prefs.put(this, LEDGER, "");
 446  r.setOnClickListener(v -> {
 510  StringBuilder ledger = new StringBuilder(Prefs.get(this, LEDGER, ""));
 516  Prefs.put(this, LEDGER, ledger.toString());   // saved at once, so Undo works even if the connection drops
 576  r.setOnClickListener(v -> click.run());
```

## SidraApp.java

4 موضعًا في `SidraApp.java`

```java
  41  boolean handled=a.dispatchKeyEvent(down);
  42  handled|=a.dispatchKeyEvent(android.view.KeyEvent.changeAction(down,android.view.KeyEvent.ACTION_UP));
  60  screen.addAction(android.content.Intent.ACTION_SCREEN_ON);
  68  try { startActivity(new android.content.Intent(c, WelcomeActivity.class).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); }
```

## SidraDream.java

2 موضعًا في `SidraDream.java`

```java
   9  @Override public boolean dispatchKeyEvent(android.view.KeyEvent e) {
  10  if (!Volume.is(e.getKeyCode())) return super.dispatchKeyEvent(e);
```

## SleepActivity.java

17 موضعًا في `SleepActivity.java`

```java
  29  private static final int[] MINUTES = {15, 30, 60, 120};
  49  minutes = number(Prefs.get(this, "sleep_min", "30"));
  73  private boolean option(String key) { return !"0".equals(Prefs.get(this, key, "1")); }
  75  private boolean shutDown() { return "1".equals(Prefs.get(this, "sleep_off", "0")); }
  77  private String soundMode() { return Prefs.get(this, "sleep_sound", SaverSound.NATURE); }
 109  Prefs.put(this, "sleep_min", String.valueOf(m));
 148  Prefs.put(this, "sleep_off", shutDown() ? "0" : "1");
 159  focusable(snd, () -> { Prefs.put(this, "sleep_sound", SaverSound.next(soundMode())); paintSound.run(); });
 195  v.setOnClickListener(x -> click.run());
 214  final Runnable paint = () -> t.setText((option(key) ? "●   " : "○   ") + name);
 216  focusable(t, () -> { Prefs.put(this, key, option(key) ? "0" : "1"); paint.run(); });
 267  if (option("sleep_fade")) { sound.volume(level); QuranPlayer.volume(level); }
 269  if (option("sleep_dim")) shade.animate().alpha(now < litUntil ? 0f : (1f - level) * 0.94f).setDuration(900).start();
 282  if (option("sleep_stop")) { sound.stop(); QuranPlayer.stop(this); }
 290  public boolean onKeyDown(int k, KeyEvent e) {
 294  if (Volume.is(k)) return super.onKeyDown(k, e);
 300  return super.onKeyDown(k, e);
```

## SmartCard.java

2 موضعًا في `SmartCard.java`

```java
 134  setOnClickListener(v -> getContext().startActivity(current != null && current.go != null ? started(current.go)
 135  : new Intent(getContext(), SettingsActivity.class).putExtra("page", "cardset")));
```

## Sources.java

4 موضعًا في `Sources.java`

```java
  34  .putExtra("keyevent_keycode", 2001).putExtra("keyevent_keystate", 1);   // 2001 is their Source key, state 1 a press
  51  c.startActivity(standard().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  59  c.startActivity(new Intent(c, SettingsActivity.class).putExtra("page", "sources").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  67  c.startActivity(new Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(i.getId())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
```

## StorageActivity.java

10 موضعًا في `StorageActivity.java`

```java
  32  private static final int[] COLOURS = {0xFFFFFFFF, 0xFF7FB4FF, 0xFF5FD3C6, 0xFFB9A6FF, 0x73FFFFFF};
  51  @Override public void onBackPressed() {
  54  else super.onBackPressed();
  88  LinearLayout bar = row();
 102  LinearLayout legend = row();
 132  LinearLayout tiles = row();
 168  card.setOnClickListener(v -> {
 242  t("إزالة التطبيق", "Uninstall"), () -> open(new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + it.pkg))),
 279  startActivity(i);
 314  startActivity(i);
```

## StoryActivity.java

4 موضعًا في `StoryActivity.java`

```java
  32  final TextView listen = button(t("استمع من المصحف", "Listen in the Mushaf"), true, () -> startActivity(new Intent(this, MushafActivity.class)
  33  .putExtra("surah", surah).putExtra("from", from).putExtra("to", to).putExtra("listen", true)));
  34  LinearLayout ways = row();
  42  getIntent().putExtra("ayat", chapters != null);
```

## StudioData.java

3 موضعًا في `StudioData.java`

```java
  90  int visible=Prefs.number(ctx,"photo_columns",3,1,5);
  91  String selection=Prefs.get(ctx,"photo_selection","");
  92  String mode=Prefs.get(ctx,"photo_rotation","slide");
```

## StudioLayout.java

5 موضعًا في `StudioLayout.java`

```java
   9  static final int[] MAX = {3,2,2,2,2,2,2,2,2,2,2};
  14  List<Integer> row(int id) { return second.contains(id) ? second : first; }
  30  if (used(row(id))+delta>SLOTS) {
  32  for (int i:row(id)) if (i!=id&&span[i]>1) { other=i; break; }
  40  List<Integer> r=row(id);
```

## StudioPlayer.java

2 موضعًا في `StudioPlayer.java`

```java
 106  if(e.getAction()==KeyEvent.ACTION_DOWN)line.onKeyDown(k,e);
 107  else if(e.getAction()==KeyEvent.ACTION_UP)line.onKeyUp(k,e);
```

## TafsirPanel.java

4 موضعًا في `TafsirPanel.java`

```java
  21  private static final String[] TABS = {"الميسر", "المختصر", "معاني الكلمات"};
  40  which = "1".equals(Prefs.get(c, "mushaf_tafsir", "0")) ? 1 : 0;
 123  if (which != Tafsir.WORDS) Prefs.put(getContext(), "mushaf_tafsir", String.valueOf(which));
 130  which = "1".equals(Prefs.get(getContext(), "mushaf_tafsir", "0")) ? 1 : 0;
```

## TextSheet.java

2 موضعًا في `TextSheet.java`

```java
 106  b.setOnClickListener(v -> { active = which; fresh = true; paint(); });
 193  k.setOnClickListener(v -> press.run());
```

## Updater.java

2 موضعًا في `Updater.java`

```java
  94  c.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.getPackageName())).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
 173  if (go != null) c.startActivity(go.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
```

## WelcomeActivity.java

15 موضعًا في `WelcomeActivity.java`

```java
  58  try { int v = Integer.parseInt(Prefs.get(c, "welcome_secs", "3")); return v == 2 || v == 5 ? v : 3; }
  62  static boolean yes(Context c, String key) { return !Prefs.get(c, key, "1").equals("0"); }
  67  String s = Prefs.get(c, (line == 1 ? "welcome_" : "welcome2_") + (ar ? "ar" : "en"), "");
  74  "welcome_pos_logo", "welcome_pos_one", "welcome_pos_two"}) Prefs.put(c, k, "");
  80  if (!Prefs.get(c, "welcome_on", "1").equals("1")) return false;
  82  String seen = Prefs.get(c, "welcome_boot", "");
  84  Prefs.put(c, "welcome_boot", String.valueOf(boot));
 121  String[] p = Prefs.get(this, key, "").split(",");
 140  Prefs.put(this, places.get(held), at[0] + "," + at[1]);
 293  public boolean onKeyDown(int key, KeyEvent e) {
 297  return super.onKeyDown(key, e);
 306  else return super.onKeyDown(key, e);
 310  return super.onKeyDown(key, e);
 393  box.setOnClickListener(v -> browse(dir));
 425  box.setOnClickListener(v -> {
```

## الأنشطة والخدمات والتكامل مع أندرويد

```xml
11: <uses-permission android:name="android.permission.INTERNET" />
12: <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />
13: <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
15: <uses-permission android:name="android.permission.ACCESS_WIFI_STATE" />
16: <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
17: <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
19: <uses-permission android:name="android.permission.READ_MEDIA_IMAGES" />
20: <uses-permission android:name="android.permission.READ_MEDIA_VIDEO" />
21: <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" android:maxSdkVersion="32" />
22: <uses-permission android:name="android.permission.REQUEST_DELETE_PACKAGES" />
23: <uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="29" />
25: <uses-permission android:name="android.permission.MANAGE_EXTERNAL_STORAGE" />
26: <uses-permission android:name="android.permission.QUERY_ALL_PACKAGES" />
28: <uses-permission android:name="android.permission.KILL_BACKGROUND_PROCESSES" />
31: <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
33: <uses-permission android:name="android.permission.WRITE_SECURE_SETTINGS" />
34: <uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" android:maxSdkVersion="32" />
36: <uses-permission android:name="android.permission.USE_EXACT_ALARM" />
37: <uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />
38: <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
39: <uses-permission android:name="android.permission.FOREGROUND_SERVICE_SPECIAL_USE" />
40: <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />
41: <uses-permission android:name="android.permission.WAKE_LOCK" />
53: <activity
61: <action android:name="android.intent.action.MAIN" />
69: <activity
74: <activity
80: <service android:name=".Keeper" android:exported="true" android:label="@string/app_name"
82: <intent-filter><action android:name="android.service.notification.NotificationListenerService" /></intent-filter>
84: <receiver android:name=".PrayerReceiver" android:exported="false">
86: <action android:name="com.sidra.tv.PRAYER" />
87: <action android:name="android.intent.action.BOOT_COMPLETED" />
88: <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
89: <action android:name="android.intent.action.TIME_SET" />
90: <action android:name="android.intent.action.TIMEZONE_CHANGED" />
94: <receiver android:name=".Routines" android:exported="false">
96: <action android:name="android.intent.action.BOOT_COMPLETED" />
97: <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
98: <action android:name="android.intent.action.TIME_SET" />
99: <action android:name="android.intent.action.TIMEZONE_CHANGED" />
103: <receiver android:name=".DhikrReceiver" android:exported="false">
105: <action android:name="com.sidra.tv.DHIKR" />
108: <receiver android:name=".DhikrBoot" android:exported="false">
110: <action android:name="android.intent.action.BOOT_COMPLETED" />
111: <action android:name="android.intent.action.MY_PACKAGE_REPLACED" />
115: <receiver android:name=".Updater$InstallResult" android:exported="false" />
116: <activity android:name=".MushafActivity" android:exported="false" android:screenOrientation="landscape" />
117: <activity android:name=".WeatherActivity" android:exported="false" android:screenOrientation="landscape" />
118: <activity android:name=".SendActivity" android:exported="false" android:excludeFromRecents="true" android:theme="@android:style/Theme.Translucent.NoTitleBar" />
119: <activity android:name=".BridgeActivity" android:exported="false" android:screenOrientation="landscape" />
120: <receiver android:name=".MessageReceiver" android:exported="false" />
121: <activity android:name=".AtmosphereActivity" android:exported="false" android:screenOrientation="landscape" />
122: <activity android:name=".GuestWifiActivity" android:exported="false" android:screenOrientation="landscape" />
123: <activity android:name=".GatheringActivity" android:exported="false" android:screenOrientation="landscape" />
124: <activity android:name=".FixActivity" android:exported="false" android:screenOrientation="landscape" />
125: <activity android:name=".StoryActivity" android:exported="false" android:screenOrientation="landscape" />
126: <activity android:name=".MajlisActivity" android:exported="false" android:screenOrientation="landscape" />
127: <activity android:name=".LearnActivity" android:exported="false" android:screenOrientation="landscape" />
128: <activity android:name=".QuizActivity" android:exported="false" android:screenOrientation="landscape" />
129: <activity android:name=".GateActivity" android:exported="false" android:excludeFromRecents="true" android:theme="@android:style/Theme.Translucent.NoTitleBar" />
130: <activity android:name=".WelcomeActivity" android:exported="false" android:theme="@android:style/Theme.Translucent.NoTitleBar.Fullscreen" />
131: <activity android:name=".SearchActivity" android:exported="false" android:screenOrientation="landscape" />
132: <activity android:name=".DnsActivity" android:exported="false" android:screenOrientation="landscape" />
133: <activity android:name=".SetupActivity" android:exported="false" android:screenOrientation="landscape" />
134: <activity android:name=".SetActivity" android:exported="false" android:screenOrientation="landscape" android:windowSoftInputMode="stateHidden|adjustPan" />
135: <activity android:name=".GalleryActivity" android:exported="false" android:screenOrientation="landscape" />
136: <activity android:name=".MixerActivity" android:exported="false" android:screenOrientation="landscape" />
137: <activity android:name=".PhotosActivity" android:exported="false" android:screenOrientation="landscape" />
138: <activity android:name=".SleepActivity" android:exported="false" android:screenOrientation="landscape" />
139: <activity android:name=".AddonsActivity" android:exported="false" android:screenOrientation="landscape" />
140: <activity android:name=".RamadanActivity" android:exported="false" android:screenOrientation="landscape" />
141: <activity android:name=".AdhanActivity" android:exported="false" android:screenOrientation="landscape" />
142: <activity android:name=".AdhkarActivity" android:exported="false" android:screenOrientation="landscape" />
143: <activity android:name=".KidsActivity" android:exported="false" android:screenOrientation="landscape" android:configChanges="keyboard|keyboardHidden|navigation" />
144: <activity android:name=".AdhanScreen" android:exported="false" android:screenOrientation="landscape" android:excludeFromRecents="true" android:taskAffinity="com.sidra.tv.adhan" android:launchMode="singleTask" android:configChanges="keyboard|keyboardHidden|navigation|orientation|screenSize|uiMode" />
145: <activity android:name=".HusnActivity" android:exported="false" android:screenOrientation="landscape" android:configChanges="keyboard|keyboardHidden|navigation" />
146: <activity android:name=".IbtihalActivity" android:exported="false" android:screenOrientation="landscape" android:configChanges="keyboard|keyboardHidden|navigation" android:windowSoftInputMode="stateHidden|adjustPan" />
147: <activity android:name=".QuranLibActivity" android:exported="false" android:screenOrientation="landscape" android:configChanges="keyboard|keyboardHidden|navigation" android:windowSoftInputMode="stateHidden|adjustPan" />
148: <activity android:name=".StorageActivity" android:exported="false" android:screenOrientation="landscape" android:configChanges="keyboard|keyboardHidden|navigation" android:windowSoftInputMode="stateHidden|adjustPan" />
149: <activity android:name=".DevActivity" android:exported="false" android:screenOrientation="landscape" />
151: <service
158: <service
165: <service
171: <action android:name="android.accessibilityservice.AccessibilityService" />
176: <service
183: <service
188: <service
193: <service
199: <action android:name="android.service.dreams.DreamService" />
```

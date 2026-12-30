import 'dart:async';

import 'package:flutter/material.dart';

import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/app_open_container.dart';
import '../widgets/common.dart';
import '../widgets/folding_page.dart';
import '../widgets/header_button.dart';
import '../widgets/live_dot.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/sheet.dart';
import '../widgets/staggered_item.dart';
import '../widgets/success_moment.dart';
import '../widgets/toast.dart';
import '../widgets/typed_line.dart';
import 'design.dart';
import 'floating.dart';
import 'home_config.dart';
import 'prayer.dart';
import 'remote_sheets.dart';
import 'saver.dart';
import 'scenes.dart';
import 'studio/preview.dart';
import 'studio/studio.dart';
import 'welcome.dart';

/// The television's own words, in English when it sends them too.
String _said(Map? live, String ar, String en) => '${live?[english ? en : ar] ?? live?[ar] ?? ''}';

/// What the television shows and plays now, and the way to every page of it.
class HomeTab extends StatefulWidget {
  final String ip;
  final bool? online;
  final void Function(int tab) go;
  const HomeTab({super.key, required this.ip, required this.online, required this.go});
  @override
  State<HomeTab> createState() => _HomeTabState();
}

class _HomeTabState extends State<HomeTab> {
  void _design() => Navigator.of(context).push(AppPageRoute(page: DesignPage(ip: widget.ip)));

  Json? _live;
  String? _iconBase, _name;
  List _apps = const [];
  List<String> _favs = const [];
  Timer? _timer;
  bool _shown = false;

  String get ip => widget.ip;

  @override
  void initState() {
    super.initState();
    if (ip.isEmpty) return;
    Engine.savedTvs().then((tvs) {
      final mine = tvs.where((t) => t.ip == ip);
      if (mounted && mine.isNotEmpty) setState(() => _name ??= mine.first.name);
    });
    Engine.image(ip, 'appicon?pkg=').then((u) {
      if (mounted) setState(() => _iconBase = u);
    });
    _loadApps();
    // asks again only while the home itself is what is seen
    _timer = Timer.periodic(const Duration(seconds: 8), (_) {
      if (_shown && (ModalRoute.of(context)?.isCurrent ?? false)) _refresh();
    });
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final shown = TickerMode.valuesOf(context).enabled;
    if (shown && !_shown) _refresh();
    _shown = shown;
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Future<void> _refresh() async {
    if (ip.isEmpty) return;
    final r = await Engine.ask('homeLive', ip);
    if (!mounted) return;
    setState(() => _live = r);
    final name = '${r['tv_name'] ?? ''}'.trim();
    if (name.isNotEmpty && name != _name) {
      setState(() => _name = name);
      await Engine.renameTv(ip, name);
    }
    if (r['ok'] == true && _apps.isEmpty) await _loadApps();
  }

  Future<void> _loadApps() async {
    final apps = await Engine.ask('apps', ip);
    final home = await Engine.get(ip, 'home');
    if (!mounted) return;
    setState(() {
      _apps = apps['items'] as List? ?? _apps;
      final known = {for (final a in _apps) '${a['p']}'};
      _favs = {for (final p in '${home['fav'] ?? ''}'.split(',')) if (known.contains(p.trim())) p.trim()}.toList();
    });
  }

  bool _preview() {
    if (ip.isEmpty) showTopToast(context, t('وضع المعاينة', 'Preview mode'));
    return ip.isEmpty;
  }

  String? _icon(String pkg) => _iconBase?.replaceFirst('pkg=', 'pkg=${Uri.encodeComponent(pkg)}');

  void _connect() => startAgainAt(context, AppPageRoute(page: const WelcomeScreen()));

  Future<void> _player(String action, String ok) async {
    final r = await Engine.control(ip, 'quran', action);
    if (!mounted) return;
    say(context, r, ok);
    await _refresh();
  }

  Future<void> _launch(String pkg, String name) async {
    if (_preview()) return;
    final r = await Engine.ask('launch', ip, pkg);
    if (mounted) say(context, r, t('تم فتح $name', 'Launched $name'));
  }

  Future<void> _photo() async {
    if (_preview()) return;
    final r = await Engine.pickPhoto(ip);
    if (!mounted || r.isEmpty) return;
    if (r['ok'] == true) {
      await showSuccessMoment(context, t('تمت إضافة الصورة لصور البيت على التلفزيون', 'Photo added to TV photos'));
    } else {
      say(context, r['problem'] == null ? {'problem': t('تعذّر رفع الصورة', 'Photo upload failed')} : r);
    }
  }

  Future<void> _rename() async {
    var text = _name ?? '';
    final name = await showDialog<String>(
      context: context,
      builder: (c) => AlertDialog(
        title: Text(t('تعديل اسم التلفزيون', 'Rename TV')),
        content: TextFormField(initialValue: text, autofocus: true, maxLength: 36, onChanged: (v) => text = v, decoration: InputDecoration(hintText: t('مثال: تلفزيون الصالة', 'e.g., Living Room TV'))),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c), child: Text(t('إلغاء', 'Cancel'))),
          TextButton(onPressed: () => Navigator.pop(c, text.trim()), child: Text(t('حفظ الاسم', 'Save TV Name'))),
        ],
      ),
    );
    if (name == null || !mounted) return;
    final r = await Engine.post(ip, 'home', {'tv_name': name});
    if (!mounted || !say(context, r, t('تم تحديث اسم التلفزيون', 'TV name updated'))) return;
    setState(() => _name = name);
    await Engine.renameTv(ip, name);
  }

  Future<void> _manageFavs() async {
    final list = [..._favs];
    await showSheet<void>(context, t('التطبيقات المفضلة', 'Favorite Apps'), _Favorites(ip: ip, apps: _apps, list: list));
    if (mounted) await _loadApps();
  }

  Widget _hero() {
    return AppOpenContainerCard(
      openBuilder: (_) => StudioPage(ip: ip),
      closedBuilder: (context, open) => Press(
        onTap: open,
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Padding(padding: const EdgeInsets.fromLTRB(10, 10, 10, 0), child: TvPreview(ip: ip)),
          Padding(
            padding: const EdgeInsets.all(14),
            child: Row(children: [
              const IconBox(Icon(Icons.tune_rounded), size: 42),
              const SizedBox(width: 12),
              Expanded(child: Text(t('تخصيص الشاشة', 'Customize'), style: TextStyle(fontSize: 16, fontWeight: FontWeight.w700, color: AppColors.textPrimaryOf(context)))),
              Icon(Icons.chevron_right_rounded, color: AppColors.textSecondaryOf(context)),
            ]),
          ),
        ]),
      ),
    );
  }

  Widget _nowPlaying(Map play) {
    final paused = play['paused'] == true;
    final title = '${play['title'] ?? ''}';
    return SoftCard(
      child: Row(children: [
        const IconBox(Icon(Icons.graphic_eq_rounded)),
        const SizedBox(width: 12),
        Expanded(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(title.isEmpty ? t('جاري التشغيل على التلفزيون', 'Playing on TV') : title, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w700)),
            Text(paused ? t('متوقف مؤقتًا على التلفزيون', 'Paused on TV') : t('قيد التشغيل الآن على التلفزيون', 'Playing live on TV'), style: TextStyle(fontSize: 11.5, color: AppColors.textSecondaryOf(context))),
          ]),
        ),
        IconButton(
          tooltip: paused ? t('استئناف', 'Resume') : t('إيقاف مؤقت', 'Pause'),
          icon: Icon(paused ? Icons.play_arrow_rounded : Icons.pause_rounded),
          onPressed: () => _player('toggle_play', paused ? t('استئناف التشغيل', 'Resumed') : t('إيقاف مؤقت', 'Pause')),
        ),
        IconButton(tooltip: t('إيقاف', 'Stop'), icon: const Icon(Icons.stop_rounded), onPressed: () => _player('stop_all', t('تم إيقاف التشغيل', 'Stopped'))),
      ]),
    );
  }

  Widget _quick(IconData icon, String label, VoidCallback onTap) => Expanded(
        child: Press(
          onTap: onTap,
          child: SoftCard(
            padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 12),
            child: Column(children: [
              Icon(icon, color: AppColors.accentOf(context)),
              const SizedBox(height: 4),
              Text(label, textAlign: TextAlign.center, maxLines: 2, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w700)),
            ]),
          ),
        ),
      );

  Widget _appStrip() {
    final names = {for (final a in _apps) '${a['p']}': '${a['n'] ?? a['p']}'};
    final shown = _favs.isEmpty ? names.keys.toList() : _favs;
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      Row(children: [
        Expanded(child: Heading(t('التطبيقات المفضلة', 'Favorite Apps'))),
        TextButton(onPressed: _manageFavs, child: Text(t('ترتيب وتعديل', 'Manage'))),
      ]),
      SizedBox(
        height: 100 * MediaQuery.textScalerOf(context).scale(1),
        child: ListView(scrollDirection: Axis.horizontal, clipBehavior: Clip.none, children: [
          for (final pkg in shown)
            SizedBox(
              width: 82,
              child: Press(
                onTap: () => _launch(pkg, names[pkg] ?? pkg),
                child: Column(children: [
                  SoftCard(
                    padding: const EdgeInsets.all(7),
                    child: SizedBox.square(
                      dimension: 40,
                      child: pkg.contains('addons') || _iconBase == null
                          ? Icon(pkg.contains('addons') ? Icons.add_rounded : Icons.apps_rounded, color: AppColors.accentOf(context))
                          : Image.network(_icon(pkg)!, errorBuilder: (_, _, _) => Icon(Icons.apps_rounded, color: AppColors.accentOf(context))),
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(names[pkg] ?? pkg, maxLines: 2, overflow: TextOverflow.ellipsis, textAlign: TextAlign.center, style: const TextStyle(fontSize: 10.8, height: 1.3, fontWeight: FontWeight.w600)),
                ]),
              ),
            ),
        ]),
      ),
    ]);
  }

  /// A sheet of glass on the head.
  Widget _glass(EdgeInsets padding, Widget child) => Container(
        padding: padding,
        decoration: BoxDecoration(
          color: Colors.white.withValues(alpha: .15),
          borderRadius: BorderRadius.circular(20),
        ),
        child: child,
      );

  Widget _pill(Widget icon, String text) => _glass(
        const EdgeInsets.symmetric(horizontal: 11, vertical: 6),
        Row(mainAxisSize: MainAxisSize.min, children: [
          icon,
          const SizedBox(width: 6),
          Flexible(child: Text(text, style: const TextStyle(fontSize: 12, fontWeight: FontWeight.w700))),
        ]),
      );

  /// The card itself grows into its page.
  Widget _tile(IconData icon, String title, String sub, Widget page) => AppOpenContainerCard(
        openBuilder: (_) => page,
        closedBuilder: (context, open) => Press(
          onTap: open,
          child: Padding(
            padding: const EdgeInsets.all(14),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              IconBox(Icon(icon)),
              const Spacer(),
              Text(title, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 14.5, fontWeight: FontWeight.w700, color: AppColors.textPrimaryOf(context))),
              Text(sub, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 12, color: AppColors.textSecondaryOf(context))),
            ]),
          ),
        ),
      );

  @override
  Widget build(BuildContext context) {
    final live = _live;
    final auth = live?['auth'] == true;
    final online = live == null ? widget.online : live['offline'] != true && !auth;
    final state = ip.isEmpty
        ? t('معاينة بدون تلفزيون', 'Preview only, not connected to TV')
        : auth
            ? t('يلزم الاقتران', 'Pairing Required')
            : online == null
                ? t('جارٍ التحقق من الاتصال…', 'Checking the connection…')
                : online
                    ? t('متصل', 'Connected')
                    : t('غير متصل', 'Not connected');
    final next = _said(live, 'next_prayer_time', 'next_prayer_time_en');
    final place = english ? _said(live, 'place', 'place_en') : _said(live, 'place', 'place_ar');
    final services = live?['services'] as Map? ?? const {};
    final on = [
      if (services['adhan'] == true) t('الأذان مفعل', 'Adhan On'),
      if (services['adhkar'] == true) t('الأذكار', 'Adhkar'),
      if (services['cinema'] == true) t('وضع السينما', 'Cinema'),
      if (services['guest'] == true) t('وضع الضيف', 'Guest Mode'),
    ];
    final play = live?['playing'] as Map?;
    final wide = MediaQuery.sizeOf(context).width >= 780;
    // named, so a block that appears does not rebuild the ones under it
    final blocks = <String, Widget>{
      if (ip.isNotEmpty && (auth || online == false))
        'offline': SoftCard(
          child: Column(children: [
            const Icon(Icons.tv_off_rounded, size: 38),
            const SizedBox(height: 8),
            Text(auth ? t('أدخل رمز الاقتران الظاهر على التلفزيون للمتابعة.', 'Enter the 4-digit pairing PIN shown on your TV.') : t('تأكد أن التلفزيون يعمل على نفس الشبكة أو أعد الاتصال.', 'Make sure your TV is on the same Wi-Fi network.'), textAlign: TextAlign.center),
            const SizedBox(height: 10),
            FilledButton(onPressed: _connect, child: Text(auth ? t('إدخال الرمز', 'Enter PIN') : t('اتصال بتلفزيون', 'Connect TV'))),
            if (!auth) TextButton(onPressed: _refresh, child: Text(t('إعادة المحاولة', 'Retry'))),
          ]),
        ),
      if (play?['active'] == true) 'playing': _nowPlaying(play!),
      'remote': Press(
        onTap: () => widget.go(1),
        child: SoftCard(
          child: Row(children: [
            const IconBox(Mark('remote_duotone'), filled: true, size: 58),
            const SizedBox(width: 14),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(t('الريموت', 'Remote'), style: TextStyle(fontSize: 19, fontWeight: FontWeight.w700)),
                Text(t('تحكّم في الشاشة من هاتفك', 'Control the screen from your phone'), style: TextStyle(fontSize: 12.5, color: AppColors.textSecondaryOf(context))),
              ]),
            ),
            const Icon(Icons.chevron_right_rounded),
          ]),
        ),
      ),
      'quick': Row(children: [
        _quick(Icons.add_photo_alternate_rounded, t('إرسال صورة', 'Send photo'), _photo),
        const SizedBox(width: 10),
        _quick(Icons.chat_bubble_rounded, t('رسالة أو رابط', 'Message or link'), () => showMessageSheet(context, ip)),
        const SizedBox(width: 10),
        _quick(Icons.connected_tv_rounded, t('الأجهزة', 'Devices'), _connect),
      ]),
      'hero': _hero(),
      if (_apps.isNotEmpty) 'apps': _appStrip(),
      'title': Heading(t('التحكم والتخصيص', 'Control & Customization')),
      'pages': GridView.count(
        crossAxisCount: 2,
        shrinkWrap: true,
        padding: EdgeInsets.zero,
        physics: const NeverScrollableScrollPhysics(),
        mainAxisSpacing: 12,
        crossAxisSpacing: 12,
        childAspectRatio: 1.2 / MediaQuery.textScalerOf(context).scale(1),
        children: [
          _tile(Icons.dashboard_customize_rounded, t('الرئيسية والكروت', 'Home & Cards'), t('تخصيص شاشتك', 'Customize layout'), HomeConfigPage(ip: ip)),
          _tile(Icons.image_rounded, t('الخلفيات والمشاهد', 'Scenes & Photos'), t('المشاهد والأجواء', 'Scenes & moods'), ScenesPage(ip: ip, onDesign: _design)),
          _tile(Icons.auto_awesome_rounded, t('التوقف والأصوات', 'Saver & Sounds'), t('الأجواء الهادئة', 'Calm ambience'), SaverPage(ip: ip, onDesign: _design)),
          _tile(Icons.mosque_rounded, t('الصلاة والأذكار', 'Prayer & Adhkar'), t('المواقيت والتنبيهات', 'Times & alerts'), PrayerPage(ip: ip)),
          _tile(Icons.picture_in_picture_alt_rounded, t('الكروت العائمة', 'Floating Cards'), t('فوق أي تطبيق', 'Over any app'), FloatingPage(ip: ip)),
          _tile(Icons.wallpaper_rounded, t('مصادر الخلفية', 'Background sources'), t('وشاشة التوقف', 'and screensaver'), DesignPage(ip: ip)),
        ],
      ),
    };
    Widget block((int, MapEntry<String, Widget>) b) =>
        StaggeredItem(key: ValueKey(b.$2.key), index: b.$1, child: Padding(padding: const EdgeInsets.fromLTRB(18, 14, 18, 0), child: b.$2.value));
    final all = blocks.entries.indexed.toList();
    final side = all.indexWhere((b) => b.$2.key == 'title');
    final dot = LiveDot(on: online == true, color: const Color(0xFF5CF2A8), idle: online == false ? const Color(0xFFFF8A97) : Colors.white54);
    return FoldingPage(
      title: _name ?? t('تلفزيون سِدرة', 'Sidra TV'),
      subtitle: t('تلفزيونك', 'Your TV'),
      actions: [
        if (online == true) HeaderButton(tooltip: t('تعديل اسم التلفزيون', 'Rename TV'), onTap: _rename, icon: const Icon(Icons.edit_rounded)),
      ],
      padding: const EdgeInsets.only(bottom: 120),
      below: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          TypedLine(greeting: TimeOfDay.now().hour < 12 ? t('صباح الخير', 'Good morning') : t('مساء الخير', 'Good evening'), rest: t('شاشتك في يدك', 'Your screen, in your hand'), style: const TextStyle(fontSize: 26, fontWeight: FontWeight.w800, color: Colors.white)),
          const SizedBox(height: 10),
          Wrap(spacing: 8, runSpacing: 8, children: [
            _pill(dot, state),
            if (place.isNotEmpty) _pill(const Icon(Icons.location_on_rounded, size: 14, color: Colors.white), place),
            for (final service in on) _pill(const Icon(Icons.check_rounded, size: 14, color: Colors.white), service),
          ]),
          if (next.isNotEmpty) ...[
            const SizedBox(height: 14),
            _glass(
              const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
              Row(children: [
                const Icon(Icons.mosque_rounded, color: Colors.white, size: 26),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text(t('الصلاة القادمة', 'Next prayer'), style: const TextStyle(fontSize: 11.5, color: Color(0xCCFFFFFF))),
                    Text(_said(live, 'next_prayer_ar', 'next_prayer_en'), style: const TextStyle(fontSize: 18, height: 1.35, fontWeight: FontWeight.w800)),
                  ]),
                ),
                Text(next, style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800)),
              ]),
            ),
          ],
      ]),
      children: [
      if (!wide)
        for (final b in all) block(b)
      else
        Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Expanded(flex: 11, child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [for (final b in all.take(side)) block(b)])),
          Expanded(flex: 10, child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [for (final b in all.skip(side)) block(b)])),
        ]),
      ],
    );
  }
}

/// Arrange, remove and add favourites; saved to the television in this order.
class _Favorites extends StatefulWidget {
  final String ip;
  final List apps;
  final List<String> list;
  const _Favorites({required this.ip, required this.apps, required this.list});
  @override
  State<_Favorites> createState() => _FavoritesState();
}

class _FavoritesState extends State<_Favorites> {
  Future<void> _save() async {
    final r = await Engine.post(widget.ip, 'home', {'fav': widget.list.join(',')});
    if (mounted && say(context, r, t('تم حفظ تطبيقات المفضلة', 'Favorites saved'))) Navigator.pop(context);
  }

  @override
  Widget build(BuildContext context) {
    final names = {for (final a in widget.apps) '${a['p']}': '${a['n'] ?? a['p']}'};
    final list = widget.list;
    final rest = [for (final p in names.keys) if (!list.contains(p)) p];
    return SizedBox(
      height: MediaQuery.sizeOf(context).height * .75,
      child: Column(children: [
        Expanded(
          child: ListView(padding: const EdgeInsets.symmetric(horizontal: 16), children: [
            if (list.isNotEmpty) Heading(t('المفضلة الحالية (اسحب لترتيبها)', 'Current Favorites (drag to order)')),
            ReorderableListView(
              shrinkWrap: true,
              physics: const NeverScrollableScrollPhysics(),
              buildDefaultDragHandles: false,
              onReorderItem: (a, b) => setState(() => list.insert(b, list.removeAt(a))),
              children: [
                for (final (i, p) in list.indexed)
                  Material(
                    key: ValueKey(p),
                    type: MaterialType.transparency,
                    child: SheetRow(
                      title: names[p] ?? p,
                      trailing: Row(mainAxisSize: MainAxisSize.min, children: [
                        IconButton(
                          tooltip: t('إزالة من المفضلة', 'Remove from favorites'),
                          icon: const Icon(Icons.remove_circle_outline_rounded, color: AppColors.accentRed),
                          onPressed: () => setState(() => list.remove(p)),
                        ),
                        ReorderableDragStartListener(index: i, child: const Padding(padding: EdgeInsets.all(12), child: Icon(Icons.drag_handle_rounded))),
                      ]),
                    ),
                  ),
              ],
            ),
            if (rest.isNotEmpty) ...[
              Heading(t('إضافة تطبيق للمفضلة', 'Add App to Favorites')),
              OptionGroup(rows: [
                for (final p in rest)
                  OptionRow(icon: Icons.apps_rounded, label: names[p]!, trailing: const Icon(Icons.add_circle_rounded), onTap: () => setState(() => list.add(p))),
              ]),
            ],
          ]),
        ),
        SafeArea(
          top: false,
          child: Padding(
            padding: const EdgeInsets.all(12),
            child: SizedBox(width: double.infinity, child: FilledButton(onPressed: _save, child: Text(t('حفظ ترتيب المفضلة', 'Save Favorites')))),
          ),
        ),
      ]),
    );
  }
}

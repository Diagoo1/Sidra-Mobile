import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../app/theme.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/app_shimmer.dart';
import '../widgets/common.dart';
import '../widgets/page.dart';
import '../widgets/sheet.dart';
import '../widgets/toast.dart';

void _preview(BuildContext context) => showTopToast(context, t('وضع المعاينة', 'Preview mode'), icon: Icons.tv_off_rounded, autoCloseDuration: const Duration(seconds: 2));

/// Asks the television, and says why when it did not do it. True when it did.
Future<bool> sent(BuildContext context, String ip, Future<Json> Function() ask, [String? ok]) async {
  if (ip.isEmpty) {
    _preview(context);
    return false;
  }
  final r = await ask();
  if (!context.mounted) return false;
  if (r['unavailable'] == true) r['problem'] = t('الزر غير متاح حاليًا على التلفزيون', 'Key unavailable on TV right now');
  return say(context, r, ok);
}

Widget _skeleton() => AppShimmer(
      enabled: true,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 16),
        child: Column(children: [for (var i = 0; i < 6; i++) SheetRow(leading: const IconBox(Icon(Icons.apps_rounded), size: 42), title: t('من التلفزيون', 'From the TV'))]),
      ),
    );

Future<List<dynamic>> _items(String ip, String method) async => ip.isEmpty ? const [] : (await Engine.ask(method, ip))['items'] as List? ?? const [];

/// The television's own icon of an app.
class AppIcon extends StatefulWidget {
  final String ip, pkg;
  const AppIcon({super.key, required this.ip, required this.pkg});
  @override
  State<AppIcon> createState() => _AppIconState();
}

class _AppIconState extends State<AppIcon> {
  late final Future<String> _url = Engine.image(widget.ip, 'appicon?pkg=${Uri.encodeQueryComponent(widget.pkg)}');
  static const _none = IconBox(Icon(Icons.apps_rounded), size: 42);
  @override
  Widget build(BuildContext context) => FutureBuilder(
        future: _url,
        builder: (_, s) => !s.hasData
            ? _none
            : ClipRRect(
                borderRadius: BorderRadius.circular(14),
                child: Image.network(s.data!, width: 42, height: 42, fit: BoxFit.cover, errorBuilder: (_, _, _) => _none),
              ),
      );
}

Future<void> showAppsSheet(BuildContext context, String ip) => showSheet(context, t('تطبيقات التلفزيون', 'TV Applications'), _Apps(ip: ip, page: context));

class _Apps extends StatefulWidget {
  final String ip;
  final BuildContext page; // outlives the sheet, so the answer can still be told
  const _Apps({required this.ip, required this.page});
  @override
  State<_Apps> createState() => _AppsState();
}

class _AppsState extends State<_Apps> {
  late final Future<List<dynamic>> _all = _items(widget.ip, 'apps');
  String _q = '';

  @override
  Widget build(BuildContext context) => SizedBox(
        height: MediaQuery.sizeOf(context).height * .72,
        child: Column(children: [
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 16),
            child: TextField(
              onChanged: (v) => setState(() => _q = v.trim().toLowerCase()),
              decoration: InputDecoration(hintText: t('بحث في التطبيقات...', 'Search TV apps...'), prefixIcon: Icon(Icons.search_rounded)),
            ),
          ),
          Expanded(
            child: FutureBuilder(
              future: _all,
              builder: (_, s) {
                if (!s.hasData) return SingleChildScrollView(child: _skeleton());
                if (s.data!.isEmpty) return SingleChildScrollView(child: SheetNote(Icons.apps_rounded, t('لا توجد تطبيقات متاحة', 'No apps available')));
                final shown = [for (final a in s.data!) if ('${a['n']}\n${a['p']}'.toLowerCase().contains(_q)) a];
                if (shown.isEmpty) return SingleChildScrollView(child: SheetNote(Icons.search_off_rounded, t('لا توجد نتائج مطابقة', 'No matching apps')));
                return ListView.builder(
                  padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
                  itemCount: shown.length,
                  itemBuilder: (_, i) {
                    final name = '${shown[i]['n']}', pkg = '${shown[i]['p']}';
                    return SheetRow(
                      key: ValueKey(pkg),
                      leading: AppIcon(ip: widget.ip, pkg: pkg),
                      title: name,
                      note: '\u2066$pkg\u2069',
                      onTap: () {
                        Navigator.pop(context);
                        sent(widget.page, widget.ip, () => Engine.ask('launch', widget.ip, pkg), '${t('تم تشغيل', 'Opened')} $name');
                      },
                    );
                  },
                );
              },
            ),
          ),
        ]),
      );
}

Future<void> showRadioSheet(BuildContext context, String ip) {
  final title = t('إذاعات القرآن الكريم', 'Quran Radio Stations');
  if (ip.isEmpty) return showSheet(context, title, SheetNote(Icons.radio_rounded, t('وضع المعاينة: اتصل بالتلفزيون لتظهر الإذاعات', 'Preview mode: connect to the TV to see the stations')));
  final stations = _items(ip, 'stations');
  return showSheet(
    context,
    title,
    SizedBox(
      height: MediaQuery.sizeOf(context).height * .72,
      child: FutureBuilder(
        future: stations,
        builder: (sheet, s) {
          if (!s.hasData) return SingleChildScrollView(child: _skeleton());
          if (s.data!.isEmpty) return SingleChildScrollView(child: SheetNote(Icons.radio_rounded, t('تعذّر تحميل الإذاعات', 'Could not load stations')));
          return ListView.builder(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
            itemCount: s.data!.length,
            itemBuilder: (_, n) {
              final it = s.data![n];
              return SheetRow(
                leading: const IconBox(Icon(Icons.radio_rounded), size: 42),
                title: '${it['n']}',
                trailing: const Icon(Icons.play_circle_rounded),
                onTap: () {
                  Navigator.pop(sheet);
                  sent(context, ip, () => Engine.ask('radio', ip, '${it['i'] ?? n}'), '${t('تم تشغيل', 'Playing')} ${it['n']}');
                },
              );
            },
          );
        },
      ),
    ),
  );
}

/// A message on the screen, and a link or a search typed on the phone.
Future<void> showMessageSheet(BuildContext context, String ip) => showSheet(context, t('رسالة تظهر على التلفزيون', 'Send Message to TV'), _Message(ip: ip));

class _Message extends StatefulWidget {
  final String ip;
  const _Message({required this.ip});
  @override
  State<_Message> createState() => _MessageState();
}

class _MessageState extends State<_Message> {
  static final _prefs = SharedPreferencesAsync();
  final _who = TextEditingController(), _text = TextEditingController(), _link = TextEditingController();
  int _later = 0;

  @override
  void initState() {
    super.initState();
    _prefs.getString('who').then((v) {
      if (mounted && v != null && _who.text.isEmpty) _who.text = v;
    });
  }

  @override
  void dispose() {
    _who.dispose();
    _text.dispose();
    _link.dispose();
    super.dispose();
  }

  void _tell(String message, {bool ok = false}) => showTopToast(context, message,
      icon: ok ? Icons.check_circle_rounded : Icons.error_outline_rounded, color: ok ? AppColors.accentGreen : AppColors.accentRed);

  Future<void> _send() async {
    final who = _who.text.trim(), text = _text.text.trim();
    if (who.isEmpty || text.isEmpty) return _tell(t('اكتب اسمك والرسالة', 'Enter name & message'));
    if (widget.ip.isEmpty) return _preview(context);
    await _prefs.setString('who', who);
    final r = await Engine.message(widget.ip, name: who, seconds: _later, text: text);
    if (!mounted) return;
    final why = r['r'];
    if (why == 'ok') {
      HapticFeedback.mediumImpact();
      _tell(t('وصلت الرسالة للتلفزيون', 'Sent to TV'), ok: true);
      Navigator.pop(context);
      return;
    }
    _tell(switch (why) {
      'off' => t('رسائل البيت مقفولة، شغّلها من التلفزيون', 'Messages are off on the TV'),
      'wait' => t('اسمح لهذا الهاتف من رسائل البيت على التلفزيون', 'Allow this phone under Messages on the TV'),
      'perm' => t('التلفزيون يحتاج صلاحية الظهور فوق التطبيقات', 'The TV needs permission to draw over apps'),
      'busy' => t('رسائل كثيرة، انتظر قليلًا', 'Too many messages. Wait a little'),
      _ => t('تعذّر الإرسال', 'Send failed'),
    });
  }

  @override
  Widget build(BuildContext context) => SingleChildScrollView(
        padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          TextField(controller: _who, decoration: InputDecoration(hintText: t('اسمك', 'Your name'))),
          const SizedBox(height: 12),
          TextField(controller: _text, decoration: InputDecoration(hintText: t('اكتب رسالتك لأهل البيت', 'Write a message for the TV'))),
          const SizedBox(height: 12),
          Heading(t('موعد الظهور', 'When to show')),
          const SizedBox(height: 8),
          Segments<int>(
            options: [(0, t('الآن', 'Now')), (10, t('بعد 10 د', 'In 10 min')), (30, t('بعد 30 د', 'In 30 min')), (60, t('بعد ساعة', 'In an hour'))],
            value: _later,
            onChanged: (v) => setState(() => _later = v),
          ),
          const SizedBox(height: 12),
          FilledButton.icon(onPressed: _send, icon: const Icon(Icons.send_rounded), label: Text(t('إرسال الآن', 'Send Now'))),
          const SizedBox(height: 22),
          TextField(controller: _link, decoration: InputDecoration(hintText: t('رابط أو كلمة بحث', 'A link or something to search'))),
          const SizedBox(height: 12),
          FilledButton.tonalIcon(
            onPressed: () {
              final link = _link.text.trim();
              if (link.isNotEmpty) sent(context, widget.ip, () => Engine.ask('send', widget.ip, link), t('أُرسل إلى التلفزيون', 'Sent to TV'));
            },
            icon: const Icon(Icons.tv_rounded),
            label: Text(t('إرسال الرابط أو البحث', 'Send link or search')),
          ),
        ]),
      );
}

/// The actions of Sidra itself that can stand as a shortcut.
const sidraShortcuts = [
  Shortcut('c_mushaf', 'المصحف', 'sidra', 'mushaf', 'book_open_text'),
  Shortcut('c_saver', 'شاشة التوقف', 'sidra', 'saver', 'moon_stars'),
  Shortcut('c_sources', 'المصادر HDMI', 'sidra', 'sources', 'television'),
  Shortcut('c_stop', 'إيقاف الصوت', 'sidra', 'stop', 'stop_fill'),
];

/// Sidra's own actions are named in the app's language; apps and stations keep their names.
String shortcutLabel(Shortcut b) => b.kind != 'sidra'
    ? b.label
    : switch (b.target) {
        'mushaf' => t('المصحف', 'Mushaf'),
        'saver' => t('شاشة التوقف', 'Screen Saver'),
        'sources' => t('المصادر HDMI', 'HDMI Sources'),
        'stop' => t('إيقاف الصوت', 'Stop Audio'),
        _ => b.label,
      };

IconData shortcutIcon(Shortcut b) => b.kind == 'radio'
    ? Icons.radio_rounded
    : switch (b.target) {
        'mushaf' => Icons.menu_book_rounded,
        'saver' => Icons.auto_awesome_rounded,
        'sources' => Icons.settings_input_hdmi_rounded,
        'stop' => Icons.stop_circle_rounded,
        _ => Icons.apps_rounded,
      };

/// Arrange, remove and add. It works on the list it was given.
Future<void> showCustomizeSheet(BuildContext context, String ip, List<Shortcut> list) =>
    showSheet(context, t('تخصيص أزرار الريموت', 'Customize Remote Buttons'), _Customize(ip: ip, list: list));

class _Customize extends StatefulWidget {
  final String ip;
  final List<Shortcut> list;
  const _Customize({required this.ip, required this.list});
  @override
  State<_Customize> createState() => _CustomizeState();
}

class _CustomizeState extends State<_Customize> {
  late final Future<List<dynamic>> _apps = _items(widget.ip, 'apps');
  late final Future<List<dynamic>> _stations = _items(widget.ip, 'stations');

  void _add(Shortcut b) {
    HapticFeedback.lightImpact();
    setState(() => widget.list.add(b));
  }

  bool _has(String id) => widget.list.any((b) => b.id == id);

  /// An app is tried on the television first, and kept only if it opened.
  Future<void> _tryApp(Shortcut b) async {
    if (await sent(context, widget.ip, () => Engine.ask('launch', widget.ip, b.target), '${t('تم تشغيل', 'Launched')} ${b.label}') && mounted && !_has(b.id)) _add(b);
  }

  Future<void> _reset() async {
    final yes = await showDialog<bool>(
      context: context,
      builder: (c) => AlertDialog(
        title: Text(t('استعادة الأزرار الافتراضية', 'Reset Default Buttons')),
        content: Text(t('تُحذف اختصاراتك الحالية.', 'Your current shortcuts are removed.')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c, false), child: Text(t('إلغاء', 'Cancel'))),
          TextButton(onPressed: () => Navigator.pop(c, true), child: Text(t('استعادة', 'Reset'), style: TextStyle(color: AppColors.accentRed))),
        ],
      ),
    );
    if (yes != true || !mounted) return;
    setState(() => widget.list
      ..clear()
      ..addAll(sidraShortcuts));
    showTopToast(context, t('تمت الاستعادة', 'Reset done'), color: AppColors.accentGreen);
  }

  Widget _title(String t) => Padding(padding: const EdgeInsets.fromLTRB(4, 14, 4, 8), child: Text(t, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)));

  Widget _offer(Widget leading, String label, VoidCallback onTap, [String? note]) => SheetRow(
        leading: leading,
        title: label,
        note: note,
        trailing: const Icon(Icons.add_circle_rounded),
        onTap: onTap,
      );

  Widget _fetched(Future<List<dynamic>> what, String none, List<Widget> Function(List<dynamic>) rows) => FutureBuilder(
        future: what,
        builder: (_, s) => !s.hasData ? _skeleton() : s.data!.isEmpty ? SheetNote(Icons.tv_off_rounded, none) : Column(children: rows(s.data!)),
      );

  @override
  Widget build(BuildContext context) => SizedBox(
        height: MediaQuery.sizeOf(context).height * .72,
        child: ListView(padding: const EdgeInsets.fromLTRB(16, 0, 16, 30), children: [
          _title(t('اختصاراتك — اسحب لترتيبها', 'Your shortcuts — drag to reorder')),
          ReorderableListView(
            shrinkWrap: true,
            physics: const NeverScrollableScrollPhysics(),
            buildDefaultDragHandles: false,
            onReorderItem: (a, b) => setState(() => widget.list.insert(b, widget.list.removeAt(a))),
            children: [
              for (final (i, b) in widget.list.indexed)
                Material(
                  key: ValueKey(b.id),
                  type: MaterialType.transparency,
                  child: SheetRow(
                    leading: b.kind == 'app' && widget.ip.isNotEmpty ? AppIcon(ip: widget.ip, pkg: b.target) : IconBox(Icon(shortcutIcon(b)), size: 42),
                    title: shortcutLabel(b),
                    trailing: Row(mainAxisSize: MainAxisSize.min, children: [
                      IconButton(
                        tooltip: t('إزالة', 'Remove'),
                        icon: const Icon(Icons.remove_circle_outline_rounded, color: AppColors.accentRed),
                        onPressed: () => setState(() => widget.list.remove(b)),
                      ),
                      ReorderableDragStartListener(index: i, child: const Padding(padding: EdgeInsets.all(12), child: Icon(Icons.drag_handle_rounded))),
                    ]),
                  ),
                ),
            ],
          ),
          if (sidraShortcuts.any((b) => !_has(b.id))) _title(t('من سِدرة', 'From Sidra')),
          for (final b in sidraShortcuts)
            if (!_has(b.id)) _offer(IconBox(Icon(shortcutIcon(b)), size: 42), shortcutLabel(b), () => _add(b)),
          _title(t('إذاعات القرآن', 'Quran Radio')),
          _fetched(_stations, t('اتصل بالتلفزيون لتظهر الإذاعات هنا', 'Connect to the TV to see stations here'), (all) => [
                for (final (n, s) in all.indexed)
                  if (!_has('radio_${s['i'] ?? n}'))
                    _offer(const IconBox(Icon(Icons.radio_rounded), size: 42), '${s['n']}',
                        () => _add(Shortcut('radio_${s['i'] ?? n}', '${s['n']}', 'radio', '${s['i'] ?? n}', 'broadcast'))),
              ]),
          _title(t('تطبيقات التلفزيون', 'TV Applications')),
          _fetched(_apps, t('اتصل بالتلفزيون لتظهر تطبيقاته هنا', 'Connect to the TV to see its apps here'), (all) => [
                for (final a in all)
                  if (!_has('app_${a['p']}'))
                    _offer(AppIcon(key: ValueKey(a['p']), ip: widget.ip, pkg: '${a['p']}'), '${a['n']}',
                        () => _tryApp(Shortcut('app_${a['p']}', '${a['n']}', 'app', '${a['p']}', 'squares_four')), t('تجربة وإضافة للريموت', 'Test & add to remote')),
              ]),
          const SizedBox(height: 14),
          TextButton(onPressed: _reset, child: Text(t('استعادة الأزرار الافتراضية', 'Reset Default Buttons'), style: TextStyle(color: AppColors.accentRed))),
        ]),
      );
}

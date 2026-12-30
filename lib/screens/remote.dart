import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/common.dart';
import '../widgets/folding_page.dart';
import '../widgets/header_button.dart';
import '../widgets/staggered_item.dart';
import 'remote_sheets.dart';
import 'welcome.dart';

/// The remote sits where the thumb is: the circle takes what room is left, the
/// keys and the person's own shortcuts stand at the foot of the page.
class RemotePage extends StatefulWidget {
  final String ip;
  const RemotePage({super.key, required this.ip});
  @override
  State<RemotePage> createState() => _RemotePageState();
}

class _RemotePageState extends State<RemotePage> {
  List<Shortcut> _mine = const [];
  Set<String> _leaving = const {};
  bool _swipe = false, _playing = false, _offline = false, _visible = false;
  String? _level;
  Offset _drag = Offset.zero;
  String get ip => widget.ip;

  @override
  void initState() {
    super.initState();
    Engine.buttons(ip).then((v) {
      if (mounted) setState(() => _mine = v);
    });
  }

  Future<bool> _say(Future<Json> Function() ask, [String? ok]) => sent(context, ip, ask, ok);

  void _send(String method, String arg, [String? ok]) => _say(() => Engine.ask(method, ip, arg), ok);
  void _control(String domain, String action, [String? ok]) => _say(() => Engine.control(ip, domain, action), ok);

  /// What the television plays and how loud it is, as it is now.
  Future<void> _refresh() async {
    if (ip.isEmpty) return;
    _volume();
    final r = await Engine.ask('homeLive', ip);
    if (!mounted) return;
    final now = r['playing'];
    setState(() {
      _offline = r['offline'] == true && r['slow'] != true;
      if (r['ok'] == true) _playing = now is Map && now['active'] == true && now['paused'] != true;
    });
  }

  Future<void> _volume() async {
    final r = await Engine.ask('sound', ip);
    final level = r['level'];
    if (!mounted || r['offline'] == true || level is! int || level < 0) return;
    setState(() => _level = r['muted'] == true ? t('مكتوم', 'Muted') : '$level%');
  }

  Future<void> _vol(String d) async {
    if (await _say(() => Engine.ask('vol', ip, d)) && mounted) _volume();
  }

  Future<void> _media(String action) async {
    if (await _say(() => Engine.control(ip, 'quran', action)) && mounted) _refresh();
  }

  void _run(Shortcut b) {
    if (b.kind == 'app') return _send('launch', b.target, '${t('تم تشغيل', 'Launched')} ${shortcutLabel(b)}');
    if (b.kind == 'radio') return _send('radio', b.target, '${t('تم تشغيل', 'Launched')} ${shortcutLabel(b)}');
    switch (b.target) {
      case 'mushaf':
        _control('quran', 'open_mushaf', t('فُتح المصحف', 'Mushaf opened'));
      case 'saver':
        _control('scenes', 'saver_preview', t('بدأت شاشة التوقف', 'Saver started'));
      case 'sources':
        _control('device', 'open_sources', t('فُتحت المصادر', 'Sources opened'));
      case 'stop':
        _control('quran', 'stop_all', t('تم الإيقاف', 'Stopped'));
    }
  }

  /// Read again each time the tab comes back into view.
  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final now = TickerMode.valuesOf(context).enabled;
    if (now && !_visible) _refresh();
    _visible = now;
  }

  /// The strip changes only once the sheet is down, so what was added is seen arriving.
  Future<void> _customize() async {
    final list = [..._mine];
    await showCustomizeSheet(context, ip, list);
    await Engine.saveButtons(ip, list);
    if (!mounted) return;
    final kept = {for (final b in list) b.id};
    final gone = {for (final b in _mine) if (!kept.contains(b.id)) b.id};
    final shown = [...list];
    for (final (i, b) in _mine.indexed) {
      if (gone.contains(b.id)) shown.insert(i.clamp(0, shown.length), b);
    }
    setState(() {
      _mine = shown;
      _leaving = gone;
    });
    await Future<void>.delayed(const Duration(milliseconds: 420));
    if (mounted) setState(() => _mine = list);
  }

  Widget _key(IconData icon, String name, VoidCallback onTap, {bool repeats = false, String? note}) => Semantics(
        button: true,
        label: note == null ? name : '$name $note',
        child: Press(
          onTap: onTap,
          repeats: repeats,
          child: SoftCard(
            padding: EdgeInsets.zero,
            child: SizedBox(
              height: 56,
              child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
                Directionality(textDirection: TextDirection.ltr, child: Icon(icon, color: AppColors.accentOf(context))),
                if (note != null) Text(note, maxLines: 1, textScaler: TextScaler.noScaling, style: TextStyle(fontSize: 11, height: 1.3, color: AppColors.textSecondaryOf(context))),
              ]),
            ),
          ),
        ),
      );

  Widget _row(int i, List<Widget> keys) => StaggeredItem(
        index: i,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(18, 0, 18, 10),
          child: Row(textDirection: TextDirection.ltr, children: [
            for (final (n, k) in keys.indexed) ...[if (n > 0) const SizedBox(width: 10), Expanded(child: k)],
          ]),
        ),
      );

  Widget _arrow(Alignment at, IconData icon, String k) => Align(
        alignment: at,
        child: Press(
          repeats: true,
          onTap: () => _send('key', k),
          child: SizedBox(width: 80, height: 80, child: Directionality(textDirection: TextDirection.ltr, child: Icon(icon, size: 40, color: AppColors.accentOf(context)))),
        ),
      );

  Widget _pad() => Container(
        width: 264,
        height: 264,
        decoration: BoxDecoration(
          shape: BoxShape.circle,
          color: AppColors.cardOf(context),
          boxShadow: [BoxShadow(color: Colors.black.withValues(alpha: .14), blurRadius: 36, offset: const Offset(0, 14))],
        ),
        child: Stack(children: [
          _arrow(Alignment.topCenter, Icons.keyboard_arrow_up_rounded, 'up'),
          _arrow(Alignment.bottomCenter, Icons.keyboard_arrow_down_rounded, 'down'),
          _arrow(const Alignment(-1, 0), Icons.keyboard_arrow_left_rounded, 'left'),
          _arrow(const Alignment(1, 0), Icons.keyboard_arrow_right_rounded, 'right'),
          Center(
            child: Press(
              onTap: () => _send('key', 'ok'),
              child: Container(
                width: 98,
                height: 98,
                alignment: Alignment.center,
                decoration: BoxDecoration(shape: BoxShape.circle, gradient: AppColors.buttonGradient),
                child: Text('OK', style: TextStyle(color: AppColors.onAction, fontSize: 22, fontWeight: FontWeight.w800)),
              ),
            ),
          ),
        ]),
      );

  void _swiped(String k) {
    HapticFeedback.lightImpact();
    _send('key', k);
  }

  /// Every 44 points of travel is one arrow; a tap is OK.
  Widget _swipePad() => GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTap: () => _swiped('ok'),
        onPanStart: (_) => _drag = Offset.zero,
        onPanUpdate: (d) {
          _drag += d.delta;
          if (_drag.distance < 44) return;
          _swiped(_drag.dx.abs() > _drag.dy.abs() ? (_drag.dx > 0 ? 'right' : 'left') : (_drag.dy > 0 ? 'down' : 'up'));
          _drag = Offset.zero;
        },
        child: Container(
          width: 300,
          height: 264,
          alignment: Alignment.center,
          padding: const EdgeInsets.all(20),
          decoration: BoxDecoration(color: AppColors.cardOf(context), borderRadius: BorderRadius.circular(36), boxShadow: AppColors.cardShadow(context)),
          child: Column(mainAxisSize: MainAxisSize.min, children: [
            Icon(Icons.swipe_rounded, size: 44, color: AppColors.accentOf(context)),
            const SizedBox(height: 12),
            Text(t('اسحب للتنقل · اضغط للموافقة', 'Swipe to Navigate · Tap for OK'), textAlign: TextAlign.center, style: TextStyle(fontWeight: FontWeight.w700, color: AppColors.textSecondaryOf(context))),
          ]),
        ),
      );

  Widget _action(IconData icon, String name, VoidCallback onTap) =>
      Padding(padding: const EdgeInsetsDirectional.only(start: 8), child: HeaderButton(icon: Icon(icon), tooltip: name, onTap: onTap));

  Widget _chip(IconData icon, String label, VoidCallback onTap) => Press(
        onTap: onTap,
        child: Container(
          width: 84,
          margin: const EdgeInsets.symmetric(horizontal: 5),
          decoration: BoxDecoration(
            color: AppColors.cardOf(context),
            borderRadius: BorderRadius.circular(20),
            boxShadow: AppColors.cardShadow(context),
          ),
          child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
            Icon(icon, color: AppColors.accentOf(context)),
            const SizedBox(height: 4),
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 6),
              child: Text(label, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 11.5, fontWeight: FontWeight.w600)),
            ),
          ]),
        ),
      );

  @override
  Widget build(BuildContext context) => Padding(
        padding: EdgeInsets.only(bottom: MediaQuery.paddingOf(context).bottom + 6),
        child: Column(children: [
          CurvedHeader(
            padding: const EdgeInsets.fromLTRB(16, 12, 16, 18),
            child: Row(children: [
              const SizedBox.square(dimension: 42, child: HeadMark()),
              const SizedBox(width: 10),
              Expanded(
                child: GestureDetector(
                  behavior: HitTestBehavior.opaque,
                  onTap: ip.isNotEmpty && !_offline ? null : () => startAgainAt(context, AppPageRoute(page: const WelcomeScreen())),
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisSize: MainAxisSize.min, children: [
                    Text(t('الريموت', 'Remote'), maxLines: 1, style: TextStyle(fontSize: 22, fontWeight: FontWeight.w800)),
                    if (ip.isEmpty || _offline) Text(t('غير متصل · اتصال', 'Disconnected · Connect'), maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 11.5)),
                  ]),
                ),
              ),
              _action(Icons.apps_rounded, t('التطبيقات', 'Apps'), () => showAppsSheet(context, ip)),
              _action(Icons.radio_rounded, t('الإذاعة', 'Radio'), () => showRadioSheet(context, ip)),
              _action(Icons.chat_rounded, t('رسالة', 'Message'), () => showMessageSheet(context, ip)),
              _action(_swipe ? Icons.gamepad_rounded : Icons.swipe_rounded, _swipe ? t('الأزرار', 'D-Pad') : t('لوحة السحب', 'Swipe Pad'), () => setState(() => _swipe = !_swipe)),
            ]),
          ),
          Expanded(
            child: Padding(
              padding: const EdgeInsets.all(14),
              child: Center(child: FittedBox(fit: BoxFit.scaleDown, child: StaggeredItem(child: Directionality(textDirection: TextDirection.ltr, child: _swipe ? _swipePad() : _pad())))),
            ),
          ),
          _row(1, [
            _key(Icons.undo_rounded, t('رجوع', 'Back'), () => _send('key', 'back')),
            _key(Icons.home_rounded, t('الرئيسية', 'Home'), () => _send('key', 'home')),
            _key(Icons.menu_rounded, t('القائمة', 'Menu'), () => _send('key', 'menu')),
          ]),
          _row(2, [
            _key(Icons.volume_down_rounded, t('خفض الصوت', 'Volume down'), () => _vol('down'), repeats: true),
            _key(Icons.volume_off_rounded, t('كتم الصوت', 'Mute'), () => _vol('mute'), note: _level),
            _key(Icons.volume_up_rounded, t('رفع الصوت', 'Volume up'), () => _vol('up'), repeats: true),
          ]),
          _row(3, [
            _key(Icons.skip_previous_rounded, t('السابق', 'Previous'), () => _media('ibtihal_prev')),
            _key(_playing ? Icons.pause_rounded : Icons.play_arrow_rounded, _playing ? t('إيقاف مؤقت', 'Pause') : t('تشغيل', 'Play'), () => _media('toggle_play')),
            _key(Icons.stop_rounded, t('إيقاف', 'Stop'), () => _media('stop_all')),
            _key(Icons.skip_next_rounded, t('التالي', 'Next'), () => _media('ibtihal_next')),
          ]),
          SizedBox(
            height: 70,
            child: ListView(scrollDirection: Axis.horizontal, padding: const EdgeInsets.symmetric(horizontal: 13, vertical: 3), children: [
              _chip(Icons.add_rounded, t('خصّص', 'Edit'), _customize),
              for (final b in _mine) _Arrive(key: ValueKey(b.id), gone: _leaving.contains(b.id), child: _chip(shortcutIcon(b), shortcutLabel(b), () => _run(b))),
            ]),
          ),
        ]),
      );
}

/// Takes its room as it grows in, and gives it back as it shrinks away.
class _Arrive extends StatelessWidget {
  final Widget child;
  final bool gone;
  const _Arrive({super.key, required this.child, required this.gone});
  @override
  Widget build(BuildContext context) => TweenAnimationBuilder<double>(
        tween: Tween(begin: 0, end: gone ? 0 : 1),
        duration: MediaQuery.disableAnimationsOf(context) ? Duration.zero : const Duration(milliseconds: 420),
        curve: gone ? Curves.easeOutCubic : Curves.easeOutBack,
        builder: (_, v, child) => Align(
          widthFactor: v < 0 ? 0 : v,
          child: Opacity(opacity: v.clamp(0, 1), child: Transform.scale(scale: .5 + .5 * v, child: child)),
        ),
        child: child,
      );
}

import 'dart:async';
import 'dart:convert';
import 'dart:math' as math;

import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';

import '../app/theme.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/common.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/toast.dart';
import 'home_config.dart';
import 'studio/preview.dart';

const _maxCards = 3;

List<(String, String)> get _types => [
  ('next_prayer', t('الصلاة القادمة', 'Next Prayer')),
  ('prayer_times', t('مواقيت الصلاة', 'Prayer Times')),
  ('clock_date', t('الساعة والتاريخ', 'Clock & Date')),
  ('adhkar_verse', t('الأذكار والآيات', 'Adhkar & Verses')),
  ('weather', t('الطقس', 'Weather')),
  ('device_status', t('حالة الجهاز', 'Device Status')),
  ('custom_text', t('نص مخصص', 'Custom Text')),
  ('composite', t('كارت مركّب', 'Composite')),
];

String _typeLabel(String type) => _types.firstWhere((t) => t.$1 == type, orElse: () => _types.first).$2;

Json _defaultCard(int num, String type, int x, int y) => {
      'id': 'fc_$num',
      'enabled': true,
      'type': type,
      'x_pct': x,
      'y_pct': y,
      'scale': 0.75,
      'opacity': 88,
      'font_scale': 1.0,
      'text_color': '#F5F1E8',
      'accent_color': '#D9B25F',
      'bg_color': '#0A1C22',
      'bg_style': 'glass',
      'padding_dp': 14,
      'corner_dp': 18,
      'schedule_mode': 'always',
      'before_prayer_min': 15,
      'periodic_every_min': 30,
      'periodic_show_sec': 20,
      'sched_start_min': 1080,
      'sched_end_min': 1380,
      'elements': ['clock_date', 'next_prayer', 'weather'],
    };

Json _defaultConfig() => {
      'enabled': false,
      'oled_shift': true,
      'oled_hide_every_min': 0,
      'oled_dim_pct': 100,
      'app_rule_mode': 'all',
      'app_rule_packages': <dynamic>[],
      'cards': <dynamic>[_defaultCard(1, 'next_prayer', 82, 8)],
    };

int _int(Object? v, int or) => (v as num?)?.round() ?? or;

class FloatingPage extends StatefulWidget {
  final String ip;
  const FloatingPage({super.key, required this.ip});
  @override
  State<FloatingPage> createState() => _FloatingPageState();
}

class _FloatingPageState extends State<FloatingPage> {
  Json _cfg = _defaultConfig();
  Json _preview = {};
  bool _canOverlay = true, _canUsage = false, _sending = false;
  int _active = 0, _rev = 0, _sel = 0;

  /// What the TV has; null until it has been read, so defaults never overwrite it.
  String? _synced;
  String? _seen;
  Timer? _watch;
  final _undo = <String>[];
  List _apps = const [];

  /// Where the dragged card's corner is, unrounded.
  Offset _drag = Offset.zero;
  bool _dragged = false;

  String get ip => widget.ip;
  List get _cards => _cfg['cards'] as List? ?? (_cfg['cards'] = <dynamic>[]);

  @override
  void initState() {
    super.initState();
    if (ip.isEmpty) return;
    _load();
    Engine.ask('apps', ip).then((r) {
      if (mounted) setState(() => _apps = r['items'] as List? ?? const []);
    });
    // every change reaches the TV by itself, once it has stopped changing (slider, drag)
    _watch = Timer.periodic(const Duration(milliseconds: 600), (_) {
      final now = jsonEncode(_cfg);
      if (now == _seen) _send();
      _seen = now;
    });
  }

  @override
  void dispose() {
    _watch?.cancel();
    _send();
    super.dispose();
  }

  void _toast(String message) {
    if (mounted) showTopToast(context, message);
  }

  Future<void> _load() async {
    final r = await Engine.get(ip, 'floating');
    if (!mounted) return;
    if (r['ok'] != true) {
      say(context, r['problem'] == null ? {'problem': t('تعذّر قراءة كروت التلفزيون', "Could not read the TV's cards")} : r);
      return;
    }
    setState(() => _take(r));
  }

  void _take(Json r) {
    _rev = _int(r['rev'], _rev);
    _cfg = r['config'] as Json? ?? _cfg;
    _preview = r['preview_data'] as Json? ?? _preview;
    _canOverlay = r['can_overlay'] as bool? ?? true;
    _canUsage = r['can_usage'] as bool? ?? false;
    _active = _int(r['active_windows'], 0);
    _synced = jsonEncode(_cfg);
  }

  /// Older televisions send no version and take the cards as they come.
  Future<Json> _post(Json config) => Engine.post(ip, 'floating', {'config': config, if (_rev != 0) 'rev': _rev});

  bool _stale(Json r) {
    _rev = _int(r['rev'], _rev);
    if (r['stale'] != true) return false;
    _toast(t('تغيّرت الكروت على التلفزيون، حُمّلت النسخة الأحدث', 'The cards changed on the TV; the newer ones are loaded'));
    if (mounted) _load();
    return true;
  }

  Future<void> _send() async {
    final now = jsonEncode(_cfg);
    if (_synced == null || now == _synced || _sending || ip.isEmpty) return;
    _synced = now;
    _sending = true;
    final r = await _post(jsonDecode(now) as Json);
    _sending = false;
    if (_stale(r) || !mounted) return;
    if (r['ok'] != true) {
      say(context, r);
      return;
    }
    setState(() => _canOverlay = r['can_overlay'] as bool? ?? true);
    _toast(!_canOverlay
        ? t('حُفظ التعديل، لكن الكروت لن تظهر حتى تمنح إذن الظهور فوق التطبيقات على التلفزيون', 'Saved, but cards stay hidden until the TV allows display over other apps')
        : _cfg['enabled'] != true
            ? t('حُفظ التعديل، والكروت العائمة متوقفة. فعّلها لتظهر', 'Saved; floating cards are off. Turn them on to see them')
            : t('طُبِّق التعديل، ويظهر كل كارت في موعده', 'Applied; each card shows at its scheduled time'));
  }

  Future<void> _apply() async {
    if (ip.isEmpty) return _toast(t('وضع المعاينة', 'Preview mode'));
    // never write the phone's starting defaults over cards it has not read
    if (_synced == null) {
      _toast(t('لم تُقرأ كروت التلفزيون بعد. جارٍ المحاولة', "The TV's cards are not read yet. Trying again"));
      return _load();
    }
    final r = await _post(_cfg);
    if (_stale(r) || !mounted) return;
    if (r['ok'] != true) {
      say(context, r);
      return;
    }
    setState(() => _take(r));
    _toast(_canOverlay ? t('تم حفظ ومزامنة الكروت العائمة على التلفزيون', 'Floating Cards saved & synced to TV') : t('حُفظ، لكن إذن الظهور فوق التطبيقات غير ممنوح على التلفزيون', 'Saved, but the TV has not allowed display over other apps'));
  }

  Future<void> _action(String action) async {
    if (ip.isEmpty) return _toast(t('وضع المعاينة', 'Preview mode'));
    final r = await Engine.control(ip, 'floating', action);
    if (mounted) say(context, r, t('تم إرسال الأمر للتلفزيون', 'Command sent to TV'));
  }

  Future<void> _file(Future<Json> Function(String) ask, String ok) async {
    if (ip.isEmpty) return _toast(t('وضع المعاينة', 'Preview mode'));
    final r = await ask(ip);
    if (mounted && r.isNotEmpty) say(context, r, ok); // empty: the picker was closed
  }

  Future<void> _restore() async {
    if (ip.isNotEmpty) {
      final yes = await showDialog<bool>(
        context: context,
        builder: (c) => AlertDialog(
          title: Text(t('استعادة نسخة؟', 'Restore a copy?')),
          content: Text(t('ستحلّ النسخة محل إعدادات التلفزيون الحالية بعد تطبيقها منه.', 'Once applied on the TV, the copy replaces its current settings.')),
          actions: [
            TextButton(onPressed: () => Navigator.pop(c, false), child: Text(t('إلغاء', 'Cancel'))),
            TextButton(onPressed: () => Navigator.pop(c, true), child: Text(t('اختيار الملف', 'Choose file'), style: const TextStyle(color: AppColors.accentRed))),
          ],
        ),
      );
      if (yes != true || !mounted) return;
    }
    await _file(Engine.restoreBackup, t('أُرسلت النسخة، وتُطبَّق من التلفزيون', 'Sent: apply it on the TV'));
  }

  void _pushUndo() {
    if (_undo.length >= 15) _undo.removeAt(0);
    _undo.add(jsonEncode(_cfg));
  }

  /// A change that can be undone.
  void _edit(VoidCallback change) {
    _pushUndo();
    setState(change);
  }

  void _undoLast() {
    if (_undo.isEmpty) return _toast(t('لا توجد تعديلات للتراجع عنها', 'Nothing to undo'));
    setState(() => _cfg = jsonDecode(_undo.removeLast()) as Json);
  }

  Future<void> _reset() async {
    final yes = await showDialog<bool>(
      context: context,
      builder: (c) => AlertDialog(
        title: Text(t('إعادة الضبط', 'Reset Floating Cards')),
        content: Text(t('سيتم إيقاف الكروت العائمة وإزالة كل التخصيصات.', 'This will disable Floating Cards and reset all customizations.')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c, false), child: Text(t('إلغاء', 'Cancel'))),
          TextButton(onPressed: () => Navigator.pop(c, true), child: Text(t('إعادة الضبط', 'Reset Floating Cards'), style: TextStyle(color: AppColors.accentRed))),
        ],
      ),
    );
    if (yes != true || !mounted) return;
    _edit(() {
      _cfg = _defaultConfig();
      _sel = 0;
      if (_synced != null) _synced = jsonEncode(_cfg); // the reset below already sends this
    });
    if (ip.isNotEmpty) _action('reset');
  }

  void _addCard() {
    final used = {for (final c in _cards) '${c['id']}'};
    var num = 1;
    while (used.contains('fc_$num')) {
      num++;
    }
    final second = _cards.length == 1;
    _edit(() {
      _cards.add(_cards.isEmpty
          ? _defaultCard(num, 'next_prayer', 82, 8)
          : _defaultCard(num, second ? 'clock_date' : 'adhkar_verse', second ? 8 : 50, second ? 8 : 82));
      _sel = _cards.length - 1;
    });
  }

  Future<void> _editText(Json card) async {
    var text = '${card['custom_body'] ?? ''}';
    final val = await showDialog<String>(
      context: context,
      builder: (c) => AlertDialog(
        title: Text(t('تعديل النص المخصص', 'Edit Custom Text')),
        content: TextFormField(initialValue: text, autofocus: true, onChanged: (v) => text = v, decoration: InputDecoration(hintText: t('مثال: لا تنسَ أذكار المساء', 'e.g., Evening adhkar reminder'))),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c), child: Text(t('إلغاء', 'Cancel'))),
          TextButton(onPressed: () => Navigator.pop(c, text), child: Text(t('حفظ', 'Save'))),
        ],
      ),
    );
    if (val == null || !mounted) return;
    _edit(() {
      if ('${card['custom_title'] ?? ''}'.isEmpty) card['custom_title'] = t('تذكير سِدرة', 'Sidra Note');
      card['custom_body'] = val;
    });
  }

  String _previewLine(String type) {
    String p(String k, String or) => '${_preview[k] ?? or}';
    return switch (type) {
      'next_prayer' => '${p('next_prayer_name', t('العصر', 'Asr'))} · ${p('next_prayer_time', t('3:22 م', '3:22 PM'))}',
      'clock_date' => p('clock', t('12:30 م', '12:30 PM')),
      'weather' => '${p('temp', '32°')} · ${p('place', t('مكة', 'Makkah'))}',
      'device_status' => p('ram', '1.1/1.9 GB'),
      'prayer_times' => t('الفجر · الظهر · العصر', 'Fajr · Dhuhr · Asr'),
      'adhkar_verse' => t('سُبْحَانَ اللَّهِ وَبِحَمْدِهِ', 'SubhanAllah'),
      'composite' => t('الساعة · الصلاة · الطقس', 'Clock · Prayer · Weather'),
      _ => t('تذكير سِدرة', 'Sidra Note'),
    };
  }

  /// Kept as one widget, so dragging a card does not redraw the screen under it.
  late final Widget _screen = RepaintBoundary(child: TvPreview(ip: ip));

  /// The television's screen in small, with the cards dragged about on it.
  Widget _stage() => ClipRRect(
        borderRadius: BorderRadius.circular(14),
        child: AspectRatio(
          aspectRatio: 16 / 9,
          child: LayoutBuilder(builder: (context, box) {
            final w = box.maxWidth, h = box.maxHeight, u = w / 360;
            final ghost = _cards.isEmpty;
            final cards = ghost ? [_defaultCard(1, 'next_prayer', 82, 8)] : _cards;
            final dim = _int(_cfg['oled_dim_pct'], 100) / 100 * (ghost ? .65 : 1);
            return Stack(textDirection: TextDirection.ltr, children: [
              Positioned.fill(child: _screen),
              for (final (i, c) in cards.take(_maxCards).indexed)
                () {
                  final type = '${c['type'] ?? 'next_prayer'}';
                  final scale = (c['scale'] as num?)?.toDouble() ?? 1;
                  final alpha = (_int(c['opacity'], 88) / 100 * dim).clamp(.2, 1.0);
                  final cw = math.min(w * .46, (type == 'prayer_times' || type == 'composite' ? 142 : 112) * u * scale);
                  final ch = math.min(h * .46, (type == 'composite' ? 56 : 38) * u * scale);
                  final left = math.max(4 * u, math.min(w - cw - 4 * u, (w - cw) * _int(c['x_pct'], 82) / 100));
                  final top = math.max(4 * u, math.min(h - ch - 4 * u, (h - ch) * _int(c['y_pct'], 8) / 100));
                  final accent = Color(0xFF000000 | (int.tryParse('${c['accent_color'] ?? ''}'.replaceFirst('#', ''), radix: 16) ?? 0xD9B25F));
                  return Positioned(
                    left: left,
                    top: top,
                    width: cw,
                    height: ch,
                    child: RawGestureDetector(
                      behavior: HitTestBehavior.opaque,
                      gestures: {
                        _EagerPan: GestureRecognizerFactoryWithHandlers<_EagerPan>(_EagerPan.new, (g) {
                          g.onStart = (_) {
                            _drag = Offset(left, top);
                            _dragged = false;
                            if (!ghost) setState(() => _sel = i);
                          };
                          g.onUpdate = (d) {
                            if (ghost) return;
                            if (!_dragged) _pushUndo();
                            _dragged = true;
                            _drag += d.delta;
                            setState(() {
                              // the inverse of how the card is placed above
                              c['x_pct'] = (_drag.dx * 100 / (w - cw)).round().clamp(0, 100);
                              c['y_pct'] = (_drag.dy * 100 / (h - ch)).round().clamp(0, 100);
                            });
                          };
                        }),
                      },
                      child: Container(
                        decoration: BoxDecoration(
                          color: c['bg_style'] == 'minimal' ? null : const Color(0xFF0A1C22).withValues(alpha: (c['bg_style'] == 'solid' ? .92 : .75) * alpha),
                          borderRadius: BorderRadius.circular(math.min(ch * .38, 9 * u * scale)),
                          // the selection ring belongs to the editor, not to the card
                          border: i == _sel && !ghost ? Border.all(color: accent, width: 1.8 * u) : null,
                        ),
                        alignment: Alignment.center,
                        padding: const EdgeInsets.all(2),
                        child: FittedBox(
                          fit: BoxFit.scaleDown,
                          child: Column(children: [
                            Text(_typeLabel(type), textDirection: english ? TextDirection.ltr : TextDirection.rtl, style: TextStyle(fontSize: math.max(7.5 * u, 8.2 * u * scale), fontWeight: FontWeight.w700, color: accent.withValues(alpha: alpha))),
                            Text(_previewLine(type), textDirection: english ? TextDirection.ltr : TextDirection.rtl, style: TextStyle(fontSize: math.max(7 * u, 7.6 * u * scale), fontWeight: FontWeight.w600, color: const Color(0xFFF5F1E8).withValues(alpha: alpha))),
                          ]),
                        ),
                      ),
                    ),
                  );
                }(),
            ]);
          }),
        ),
      );

  Widget _slider(String title, num value, int min, int max, int step, String unit, ValueChanged<int> set) {
    final v = value.clamp(min, max).toDouble();
    return SoftCard(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 4),
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Row(children: [
          Expanded(child: Text(title, style: const TextStyle(fontSize: 14.2, fontWeight: FontWeight.w700))),
          Text('${v.round()}$unit', textDirection: TextDirection.ltr),
        ]),
        Slider(value: v, min: min.toDouble(), max: max.toDouble(), divisions: (max - min) ~/ step, onChanged: (x) => setState(() => set(x.round()))),
      ]),
    );
  }

  Widget _group(List<OptionRow> rows) => OptionGroup(rows: rows);

  List<Widget> _editor(Json card) {
    final type = '${card['type'] ?? 'next_prayer'}';
    final x = _int(card['x_pct'], 82), y = _int(card['y_pct'], 8);
    final anchor = y > 55 ? (x < 50 ? 'bl' : 'br') : (x > 30 && x < 65 ? 'tc' : (x < 50 ? 'tl' : 'tr'));
    final mode = '${card['schedule_mode'] ?? 'always'}';
    final els = [for (final e in card['elements'] as List? ?? const []) '$e'];
    if (els.isEmpty) els.addAll(['clock_date', 'next_prayer']);
    void set(String k, Object v) => _edit(() => card[k] = v);
    final title = '${card['custom_title'] ?? ''}';
    return [
      Chips(t('نوع الكارت', 'Card Type'), value: type, options: _types, onChanged: (v) => set('type', v)),
      if (type == 'custom_text')
        _group([
          OptionRow(
            icon: Icons.edit_note_rounded,
            label: t('النص المخصص', 'Custom Note Text'),
            note: title.isEmpty ? t('اضغط لكتابة العنوان والرسالة', 'Tap to edit title and message') : '$title: ${card['custom_body'] ?? ''}',
            onTap: () => _editText(card),
          ),
        ]),
      if (type == 'composite')
        _group([
          for (final (k, label) in _types)
            if (k != 'composite' && k != 'prayer_times')
              switchRow(Icons.widgets_rounded, label, els.contains(k), (_) {
                _edit(() {
                  if (!els.contains(k)) {
                    els.add(k);
                  } else if (els.length > 1) {
                    els.remove(k);
                  }
                  card['elements'] = els;
                });
              }, note: els.contains(k) ? t('مُضمّن · الترتيب ${els.indexOf(k) + 1}', 'Included · Order #${els.indexOf(k) + 1}') : t('غير مضمّن', 'Not included')),
        ]),
      Chips(t('موضع سريع (أو اسحب بالمعاينة)', 'Quick Anchor (or drag above)'),
          value: anchor,
          options: [('tr', t('أعلى يمين', 'Top Right')), ('tl', t('أعلى يسار', 'Top Left')), ('tc', t('أعلى وسط', 'Top Center')), ('br', t('أسفل يمين', 'Bottom Right')), ('bl', t('أسفل يسار', 'Bottom Left'))],
          onChanged: (v) => _edit(() {
                card['x_pct'] = v == 'tl' || v == 'bl' ? 0 : (v == 'tc' ? 50 : 100);
                card['y_pct'] = v == 'br' || v == 'bl' ? 100 : 0;
              })),
      _slider(t('حجم الكارت', 'Card Size'), ((card['scale'] as num? ?? .75) * 100).round(), 55, 160, 5, '%', (v) => card['scale'] = v / 100),
      _slider(t('الشفافية', 'Opacity'), _int(card['opacity'], 88), 20, 100, 5, '%', (v) => card['opacity'] = v),
      _slider(t('حجم الخط', 'Font Size'), ((card['font_scale'] as num? ?? 1) * 100).round(), 80, 150, 5, '%', (v) => card['font_scale'] = v / 100),
      _slider(t('المسافات الداخلية', 'Padding & Spacing'), _int(card['padding_dp'], 14), 8, 28, 2, ' dp', (v) => card['padding_dp'] = v),
      Chips(t('خلفية الكارت', 'Card Background'),
          value: '${card['bg_style'] ?? 'glass'}',
          options: [('glass', t('زجاج سِدرة', 'Sidra Glass')), ('solid', t('داكن واضح', 'Dark Solid')), ('minimal', t('شفاف خفيف', 'Minimal'))],
          onChanged: (v) => set('bg_style', v)),
      Chips(t('لون التمييز والنص', 'Accent Palette'),
          value: '${card['accent_color'] ?? '#D9B25F'}',
          options: [('#D9B25F', t('ذهبي سِدرة', 'Sidra Gold')), ('#7DD3AE', t('زمردي', 'Emerald')), ('#92CBFA', t('سماوي', 'Sky')), ('#F5F1E8', t('عاجي', 'Ivory'))],
          onChanged: (v) => set('accent_color', v)),
      Chips(t('توقيت ونمط الظهور', 'Display Schedule'),
          value: mode,
          options: [('always', t('دائم', 'Always')), ('before_prayer', t('قبل الصلاة', 'Before Prayer')), ('periodic', t('دوري', 'Periodic')), ('scheduled', t('مجدول', 'Scheduled')), ('on_demand', t('عند الطلب', 'On Demand'))],
          onChanged: (v) => set('schedule_mode', v)),
      if (mode == 'before_prayer') _slider(t('يظهر قبل الصلاة بـ', 'Show before prayer'), _int(card['before_prayer_min'], 15), 5, 60, 5, t(' د', 'm'), (v) => card['before_prayer_min'] = v),
      if (mode == 'periodic') ...[
        _slider(t('يتكرر كل', 'Repeat every'), _int(card['periodic_every_min'], 30), 5, 120, 5, t(' د', 'm'), (v) => card['periodic_every_min'] = v),
        _slider(t('مدة الظهور', 'Show duration'), _int(card['periodic_show_sec'], 20), 5, 120, 5, t(' ث', 's'), (v) => card['periodic_show_sec'] = v),
      ],
      if (mode == 'scheduled') ...[
        _slider(t('من الساعة', 'Start Hour'), _int(card['sched_start_min'], 1080) ~/ 60, 0, 23, 1, ':00', (v) => card['sched_start_min'] = v * 60),
        _slider(t('إلى الساعة', 'End Hour'), _int(card['sched_end_min'], 1380) ~/ 60, 0, 23, 1, ':00', (v) => card['sched_end_min'] = v * 60),
      ],
      _group([
        OptionRow(
          icon: Icons.delete_rounded,
          color: AppColors.accentRed,
          label: t('حذف هذا الكارت', 'Delete This Card'),
          // undo brings it back, so no question first
          onTap: () => _edit(() {
            _cards.remove(card);
            _sel = 0;
          }),
        ),
      ]),
    ];
  }

  @override
  Widget build(BuildContext context) {
    final enabled = _cfg['enabled'] == true;
    final cards = _cards;
    if (_sel >= cards.length) _sel = math.max(0, cards.length - 1);
    final rule = '${_cfg['app_rule_mode'] ?? 'all'}';
    final picked = [for (final p in _cfg['app_rule_packages'] as List? ?? const []) '$p'];
    return SubPage(icon: Icons.picture_in_picture_alt_rounded, 
      title: t('الكروت العائمة', 'Floating Cards'),
      foot: Row(children: [
        Expanded(child: FilledButton.icon(onPressed: _apply, icon: const Icon(Icons.check_rounded), label: Text(t('حفظ وتطبيق', 'Save & Apply')))),
        const SizedBox(width: 10),
        TextButton.icon(onPressed: _undoLast, icon: const Icon(Icons.undo_rounded), label: Text(t('تراجع', 'Undo'))),
      ]),
      children: [
        _stage(),
        Text(t('اسحب أي كارت على الشاشة أعلاه لتحديد موقعه', 'Drag any card on the screen above to position it'), textAlign: TextAlign.center, style: TextStyle(fontSize: 12, color: AppColors.textSecondaryOf(context))),
        _group([
          switchRow(Icons.picture_in_picture_alt_rounded, t('تفعيل الكروت العائمة على التلفزيون', 'Enable Floating Cards on TV'), enabled, (v) {
            _edit(() {
              _cfg['enabled'] = v;
              if (v && _cards.isEmpty) {
                _cards.add(_defaultCard(1, 'next_prayer', 82, 8));
                _sel = 0;
              }
            });
          }, note: enabled ? t('مفعّلة · نوافذ نشطة: $_active / $_maxCards', 'Enabled · Active windows: $_active / $_maxCards') : t('معطّلة: لا توجد نوافذ أو خدمات خلفية', 'Disabled: no overlay windows or background ticks')),
          if (!_canOverlay)
            OptionRow(
              icon: Icons.settings_rounded,
              label: t('إذن الظهور فوق التطبيقات مطلوب على التلفزيون', 'Overlay permission needed on TV'),
              note: t('اضغط لفتحه على التلفزيون', 'Tap to open it on the TV'),
              onTap: () => _action('open_overlay_perm'),
            ),
        ]),
        Row(children: [
          Expanded(child: FilledButton.tonalIcon(onPressed: () => _action('show_now'), icon: const Icon(Icons.visibility_rounded), label: Text(t('إظهار مؤقت الآن', 'Show Now (25s)')))),
          const SizedBox(width: 10),
          Expanded(child: FilledButton.tonalIcon(onPressed: () => _action('hide_now'), icon: const Icon(Icons.visibility_off_rounded), label: Text(t('إخفاء الآن', 'Hide Now')))),
        ]),
        Heading(t('الكروت النشطة (${cards.length} / $_maxCards)', 'Active Cards (${cards.length} / $_maxCards)')),
        Pills<int>(
          onPage: true,
          options: [for (final (i, c) in cards.indexed) (i, '${i + 1}. ${_typeLabel('${c['type']}')}'), if (cards.length < _maxCards) (-1, '+ ${t('إضافة', 'Add')}')],
          chosen: (i) => i == _sel,
          onTap: (i) => i < 0 ? _addCard() : setState(() => _sel = i),
        ),
        if (cards.isNotEmpty) ..._editor(cards[_sel] as Json),
        Heading(t('حماية شاشات OLED', 'OLED Burn-In Protection')),
        _group([
          switchRow(Icons.blur_on_rounded, t('تحريك طفيف دوري للبكسلات', 'Subtle Periodic Pixel Shift'), _cfg['oled_shift'] as bool? ?? true, (v) => _edit(() => _cfg['oled_shift'] = v),
              note: t('يحرك الكارت قليلًا كل 3 دقائق لمنع آثار التثبيت', 'Drifts cards slightly every 3 min to prevent burn-in')),
        ]),
        Chips(t('إخفاء دوري للراحة (25 ثانية)', 'Periodic Rest-Hide (25s)'),
            value: '${_int(_cfg['oled_hide_every_min'], 0)}',
            options: [('0', t('متوقف', 'Off')), ('15', t('كل 15 د', 'Every 15m')), ('30', t('كل 30 د', 'Every 30m')), ('60', t('كل 60 د', 'Every 60m'))],
            onChanged: (v) => _edit(() => _cfg['oled_hide_every_min'] = int.parse(v))),
        Chips(t('سطوع الكروت العائمة', 'OLED Brightness Level'),
            value: '${_int(_cfg['oled_dim_pct'], 100)}',
            options: const [('100', '100%'), ('80', '80%'), ('60', '60%'), ('45', '45%')],
            onChanged: (v) => _edit(() => _cfg['oled_dim_pct'] = int.parse(v))),
        Heading(t('قواعد التطبيقات والاستثناءات', 'App Rules & Exceptions')),
        Chips(t('نطاق الظهور على التطبيقات', 'App Visibility Rule'),
            value: rule,
            options: [('all', t('كل التطبيقات', 'All Apps')), ('exclude', t('استثناء تطبيقات', 'Exclude Selected')), ('only', t('تطبيقات محددة فقط', 'Only Selected'))],
            onChanged: (v) => _edit(() => _cfg['app_rule_mode'] = v)),
        if (rule != 'all')
          _group([
            OptionRow(
              icon: Icons.settings_rounded,
              label: t('إذن الوصول إلى الاستخدام على التلفزيون', 'TV Usage Access Permission'),
              note: _canUsage ? t('ممنوح: قواعد التطبيقات تعمل', 'Granted: app rules active') : t('غير ممنوح: اضغط لفتحه على التلفزيون', 'Not granted: tap to open it on the TV'),
              onTap: () => _action('open_usage_perm'),
            ),
          ]),
        if (rule != 'all' && _apps.isNotEmpty)
          _group([
            for (final a in _apps)
              switchRow(Icons.apps_rounded, '${a['n'] ?? a['p']}', picked.contains('${a['p']}'), (v) {
                _edit(() => _cfg['app_rule_packages'] = [...picked.where((p) => p != '${a['p']}'), if (v) '${a['p']}']);
              }),
          ]),
        Heading(t('النسخ الاحتياطي والاستعادة', 'Backup & Reset')),
        _group([
          OptionRow(
            icon: Icons.download_rounded,
            label: t('تنزيل نسخة إلى الهاتف', 'Save a copy to this phone'),
            note: t('تشمل إعدادات الكروت العائمة ضمن نسخة التلفزيون', 'Floating Cards are backed up with the TV settings'),
            onTap: () => _file(Engine.saveBackup, t('حُفظت النسخة على الهاتف', 'Copy saved on the phone')),
          ),
          OptionRow(icon: Icons.upload_rounded, label: t('إرسال نسخة من الهاتف', 'Send a copy from this phone'), note: t('تُطبَّق من التلفزيون بعد وصولها', 'Apply it on the TV once it arrives'), onTap: _restore),
        ]),
        _group([
          OptionRow(icon: Icons.restart_alt_rounded, color: AppColors.accentRed, label: t('إعادة الكروت العائمة للافتراضي', 'Reset Floating Cards'), onTap: _reset),
        ]),
      ],
    );
  }
}

/// Takes the finger as soon as it lands, so dragging a card does not scroll the page.
class _EagerPan extends PanGestureRecognizer {
  @override
  void addAllowedPointer(PointerDownEvent event) {
    super.addAllowedPointer(event);
    resolve(GestureDisposition.accepted);
  }
}

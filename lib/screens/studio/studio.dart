/// The TV screen layout editor, ported from the phone app's CardStudioView.java.
library;

import 'dart:async';
import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter/gestures.dart' show kTouchSlop;
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../../app/theme.dart';
import '../../bridge.dart';
import '../../i18n.dart';
import '../../widgets/common.dart';
import '../../widgets/folding_page.dart';
import '../../widgets/header_button.dart';
import '../../widgets/motion_60fps/gooey_toggle_switch.dart';
import '../../widgets/option_group.dart';
import '../../widgets/page.dart';
import '../../widgets/staggered_item.dart';
import '../../widgets/toast.dart';
import 'canvas.dart';
import 'layout.dart';
import 'preview.dart';

const _draftKey = 'studio_draft_v7', _baseKey = 'studio_base', _sceneKey = 'studio_depth_scene';

class StudioPage extends StatefulWidget {
  /// '' is preview mode.
  final String ip;
  const StudioPage({super.key, required this.ip});
  @override
  State<StudioPage> createState() => _StudioPageState();
}

class _StudioPageState extends State<StudioPage> {
  Map<String, String> _v = freshDesign();
  final _undo = <Map<String, String>>[], _redo = <Map<String, String>>[];
  SharedPreferences? _prefs;
  bool _restored = false, _draft = false, _saving = false;

  // what the television told
  final _live = defaultLive();
  Map? _tvValues;
  List? _tvScenes;
  String _revision = '', _sceneId = '';
  bool _locked = false; // the TV's phone editing is a window that closes by itself
  bool _tvAr = true;
  late final _pictures = TvPictures(() => setState(() {}));

  // editor
  int _category = 0, _selStd = 0, _selStudio = 0;
  bool _hidden = false, _clean = false;
  final _hits = <Hit>[];
  double? _dragX;
  Offset _down = Offset.zero;
  bool _moved = false;
  // set while a corner of a studio card is being pulled
  ({double side, int span, StudioGrid grid, Map<String, String> before})? _resize;

  bool get _connected => widget.ip.isNotEmpty;
  bool get _ar => _connected ? _tvAr : !english;
  bool get _depth => _v['_depth'] == '1';
  bool get _custom => _v['_custom'] == '1';
  StudioGrid get _grid => StudioGrid.read(_v['_grid']!);

  @override
  void initState() {
    super.initState();
    _start();
  }

  @override
  void dispose() {
    SystemChrome.setPreferredOrientations([]);
    SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
    _pictures.dispose();
    super.dispose();
  }

  Future<void> _start() async {
    final prefs = await SharedPreferences.getInstance();
    if (!mounted) return;
    _prefs = prefs;
    final raw = prefs.getString(_draftKey) ?? '';
    if (raw.isNotEmpty) {
      try {
        final saved = jsonDecode(raw) as Map;
        setState(() {
          _v = {for (final e in freshDesign().entries) e.key: '${saved[e.key] ?? e.value}'};
          _restored = _draft = true;
        });
      } on FormatException {
        prefs.remove(_draftKey);
      }
    }
    await _load();
  }

  Future<void> _load() async {
    if (!_connected) return;
    _pictures.loadBackdrop(widget.ip);
    final answers = await Future.wait([Engine.ask('homeLive', widget.ip), Engine.design(widget.ip)]);
    if (!mounted) return;
    final live = answers[0], design = answers[1];
    setState(() {
      if (live['ok'] == true) _applyLive(live);
      _locked = design['locked'] == true;
      if (design['offline'] != true && !_locked) _applyDesign(design);
    });
    if (live['ok'] != true && live['problem'] != null) say(context, live);
    _pictures.loadIcons(widget.ip, _live);
  }

  void _applyLive(Json live) {
    mergeLive(_live, live);
    if (live['tv_ar'] is bool) _tvAr = live['tv_ar'] as bool;
    if (_draft) return;
    takeValues(_v, live, const ['tiles', 'dock_count', 'theme', 'cards_order', 'depth_cards', 'home_clock', 'home_clock_size', 'glass_blur']);
    _takeScene(live);
  }

  void _applyDesign(Json r) {
    _revision = '${r['revision'] ?? ''}';
    if (r['ar'] is bool) _tvAr = r['ar'] as bool;
    final vals = r['values'];
    _tvValues = vals is Map ? vals : null;
    _tvScenes = r['scenes'] as List?;
    if (vals is! Map) return;
    if (_draft) {
      // the draft does not carry the scene: keep what the television (or this phone) last had
      final on = '${vals['depth_home'] ?? ''}';
      _sceneId = on.isNotEmpty ? on : _prefs?.getString(_sceneKey) ?? 'mix';
      return;
    }
    // what the television held when a draft is begun: whatever still equals it was never touched here
    _prefs?.setString(_baseKey, jsonEncode(vals));
    takeValues(_v, vals, designDefaults.keys);
    _takeScene(vals);
  }

  void _takeScene(Map from) {
    takeScene(_v, from);
    // the television forgets the scene when depth is off: the phone keeps the last one
    _sceneId = '${from['depth_home'] ?? ''}';
    if (_sceneId.isNotEmpty) {
      _prefs?.setString(_sceneKey, _sceneId);
    } else {
      _sceneId = _prefs?.getString(_sceneKey) ?? 'mix';
    }
  }

  // ---- editing, undo, draft

  /// Runs a change; only one that really changed something enters the history.
  void _edit(VoidCallback change) {
    final before = {..._v};
    setState(change);
    _remember(before);
  }

  void _remember(Map<String, String> before) {
    if (_v.entries.every((e) => before[e.key] == e.value)) return;
    if (!_draft) _prefs?.setString(_baseKey, _tvValues == null ? '' : jsonEncode(_tvValues));
    setState(() {
      _undo.add(before);
      if (_undo.length > 25) _undo.removeAt(0);
      _redo.clear();
      _draft = true;
    });
    _persist();
  }

  void _persist() => _draft ? _prefs?.setString(_draftKey, jsonEncode(_v)) : _prefs?.remove(_draftKey);

  void _step(List<Map<String, String>> from, List<Map<String, String>> to) {
    if (from.isEmpty) return;
    setState(() {
      to.add(_v);
      _v = from.removeLast();
      _draft = _restored || _undo.isNotEmpty;
    });
    _persist();
  }

  void _set(String key, String value) => _edit(() => _v[key] = value);
  void _flip(String key) => _set(key, _v[key] == '1' ? '0' : '1');

  bool _editGrid(bool Function(StudioGrid g) change) {
    final g = _grid;
    if (!change(g)) return false;
    _set('_grid', g.encode());
    return true;
  }

  // ---- sending

  /// The chosen scene if the television has it, the mix if it has any other, else none.
  String _sceneOnTv(String id) {
    final scenes = _tvScenes;
    if (scenes == null) return id;
    if (scenes.any((s) => s is Map && '${s['id']}' == id)) return id;
    if (scenes.isNotEmpty) return 'mix';
    showTopToast(context, t('لا توجد مشاهد عمق على التلفزيون. نزّلها منه أولًا', 'The TV has no depth scenes yet — download one there first'), icon: Icons.info_outline_rounded);
    return '';
  }

  /// An untouched setting is not sent: it cannot fail, and a freely placed layout is not flattened by accident.
  void _keepOnlyChanged(Map<String, String> changes) {
    final tv = _tvValues;
    if (tv == null) return;
    // never read from the television: a value still at its default counts as untouched, so it overwrites nothing
    Map base = const {...designDefaults, 'depth_home': '', 'studio_home': '', 'studio_depth': ''};
    try {
      base = jsonDecode(_prefs?.getString(_baseKey) ?? '') as Map;
    } on FormatException {
      // nothing stored
    }
    String flat(String k, String v, Object? other) {
      final s = '$other';
      return k.startsWith('studio_') && v.isNotEmpty && s.isNotEmpty ? StudioGrid.read(s).encode() : s;
    }

    changes.removeWhere((k, v) {
      if (!tv.containsKey(k)) return false;
      if (v == flat(k, v, tv[k])) return true;
      // changed on the television since: its value stays
      return base.containsKey(k) && v == flat(k, v, base[k]);
    });
  }

  Future<void> _save({bool close = false}) async {
    if (_saving) return;
    if (!_connected) {
      showTopToast(context, t('وضع المعاينة — اتصل بالتلفزيون للتطبيق', 'Preview mode — connect to TV to apply'), icon: Icons.visibility_rounded);
      return;
    }
    HapticFeedback.selectionClick();
    final changes = <String, String>{
      for (final k in designDefaults.keys) k: _v[k]!,
      'depth_home': _depth ? _sceneOnTv(_sceneId) : '',
      _depth ? 'studio_depth' : 'studio_home': _custom ? _v['_grid']! : '',
    };
    _keepOnlyChanged(changes);
    setState(() => _saving = true);
    final res = await Engine.design(widget.ip, {'revision': _revision, 'changes': changes});
    if (!mounted) return;
    setState(() => _saving = false);
    if (res['stale'] == true) {
      _fail(t('تعارض مراجعة — جارٍ تحديث حالة التلفزيون', 'Revision conflict — reloading TV state'));
      await _load();
    } else if (res['locked'] == true) {
      _fail(t('افتح «تخصيص سِدرة من الهاتف» على التلفزيون أولًا', 'Enable Phone Layout Editing on TV first'));
    } else if (res['ok'] == true) {
      setState(() {
        _restored = _draft = false;
        _undo.clear();
        _redo.clear();
      });
      _persist();
      tvDesignChanged.value++;
      final skipped = _failedNames(res);
      if (skipped == null) {
        showTopToast(context, t('تم تطبيق التصميم على التلفزيون', 'Layout applied & confirmed on TV'), color: AppColors.accentGreen);
      } else {
        _fail('${t('طُبِّق الباقي، وتعذّر تطبيق: ', 'Applied the rest; could not apply: ')}$skipped');
      }
      if (close) {
        Navigator.of(context).pop();
      } else {
        await _load();
      }
    } else {
      final skipped = _failedNames(res);
      _fail(skipped != null ? '${t('تعذّر تطبيق: ', 'Could not apply: ')}$skipped' : res['problem'] as String? ?? t('تعذر حفظ التصميم على التلفزيون', 'Could not save layout to TV'));
    }
  }

  void _fail(String message) {
    HapticFeedback.heavyImpact();
    showTopToast(context, message, icon: Icons.error_outline_rounded, color: AppColors.accentRed);
  }

  static String? _failedNames(Json answer) {
    final failed = answer['failed'];
    if (failed is! List || failed.isEmpty) return null;
    return {
      for (final k in failed.map((e) => '$e'))
        k.startsWith('studio_')
            ? t('ترتيب الكروت', 'card layout')
            : k == 'tiles' || k == 'dock_count'
                ? t('أيقونات التطبيقات', 'app tiles')
                : k.startsWith('depth_')
                    ? t('مشهد العمق', 'depth scene')
                    : k.startsWith('show_')
                        ? t('إظهار العناصر', 'shown items')
                        : k == 'theme' || k == 'glass_blur'
                            ? t('المظهر', 'appearance')
                            : t('إعداد آخر', 'another setting')
    }.join(t('، ', ', '));
  }

  // ---- touches on the picture

  void _pointerDown(PointerDownEvent e, double unit) {
    final at = e.localPosition / unit;
    _moved = false;
    _down = e.localPosition;
    _resize = null;
    if (_custom) {
      // the bottom corners of the selected card pull it wider or narrower
      for (final h in _hits.where((h) => h.id == _selStudio && !_clean)) {
        final reach = [24 / unit, h.rect.width / 3, h.rect.height / 2].reduce((a, b) => a < b ? a : b);
        for (final (corner, side) in [(h.rect.bottomLeft, -1.0), (h.rect.bottomRight, 1.0)]) {
          if ((at - corner).distance <= reach) {
            _resize = (side: side, span: _grid.span[h.id], grid: _grid, before: {..._v});
            return;
          }
        }
      }
    }
    for (final h in _hits) {
      if (!h.rect.contains(at)) continue;
      HapticFeedback.selectionClick();
      setState(() {
        _custom ? _selStudio = h.id : _selStd = h.id;
        _dragX = at.dx;
      });
      return;
    }
  }

  void _pointerMove(PointerMoveEvent e, double unit) {
    if ((e.localPosition - _down).distance > kTouchSlop) _moved = true;
    final pull = _resize;
    if (pull != null) {
      // a centred row grows on both sides, so the finger travels half a slot per slot
      final slots = ((e.localPosition.dx - _down.dx) / unit * pull.side * 2 / ((_custom && _depth ? 1190 : 914) / 6)).round();
      final want = pull.span + slots;
      final g = pull.grid.copy();
      while (g.span[_selStudio] != want && g.resize(_selStudio, want > g.span[_selStudio] ? 1 : -1)) {}
      if (g.encode() != _v['_grid']) {
        HapticFeedback.selectionClick();
        setState(() => _v['_grid'] = g.encode());
      }
    } else if (_dragX != null) {
      setState(() => _dragX = e.localPosition.dx / unit);
    }
  }

  void _pointerUp(PointerEvent e) {
    final pull = _resize, x = _dragX;
    _resize = null;
    if (pull != null) return _remember(pull.before);
    if (x == null) return;
    setState(() => _dragX = null);
    if (!_moved || e is PointerCancelEvent) return; // a tap only selects
    if (_custom) {
      final forward = (x > tvW / 2) != _ar;
      _editGrid((g) => g.row(_selStudio).length > 1 && g.move(_selStudio, forward ? 1 : -1, 0));
    } else if (!_depth && _selStd < 2) {
      final wantSwap = _ar ? x < 420 : x > 860;
      final swapped = int.parse(_v['cards_order']!) & 1 != 0;
      if (_selStd == 1 ? wantSwap != swapped : wantSwap == swapped) _swap(1);
    }
  }

  void _swap(int bit) => _set('cards_order', '${int.parse(_v['cards_order']!) ^ bit}');

  // ---- leaving, full screen, orientation

  Future<void> _leaving() async {
    if (_hidden) return _setHidden(false);
    final choice = await showDialog<String>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(t('تغييرات غير محفوظة', 'Unsaved Changes')),
        content: Text(t('لديك تعديلات لم تُطبَّق على التلفزيون بعد. هل تريد تطبيقها قبل الخروج؟', 'You have unapplied changes to your TV layout. Apply them before leaving?')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context), child: Text(t('البقاء', 'Cancel'))),
          TextButton(
              onPressed: () => Navigator.pop(context, 'discard'),
              child: Text(t('تجاهل والخروج', 'Discard'), style: TextStyle(color: AppColors.accentRed))),
          FilledButton(onPressed: () => Navigator.pop(context, 'save'), child: Text(t('تطبيق وحفظ', 'Apply & Save'))),
        ],
      ),
    );
    if (!mounted || choice == null) return;
    if (choice == 'save') return _save(close: true);
    _prefs?.remove(_draftKey);
    Navigator.of(context).pop();
  }

  void _setHidden(bool hidden) {
    setState(() {
      _hidden = hidden;
      if (!hidden) _clean = false;
    });
    SystemChrome.setEnabledSystemUIMode(hidden ? SystemUiMode.immersiveSticky : SystemUiMode.edgeToEdge);
  }

  Future<void> _reset() async {
    final yes = await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        title: Text(t('استعادة الافتراضي', 'Reset to TV Defaults')),
        content: Text(t('سيعود التخطيط إلى الوضع الأصلي. لن يتغير التلفزيون حتى تضغط «تطبيق».', 'The layout goes back to the default. The TV does not change until you press Apply.')),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context), child: Text(t('إلغاء', 'Cancel'))),
          TextButton(
              onPressed: () => Navigator.pop(context, true),
              child: Text(t('استعادة', 'Reset'), style: TextStyle(color: AppColors.accentRed))),
        ],
      ),
    );
    if (!mounted || yes != true) return;
    _edit(() {
      for (final k in [
        'show_prayer', 'show_verse', 'show_adhkar', 'show_weather', 'show_device', 'show_clock', 'show_date', 'show_greeting', 'show_dock', //
        'cards_order', 'dock_count', 'tiles', 'home_clock', 'home_clock_size', 'theme',
      ]) {
        _v[k] = designDefaults[k]!;
      }
      _v['_depth'] = _v['_custom'] = '0';
      _v['_grid'] = StudioGrid.defaults().encode();
    });
    showTopToast(context, t('تمت استعادة الإعدادات الافتراضية', 'Reset to TV default layout'));
  }

  Future<void> _photo() async {
    if (!_connected) {
      showTopToast(context, t('وضع المعاينة — اتصل بالتلفزيون أولًا', 'Preview mode — connect to TV first'), icon: Icons.visibility_rounded);
      return;
    }
    final r = await Engine.pickPhoto(widget.ip);
    // an empty answer is the picker closed without a choice
    if (!mounted || r.isEmpty) return;
    if (say(context, r, t('أُرسلت الصورة إلى التلفزيون', 'Photo sent to TV'))) await _pictures.loadBackdrop(widget.ip);
  }

  // ---- the page

  Widget _picture() => AspectRatio(
        aspectRatio: 16 / 9,
        child: LayoutBuilder(builder: (context, box) {
          final unit = box.maxWidth / tvW;
          return Semantics(
            label: t('معاينة شاشة تلفزيون سِدرة. اضغط بطاقة لتحديدها واسحبها لنقلها', 'SIDRA TV screen preview. Tap a card to select it and drag to move it'),
            child: Listener(
              onPointerDown: (e) => _pointerDown(e, unit),
              onPointerMove: (e) => _pointerMove(e, unit),
              onPointerUp: _pointerUp,
              onPointerCancel: _pointerUp,
              child: ClipRRect(
                borderRadius: BorderRadius.circular(14),
                child: CustomPaint(
                  size: Size.infinite,
                  painter: TvPainter(
                    TvScene(
                      d: _v,
                      live: _live,
                      grid: _grid,
                      backdrop: _pictures.backdrop,
                      icons: _pictures.icons,
                      tints: _pictures.tints,
                      ar: _ar,
                      depth: _depth,
                      custom: _custom,
                      guides: !_clean,
                      selected: _custom ? _selStudio : _selStd,
                      dragX: _dragX,
                    ),
                    _hits,
                  ),
                ),
              ),
            ),
          );
        }),
      );

  Widget _switches(List<(IconData, String, String?, bool, VoidCallback)> rows) => OptionGroup(rows: [
        for (final (icon, label, note, value, flip) in rows)
          OptionRow(icon: icon, label: label, note: note, onTap: flip, trailing: GooeyToggleSwitch(value: value, onChanged: (_) => flip())),
      ]);

  (IconData, String, String?, bool, VoidCallback) _show(IconData icon, String label, String key) =>
      (icon, label, null, _v[key] == '1', () => _flip(key));

  Widget _chips(String title, String key, List<(String, String)> options) =>
      Chips(title, options: options, value: _v[key] ?? '', onChanged: (x) => _set(key, x));

  List<Widget> _controls() => switch (_category) {
        0 => _cards(),
        1 => [
            _switches([
              _show(Icons.schedule_rounded, t('الساعة الرئيسية', 'Home Clock'), 'show_clock'),
              _show(Icons.calendar_month_rounded, t('التاريخ الهجري والميلادي', 'Hijri & Civil Date'), 'show_date'),
              _show(Icons.auto_awesome_rounded, t('عبارة الترحيب', 'Greeting'), 'show_greeting'),
              _show(Icons.apps_rounded, t('الشريط السفلي (الدوك)', 'TV Bottom Dock'), 'show_dock'),
              _show(Icons.campaign_rounded, t('شريط الإقامة', 'Iqama banner'), 'show_banner'),
              _show(Icons.tune_rounded, t('الملف الشخصي ومركز التحكم', 'Profile and control centre'), 'show_quick'),
              _show(Icons.tv_rounded, t('آخر التطبيقات المفتوحة', 'Recent Apps Row'), 'show_recent'),
            ]),
          ],
        2 => [
            _chips(t('نمط المشهد والتخطيط', 'Home Layout Mode'), '_depth', [('0', t('عادي', 'Normal')), ('1', t('عمق', 'Depth'))]),
            if (_depth) ...[
              _chips(t('حجم ساعة العمق', 'Depth Clock Size'), 'depth_home_size', const [('80', '80%'), ('100', '100%'), ('120', '120%')]),
              _chips(t('إزاحة أفقية', 'Horizontal Shift'), 'depth_home_dx', [('-10', t('يمين', 'Start')), ('0', t('وسط', 'Center')), ('10', t('يسار', 'End'))]),
              _chips(t('إزاحة رأسية', 'Vertical Shift'), 'depth_home_dy', [('-4', t('أعلى', 'Up')), ('0', t('وسط', 'Mid')), ('4', t('أسفل', 'Down'))]),
            ],
            OptionGroup(rows: [OptionRow(icon: Icons.add_photo_alternate_rounded, label: t('إرسال صورة جديدة للبيت', 'Import Family Photo to TV'), onTap: _photo)]),
          ],
        3 => [
            _chips(t('شكل الساعة', 'Clock Face'), 'home_clock', [('digital', t('رقمية', 'Digital')), ('analog', t('عقارب', 'Analog Dial'))]),
            // the television sizes the dial only; digits have one size
            if (_v['home_clock'] == 'analog') ...[
              _chips(t('حجم ساعة العقارب', 'Dial size'), 'home_clock_size', [for (final s in [80, 100, 120, 140, 160, 180, 200]) ('$s', '$s%')]),
            ],
          ],
        4 => [
            _chips(t('حجم بطاقات الدوك', 'TV Dock Tile Size'), 'tiles', [('s', t('صغير (6)', 'Small (6)')), ('m', t('متوسط (5)', 'Medium (5)')), ('l', t('كبير (4)', 'Large (4)'))]),
            _chips(t('عدد تطبيقات الدوك', 'Dock Capacity'), 'dock_count', [('0', t('تلقائي', 'Auto')), for (var i = 4; i <= 12; i++) ('$i', '$i')]),
          ],
        _ => [
            _chips(t('لون إضاءة التلفزيون', 'TV Accent Theme'), 'theme', [('gold', t('ذهبي', 'Gold')), ('silver', t('فضي', 'Silver')), ('emerald', t('زمردي', 'Emerald')), ('rose', t('وردي', 'Rose'))]),
            _switches([
              (Icons.blur_on_rounded, t('ضبابية الزجاج', 'TV Glass Blur'), t('تفعيل خلفية الزجاج المصنفر على التلفزيون', 'Frosted glass cards on TV'), _v['glass_blur'] == '1', () => _flip('glass_blur')),
              (Icons.visibility_rounded, t('معاينة نقية بدون حدود التحديد', 'Clean Preview (Hide Guides)'), t('إخفاء إطار ومقابض التحديد', 'Hide selection rim & handles'), _clean, () => setState(() => _clean = !_clean)),
            ]),
            OptionGroup(rows: [
              OptionRow(
                icon: Icons.screen_rotation_rounded,
                label: _landscape ? t('التبديل للوضع العمودي', 'Switch to Portrait') : t('وضع تحرير أفقي', 'Landscape 16:9 Mode'),
                onTap: () => SystemChrome.setPreferredOrientations(
                    _landscape ? [DeviceOrientation.portraitUp] : [DeviceOrientation.landscapeLeft, DeviceOrientation.landscapeRight]),
              ),
              OptionRow(icon: Icons.restart_alt_rounded, color: AppColors.accentRed, label: t('استعادة الافتراضي', 'Reset to TV Defaults'), onTap: _reset),
            ]),
          ],
      };

  Widget _button(IconData icon, String label, VoidCallback onTap) => OutlinedButton.icon(
        onPressed: onTap,
        icon: Icon(icon, size: 20),
        label: Text(label, maxLines: 1, overflow: TextOverflow.ellipsis),
      );

  Widget _title(String text) => Text(text, style: const TextStyle(fontSize: 14.2, fontWeight: FontWeight.w700));

  static String _cardName(int i) => t(studioNames[i], studioNamesEn[i]);

  List<Widget> _cards() {
    final mode = _chips(t('طريقة ترتيب الكروت', 'Card Arrangement'), '_custom', [('0', t('التخطيط الأصلي', 'Standard TV')), ('1', t('استوديو مخصص', 'Custom Grid'))]);
    if (!_custom) {
      if (_depth) {
        return [
          mode,
          _chips(t('كروت وضع العمق', 'Depth Row Cards'), 'depth_cards', [
            ('prayer,verse', t('الصلاة + المصحف', 'Prayer + Mushaf')),
            ('prayer,verse,adhkar', t('الصلاة + المصحف + الأذكار', 'All 3 Cards')),
            ('prayer,adhkar', t('الصلاة + الأذكار', 'Prayer + Adhkar')),
            ('verse', t('المصحف فقط', 'Mushaf Only')),
          ]),
        ];
      }
      return [
        mode,
        OptionGroup(rows: [
          OptionRow(icon: Icons.swap_horiz_rounded, label: t('تبديل الصلاة/القرآن', 'Swap Top Pair'), onTap: () => _swap(1)),
          OptionRow(icon: Icons.swap_vert_rounded, label: int.parse(_v['cards_order']!) & 2 != 0 ? t('الأذكار بالأسفل', 'Adhkar Bottom') : t('الأذكار بالأعلى', 'Adhkar Top'), onTap: () => _swap(2)),
        ]),
        _switches([
          _show(Icons.mosque_rounded, t('كارت مواقيت الصلاة', 'Prayer Times Card'), 'show_prayer'),
          _show(Icons.menu_book_rounded, t('كارت المصحف والآية', 'Holy Mushaf Card'), 'show_verse'),
          _show(Icons.auto_awesome_rounded, t('كارت الأذكار اليومية', 'Daily Adhkar Card'), 'show_adhkar'),
          _show(Icons.wb_sunny_rounded, t('كارت الطقس', 'Weather Card'), 'show_weather'),
          _show(Icons.storage_rounded, t('كارت حالة الجهاز', 'Device Status Card'), 'show_device'),
        ]),
      ];
    }
    final g = _grid, sel = _selStudio, below = g.second.contains(sel);
    return [
      mode,
      SoftCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          _title('${t('المحدد: ', 'Selected: ')}${_cardName(sel)}'),
          const SizedBox(height: 10),
          Row(children: [
        Expanded(
            child: _button(Icons.width_wide_rounded, t('توسيع +', 'Wider +'), () {
          // at its widest the button starts over by narrowing
          if (!_editGrid((g) => g.resize(sel, 1))) _editGrid((g) => g.resize(sel, -1));
        })),
        const SizedBox(width: 8),
        Expanded(
            child: _button(below ? Icons.vertical_align_top_rounded : Icons.vertical_align_bottom_rounded, below ? t('للصف 1', 'To Row 1') : t('للصف 2', 'To Row 2'), () {
          if (!_editGrid((g) => g.move(sel, 0, below ? -1 : 1))) _fail(t('لا يوجد متسع في الصف الآخر', 'No room in the other row'));
        })),
          ]),
        ]),
      ),
      SoftCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          _title(t('كتالوج كروت التلفزيون (11)', 'TV Card Catalog (11)')),
          const SizedBox(height: 4),
          Text(t('اسحب البطاقة لنقلها، أو اسحب زاويتها السفلى لتغيير عرضها. اضغط اسم البطاقة المحددة مرة أخرى لإزالتها.', 'Drag a card to move it, or drag its bottom corner to change its width. Tap the selected card’s name again to remove it.'),
          style: TextStyle(fontSize: 12, color: AppColors.textSecondaryOf(context))),
          const SizedBox(height: 12),
          Pills<int>(
          options: [for (var i = 0; i < studioNames.length; i++) (i, '${g.has(i) ? '✓' : '+'} ${_cardName(i)}')],
          chosen: (i) => i == sel,
          onTap: (i) {
            if (i == sel && g.has(i)) {
              _editGrid((g) => g.remove(i));
              return;
            }
            setState(() => _selStudio = i);
            if (!g.has(i) &&
                !_editGrid((g) {
                  if (g.add(i, g.first)) return true;
                  g.two = true;
                  return g.add(i, g.second);
                })) {
              _fail(t('لا يوجد متسع. أزل بطاقة أولًا', 'No room. Remove a card first'));
            }
          },
        ),
        ]),
      ),
    ];
  }

  bool get _landscape => MediaQuery.orientationOf(context) == Orientation.landscape;

  Widget _header() {
    final (label, icon) = _saving
        ? (t('جارٍ التطبيق...', 'Applying...'), Icons.sync_rounded)
        : _draft
            ? (t('مسودة غير محفوظة', 'Unsaved Draft'), Icons.edit_rounded)
            : !_connected
                ? (t('وضع المعاينة', 'Preview mode'), Icons.visibility_rounded)
                : _locked
                    ? (t('افتح تخصيص سِدرة على التلفزيون', 'Open phone editing on the TV'), Icons.lock_rounded)
                    : _tvValues == null
                        ? (t('لم تُقرأ إعدادات التلفزيون', 'TV settings not read'), Icons.sync_problem_rounded)
                        : (t('متزامن', 'Synced'), Icons.check_circle_rounded);
    return Row(children: [
      HeaderButton.back(context),
      const SizedBox(width: 12),
      Expanded(
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisSize: MainAxisSize.min, children: [
          Text(t('محرر الشاشة', 'TV Studio'), maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 18, height: 1.35, fontWeight: FontWeight.w800, color: Colors.white)),
          Row(children: [
            Icon(icon, size: 14, color: Colors.white),
            const SizedBox(width: 5),
            Flexible(child: Text(label, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 12, color: Color(0xE6FFFFFF)))),
          ]),
        ]),
      ),
      const ThemeButton(),
      const SizedBox(width: 8),
      HeaderButton(onTap: () => _setHidden(true), tooltip: t('ملء الشاشة', 'Fullscreen'), icon: const Icon(Icons.fullscreen_rounded)),
    ]);
  }

  /// The television itself: the picture inside a slim glass edge.
  Widget _screen() => Container(
        padding: const EdgeInsets.all(5),
        decoration: BoxDecoration(color: Colors.white.withValues(alpha: .20), borderRadius: BorderRadius.circular(19)),
        child: _picture(),
      );

  Widget _bottom() => SoftCard(
        padding: const EdgeInsets.all(8),
        child: Row(children: [
          IconButton(onPressed: _undo.isEmpty ? null : () => _step(_undo, _redo), tooltip: t('تراجع', 'Undo'), color: AppColors.accentOf(context), icon: const Icon(Icons.undo_rounded)),
          IconButton(onPressed: _redo.isEmpty ? null : () => _step(_redo, _undo), tooltip: t('إعادة', 'Redo'), color: AppColors.accentOf(context), icon: const Icon(Icons.redo_rounded)),
          const SizedBox(width: 6),
          Expanded(
            child: FilledButton.icon(
              onPressed: _saving ? null : _save,
              style: FilledButton.styleFrom(minimumSize: const Size(0, 48)),
              icon: const Icon(Icons.check_rounded),
              label: Text(t('تطبيق التغييرات', 'Apply Changes'), maxLines: 1, overflow: TextOverflow.ellipsis),
            ),
          ),
        ]),
      );

  /// The parts of the screen, all six in sight; the chosen one's tile slides.
  Widget _tabs() {
    final tabs = [
      (Icons.dashboard_rounded, t('الكروت', 'Cards')), (Icons.widgets_rounded, t('العناصر', 'Elements')), (Icons.wallpaper_rounded, t('الخلفية', 'Backdrop')), //
      (Icons.schedule_rounded, t('الساعة', 'Clock')), (Icons.apps_rounded, t('التطبيقات', 'Apps')), (Icons.palette_rounded, t('المظهر', 'Look')),
    ];
    return SoftCard(
      padding: const EdgeInsets.all(6),
      child: SizedBox(
        height: 34 + MediaQuery.textScalerOf(context).scale(20),
        child: Stack(children: [
          AnimatedAlign(
            alignment: AlignmentDirectional(-1 + 2 * _category / (tabs.length - 1), 0),
            duration: const Duration(milliseconds: 300),
            curve: Curves.easeOutCubic,
            child: FractionallySizedBox(
              widthFactor: 1 / tabs.length,
              heightFactor: 1,
              child: DecoratedBox(decoration: BoxDecoration(color: AppColors.action, borderRadius: BorderRadius.circular(18))),
            ),
          ),
          Row(children: [
            for (final (i, (icon, name)) in tabs.indexed)
              Expanded(
                child: Semantics(
                  button: true,
                  selected: i == _category,
                  child: GestureDetector(
                    behavior: HitTestBehavior.opaque,
                    onTap: () {
                      HapticFeedback.selectionClick();
                      setState(() => _category = i);
                    },
                    child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
                      Icon(icon, size: 22, color: i == _category ? AppColors.onAction : AppColors.textSecondaryOf(context)),
                      const SizedBox(height: 2),
                      FittedBox(
                        fit: BoxFit.scaleDown,
                        child: Text(name, maxLines: 1, style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, color: i == _category ? AppColors.onAction : AppColors.textSecondaryOf(context))),
                      ),
                    ]),
                  ),
                ),
              ),
          ]),
        ]),
      ),
    );
  }

  Widget _panel({required EdgeInsets padding, List<Widget> top = const []}) => ListView(key: ValueKey(_category), padding: padding, children: [
        ...top,
        for (final (i, c) in _controls().indexed) StaggeredItem(index: i, child: c is OptionGroup ? c : Padding(padding: const EdgeInsets.only(bottom: 14), child: c)),
      ]);

  @override
  Widget build(BuildContext context) {
    final Widget body;
    if (_hidden) {
      body = Stack(children: [
        Center(child: _picture()),
        PositionedDirectional(
          bottom: 10,
          start: 10,
          child: Row(children: [
            IconButton.filledTonal(onPressed: () => _setHidden(false), tooltip: t('إظهار الأدوات', 'Show Tools'), icon: const Icon(Icons.fullscreen_exit_rounded)),
            const SizedBox(width: 8),
            IconButton.filledTonal(
                onPressed: () => setState(() => _clean = !_clean),
                tooltip: _clean ? t('إظهار التحديد', 'Show Guides') : t('معاينة نقية', 'Clean View'),
                icon: Icon(_clean ? Icons.select_all_rounded : Icons.visibility_rounded)),
            if (_draft) ...[
              const SizedBox(width: 8),
              IconButton.filled(onPressed: _saving ? null : _save, tooltip: t('تطبيق', 'Apply'), icon: const Icon(Icons.check_rounded)),
            ],
          ]),
        ),
      ]);
    } else if (_landscape) {
      body = SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(12, 8, 12, 8),
          child: Row(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            Expanded(flex: 9, child: Center(child: _picture())),
            const SizedBox(width: 12),
            Expanded(
              flex: 6,
              child: Column(children: [
                ClipRRect(borderRadius: BorderRadius.circular(24), child: HeadSurface(child: Padding(padding: const EdgeInsets.all(8), child: _header()))),
                // a short screen scrolls the tabs with the controls
                Expanded(child: _panel(padding: const EdgeInsets.only(top: 12), top: [_tabs(), const SizedBox(height: 14)])),
                _bottom(),
              ]),
            ),
          ]),
        ),
      );
    } else {
      body = Column(children: [
        CurvedHeader(
          padding: const EdgeInsets.fromLTRB(12, 9, 12, 16),
          child: Column(children: [
            _header(),
            const SizedBox(height: 12),
            ConstrainedBox(constraints: BoxConstraints(maxHeight: MediaQuery.sizeOf(context).height * .3), child: _screen()),
          ]),
        ),
        Padding(padding: const EdgeInsets.fromLTRB(16, 14, 16, 0), child: _tabs()),
        // the controls pass under the capsule instead of being cut above it
        Expanded(
          child: Stack(children: [
            _panel(padding: EdgeInsets.fromLTRB(16, 14, 16, 90 + MediaQuery.paddingOf(context).bottom)),
            Positioned(left: 16, right: 16, bottom: 10 + MediaQuery.paddingOf(context).bottom, child: _bottom()),
          ]),
        ),
      ]);
    }
    return PopScope(
      canPop: !_hidden && !_draft,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) _leaving();
      },
      // lying down there is no coloured head under the clock: it follows the page
      child: AnnotatedRegion<SystemUiOverlayStyle>(
        value: (Theme.of(context).brightness == Brightness.dark ? SystemUiOverlayStyle.light : SystemUiOverlayStyle.dark).copyWith(
          statusBarColor: Colors.transparent,
          systemNavigationBarColor: Colors.transparent,
          systemNavigationBarContrastEnforced: false,
          systemNavigationBarIconBrightness: Theme.of(context).brightness == Brightness.dark ? Brightness.light : Brightness.dark,
        ),
        child: Scaffold(body: body),
      ),
    );
  }
}

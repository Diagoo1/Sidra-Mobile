import 'package:flutter/material.dart';

import '../bridge.dart';
import '../i18n.dart';
import '../widgets/app_shimmer.dart';
import '../widgets/common.dart';
import '../widgets/page.dart';
import '../widgets/toast.dart';

/// What the television could not apply, in the person's words; null when all went through.
String? _failedNames(Json answer) {
  final failed = answer['failed'] as List? ?? const [];
  if (failed.isEmpty) return null;
  return {
    for (final k in failed.map((e) => '$e'))
      k.startsWith('studio_')
          ? t('ترتيب الكروت', 'card layout')
          : k == 'tiles' || k == 'dock_count'
              ? t('أيقونات التطبيقات', 'app tiles')
              : k.startsWith('depth_')
                  ? t('مشهد العمق', 'depth scene')
                  : k.startsWith('saver_') || k == 'sv_source'
                      ? t('شاشة التوقف', 'Screensaver')
                      : k.startsWith('bg_')
                          ? t('الخلفية', 'background')
                          : k.startsWith('show_')
                              ? t('إظهار العناصر', 'shown items')
                              : k == 'theme' || k == 'glass_blur'
                                  ? t('المظهر', 'appearance')
                                  : k.startsWith('photo_')
                                      ? t('معرض الصور', 'photos')
                                      : t('إعداد آخر', 'another setting')
  }.join(t('، ', ', '));
}

/// Backgrounds and the screensaver's look and sound, through the TV's design API.
class DesignPage extends StatefulWidget {
  final String ip;
  const DesignPage({super.key, required this.ip});
  @override
  State<DesignPage> createState() => _DesignPageState();
}

class _DesignPageState extends State<DesignPage> {
  Json? _r;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    // preview mode: the page is drawn complete, with nothing chosen
    final r = widget.ip.isEmpty
        ? <String, dynamic>{'values': <String, dynamic>{}, 'sources': {'builtin': '', 'mix': '', 'video': '', 'mine': ''}}
        : await Engine.design(widget.ip);
    if (mounted) setState(() => _r = r);
  }

  Future<void> _set(String key, String val) async {
    if (widget.ip.isEmpty) return showTopToast(context, t('وضع المعاينة', 'Preview mode'));
    final body = <String, dynamic>{'revision': '${_r!['revision'] ?? ''}', 'changes': {key: val}};
    var a = await Engine.design(widget.ip, body);
    if (a['stale'] == true) {
      // the television moved on since this page was read: read it and send this one change again
      final now = await Engine.design(widget.ip);
      a = await Engine.design(widget.ip, {...body, 'revision': '${now['revision'] ?? ''}'});
    }
    if (!mounted) return;
    final failed = _failedNames(a);
    say(context, failed == null ? a : {'problem': t('تعذّر تطبيق: $failed', 'Could not apply: $failed')}, t('تم الحفظ', 'Saved'));
    await _load(); // the revision moved
  }

  static List<(String, String)> _pairs(Object? o) => [for (final e in (o as Map? ?? const {}).entries) ('${e.key}', '${e.value}')];

  List<(String, String)> _sources(bool saver) {
    final names = {'builtin': t('خلفيات سِدرة', 'Sidra'), 'mix': t('خليط', 'Mix'), 'video': t('الفيديو', 'Video'), 'mine': t('صوري', 'My photos')};
    final o = _r!['sources'] as Map?;
    if (o == null) return const [];
    return [
      if (saver) ('', t('مثل الرئيسية', 'Same as home')),
      for (final (k, name) in _pairs(o))
        if (!(saver && k.isEmpty)) (k, name.isEmpty ? names[k] ?? k : name),
    ];
  }

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.wallpaper_rounded, title: t('الخلفيات وشاشة التوقف', 'Backgrounds and screensaver'), children: _blocks());

  List<Widget> _blocks() {
    final r = _r;
    if (r == null) {
      return [
        const AppShimmer(
          enabled: true,
          child: Column(children: [
            SoftCard(child: SizedBox(height: 70, width: double.infinity)),
            SizedBox(height: 12),
            SoftCard(child: SizedBox(height: 70, width: double.infinity)),
          ]),
        ),
      ];
    }
    final values = r['values'] as Map?;
    if (values == null) {
      return [
        SoftCard(
          child: Column(children: [
            const Icon(Icons.lock_rounded, size: 38),
            const SizedBox(height: 10),
            Text(r['offline'] == true || r['auth'] == true ? '${r['problem']}' : t('التخصيص من الهاتف مقفول', 'Phone editing is closed'), textAlign: TextAlign.center),
            const SizedBox(height: 4),
            Text(t('افتحه من التلفزيون: التحكم من الهاتف ← تخصيص سِدرة من الهاتف', 'Open it on the TV, on the Phone Remote page'), textAlign: TextAlign.center),
            const SizedBox(height: 12),
            FilledButton(
              onPressed: () {
                setState(() => _r = null);
                _load();
              },
              child: Text(t('إعادة المحاولة', 'Retry')),
            ),
          ]),
        ),
      ];
    }
    Widget? chips(String key, String title, List<(String, String)> options) =>
        options.isEmpty ? null : Chips(title, value: '${values[key] ?? ''}', options: options, onChanged: (v) => _set(key, v));
    final every = [('1', t('1 د', '1 min')), ('3', t('3 د', '3 min')), ('5', t('5 د', '5 min')), ('10', t('10 د', '10 min')), ('15', t('15 د', '15 min')), ('30', t('30 د', '30 min')), ('60', t('60 د', '60 min'))];
    final sounds = [
      ('off', t('بدون', 'Off')), ('nature', t('الطبيعة', 'Nature')), ('mix', t('الخلطة', 'Mixer')), ('radio', t('الإذاعة', 'Radio')), ('reciter', t('القارئ', 'Reciter')),
      ('tasbeeh', t('التسبيح', 'Tasbeeh')), ('salat', t('الصلاة على النبي', 'Salawat')), //
    ];
    return [
      Heading(t('خلفية الرئيسية', 'Home background')),
      chips('bg_source', t('مصدر الخلفية', 'Source'), _sources(false)),
      chips('bg_order', t('ترتيب الصور', 'Order'), [('random', t('عشوائي', 'Random')), ('list', t('بالترتيب', 'In order'))]),
      chips('bg_every', t('تتبدّل كل', 'Change every'), every),
      chips('depth_mix_minutes', t('تبديل مشاهد العمق كل', 'Depth scenes change every'), every),
      Heading(t('شاشة التوقف', 'Screensaver')),
      chips('sv_source', t('صور شاشة التوقف', 'Pictures'), _sources(true)),
      chips('saver_sound', t('صوت شاشة التوقف', 'Sound'), [...sounds, ..._pairs(r['sounds'])]),
      chips('saver_station', t('الإذاعة', 'Radio'), [for (final s in r['stations'] as List? ?? const []) ('$s', '$s')]),
      chips('saver_reciter', t('القارئ', 'Reciter'), _pairs(r['readers'])),
      chips('saver_clock', t('شكل الساعة', 'Clock'), [('digital', t('رقمية', 'Digital')), ('analog', t('عقارب', 'Analog'))]),
      chips('saver_clock_size', t('حجم الساعة', 'Clock size'), [for (var i = 50; i <= 140; i += 10) ('$i', '$i%')]),
      chips('saver_layout', t('ترتيب الشاشة', 'Layout'), [('', t('تلقائي', 'Automatic')), ('stack', t('الآية تحت الساعة', 'Verse under the clock')), ('right', t('الساعة يمين', 'Clock on the right')), ('left', t('الساعة شمال', 'Clock on the left'))]),
      chips('saver_zoom', t('حركة الصورة', 'Picture movement'), [('on', t('تقريب بطيء', 'Slow zoom')), ('off', t('ثابتة', 'Still'))]),
      chips('photo_rotation', t('تبديل صور المعرض', 'Photo rotation'), [('slide', t('تتابع الصف', 'Shift row')), ('one', t('واحدة بالدور', 'One at a time')), ('group', t('المجموعة معًا', 'All together')), ('still', t('ثابتة', 'Still'))]),
      chips('photo_columns', t('عدد الصور', 'Photos across'), [for (var i = 1; i <= 5; i++) ('$i', '$i')]),
      Heading(t('ساعة العمق في شاشة التوقف', 'Depth clock on the screensaver')),
      chips('depth_saver_size', t('الحجم', 'Size'), const [('80', '80%'), ('100', '100%'), ('120', '120%')]),
      chips('depth_saver_dx', t('أفقيًا', 'Across'), [('-10', t('يمين', 'Right')), ('0', t('وسط', 'Middle')), ('10', t('يسار', 'Left'))]),
      chips('depth_saver_dy', t('رأسيًا', 'Up and down'), [('-4', t('أعلى', 'Up')), ('0', t('وسط', 'Middle')), ('4', t('أسفل', 'Down'))]),
    ].nonNulls.toList();
  }
}

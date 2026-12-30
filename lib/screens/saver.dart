import 'package:flutter/material.dart';

import '../bridge.dart';
import '../i18n.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/toast.dart';
import 'scenes.dart';

/// Screen saver, calm sleep and the sound mixer (the television's `scenes` page).
class SaverPage extends StatelessWidget {
  final String ip;

  /// Opens the design page; its row is left out when not given.
  final VoidCallback? onDesign;
  const SaverPage({super.key, required this.ip, this.onDesign});

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.auto_awesome_rounded, title: t('التوقف والأصوات', 'Saver & Sound Mixer'), children: [Domain(ip: ip, domain: 'scenes', builder: _body)]);

  Widget _body(BuildContext context, Json d, Save save) {
    Future<bool> set(String k, Object v) => save({k: v}, t('تم الحفظ', 'Saved'));
    String str(String k, String or) => '${d[k] ?? or}';
    OptionRow action(IconData icon, String label, String note, String action) =>
        OptionRow(icon: icon, label: label, note: note, onTap: () => set('action', action));

    final mix = Map<String, dynamic>.from(d['mix'] as Map? ?? {});
    // a newer TV sends its whole list of sounds; the five below are what an older one is known to have
    final sent = d['sounds'] as List? ?? [];
    final tracks = sent.isNotEmpty
        ? [for (final e in sent) ('${(e as List)[0]}', '${e[1]}')]
        : [('rain', t('صوت المطر', 'Rain')), ('sea', t('أمواج البحر', 'Ocean waves')), ('birds', t('زقزقة الطيور', 'Birds')), ('fire', t('المدفأة', 'Fireplace')), ('wind', t('نسيم هادئ', 'Gentle wind'))];

    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      OptionGroup(rows: [
        action(Icons.slideshow_rounded, t('معاينة شاشة التوقف الآن', 'Preview Screen Saver'), t('تفتح مباشرة على شاشة التلفزيون', 'Opens live on TV'), 'saver_preview'),
        action(Icons.hotel_rounded, t('بدء النوم الهادئ', 'Start Calm Sleep'), t('تعتيم وصوت خافت تدريجيًا', 'Gradual dim and quiet sound'), 'sleep'),
        action(Icons.menu_book_rounded, t('بدء جو القرآن الهادئ', 'Start Quran Ambience'), t('خلفية هادئة وتلاوة مباشرة على التلفزيون', 'Calm backdrop with live recitation'), 'quran'),
      ]),
      OptionGroup(rows: [
        pickRow(context, Icons.timer_rounded, t('تبدأ شاشة التوقف بعد', 'Saver starts after'),
            [('0', t('أبدًا', 'Never')), ('5', t('5 دقائق', '5 min')), ('10', t('10 دقائق', '10 min')), ('15', t('15 دقيقة', '15 min')), ('30', t('30 دقيقة', '30 min'))],
            str('saver_after', '15'), (v) => set('saver_after', v)),
        pickRow(context, Icons.hourglass_bottom_rounded, t('مدة تشغيل شاشة التوقف', 'Saver Run Duration'),
            [('0', t('مفتوح', 'Unlimited')), ('5', t('5 دقائق', '5 min')), ('15', t('15 دقيقة', '15 min')), ('30', t('30 دقيقة', '30 min')), ('60', t('ساعة', '1 hour')), ('120', t('ساعتان', '2 hours'))],
            str('saver_run', '30'), (v) => set('saver_run', v)),
        if (onDesign != null)
          OptionRow(icon: Icons.wallpaper_rounded, label: t('الخلفيات وشاشة التوقف', 'Backgrounds and screensaver'), note: t('المصدر والترتيب، وصوت التوقف وساعته وصوره', 'Source and order, screensaver sound, clock and photos'), onTap: onDesign),
      ]),
      OptionGroup(title: t('إعدادات النوم الهادئ', 'Calm Sleep Settings'), rows: [
        pickRow(context, Icons.snooze_rounded, t('مؤقت النوم الهادئ', 'Sleep Timer'), [('15', t('15 دقيقة', '15 min')), ('30', t('30 دقيقة', '30 min')), ('60', t('ساعة', '1 hour')), ('120', t('ساعتان', '2 hours'))],
            str('sleep_min', '30'), (v) => set('sleep_min', v)),
        pickRow(context, Icons.music_note_rounded, t('صوت النوم الهادئ', 'Sleep Audio Source'),
            [('off', t('صامت', 'Off')), ('nature', t('الطبيعة', 'Nature')), ('mix', t('الخلطة', 'Sound Mixer')), ('radio', t('الإذاعة', 'Quran Radio')), ('reciter', t('القارئ', 'Reciter'))],
            str('sleep_sound', 'nature'), (v) => set('sleep_sound', v)),
        switchRow(Icons.trending_down_rounded, t('خفض الصوت تدريجيًا', 'Gradual audio fade-out'), d['sleep_fade'] != false, (v) => set('sleep_fade', v)),
        switchRow(Icons.brightness_low_rounded, t('تعتيم الشاشة تدريجيًا', 'Gradual screen dim'), d['sleep_dim'] != false, (v) => set('sleep_dim', v)),
        switchRow(Icons.volume_off_rounded, t('إيقاف الصوت عند انتهاء المؤقت', 'Stop audio on timer end'), d['sleep_stop'] != false, (v) => set('sleep_stop', v)),
        switchRow(Icons.power_settings_new_rounded, t('إغلاق الشاشة عند الانتهاء', 'Sleep display when done'), d['sleep_off'] == true, (v) => set('sleep_off', v)),
      ]),
      Heading(t('خلطة الأصوات الهادئة', 'Ambient Sound Mixer')),
      SizedBox(height: 8),
      for (final (id, name) in tracks)
        SliderTile(name,
            key: ValueKey(id),
            value: (mix[id] as num?)?.toInt() ?? 0,
            min: 0,
            max: 100,
            step: 10,
            show: (v) => '$v%',
            onSet: (v) async {
              final next = {...mix};
              v > 0 ? next[id] = v : next.remove(id);
              if (next.length > 5) {
                showTopToast(context, t('الخلطة تتسع لخمسة أصوات', 'A mix holds five sounds'));
                return false;
              }
              return set('mix', next);
            }),
    ]);
  }
}

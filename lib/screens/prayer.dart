import 'package:flutter/material.dart';

import '../app/theme.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/common.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import 'scenes.dart';

List<(String, String)> get _prayers => [('fajr', t('الفجر', 'Fajr')), ('dhuhr', t('الظهر', 'Dhuhr')), ('asr', t('العصر', 'Asr')), ('maghrib', t('المغرب', 'Maghrib')), ('isha', t('العشاء', 'Isha'))];
List<(String, String)> get _sounds => [('jazi', t('محمد جازي', 'Muhammad Jazi')), ('short', t('قصير', 'Short')), ('tone', t('نغمة', 'Tone')), ('off', t('بدون', 'Off'))];
List<(String, String)> get _media => [('pause', t('إيقاف مؤقت', 'Pause')), ('silent', t('صامت', 'Off')), ('hide', t('إخفاء', 'Hide'))];

/// minutes of the day, shown as a clock
String _clock(int v) => '\u2068${(v ~/ 60 + 11) % 12 + 1}:${(v % 60).toString().padLeft(2, '0')} ${v < 720 ? t('ص', 'AM') : t('م', 'PM')}\u2069';

/// an angle below the horizon; the TV keeps it in tenths of a degree
String _angle(int v) => '\u2068${v ~/ 10}.${v % 10}°\u2069';

class PrayerPage extends StatelessWidget {
  final String ip;
  const PrayerPage({super.key, required this.ip});

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.mosque_rounded, title: t('الصلاة والأذكار', 'Prayer & Adhkar'), children: [Domain(ip: ip, domain: 'prayer', builder: _body)]);

  Widget _body(BuildContext context, Json d, Save save) {
    Future<bool> set(String k, Object v) => save({k: v}, t('تم الحفظ', 'Saved'));
    String str(String k, String or) => '${d[k] ?? or}';
    int num_(String k, int or) => (d[k] as num?)?.toInt() ?? or;

    OptionRow sw(IconData icon, String key, String label, {bool or = false, String? note}) {
      final v = d[key] as bool? ?? or;
      return switchRow(icon, label, v, (x) => set(key, x), note: note);
    }

    OptionRow pick(IconData icon, String key, String label, String or, List<(String, String)> options) =>
        pickRow(context, icon, label, options, str(key, or), (v) => set(key, v));

    Widget slider(String key, String title, int or, int min, int max, String Function(int) show, {int step = 1}) =>
        SliderTile(title, key: ValueKey(key), value: num_(key, or), min: min, max: max, step: step, show: show, onSet: (v) => set(key, v));

    final cities = [for (final c in d['cities'] as List? ?? []) if (c is Map) c];
    final methods = [for (final m in d['methods'] as List? ?? []) if (m is Map) ('${m['id']}', t('${m['ar']}', '${m['en']}'))];
    final methodOptions = methods.isNotEmpty
        ? [('auto', t('تلقائي حسب المدينة', 'Auto by City')), ...methods]
        : [('auto', t('تلقائي', 'Auto')), ('0', t('أم القرى', 'Umm al-Qura')), ('1', t('الرابطة', 'MWL')), ('2', t('مصر', 'Egypt'))];
    final byMinutes = d['isha_by'] == 'min';
    final jumuaTwo = d['jumua_two'] == true;
    final enabled = _prayers.where((p) => d['alert_${p.$1}'] != false).length;

    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      SoftCard(
        child: Column(children: [
          IconBox(Icon(Icons.mosque_rounded), filled: true),
          SizedBox(height: 8),
          Text('${d[t('place_ar', 'place_en')] ?? d['place'] ?? t('المدينة', 'City')}',
              style: TextStyle(fontSize: 20, fontWeight: FontWeight.w800, color: AppColors.textPrimaryOf(context))),
          Text(t('الموقع وطريقة الحساب والأذان والإقامة والأذكار والمناسبات', 'City, calculation, adhan, iqama, adhkar & occasions'),
              textAlign: TextAlign.center, style: TextStyle(fontSize: 12, color: AppColors.textSecondaryOf(context))),
          if (cities.isNotEmpty) ...[
            SizedBox(height: 10),
            FilledButton.icon(
              icon: Icon(Icons.public_rounded),
              label: Text(t('تغيير المدينة', 'Change city')),
              onPressed: () async {
                final id = await showPicker(context, t('اختيار المدينة', 'Select City'), [for (final c in cities) ('${c['id']}', t('${c['ar']}', '${c['en']}'))], str('city', 'makkah'),
                    search: true, also: {for (final c in cities) '${c['id']}': '${c['ar']} ${c['en']}'});
                if (id != null) await set('city', id);
              },
            ),
          ],
        ]),
      ),
      SizedBox(height: 14),
      OptionGroup(title: t('الحساب والتقويم', 'Calculation & Calendar'), rows: [
        pickRow(context, Icons.calculate_rounded, t('طريقة حساب المواقيت', 'Calculation Method'), methodOptions, str('method', 'auto'), (v) => set('method', v), search: true),
      ]),
      // the TV sends these only from the version that knows custom angles
      if (d['method'] == 'custom' && d.containsKey('angle_fajr')) ...[
        slider('angle_fajr', t('زاوية الفجر', 'Fajr angle'), 180, 100, 220, _angle),
        choice(t('العشاء', 'Isha'), [('angle', t('بالزاوية', 'By angle')), ('min', t('بالدقائق', 'By minutes'))], byMinutes ? 'min' : 'angle', (v) => set('isha_by', v)),
        byMinutes
            ? slider('isha_min', t('العشاء بعد المغرب', 'Isha after Maghrib'), 90, 30, 150, (v) => t('$v د', '$v m'), step: 5)
            : slider('angle_isha', t('زاوية العشاء', 'Isha angle'), 180, 100, 220, _angle),
      ],
      choice(t('العصر', 'Asr'), [('1', t('الجمهور', 'Standard')), ('2', t('الحنفي', 'Hanafi'))], str('asr', '1'), (v) => set('asr', v)),
      slider('hijri_adj', t('تصحيح التاريخ الهجري', 'Hijri Date Adjustment'), 0, -2, 2, (v) => t('\u2068$v\u2069 يوم', '\u2068$v\u2069 d')),
      Heading(t('تعديل فروق المواقيت (دقائق)', 'Per-Prayer Minute Offsets')),
      SizedBox(height: 8),
      // the TV counts sunrise as 1, which is not adjusted
      for (final (i, p) in _prayers.indexed) slider('adj_${i == 0 ? 0 : i + 1}', p.$2, 0, -30, 30, (v) => t('\u2068$v\u2069 د', '\u2068$v\u2069 m')),
      // the TV sends these only from the version that knows a fixed Jumu'ah
      if (d.containsKey('jumua_on')) ...[
        OptionGroup(rows: [sw(Icons.mosque_rounded, 'jumua_on', t('وقت ثابت للجمعة', 'Fixed Jumu\'ah time'), note: t('يحل محل الظهر يوم الجمعة', 'Replaces Dhuhr on Fridays'))]),
        if (d['jumua_on'] == true) ...[
          slider('jumua_winter', jumuaTwo ? t('الجمعة شتاءً', 'Jumu\'ah in winter') : t('وقت الجمعة', 'Jumu\'ah'), 780, 690, 930, _clock, step: 5),
          if (jumuaTwo) slider('jumua_summer', t('الجمعة صيفًا', 'Jumu\'ah in summer'), 780, 690, 930, _clock, step: 5),
        ],
      ],
      OptionGroup(title: t('التنبيهات والأذان', 'Prayer Alerts & Adhan'), rows: [
        sw(Icons.notifications_active_rounded, 'alert_on', t('تفعيل تنبيه الصلاة', 'Prayer alerts'),
            note: d['alert_on'] == true ? t('التنبيهات مفعّلة على التلفزيون', 'Alerts active on TV') : t('التنبيهات متوقفة', 'Alerts paused')),
        pick(Icons.record_voice_over_rounded, 'adhan_voice', t('صوت المؤذن', 'Muezzin Voice'), '0',
            [('0', t('أذان المدينة المنورة', 'Madinah')), ('1', t('أذان مكة المكرمة', 'Makkah')), ('2', t('أذان مصر', 'Egypt')), ('3', t('أذان المسجد الأقصى', 'Al-Aqsa')), ('4', t('أذان عُمان', 'Oman'))]),
        pick(Icons.timer_rounded, 'alert_secs', t('مدة ظهور التنبيه', 'Alert Duration'), '15',
            [for (final s in ['5', '10', '15', '20', '30', '45', '60']) (s, t('$s ث', '$s s'))]),
      ]),
      OptionGroup(title: t('الصلوات المفعّلة للتنبيه ($enabled / 5)', 'Enabled Prayers ($enabled / 5)'), rows: [
        for (final p in _prayers) sw(Icons.notifications_rounded, 'alert_${p.$1}', t('تنبيه ${p.$2}', '${p.$2} alert'), or: true),
      ]),
      choice(t('الأذان', 'Adhan'), [('full', t('أذان كامل', 'Full Adhan')), ('short', t('أذان مختصر', 'Short Adhan'))], str('adhan_len', 'full'), (v) => set('adhan_len', v)),
      choice(t('شكل التنبيه', 'Alert style'), [('banner', t('إشعار علوي', 'Top Banner')), ('full', t('ملء الشاشة', 'Full Screen'))], str('alert_style', 'banner'), (v) => set('alert_style', v)),
      choice(t('أثناء تشغيل الفيديو أو الصوت', 'During Media Playback'), _media, str('alert_media', 'silent'), (v) => set('alert_media', v)),
      OptionGroup(title: t('التذكير قبل الصلاة والإقامة', 'Pre-Prayer & Iqama'), rows: [
        pick(Icons.alarm_rounded, 'alert_pre', t('تذكير قبل الصلاة', 'Pre-Prayer Reminder'), '0',
            [('0', t('إيقاف', 'Off')), ('5', t('5 دقائق', '5 min')), ('10', t('10 دقائق', '10 min')), ('15', t('15 دقيقة', '15 min')), ('20', t('20 دقيقة', '20 min')), ('30', t('30 دقيقة', '30 min'))]),
        sw(Icons.groups_rounded, 'alert_iqama', t('تذكير الإقامة', 'Iqama reminder')),
        pick(Icons.more_time_rounded, 'alert_iqama_min', t('دقائق الإقامة بعد الأذان', 'Iqama Delay After Adhan'), '0',
            [('0', t('افتراضي', 'Default')), ('5', t('5 دقائق', '5 min')), ('10', t('10 دقائق', '10 min')), ('15', t('15 دقيقة', '15 min')), ('20', t('20 دقيقة', '20 min')), ('25', t('25 دقيقة', '25 min')), ('30', t('30 دقيقة', '30 min'))]),
      ]),
      choice(t('صوت التنبيه', 'Alert sound'), [('0', t('بدون', 'Off')), ('1', t('نغمة قصيرة', 'Short tone')), ('2', t('الأذان', 'Adhan'))], str('alert_sound', '1'), (v) => set('alert_sound', v)),
      choice(t('صوت الأذان القصير', 'Short adhan sound'), [('jazi', t('محمد جازي', 'Muhammad Jazi')), ('short', t('التذكير القصير', 'The short call'))], str('reminder_voice', 'jazi'), (v) => set('reminder_voice', v)),
      choice(t('صوت ما قبل الصلاة', 'Before-prayer sound'), _sounds, str('alert_pre_sound', 'jazi'), (v) => set('alert_pre_sound', v)),
      choice(t('صوت الإقامة', 'Iqama sound'), _sounds, str('alert_iqama_sound', 'jazi'), (v) => set('alert_iqama_sound', v)),
      choice(t('زجاج التنبيه', 'Alert glass'), [('0', t('شفاف', 'Clear')), ('1', t('متوسط', 'Medium')), ('2', t('معتم', 'Solid'))], str('notice_glass', '0'), (v) => set('notice_glass', v)),
      OptionGroup(rows: [sw(Icons.lightbulb_rounded, 'notice_light', t('إضاءة التنبيه', 'Alert glow'), or: true)]),
      OptionGroup(title: t('الأذكار الدورية وحصن المسلم', 'Periodic Adhkar & Hisn'), rows: [
        sw(Icons.auto_awesome_rounded, 'dhikr_on', t('الأذكار الدورية', 'Periodic adhkar')),
        pick(Icons.repeat_rounded, 'dhikr_every', t('تكرار الأذكار', 'Adhkar Interval'), '60',
            [('15', t('كل 15 دقيقة', 'Every 15 min')), ('30', t('كل 30 دقيقة', 'Every 30 min')), ('60', t('كل ساعة', 'Every 1 hour')), ('120', t('كل ساعتين', 'Every 2 hours')), ('180', t('كل 3 ساعات', 'Every 3 hours'))]),
        sw(Icons.volume_up_rounded, 'dhikr_sound', t('صوت مع الأذكار', 'Adhkar sound'), or: true),
        sw(Icons.favorite_rounded, 'dhikr_salat', t('تذكير الصلاة على النبي ﷺ', 'Salat ala al-Nabi reminder'), or: true),
        sw(Icons.grain_rounded, 'dhikr_tasbeeh', t('التسبيح والاستغفار', 'Tasbeeh & Istighfar'), or: true),
        sw(Icons.headphones_rounded, 'husn_listen', t('الاستماع لأذكار حصن المسلم', 'Spoken Hisn al-Muslim')),
      ]),
      choice(t('مدة ظهور الذكر', 'How long a dhikr stays'), [('4', t('4 ث', '4s')), ('6', t('6 ث', '6s')), ('8', t('8 ث', '8s')), ('10', t('10 ث', '10s'))], str('dhikr_secs', '6'), (v) => set('dhikr_secs', v)),
      choice(t('الذكر أثناء الفيديو', 'During video'), [('pause', t('إيقاف مؤقت', 'Pause')), ('silent', t('بدون صوت', 'Silent')), ('hide', t('إخفاء', 'Hide'))], str('dhikr_media', 'silent'),
          (v) => set('dhikr_media', v)),
      OptionGroup(title: t('المناسبات والطقس', 'Occasions & Weather'), rows: [
        sw(Icons.restaurant_rounded, 'suhoor_alert', t('تنبيه السحور في رمضان', 'Ramadan Suhoor alert')),
        sw(Icons.wb_sunny_rounded, 'wx_icons', t('أيقونات الطقس على الرئيسية', 'Weather icons on home'), or: true),
        sw(Icons.animation_rounded, 'wx_motion', t('حركة مؤثرات الطقس', 'Weather icon motion'), or: true),
        for (final (key, label) in [
          ('mode_friday', t('وضع الجمعة', 'Friday Mode')),
          ('mode_ramadan', t('وضع رمضان', 'Ramadan Mode')),
          ('mode_eid', t('وضع العيد', 'Eid Mode')),
          ('mode_hajj', t('وضع ذي الحجة والحج', 'Hajj Mode')),
        ])
          pick(Icons.celebration_rounded, key, label, 'auto', [('auto', t('تلقائي', 'Auto')), ('on', t('مفعّل', 'On')), ('off', t('متوقف', 'Off'))]),
      ]),
    ]);
  }
}

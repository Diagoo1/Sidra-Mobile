import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import '../app/transitions.dart';
import '../i18n.dart';
import '../widgets/common.dart';
import '../widgets/motion_60fps/gooey_toggle_switch.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import 'studio/studio.dart';

typedef _Save = Future<bool> Function(Map<String, dynamic> body, [String? ok]);

/// A titled set of choices; also used by the design and floating pages.
/// An [OptionRow] that is an on/off switch.
OptionRow switchRow(IconData icon, String label, bool value, ValueChanged<bool> onChanged, {String? note}) => OptionRow(
      icon: icon,
      label: label,
      note: note,
      onTap: () => onChanged(!value),
      trailing: GooeyToggleSwitch(value: value, onChanged: onChanged),
    );

class HomeConfigPage extends StatelessWidget {
  final String ip;
  const HomeConfigPage({super.key, required this.ip});

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.dashboard_customize_rounded, title: t('الرئيسية والكروت', 'Home & Cards'), children: [
        Domain(ip: ip, domain: 'home', builder: _body),
      ]);

  Widget _body(BuildContext context, Map<String, dynamic> d, _Save save) {
    void put(String k, Object v) => save({k: v}, t('تم الحفظ', 'Saved'));
    String s(String k, String or) => '${d[k] ?? or}';
    bool b(String k, [bool or = false]) => d[k] as bool? ?? or;
    const gap = SizedBox(height: 12);
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      OptionGroup(rows: [
        OptionRow(
          icon: Icons.tune_rounded,
          label: t('فتح المحرر المرئي للكروت والترتيب', 'Open Visual Card Studio'),
          onTap: () => Navigator.of(context).push(AppPageRoute(page: StudioPage(ip: ip))),
        ),
      ]),
      _Greeting(ar: s('name_ar', ''), en: s('name_en', ''), save: save),
      gap,
      Chips(t('صفاء الشاشة يبدأ بعد', 'Pure View starts after'),
          value: s('pure_after', '0'),
          options: [('0', t('أبدًا', 'Never')), ('1', t('دقيقة', '1 min')), ('2', t('دقيقتان', '2 min')), ('3', t('3 دقائق', '3 min')), ('5', t('5 دقائق', '5 min'))],
          onChanged: (v) => put('pure_after', int.parse(v))),
      gap,
      OptionGroup(rows: [
        switchRow(Icons.schedule_rounded, t('إبقاء الساعة في صفاء', 'Keep clock in Pure View'), b('pure_keep'), (v) => put('pure_keep', v)),
        switchRow(Icons.waving_hand_rounded, t('شاشة الترحيب عند التشغيل', 'Welcome screen on startup'), b('welcome_on'), (v) => put('welcome_on', v)),
      ]),
      Chips(t('مدة شاشة الترحيب', 'Welcome Screen Duration'),
          value: s('welcome_secs', '3'),
          options: [('2', t('2 ثانية', '2s')), ('3', t('3 ثوانٍ', '3s')), ('5', t('5 ثوانٍ', '5s'))],
          onChanged: (v) => put('welcome_secs', v)),
      gap,
      Heading(t('الكارت الذكي وترتيب البطاقات', 'Smart Card & Card Layout')),
      const SizedBox(height: 8),
      OptionGroup(rows: [
        switchRow(Icons.auto_awesome_motion_rounded, t('تفعيل الكارت الذكي', 'Use Smart Card'), b('smart_on'), (v) => put('smart_on', v),
            note: t('يعرض المحتوى بالتناوب بدل ثلاث بطاقات', 'Rotates items instead of three cards')),
      ]),
      Chips(t('مدة التبديل في الكارت الذكي', 'Smart Card Rotation Interval'),
          value: s('smart_every', '30'),
          options: [('15', t('15 ثانية', '15s')), ('30', t('30 ثانية', '30s')), ('60', t('دقيقة', '1 min')), ('120', t('دقيقتان', '2 min')), ('300', t('5 دقائق', '5 min'))],
          onChanged: (v) => put('smart_every', v)),
      gap,
      OptionGroup(rows: [
        for (final (k, icon, label) in [
          ('smart_verse', Icons.menu_book_rounded, t('آية اليوم في الكارت الذكي', 'Verse of the day')),
          ('smart_adhkar', Icons.spa_rounded, t('الأذكار في الكارت الذكي', 'Adhkar rotation')),
          ('smart_hadith', Icons.format_quote_rounded, t('حديث اليوم في الكارت الذكي', 'Daily Hadith')),
          ('smart_prayer', Icons.mosque_rounded, t('مواقيت الصلاة في الكارت الذكي', 'Prayer times')),
          ('smart_weather', Icons.wb_sunny_rounded, t('الطقس في الكارت الذكي', 'Weather')),
        ])
          switchRow(icon, label, b(k, true), (v) => put(k, v)),
      ]),
      Chips(t('ترتيب الكروت في الرئيسية', 'Home Cards Order'),
          value: s('cards_order', '0'),
          options: [('0', t('الافتراضي', 'Default')), ('1', t('نمط 1', 'Preset 1')), ('2', t('نمط 2', 'Preset 2')), ('3', t('نمط 3', 'Preset 3'))],
          onChanged: (v) => put('cards_order', v)),
      gap,
      Chips(t('كروت وضع العمق', 'Depth Mode Cards'),
          value: s('depth_cards', 'prayer,verse'),
          options: [('none', t('بدون كروت', 'None')), ('prayer', t('الصلاة', 'Prayer')), ('verse', t('الآية', 'Verse')), ('prayer,verse', t('الصلاة والآية', 'Prayer & Verse')), ('prayer,verse,adhkar', t('الكل', 'All'))],
          onChanged: (v) => put('depth_cards', v)),
      gap,
      Chips(t('محتوى الكارت العريض', 'Wide card content'),
          value: s('card3', 'both'),
          options: [('adhkar', t('أذكار', 'Adhkar')), ('weather', t('طقس', 'Weather')), ('both', t('كلاهما', 'Both'))],
          onChanged: (v) => put('card3', v)),
      gap,
      Chips(t('أعمدة قائمة التطبيقات', 'All-apps grid columns'),
          value: s('columns', '0'),
          options: [('0', t('تلقائي', 'Auto')), ('4', '4'), ('5', '5'), ('6', '6'), ('7', '7'), ('8', '8')],
          onChanged: (v) => put('columns', int.parse(v))),
      gap,
      OptionGroup(rows: [
        OptionRow(
          icon: Icons.delete_sweep_rounded,
          color: AppColors.accentRed,
          label: t('مسح سجل التطبيقات الأخيرة', 'Clear Recent Apps History'),
          note: t('إعادة تصفير قائمة التطبيقات المفتوحة مؤخرًا', 'Reset recently opened apps list'),
          onTap: () async {
            final yes = await showDialog<bool>(
              context: context,
              builder: (c) => AlertDialog(
                title: Text(t('مسح سجل التطبيقات الأخيرة؟', 'Clear Recent Apps History?')),
                actions: [
                  TextButton(onPressed: () => Navigator.pop(c, false), child: Text(t('إلغاء', 'Cancel'))),
                  TextButton(onPressed: () => Navigator.pop(c, true), child: Text(t('مسح', 'Clear'), style: TextStyle(color: AppColors.accentRed))),
                ],
              ),
            );
            if (yes == true) put('clear_recent', true);
          },
        ),
      ]),
    ]);
  }
}

class _Greeting extends StatefulWidget {
  final String ar, en;
  final _Save save;
  const _Greeting({required this.ar, required this.en, required this.save});
  @override
  State<_Greeting> createState() => _GreetingState();
}

class _GreetingState extends State<_Greeting> {
  late final _ar = TextEditingController(text: widget.ar);
  late final _en = TextEditingController(text: widget.en);

  @override
  void dispose() {
    _ar.dispose();
    _en.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => SoftCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          TextField(controller: _ar, maxLength: 32, decoration: InputDecoration(labelText: t('اسمك في التحية (عربي)', 'Greeting name (Arabic)'), counterText: '')),
          const SizedBox(height: 10),
          TextField(controller: _en, maxLength: 32, decoration: InputDecoration(labelText: t('اسمك في التحية (إنجليزي)', 'Greeting name (English)'), counterText: '')),
          const SizedBox(height: 12),
          FilledButton(
            onPressed: () => widget.save({'name_ar': _ar.text.trim(), 'name_en': _en.text.trim()}, t('تم الحفظ', 'Saved')),
            child: Text(t('حفظ اسم التحية', 'Save Greeting Name')),
          ),
        ]),
      );
}

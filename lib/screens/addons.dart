import 'package:flutter/material.dart';

import '../i18n.dart';
import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../widgets/common.dart';
import '../widgets/motion_60fps/gooey_toggle_switch.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/sheet.dart';
import '../widgets/toast.dart';
import 'maintenance.dart';

List<(String, List<(String, IconData, String, String)>)> get _groups => [
  (
    t('القرآن والذكر', 'Quran & Dhikr'),
    [
      ('quran', Icons.menu_book_rounded, t('مكتبة القرآن', 'Quran library'), t('قراء وتلاوات أونلاين وعلى الجهاز', 'Reciters & surahs online or offline')),
      ('ibtihal', Icons.graphic_eq_rounded, t('الابتهالات', 'Ibtihalat'), t('مكتبة الابتهالات والمشغّل', 'Sheikhs audio library & player')),
      ('adhkar', Icons.mosque_rounded, t('أذكار وأحاديث', 'Adhkar and hadith'), t('أذكار الصباح والمساء وحديث اليوم', 'Morning/evening adhkar & hadith')),
      ('husn', Icons.volume_up_rounded, t('الأذكار الصوتية', 'Adhkar to hear'), t('أذكار صوتية من حصن المسلم', 'Spoken adhkar from Hisn al-Muslim')),
      ('adhan', Icons.campaign_rounded, t('أصوات الأذان', 'Adhan voices'), t('اختيار أصوات المؤذنين', 'Choose muezzin voices')),
      ('ramadan', Icons.nights_stay_rounded, t('رمضان', 'Ramadan'), t('إمساكية الشهر والعد التنازلي', 'Ramadan timetable & countdown')),
    ]
  ),
  (
    t('العائلة والمنزل', 'Family & Home'),
    [
      ('khatma', Icons.groups_rounded, t('ختمة البيت', 'Household khatma'), t('توزيع أجزاء الختمة على أهل البيت', 'Share 30 juz with family')),
      ('majlis', Icons.diversity_3_rounded, t('المجلس', 'Family session'), t('جلسة قراءة وذكر وقصص ومسابقات', 'Family reading, stories & quiz')),
      ('kids', Icons.child_care_rounded, t('تحفيظ الأطفال', 'Kids memorising'), t('تحفيظ جزء عمّ بالتكرار للأطفال', 'Kids Juz Amma memorising')),
      ('messages', Icons.chat_rounded, t('رسائل البيت', 'House messages'), t('عرض رسائل الموبايل على التلفزيون', 'Show phone messages on TV')),
    ]
  ),
  (
    t('المظهر والأدوات', 'Look & Tools'),
    [
      ('live', Icons.wallpaper_rounded, t('خلفيات متحركة', 'Live wallpapers'), t('خلفيات ومشاهد متحركة للرئيسية', 'Animated scenes behind home')),
      ('storage', Icons.storage_rounded, t('المساحة والتنظيف', 'Storage and cleanup'), t('مراقبة المساحة وتنظيف الملفات', 'Check storage & clean files')),
      ('phone', Icons.phonelink_rounded, t('الهاتف والتلفزيون', 'Phone and TV'), t('إرسال الروابط والتحكم من الهاتف', 'Send links & remote from phone')),
    ]
  ),
];

List<(String, String)> get _sheikhs => [
  ('ar.husary', t('الحصري', 'Al-Husary')),
  ('ar.minshawi', t('المنشاوي', 'Al-Minshawi')),
  ('ar.abdulbasitmurattal', t('عبد الباسط', 'Abdul Basit')),
  ('ar.alafasy', t('العفاسي', 'Al-Afasy')),
  ('ar.abdurrahmaansudais', t('السديس', 'As-Sudais')),
  ('ar.mahermuaiqly', t('المعيقلي', 'Al-Muaiqly')),
  ('ar.hudhaify', t('الحذيفي', 'Al-Hudhaify')),
  ('ar.muhammadayyoub', t('محمد أيوب', 'Muhammad Ayyub')),
];

class AddonsPage extends StatefulWidget {
  final String ip;

  /// Lead to pages that live in the tabs; their rows are left out when not given.
  final VoidCallback? onLibrary, onPrayer;
  const AddonsPage({super.key, required this.ip, this.onLibrary, this.onPrayer});
  @override
  State<AddonsPage> createState() => _AddonsPageState();
}

typedef _Save = Future<bool> Function(Json, [String?]);

class _AddonsPageState extends State<AddonsPage> {
  /// What the television last told, for the sheet that lies over the page.
  final _data = ValueNotifier<Json>({});

  @override
  void dispose() {
    _data.dispose();
    super.dispose();
  }

  Map? _of(Json d, String id) => [for (final a in (d['addons'] as List?) ?? const []) a as Map].where((a) => a['id'] == id).firstOrNull;

  @override
  Widget build(BuildContext context) => SubPage(
        icon: Icons.extension_rounded,
        title: t('إضافات سِدرة', 'Sidra Add-ons'),
        subtitle: t('فعّل ما يناسب بيتك', 'Turn on what suits your home'),
        children: [Domain(ip: widget.ip, domain: 'device', builder: _body)],
      );

  Widget _body(BuildContext context, Json d, _Save save) {
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _data.value = d;
    });
    final extent = 82 + MediaQuery.textScalerOf(context).scale(66);
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      for (final (title, items) in _groups) ...[
        Padding(padding: const EdgeInsets.fromLTRB(4, 4, 4, 10), child: Heading(title)),
        GridView(
          shrinkWrap: true,
          primary: false,
          clipBehavior: Clip.none,
          physics: const NeverScrollableScrollPhysics(),
          padding: const EdgeInsets.only(bottom: 18),
          gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(crossAxisCount: 2, mainAxisSpacing: 12, crossAxisSpacing: 12, mainAxisExtent: extent),
          children: [
            for (final (id, icon, name, about) in items)
              // an older television may not have it; the preview shows them all
              if (widget.ip.isEmpty || _of(d, id) != null) _tile(id, icon, name, about, _of(d, id)?['on'] == true, save),
          ],
        ),
      ],
    ]);
  }

  Widget _tile(String id, IconData icon, String name, String about, bool on, _Save save) => Press(
        onTap: () => showSheet<void>(
          context,
          null,
          ValueListenableBuilder(
            valueListenable: _data,
            builder: (sheet, d, _) => ListView(
              shrinkWrap: true,
              padding: EdgeInsets.fromLTRB(18, 0, 18, 16 + MediaQuery.paddingOf(sheet).bottom),
              children: _details(sheet, d, save, id, icon, name, about),
            ),
          ),
        ),
        child: SoftCard(
          padding: const EdgeInsets.all(14),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Row(children: [
              IconBox(Icon(icon)),
              const Spacer(),
              Semantics(label: name, child: GooeyToggleSwitch(value: on, onChanged: (_) => save({'addon_toggle': id}))),
            ]),
            const Spacer(),
            Text(name, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 14.5, height: 1.4, fontWeight: FontWeight.w700, color: AppColors.textPrimaryOf(context))),
            Text(about, maxLines: 2, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 12, height: 1.4, color: AppColors.textSecondaryOf(context))),
          ]),
        ),
      );

  List<Widget> _details(BuildContext sheet, Json d, _Save save, String id, IconData icon, String name, String about) {
    final ad = _of(d, id) ?? const {};
    final on = ad['on'] == true;
    final shortcuts = ((d['addons'] as List?) ?? const []).where((a) => a['cc'] == true).length;
    final manage = switch (id) {
      'khatma' || 'quran' || 'ibtihal' => (widget.onLibrary, t('فتح المكتبة والإعدادات التفصيلية', 'Open library & detailed controls')),
      'ramadan' || 'adhan' || 'adhkar' => (widget.onPrayer, t('فتح إعدادات الصلاة والأذكار ورمضان', 'Open prayer, adhkar & Ramadan settings')),
      'storage' => (() => Navigator.of(context).push(AppPageRoute(page: DevicePage(ip: widget.ip))), t('عرض المساحة الحرة وأدوات التنظيف', 'View free space & cleanup')),
      _ => (null, ''),
    };
    return [
      Center(child: IconBox(Icon(icon), size: 60)),
      const SizedBox(height: 10),
      Text(name, textAlign: TextAlign.center, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
      Text(about, textAlign: TextAlign.center, style: TextStyle(fontSize: 13, color: AppColors.textSecondaryOf(sheet))),
      const SizedBox(height: 16),
      OptionGroup(rows: [
        toggleRow(Icons.power_settings_new_rounded, t('تفعيل الإضافة', 'Turn on'), on, () => save({'addon_toggle': id})),
        if (on) ...[
          OptionRow(icon: Icons.tv_rounded, label: t('فتح على التلفزيون', 'Open on the TV'), onTap: () => save({'addon_open': id}, t('فُتح على التلفزيون', 'Opened on the TV'))),
          toggleRow(Icons.push_pin_rounded, t('اختصار في مركز التحكم', 'Shortcut in the control centre'), ad['cc'] == true, () {
            // the TV keeps two: say so rather than "saved"
            if (ad['cc'] != true && shortcuts >= 2) {
              showTopToast(context, t('يوجد اختصاران بالفعل — أزل أحدهما أولًا', 'Two shortcuts already — remove one first'));
            } else {
              save({'addon_cc': id});
            }
          }, note: t('اختصاران على الأكثر', 'Two at most')),
          if (id == 'messages') ...[
            toggleRow(Icons.mail_rounded, t('استقبال رسائل البيت على التلفزيون', 'Accept Household Messages'), d['messages'] == true, () => save({'messages': d['messages'] != true})),
            toggleRow(Icons.link_rounded, t('استقبال الروابط والبحث من الهاتف', 'Accept Links & Search from Phone'), d['send'] == true, () => save({'send': d['send'] != true})),
          ],
        ],
        if (manage.$1 case final go?)
          OptionRow(
            icon: Icons.tune_rounded,
            label: t('إدارة $name', 'Manage $name'),
            note: manage.$2,
            onTap: () {
              Navigator.pop(sheet);
              go();
            },
          ),
      ]),
      if (id == 'kids' && on) ...[
        Chips(
          t('تكرار الآية في تحفيظ الأطفال', 'Kids Ayah Repeat Count'),
          value: '${d['kids_repeat'] ?? '3'}',
          options: [('3', t('3 مرات', '3x')), ('5', t('5 مرات', '5x')), ('7', t('7 مرات', '7x'))],
          onChanged: (v) => save({'kids_repeat': v}),
        ),
        const SizedBox(height: 14),
        Chips(t('شيخ التحفيظ', 'Memorising reciter'), value: '${d['kids_sheikh'] ?? 'ar.husary'}', options: _sheikhs, onChanged: (v) => save({'kids_sheikh': v})),
      ],
    ];
  }
}

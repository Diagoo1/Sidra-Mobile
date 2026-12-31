import 'package:flutter/material.dart';

import '../i18n.dart';
import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../look.dart';
import '../update.dart';
import '../widgets/motion_60fps/gooey_toggle_switch.dart';
import '../widgets/motion_60fps/honk_theme_picker_sheet.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/staggered_item.dart';
import '../widgets/folding_page.dart';
import '../widgets/theme_reveal.dart';
import '../widgets/toast.dart';
import 'about.dart';
import 'addons.dart';
import 'install.dart';
import 'maintenance.dart';
import 'tv_features.dart';
import 'welcome.dart';

class SettingsTab extends StatefulWidget {
  final String ip;
  final VoidCallback? onLibrary, onPrayer;
  const SettingsTab({super.key, required this.ip, this.onLibrary, this.onPrayer});
  @override
  State<SettingsTab> createState() => _SettingsTabState();
}

class _SettingsTabState extends State<SettingsTab> {
  List<({String ip, String name})> _tvs = const [];
  String _version = '';

  @override
  void initState() {
    super.initState();
    _loadTvs();
    Engine.version().then((v) {
      if (mounted) setState(() => _version = v);
    });
  }

  Future<void> _loadTvs() async {
    final tvs = await Engine.savedTvs();
    if (mounted) setState(() => _tvs = tvs);
  }

  void _go(Widget page) => Navigator.of(context).push(AppPageRoute(page: page));

  void _night(BuildContext context, bool dark) => ThemeReveal.of(context).change(dark, button: context, apply: () => Look.it.set(dark: dark));

  void _set({bool? haptics, bool? reduceMotion, bool? blur}) =>
      setState(() => Look.it.set(haptics: haptics, reduceMotion: reduceMotion, blur: blur));

  Future<void> _language() async {
    final picked = await showBlockSheet<bool>(context, t('اختر لغة التطبيق', 'Select App Language'), [
      Builder(
        builder: (c) => OptionGroup(rows: [
          for (final (value, name, note) in const [
            (false, 'العربية', 'واجهة عربية كاملة من اليمين لليسار (RTL)'),
            (true, 'English', 'Left-to-right English interface (LTR)'),
          ])
            OptionRow(icon: Icons.language_rounded, label: name, note: note, onTap: () => Navigator.pop(c, value),
                trailing: value == english ? Icon(Icons.check_rounded, color: AppColors.accentOf(c)) : const SizedBox()),
        ]),
      ),
    ]);
    if (picked == null || picked == english) return;
    // the sheet is gone before the screen turns round
    await Future<void>.delayed(const Duration(milliseconds: 260));
    if (mounted) switchLanguage(context, picked);
  }

  Future<void> _theme(BuildContext context) async {
    final reveal = ThemeReveal.of(context);
    final picked = await showHonkThemePickerSheet(context, currentPaletteId: AppColors.activePalette.id);
    if (picked == null) return;
    // applied once the sheet is gone
    WidgetsBinding.instance.addPostFrameCallback((_) {
      reveal.change(picked.isDark, apply: () => Look.it.set(dark: picked.isDark, palette: picked.palette.id));
    });
  }

  /// Photo and backup: the phone's picker, then the television's answer.
  Future<void> _file(Future<Json> Function(String ip) pick, String done) async {
    if (widget.ip.isEmpty) return showTopToast(context, t('وضع المعاينة', 'Preview mode'));
    final r = await pick(widget.ip);
    // empty: the person backed out of the picker
    if (mounted && r.isNotEmpty) say(context, r, done);
  }

  Future<void> _restore() async {
    if (widget.ip.isNotEmpty && !await askSure(context, t('استعادة نسخة؟', 'Restore a backup?'), t('ستحلّ النسخة محل إعدادات التلفزيون الحالية بعد تطبيقها منه.', "Once applied on the TV, the copy replaces the TV's current settings."), yes: t('اختيار الملف', 'Choose file'), danger: true)) return;
    if (mounted) await _file(Engine.restoreBackup, t('أُرسلت النسخة، وتُطبَّق من التلفزيون', 'Backup sent; apply it on the TV'));
  }

  void _changed(String ip, bool forgotten) {
    if (forgotten && ip == widget.ip) {
      startAgainAt(context, AppPageRoute(page: const WelcomeScreen()));
    } else {
      _loadTvs();
    }
  }

  OptionRow _row(IconData icon, String label, VoidCallback onTap, [String? note]) => OptionRow(icon: icon, label: label, note: note, onTap: onTap);

  @override
  Widget build(BuildContext context) {
    Theme.of(context); // a new palette redraws the rows
    final ip = widget.ip;
    final groups = <Widget>[
      Builder(
        builder: (context) => OptionGroup(title: t('المظهر', 'Appearance'), rows: [
          OptionRow(icon: Icons.palette_rounded, label: t('لون التطبيق', 'App colour'), note: AppColors.activePalette.name, onTap: () => _theme(context)),
          OptionRow(
            icon: Icons.dark_mode_rounded,
            label: t('الوضع الليلي', 'Night mode'),
            trailing: Builder(builder: (c) => GooeyToggleSwitch(value: AppColors.dark(c), onChanged: (v) => _night(c, v))),
          ),
        ]),
      ),
      OptionGroup(title: t('تطبيق الموبايل', 'Mobile App'), rows: [
        _row(Icons.translate_rounded, t('اللغة والاتجاه', 'Language & Direction'), _language, english ? 'English (LTR)' : 'العربية (RTL)'),
        toggleRow(Icons.vibration_rounded, t('الاهتزاز اللمسي للريموت', 'Remote Haptic Feedback'), Look.it.haptics, () => _set(haptics: !Look.it.haptics),
            note: t('اهتزاز خفيف عند الضغط على أزرار الريموت', 'Subtle vibration on remote key taps')),
        toggleRow(Icons.blur_on_rounded, t('تمويه الزجاج', 'Glass Blur'), Look.it.blur, () => _set(blur: !Look.it.blur),
            note: t('تمويه خلفية الكروت الزجاجية حيثما يدعم الجهاز', 'Frosted blur behind glass surfaces where supported')),
        toggleRow(Icons.motion_photos_off_rounded, t('تقليل الحركة في تطبيق الموبايل', 'Reduce Motion in Mobile App'), Look.it.reduceMotion,
            () => _set(reduceMotion: !Look.it.reduceMotion), note: t('تعطيل الانتقالات المتحركة لتجربة أهدأ', 'Disable animated transitions')),
      ]),
      OptionGroup(title: t('التلفزيونات', 'TVs'), rows: [
        for (final tv in _tvs)
          OptionRow(
            icon: tv.ip == ip ? Icons.connected_tv_rounded : Icons.tv_rounded,
            color: tv.ip == ip ? AppColors.accentGreen : null,
            label: tv.name,
            note: '\u2068${tv.ip}\u2069${tv.ip == ip ? t(' · الحالي', ' · Current') : ''}',
            onTap: () => showTvActions(context, tv.ip, tv.name, saved: true, onChanged: (forgotten) => _changed(tv.ip, forgotten)),
          ),
        _row(Icons.add_rounded, t('شاشة أخرى', 'Another TV'), () => startAgainAt(context, AppPageRoute(page: const WelcomeScreen()))),
        _row(Icons.install_mobile_rounded, t('تثبيت أو تحديث سِدرة', 'Install or update Sidra'), () => _go(InstallPage(ip: ip.isEmpty ? null : ip))),
      ]),
      OptionGroup(title: t('إدارة التلفزيون', 'TV Management'), rows: [
        _row(Icons.tv_rounded, t('كل خواص التلفزيون', 'All TV features'), () => _go(TvFeaturesPage(ip: ip)), t('التطبيقات والوضع الليلي والملفات والروتين والتحديثات', 'Apps, night mode, profiles, routines, updates')),
        _row(Icons.extension_rounded, t('إضافات سِدرة', 'Sidra Add-ons'), () => _go(AddonsPage(ip: ip, onLibrary: _fromTab(widget.onLibrary), onPrayer: _fromTab(widget.onPrayer))), t('القرآن والذكر، العائلة، والمظهر والأدوات', 'Quran & Dhikr, Family, Look & Tools')),
        _row(Icons.send_to_mobile_rounded, t('إرسال تطبيق إلى التلفزيون', 'Send an app to the TV'), () => _go(SendAppPage(ip: ip)), t('ثبّت ملف APK من هاتفك', 'Install an APK from your phone')),
        _row(Icons.cleaning_services_rounded, t('المساحة والتنظيف', 'Storage & Cleanup'), () => _go(DevicePage(ip: ip)), t('إدارة ملفات الجهاز والنسخ و \u2068HDMI\u2069', 'Device storage, backup & \u2068HDMI\u2069')),
        _row(Icons.accessibility_new_rounded, t('لغة التلفزيون', 'TV Language'), () => _go(AccessibilityPage(ip: ip)), t('اللغة وإمكانية الوصول', 'Language & accessibility')),
      ]),
      OptionGroup(title: t('الصور والنسخ الاحتياطي', 'Photos & Backup'), rows: [
        _row(Icons.add_photo_alternate_rounded, t('إرسال صورة', 'Send a photo'), () => _file(Engine.pickPhoto, t('تمت إضافة الصورة لصور البيت على التلفزيون', 'Photo added to TV photos')), t('تظهر ضمن صور البيت على التلفزيون', 'Shows among the home photos on the TV')),
        _row(Icons.download_rounded, t('تنزيل نسخة إلى الهاتف', 'Download a copy to the phone'), () => _file(Engine.saveBackup, t('حُفظت النسخة على الهاتف', 'Backup saved on the phone')), t('يلزم فتح صلاحية النسخ من التلفزيون', 'Backup must be allowed on the TV')),
        _row(Icons.upload_rounded, t('إرسال نسخة من الهاتف', 'Send a copy from the phone'), _restore, t('تُطبَّق من التلفزيون بعد وصولها', 'It is applied on the TV')),
      ]),
      OptionGroup(title: t('عن التطبيق والتحديثات', 'About & Updates'), rows: [
        _row(Icons.account_circle_rounded, t('عن المطوّر', 'About Developer'), () => _go(const AboutPage()), t('طارق صادق · التواصل والدعم', 'Tarek Sadek · Contact & support')),
        _row(Icons.bug_report_rounded, t('الإبلاغ عن مشكلة', 'Report a problem'), () => _go(const ReportPage()), t('يُجهّز تقريرًا للمطوّر على واتساب أو GitHub', 'Prepares a report to send on WhatsApp or GitHub')),
        _row(Icons.new_releases_rounded, t('ما الجديد', 'What is new'), () => showWhatsNew(context)),
        _row(Icons.system_update_rounded, t('تحديثات سِدرة للموبايل', 'Sidra Mobile Updates'), () => checkForUpdate(context), '${t('الإصدار', 'Version')} $_version'),
      ]),
    ];
    return FoldingPage(
      title: t('الإعدادات', 'Settings'),
      padding: EdgeInsets.only(bottom: MediaQuery.paddingOf(context).bottom + 20),
      subtitle: t('التطبيق والتلفزيون', 'The app and the TV'),
      children: [
        const SizedBox(height: 18),
        for (final (i, g) in groups.indexed) StaggeredItem(index: i, child: Padding(padding: const EdgeInsets.symmetric(horizontal: 18), child: g)),
      ],
    );
  }

  /// The pages above the tabs are closed before the tab changes under them.
  VoidCallback? _fromTab(VoidCallback? go) => go == null
      ? null
      : () {
          Navigator.of(context).popUntil((r) => r.isFirst);
          go();
        };
}

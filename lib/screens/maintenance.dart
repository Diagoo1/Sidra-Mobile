import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../i18n.dart';
import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../widgets/app_shimmer.dart';
import '../widgets/common.dart';
import '../widgets/motion_60fps/gooey_toggle_switch.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/sheet.dart';
import '../widgets/toast.dart';
import 'about.dart';

// Dialogs and rows shared by the settings pages.

/// Asks before doing; a [danger] shows red.
Future<bool> askSure(BuildContext context, String title, String question, {String? yes, bool danger = false}) async =>
    await showDialog<bool>(
      context: context,
      builder: (c) => AlertDialog(
        title: Text(title),
        content: question.isEmpty ? null : Text(question),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c, false), child: Text(t('إلغاء', 'Cancel'))),
          FilledButton(
            style: danger ? FilledButton.styleFrom(backgroundColor: AppColors.accentRed, foregroundColor: Colors.white) : null,
            onPressed: () => Navigator.pop(c, true),
            child: Text(yes ?? t('متابعة', 'Continue')),
          ),
        ],
      ),
    ) ??
    false;

/// One line of text; null when the person backed out.
Future<String?> askText(BuildContext context, String title, String initial) {
  var typed = initial;
  return showDialog<String>(
    context: context,
    builder: (c) => AlertDialog(
      title: Text(title),
      content: TextFormField(initialValue: initial, autofocus: true, onChanged: (v) => typed = v, onFieldSubmitted: (v) => Navigator.pop(c, v)),
      actions: [
        TextButton(onPressed: () => Navigator.pop(c), child: Text(t('إلغاء', 'Cancel'))),
        FilledButton(onPressed: () => Navigator.pop(c, typed), child: Text(t('حفظ', 'Save'))),
      ],
    ),
  );
}

Future<T?> showBlockSheet<T>(BuildContext context, String title, List<Widget> children) => showSheet<T>(
      context,
      title,
      Builder(builder: (c) => ListView(shrinkWrap: true, padding: EdgeInsets.fromLTRB(16, 0, 16, 24 + MediaQuery.paddingOf(c).bottom), children: children)),
    );

OptionRow toggleRow(IconData icon, String label, bool value, VoidCallback onChanged, {String? note}) => OptionRow(
      icon: icon,
      label: label,
      note: note,
      onTap: onChanged,
      trailing: GooeyToggleSwitch(value: value, onChanged: (_) => onChanged()),
    );

// Problem reports. Nothing is sent by itself.

/// Remembers the last few failures, newest first.
Future<void> noteError(String where, String what, {String? ip}) async {
  final store = await SharedPreferences.getInstance();
  var line = '$where: ${what.replaceAll('\n', ' ')}';
  if (line.length > 200) line = line.substring(0, 200);
  final log = [line, ...?store.getStringList('report_log')?.where((l) => l != line)];
  await store.setStringList('report_log', log.take(8).toList());
  if (ip != null && ip.isNotEmpty) await store.setString('report_tv', ip);
}

/// A sentence a person can act on, for the usual network failures.
String explain(String raw) {
  bool has(List<String> s) => s.any(raw.contains);
  if (has(['EHOSTUNREACH', 'ENETUNREACH', 'No route to host', 'unreachable'])) {
    return t('الموبايل لا يصل إلى التلفزيون. تأكد أن التلفزيون يعمل وأنهما على نفس شبكة الواي فاي، وأن عنوانه لم يتغيّر (ابحث من جديد).', 'The phone cannot reach the TV. Check that the TV is on, both are on the same Wi-Fi, and its address has not changed (search again).');
  }
  if (has(['ECONNREFUSED', 'Connection refused'])) {
    return t('التلفزيون رفض الاتصال. فعّل «تصحيح الأخطاء» من خيارات المطوّر على التلفزيون ثم أعد المحاولة.', "The TV refused the connection. Turn on debugging in the TV's developer options and try again.");
  }
  if (has(['timed out', 'ETIMEDOUT', 'failed to connect'])) {
    return t('التلفزيون لا يرد. تأكد أنه يعمل وعلى نفس الشبكة، ووافق على أي رسالة تظهر على شاشته.', 'The TV did not answer. Check that it is on and on the same network, and accept any prompt on its screen.');
  }
  return raw;
}

/// A failure the person can report; «حسنًا» only closes.
Future<void> offerReport(BuildContext context, String title, String message, String problem) async {
  final report = await showDialog<bool>(
    context: context,
    builder: (c) => AlertDialog(title: Text(title), content: Text(message), actions: [
      TextButton(onPressed: () => Navigator.pop(c, true), child: Text(t('الإبلاغ عن مشكلة', 'Report a problem'))),
      FilledButton(onPressed: () => Navigator.pop(c), child: Text(t('حسنًا', 'OK'))),
    ]),
  );
  if (report == true && context.mounted) Navigator.of(context).push(AppPageRoute(page: ReportPage(problem: problem)));
}

bool _repairing = false;

/// Sets Sidra as the home over ADB and tests the key.
Future<void> repairHomeFlow(BuildContext context, String ip) async {
  if (ip.isEmpty) return showTopToast(context, t('وضع المعاينة', 'Preview mode'));
  if (_repairing) return;
  _repairing = true;
  showTopToast(context, t('جارٍ إصلاح زر الرئيسية واختباره — وافق على رسالة التلفزيون إن ظهرت', 'Repairing & verifying Home — approve the TV prompt if shown'), icon: Icons.build_rounded);
  Map<String, dynamic> r;
  try {
    r = await Engine.repairHome(ip);
  } catch (e) {
    r = {'ok': false, 'message': t('تعذّر الإصلاح', 'Repair failed'), 'detail': '$e'};
  }
  _repairing = false;
  if (r['ok'] != true) await noteError('home', '${r['detail']}', ip: ip);
  if (!context.mounted) return;
  if (r['ok'] != true) return offerReport(context, t('لم ينجح إصلاح زر الرئيسية', 'Home Button Repair Failed'), r['message'] ?? '', 'Home repair: ${r['detail']}');
  await showDialog<void>(
    context: context,
    builder: (c) => AlertDialog(
      title: Text(t('تم إصلاح زر الرئيسية بنجاح', 'Home Button Verified')),
      content: Text(r['message'] ?? ''),
      actions: [FilledButton(onPressed: () => Navigator.pop(c), child: Text(t('حسنًا', 'OK')))],
    ),
  );
}

// The television's storage, cleanup and the rest of the device page.

String _size(int kb) => kb < 1024 ? '$kb KB' : '${(kb / 1024).toStringAsFixed(1)} MB';

class _Usage extends StatelessWidget {
  final String title, value, note;
  final double part;
  const _Usage(this.title, this.value, this.note, this.part);
  @override
  Widget build(BuildContext context) => SoftCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Row(children: [
            Expanded(child: Text(title, style: const TextStyle(fontWeight: FontWeight.w700))),
            Text(value, textDirection: TextDirection.ltr, style: TextStyle(fontWeight: FontWeight.w700, color: AppColors.accentOf(context))),
          ]),
          const SizedBox(height: 10),
          TweenAnimationBuilder<double>(
            tween: Tween(begin: 0, end: part.clamp(0, 1)),
            duration: MediaQuery.disableAnimationsOf(context) ? Duration.zero : const Duration(milliseconds: 700),
            curve: Curves.easeOutCubic,
            builder: (_, v, _) => LinearProgressIndicator(value: v, minHeight: 10, borderRadius: BorderRadius.circular(5), backgroundColor: AppColors.fillOf(context), color: AppColors.accentOf(context)),
          ),
          const SizedBox(height: 8),
          Text(note, style: TextStyle(fontSize: 12, color: AppColors.textSecondaryOf(context))),
        ]),
      );
}

/// This app, its bundled television package and what it has cached.
class _Edition extends StatefulWidget {
  const _Edition();
  @override
  State<_Edition> createState() => _EditionState();
}

class _EditionState extends State<_Edition> {
  String _version = '';
  int _cached = 0;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final version = await Engine.version(), cached = await Engine.cacheBytes();
    if (mounted) {
      setState(() {
        _version = version;
        _cached = cached;
      });
    }
  }

  @override
  Widget build(BuildContext context) => OptionGroup(title: t('إصدار تطبيق الموبايل وحزمة التلفزيون', 'Mobile Edition & TV Package'), rows: [
        OptionRow(icon: Icons.inventory_2_rounded, label: '${t('سِدرة', 'Sidra')} · v$_version', note: t('حزمة التلفزيون مدمجة وموثّقة دون إنترنت', 'Verified offline TV package bundled'), trailing: const SizedBox()),
        if (_cached > 0)
          OptionRow(
            icon: Icons.delete_sweep_rounded,
            label: t('مسح الكاش', 'Clear Cache'),
            note: '\u2068${(_cached / 1048576).toStringAsFixed(1)} MB\u2069',
            onTap: () async {
              await Engine.clearCache();
              if (context.mounted) showTopToast(context, t('تم مسح حزمة التلفزيون المؤقتة', 'Cached TV package cleared'));
              await _load();
            },
          ),
      ]);
}

class DevicePage extends StatelessWidget {
  final String ip;
  const DevicePage({super.key, required this.ip});

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.storage_rounded, title: t('المساحة والتنظيف والجهاز', 'Device, Storage & Backup'), children: [
        Domain(ip: ip, domain: 'device', builder: _body),
        const _Edition(),
      ]);

  Widget _body(BuildContext context, Json d, Future<bool> Function(Json, [String?]) save) {
    int n(String k) => (d[k] as num?)?.toInt() ?? 0;
    final total = n('total_mb') < 1 ? 1 : n('total_mb');
    final free = n('free_mb');
    final used = d['used_mb'] == null ? total - free : n('used_mb');
    final downloads = (d['downloads'] as List?) ?? const [];
    final profiles = (d['profiles'] as List?) ?? const [];
    final adminOpen = n('admin_left') > 0;
    final version = d['tv_version_name'] ?? '';
    final info = [d['model'] ?? 'Android TV', 'API ${n('sdk')}', if (version != '') 'Sidra $version', ip].join(' · ');

    OptionRow row(IconData icon, String label, VoidCallback onTap, [String? note]) =>
        OptionRow(icon: icon, label: label, note: note == null || note.isEmpty ? null : note, onTap: onTap);

    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      _Usage(t('مساحة التخزين على التلفزيون', 'TV Storage Usage'), '${(used * 100 / total).round().clamp(0, 100)}%', t('المستخدم: $used MB · المتاح: $free MB · الإجمالي: $total MB', 'Used: $used MB · Free: $free MB · Total: $total MB'), used / total),
      const SizedBox(height: 12),
      if (n('ram_total_mb') > 0) ...[
        _Usage(t('الذاكرة العشوائية (RAM)', 'TV Memory (RAM)'), '${n('ram_used_mb')} / ${n('ram_total_mb')} MB', t('حجم ملفات سِدرة: ${n('sidra_mb')} MB', "SIDRA data: ${n('sidra_mb')} MB"), n('ram_used_mb') / n('ram_total_mb')),
        const SizedBox(height: 14),
      ],
      OptionGroup(title: t('التنظيف وإدارة الملفات', 'Direct Cleanup & Files'), rows: [
        row(Icons.cleaning_services_rounded, t('تنظيف الملفات المؤقتة والكاش', 'Clean Temporary Cache'), () => save({'action': 'clean_temp'}, t('تم تنظيف الملفات المؤقتة على التلفزيون', 'TV temp cache cleaned')), t('الملفات المؤقتة الحالية: ${_size(n('temp_kb'))}', "Current temp files: ${_size(n('temp_kb'))}")),
        row(Icons.memory_rounded, t('تحرير ذاكرة التلفزيون (RAM)', 'Free TV Memory (RAM)'), () => save({'action': 'clean_ram'}, t('تم تحرير الذاكرة على التلفزيون', 'TV RAM freed')), t('إغلاق العمليات الخلفية غير المستخدمة', 'Close idle background processes')),
        row(Icons.folder_rounded, t('ملفات وتنزيلات سِدرة', 'SIDRA Downloads & Files'), () => _downloads(context, downloads, save), t('${downloads.length} حزم محفوظة على التلفزيون', '${downloads.length} downloaded packs on TV')),
      ]),
      OptionGroup(title: t('الجهاز', 'Device'), rows: [
        row(Icons.home_repair_service_rounded, t('إصلاح وتأكيد زر الرئيسية (ADB)', 'Fix & Verify Home Button (ADB)'), () => repairHomeFlow(context, ip), t('يعيّن سِدرة ويختبر زر الرئيسية مع استرجاع تلقائي', 'Sets Sidra & verifies the Home key with rollback')),
        row(Icons.tv_rounded, t('فتح صفحة الإصلاح على التلفزيون', 'Open the Fix page on the TV'), () => save({'action': 'open_fix'}), '\u2068$info\u2069'),
        row(Icons.backup_rounded, t('حفظ نسخة احتياطية على التلفزيون', 'Save Backup on TV'), () {
          if (adminOpen) {
            save({'action': 'backup_save'}, t('تم حفظ النسخة على التلفزيون', 'Backup saved on the TV'));
          } else {
            showTopToast(context, t('افتح صلاحية النسخ من إعدادات التلفزيون أولًا', 'Allow backup in TV settings first'), icon: Icons.lock_rounded);
          }
        }, adminOpen ? t('صلاحية النسخ مفتوحة وجاهزة', 'Backup window open') : t('افتح صلاحية النسخ من إعدادات التلفزيون', 'Allow backup in TV settings')),
        row(Icons.visibility_off_rounded, t('إخفاء تطبيقات من الرئيسية', 'Hide apps from home'), () => _hidden(context)),
        row(Icons.auto_fix_high_rounded, t('معالج الإعداد على التلفزيون', 'Setup wizard on the TV'), () => save({'action': 'open_setup'})),
        row(Icons.group_rounded, t('تطبيقات الضيوف', 'Guest apps'), () => _guests(context, {...?d['guest_apps'] as List?}), t('التطبيقات المتاحة في وضع الضيافة', 'Apps left open in guest mode')),
        row(Icons.settings_input_hdmi_rounded, t('مصادر الإدخال \u2068HDMI\u2069', 'TV Inputs \u2068HDMI\u2069'), () => save({'action': 'open_sources'}), t('التبديل بين مداخل التلفزيون', 'Switch between TV inputs')),
      ]),
      if (profiles.length > 1) ...[
        Chips(
          t('الملفات الشخصية على التلفزيون', 'TV Profiles') + (d['has_pin'] == true ? t(' (محمية برمز)', ' (PIN Protected)') : ''),
          value: '${n('profile')}',
          options: [for (final (i, p) in profiles.indexed) ('$i', '$p')],
          onChanged: (v) => d['has_pin'] == true
              ? showTopToast(context, t('تبديل الملف محمي برمز على التلفزيون', 'Profile switch requires TV PIN'), icon: Icons.lock_rounded)
              : save({'profile_switch': int.parse(v)}),
        ),
        const SizedBox(height: 14),
      ],
    ]);
  }

  void _downloads(BuildContext context, List list, Future<bool> Function(Json, [String?]) save) => showBlockSheet<void>(context, t('ملفات وتنزيلات سِدرة', 'SIDRA Downloads & Files'), [
        if (list.isEmpty) Padding(padding: EdgeInsets.only(bottom: 12), child: Text(t('لا توجد حزم إضافية منزّلة حاليًا على التلفزيون.', 'No downloaded packs on TV currently.'))),
        OptionGroup(rows: [
          for (final it in list)
            OptionRow(icon: Icons.folder_rounded, label: '${it['name'] ?? ''}', note: '${it['note'] ?? ''} · \u2068${_size((it['kb'] as num?)?.toInt() ?? 0)}\u2069', trailing: const SizedBox()),
          OptionRow(icon: Icons.open_in_new_rounded, label: t('فتح مدير التخزين الكامل على التلفزيون', 'Open Full TV Storage Manager'), note: t('لإزالة التطبيقات أو الملفات التي تتطلب صلاحية التلفزيون', 'For OS-level app/file removal on TV'), onTap: () => save({'action': 'open_storage'})),
        ]),
      ]);

  Future<void> _hidden(BuildContext context) async {
    final r = await Engine.layout(ip);
    if (!context.mounted) return;
    final items = r['items'] as List?;
    if (items == null) return showTopToast(context, t('افتح التخصيص من الهاتف على التلفزيون أولًا', 'Open phone editing on the TV first'), icon: Icons.lock_rounded);
    await _apps(context, t('إخفاء تطبيقات من الرئيسية', 'Hide apps from home'), items, (it) => it['hidden'] == true, (it, on) async {
      final a = await Engine.layout(ip, {'${it['p']}': on});
      return a['ok'] == true;
    });
  }

  Future<void> _guests(BuildContext context, Set<dynamic> guests) async {
    final r = await Engine.ask('apps', ip);
    if (!context.mounted) return;
    final items = r['items'] as List?;
    if (items == null) {
      say(context, r);
      return;
    }
    await _apps(context, t('تطبيقات الضيوف', 'Guest apps'), items, (it) => guests.contains(it['p']), (it, on) async {
      final a = await Engine.post(ip, 'device', {'guest_app_toggle': it['p']});
      if (a['ok'] != true) return false;
      on ? guests.add(it['p']) : guests.remove(it['p']);
      return true;
    });
  }

  Future<void> _apps(BuildContext context, String title, List items, bool Function(dynamic) isOn, Future<bool> Function(dynamic, bool) set) {
    final on = {for (final it in items) it['p']: isOn(it)};
    return showBlockSheet<void>(context, title, [
      StatefulBuilder(
        builder: (context, redraw) => OptionGroup(rows: [
          for (final it in items)
            toggleRow(Icons.apps_rounded, '${it['n'] ?? it['p']}', on[it['p']]!, () async {
              final next = !on[it['p']]!;
              final done = await set(it, next);
              if (!context.mounted) return;
              if (done) {
                redraw(() => on[it['p']] = next);
              } else {
                showTopToast(context, t('تعذّر الحفظ على التلفزيون', 'The TV could not save that'), icon: Icons.error_outline_rounded, color: AppColors.accentRed);
              }
            }),
        ]),
      ),
    ]);
  }
}

class AccessibilityPage extends StatelessWidget {
  final String ip;
  const AccessibilityPage({super.key, required this.ip});

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.accessibility_new_rounded, title: t('لغة التلفزيون وإمكانية الوصول', 'TV Language & Accessibility'), children: [
        Domain(
          ip: ip,
          domain: 'device',
          builder: (context, d, save) {
            OptionRow sw(IconData icon, String key, String label) => toggleRow(icon, label, d[key] == true, () => save({key: d[key] != true}));
            return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
              Chips(t('لغة التلفزيون', 'TV Language'), options: const [('ar', 'العربية'), ('en', 'English')], value: d['lang'] ?? 'ar', onChanged: (v) => save({'lang': v})),
              const SizedBox(height: 14),
              Chips(t('الأرقام', 'Numerals'), options: [('', t('أرقام عربية (١٢٣)', 'Arabic Digits')), ('en', t('أرقام غربية (123)', 'Western Digits'))], value: d['digits'] ?? '', onChanged: (v) => save({'digits': v})),
              const SizedBox(height: 14),
              Chips(
                t('حجم خط التلفزيون', 'TV Font Scale'),
                value: '${(d['font_size'] as num?)?.toInt() ?? 100}',
                options: [for (final s in [85, 90, 95, 100, 105, 110]) ('$s', '$s%')],
                onChanged: (v) => save({'font_size': int.parse(v)}),
              ),
              const SizedBox(height: 14),
              OptionGroup(rows: [
                sw(Icons.schedule_rounded, 'clock24', t('نظام 24 ساعة', '24-hour clock')),
                sw(Icons.home_rounded, 'back_home', t('الرجوع من الرئيسية يفتح اللانشر الآخر', 'Back on Home opens the other launcher')),
                sw(Icons.swipe_rounded, 'nav_motion', t('التنقل السلس', 'Gliding navigation')),
                sw(Icons.motion_photos_off_rounded, 'reduce_motion', t('تقليل الحركة', 'Reduce motion')),
                sw(Icons.contrast_rounded, 'high_contrast', t('تباين عالٍ', 'High contrast')),
              ]),
            ]);
          },
        ),
      ]);
}

class ReportPage extends StatefulWidget {
  final String problem;
  const ReportPage({super.key, this.problem = ''});
  @override
  State<ReportPage> createState() => _ReportPageState();
}

class _ReportPageState extends State<ReportPage> {
  final _said = TextEditingController();
  String? _report, _version;

  @override
  void initState() {
    super.initState();
    _build();
  }

  @override
  void dispose() {
    _said.dispose();
    super.dispose();
  }

  Future<String> _door(String ip, int port) async {
    try {
      (await Socket.connect(ip, port, timeout: const Duration(milliseconds: 2500))).destroy();
      return 'open';
    } on SocketException catch (e) {
      final m = '$e'.toLowerCase();
      return m.contains('refused') ? 'refused' : m.contains('unreach') || m.contains('no route') ? 'no route to the TV' : 'no answer';
    }
  }

  /// What only this phone can tell: its own network and whether the TV's two doors answer.
  Future<void> _build() async {
    final store = await SharedPreferences.getInstance();
    var version = '', head = '', crash = '';
    final net = StringBuffer();
    try {
      version = await Engine.version();
      final phone = await Engine.deviceInfo();
      head = '- ${phone['phone']} · Android ${phone['android']}\n';
      crash = '${phone['crash'] ?? ''}';
      net.writeln('- Phone network: ${phone['network']}');
      // the television the person last had trouble with, else the current one
      var tv = store.getString('report_tv') ?? '';
      if (tv.isEmpty) tv = await Engine.current();
      final mine = [
        for (final i in await NetworkInterface.list(type: InternetAddressType.IPv4))
          for (final a in i.addresses) a.address,
      ];
      net.writeln('- Phone IP: ${mine.isEmpty ? 'none' : mine.join(', ')}');
      if (tv.isEmpty) {
        net.writeln('- TV IP: not chosen yet');
      } else {
        final prefix = tv.substring(0, tv.lastIndexOf('.') + 1);
        net.writeln('- TV IP: $tv');
        net.writeln('- Same network (first 3 numbers): ${mine.any((m) => m.startsWith(prefix)) ? 'yes' : 'NO'}');
        net.writeln('- Sidra on TV (8765): ${await _door(tv, 8765)}');
        net.writeln('- TV debugging (5555): ${await _door(tv, 5555)}');
      }
    } catch (e) {
      net.writeln('- Network check failed: ${e.runtimeType}');
    }
    final log = [if (crash.isNotEmpty) 'crash: $crash', ...?store.getStringList('report_log')];
    final report = 'Sidra Mobile $version\n$head'
        '${widget.problem.isEmpty ? '' : '- Problem: ${widget.problem.replaceAll('\n', ' ')}\n'}'
        '$net${log.isEmpty ? '' : '\nRecent errors:\n${log.join('\n')}\n'}';
    if (mounted) {
      setState(() {
        _report = report;
        _version = version;
      });
    }
  }

  String get _whole {
    final words = _said.text.trim();
    return '${words.isEmpty ? '' : '$words\n\n'}$_report';
  }

  /// The report is copied too, in case the page opens without it.
  Future<void> _open(String url, String text) async {
    await Clipboard.setData(ClipboardData(text: text));
    try {
      await Engine.open(url);
    } catch (_) {
      if (mounted) showTopToast(context, t('تعذّر الفتح؛ نُسخ التقرير', 'Could not open; the report was copied'));
    }
  }

  @override
  Widget build(BuildContext context) {
    final ready = _report != null;
    return SubPage(icon: Icons.bug_report_rounded, title: t('الإبلاغ عن مشكلة', 'Report a problem'), subtitle: t('لا يُرسل شيء من تلقاء نفسه', 'Nothing is sent by itself'), children: [
      TextField(controller: _said, minLines: 3, maxLines: 6, decoration: InputDecoration(hintText: t('اكتب ماذا حدث (اختياري)', 'What happened? (optional)'))),
      FilledButton.icon(
        icon: const Icon(Icons.chat_rounded),
        label: Text(t('إرسال للمطوّر على واتساب', 'Send to the developer on WhatsApp')),
        onPressed: ready ? () => _open('https://wa.me/${AboutPage.whatsapp}?text=${Uri.encodeComponent(_whole)}', _whole) : null,
      ),
      OutlinedButton.icon(
        icon: const Icon(Icons.copy_rounded),
        label: Text(t('نسخ التقرير', 'Copy the report')),
        onPressed: ready
            ? () async {
                await Clipboard.setData(ClipboardData(text: _whole));
                if (context.mounted) showTopToast(context, t('نُسخ التقرير', 'Report copied'));
              }
            : null,
      ),
      // an issue is public, so addresses are masked there
      OutlinedButton.icon(
        icon: const Icon(Icons.bug_report_rounded),
        label: Text(t('فتح بلاغ على GitHub (يحتاج حسابًا)', 'Open a GitHub issue (needs an account)')),
        onPressed: ready
            ? () {
                final body = _whole.replaceAll(RegExp(r'\b(?:\d{1,3}\.){3}\d{1,3}\b'), 'x.x.x.x');
                _open('https://github.com/Diagoo1/Sidra-Mobile/issues/new?title=${Uri.encodeComponent('Problem in $_version')}&body=${Uri.encodeComponent(body)}', body);
              }
            : null,
      ),
      ready
          ? SoftCard(child: Text(_report!, textDirection: TextDirection.ltr, textAlign: TextAlign.left, style: TextStyle(fontSize: 12, color: AppColors.textSecondaryOf(context))))
          : AppShimmer(enabled: true, child: SoftCard(child: Text(t('جارٍ فحص الاتصال لتجهيز التقرير...', 'Checking the connection for the report...')))),
    ]);
  }
}

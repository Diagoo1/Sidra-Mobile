import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../i18n.dart';
import '../widgets/ip_capsule.dart';
import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../widgets/common.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/success_moment.dart';
import '../widgets/toast.dart';
import 'maintenance.dart';
import 'welcome.dart';

/// What can be done with one television. [saved] adds «forget»; [onChanged] runs after a rename or forget.
Future<void> showTvActions(BuildContext context, String ip, String name, {bool saved = false, ValueChanged<bool>? onChanged}) async {
  final picked = await showBlockSheet<String>(context, name.isEmpty ? t('تلفزيون Android', 'Android TV') : name, [
    Text(ip, textDirection: TextDirection.ltr, textAlign: english ? TextAlign.left : TextAlign.right),
    const SizedBox(height: 12),
    Builder(
      builder: (c) {
        OptionRow row(String id, IconData icon, String label, [Color? color]) =>
            OptionRow(icon: icon, label: label, color: color, onTap: () => Navigator.pop(c, id));
        return OptionGroup(rows: [
          row('connect', Icons.link_rounded, t('اتصال بسِدرة المثبّتة', 'Connect to Sidra TV')),
          row('install', Icons.install_mobile_rounded, t('تثبيت / تحديث سِدرة على التلفزيون', 'Install / Update Sidra on TV')),
          row('repair', Icons.home_repair_service_rounded, t('إصلاح وتأكيد زر الرئيسية', 'Fix & Verify Home Button')),
          row('rename', Icons.edit_rounded, t('تعيين اسم مخصص لهذا الجهاز', 'Set Custom Device Name')),
          if (saved) row('forget', Icons.delete_rounded, t('نسيان هذا التلفزيون', 'Forget this TV'), AppColors.accentRed),
        ]);
      },
    ),
  ]);
  if (picked == null || !context.mounted) return;
  switch (picked) {
    case 'connect':
      await connectTv(context, ip);
    case 'install':
      Navigator.of(context).push(AppPageRoute(page: InstallPage(ip: ip)));
    case 'repair':
      await repairHomeFlow(context, ip);
    case 'rename':
      final typed = (await askText(context, t('تسمية التلفزيون', 'Rename TV'), name))?.trim() ?? '';
      if (typed.isEmpty) return;
      await Engine.renameTv(ip, typed);
      if (!context.mounted) return;
      showTopToast(context, t('تم حفظ اسم الجهاز', 'Device name saved'));
      onChanged?.call(false);
    case 'forget':
      if (!await askSure(context, t('نسيان التلفزيون؟', 'Forget this TV?'), t('سيُحذف $name وربطه من هذا الهاتف.', '$name and its pairing will be removed from this phone.'), yes: t('نسيان', 'Forget'), danger: true)) return;
      await Engine.removeTv(ip);
      if (context.mounted) onChanged?.call(true);
  }
}

/// Puts Sidra on the television over the network, then pairs with it.
class InstallPage extends StatefulWidget {
  final String? ip;
  const InstallPage({super.key, this.ip});
  @override
  State<InstallPage> createState() => _InstallPageState();
}

enum _Step { form, installing, pairing }

class _InstallPageState extends State<InstallPage> {
  late final _ip = TextEditingController(text: widget.ip ?? '');
  var _step = _Step.form;
  // a cancelled run's answer is ignored
  var _run = 0;
  String? _why, _detail;

  @override
  void dispose() {
    if (_step == _Step.installing) Engine.cancelInstall();
    _ip.dispose();
    super.dispose();
  }

  Future<void> _start() async {
    final ip = _ip.text.trim();
    if (!validIp(ip)) return showTopToast(context, t('أدخل عنوان IP صحيحًا أولًا', 'Enter a valid IP first'), icon: Icons.error_outline_rounded, color: AppColors.accentRed);
    FocusScope.of(context).unfocus();
    final run = ++_run;
    setState(() {
      _step = _Step.installing;
      _why = null;
    });
    Json r;
    try {
      r = await Engine.install(ip);
    } catch (e) {
      r = {'ok': false, 'message': t('تعذّر التثبيت', 'Install failed'), 'detail': '$e'};
    }
    if (!mounted || run != _run) return;
    final message = r['message'] as String? ?? '', detail = r['detail'] as String? ?? '';
    if (r['ok'] != true) {
      HapticFeedback.heavyImpact();
      await noteError('install', detail, ip: ip);
      if (!mounted || run != _run) return;
      final known = explain(detail);
      return setState(() {
        _step = _Step.form;
        _detail = 'Install: $detail';
        _why = known != detail ? known : (message.isEmpty ? t('تأكد من تفعيل تصحيح الشبكة على التلفزيون.', 'Turn on network debugging on the TV.') : message);
      });
    }
    setState(() => _step = _Step.pairing);
    if (detail == 'home') {
      await showDialog<void>(
        context: context,
        builder: (c) => AlertDialog(
          title: Text(t('تم التثبيت لكن زر الرئيسية يحتاج إلى مراجعة', 'Installed — Home Button Needs Attention')),
          content: Text(message),
          actions: [FilledButton(onPressed: () => Navigator.pop(c), child: Text(t('متابعة للاقتران', 'Continue to Pairing')))],
        ),
      );
    } else {
      await showSuccessMoment(context, message.isEmpty ? t('تم التثبيت', 'Installed') : message);
    }
    if (!mounted) return;
    // an update keeps the old pairing; then there is no code to type
    final probe = await Engine.ask('probe', ip);
    if (!mounted || probe['offline'] == true || probe['auth'] == true || probe['ok'] != true) return;
    await Engine.use(ip);
    if (mounted) openShell(context, ip);
  }

  void _cancel() {
    _run++;
    Engine.cancelInstall();
    setState(() => _step = _Step.form);
  }

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.install_mobile_rounded, 
        title: t('تثبيت سِدرة على التلفزيون', 'Installing Sidra TV'),
        children: switch (_step) {
          _Step.installing => [
              ValueListenableBuilder(valueListenable: Engine.progress, builder: (_, p, _) => _Water(p.percent, p.text)),
              OutlinedButton.icon(onPressed: _cancel, icon: const Icon(Icons.close_rounded), label: Text(t('إلغاء', 'Cancel'))),
            ],
          _Step.pairing => [
              SoftCard(child: PairForm(ip: _ip.text.trim(), onDone: (ip) => openShell(context, ip))),
            ],
          _Step.form => [
              if (_why != null)
                SoftCard(
                  child: Column(children: [
                    const Icon(Icons.error_outline_rounded, color: AppColors.accentRed, size: 36),
                    const SizedBox(height: 8),
                    Text(t('تعذّر التثبيت', 'Install failed'), style: TextStyle(fontWeight: FontWeight.w700)),
                    Text(_why!, textAlign: TextAlign.center),
                    TextButton(onPressed: () => Navigator.of(context).push(AppPageRoute(page: ReportPage(problem: _detail ?? ''))), child: Text(t('الإبلاغ عن مشكلة', 'Report a problem'))),
                  ]),
                ),
              OptionGroup(title: t('قبل التثبيت: على التلفزيون', 'Before installing: on the TV'), rows: [
                OptionRow(icon: Icons.looks_one_rounded, label: t('افتح الإعدادات ← حول الجهاز', 'Open Settings → About'), note: t('واضغط على «إصدار البنية» 7 مرات حتى تظهر خيارات المطوّر', 'Press "Build number" 7 times until developer options appear'), trailing: SizedBox()),
                OptionRow(icon: Icons.looks_two_rounded, label: t('افتح خيارات المطوّر', 'Open Developer options'), note: t('وفعّل «تصحيح الأخطاء» (USB أو الشبكة)', 'Turn on debugging (USB or network)'), trailing: SizedBox()),
                OptionRow(icon: Icons.looks_3_rounded, label: t('اجعل الهاتف والتلفزيون على نفس الواي فاي', 'Keep the phone and TV on the same Wi-Fi'), note: t('ثم وافق على رسالة السماح التي تظهر على التلفزيون', 'Then approve the prompt shown on the TV'), trailing: SizedBox()),
              ]),
              IpCapsule(controller: _ip),
              FilledButton.icon(onPressed: _start, icon: const Icon(Icons.install_mobile_rounded), label: Text(t('ابدأ التثبيت', 'Start install'))),
              if (widget.ip == null)
                Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
                  Heading(t('الأجهزة القريبة على Wi-Fi', 'Nearby TVs on Wi-Fi')),
                  TvSearch(onPick: (ip, _) => _ip.text = ip),
                ]),
            ],
        },
      );
}

/// Sends an app's APK from the phone to the television, by whichever way the person picks.
class SendAppPage extends StatefulWidget {
  final String ip;
  const SendAppPage({super.key, required this.ip});
  @override
  State<SendAppPage> createState() => _SendAppPageState();
}

class _SendAppPageState extends State<SendAppPage> {
  Json? _app;
  var _direct = false, _busy = false;
  // a cancelled run's answer is ignored
  var _run = 0;
  String? _why;

  @override
  void dispose() {
    if (_busy) Engine.cancelInstall();
    super.dispose();
  }

  Future<void> _pick() async {
    final r = await Engine.pickApp();
    // empty: the person backed out of the picker
    if (!mounted || r.isEmpty) return;
    setState(() {
      _app = r['ok'] == true ? r : null;
      _why = r['problem'] as String?;
    });
  }

  Future<void> _send() async {
    if (widget.ip.isEmpty) return showTopToast(context, t('وضع المعاينة', 'Preview mode'));
    final run = ++_run;
    setState(() {
      _busy = true;
      _why = null;
    });
    final r = await Engine.sendApp(widget.ip, direct: _direct);
    if (!mounted || run != _run) return;
    final done = r['ok'] == true;
    setState(() {
      _busy = false;
      _why = r['problem'] as String?;
      if (done) _app = null;
    });
    if (done) {
      await showSuccessMoment(context, t('تم تثبيت التطبيق على التلفزيون', 'The app is installed on the TV'));
    } else {
      HapticFeedback.heavyImpact();
      await noteError('send app', '${r['why'] ?? ''} ${r['detail'] ?? ''}'.trim(), ip: widget.ip);
    }
  }

  void _cancel() {
    _run++;
    Engine.cancelInstall();
    setState(() => _busy = false);
  }

  OptionRow _way(bool direct, IconData icon, String label, String note) => OptionRow(
        icon: icon,
        label: label,
        note: note,
        onTap: () => setState(() => _direct = direct),
        trailing: Icon(_direct == direct ? Icons.radio_button_checked_rounded : Icons.radio_button_off_rounded,
            color: AppColors.accentOf(context), semanticLabel: _direct == direct ? t('محدد', 'Selected') : null),
      );

  @override
  Widget build(BuildContext context) {
    final app = _app;
    return SubPage(
      icon: Icons.install_mobile_rounded,
      title: t('إرسال تطبيق إلى التلفزيون', 'Send an app to the TV'),
      subtitle: t('ملف APK من هاتفك', 'An APK file from your phone'),
      children: _busy
          ? [
              ValueListenableBuilder(valueListenable: Engine.progress, builder: (_, p, _) => _Water(p.percent, p.text.isEmpty ? t('جارٍ الاتصال بالتلفزيون…', 'Connecting to the TV…') : p.text)),
              OutlinedButton.icon(onPressed: _cancel, icon: const Icon(Icons.close_rounded), label: Text(t('إلغاء', 'Cancel'))),
            ]
          : [
              if (_why != null)
                SoftCard(
                  child: Row(children: [
                    const Icon(Icons.error_outline_rounded, color: AppColors.accentRed),
                    const SizedBox(width: 12),
                    Expanded(child: Text(_why!)),
                  ]),
                ),
              OptionGroup(title: t('التطبيق', 'The app'), rows: [
                OptionRow(
                  icon: app == null ? Icons.folder_open_rounded : Icons.android_rounded,
                  label: app == null ? t('اختر ملف التطبيق', 'Choose the app file') : '${app['name']}',
                  note: app == null
                      ? t('من جهات تثق بها فقط', 'Only from sources you trust')
                      : '\u2068${app['version']}\u2069 · \u2068${((app['size'] as int) / 1048576).toStringAsFixed(1)} MB\u2069',
                  onTap: _pick,
                ),
              ]),
              OptionGroup(title: t('طريقة التثبيت', 'How to install'), rows: [
                _way(false, Icons.verified_user_rounded, t('بموافقة على التلفزيون', 'Approve on the TV'),
                    t('الأسهل: تظهر رسالة على الشاشة وتوافق عليها بالريموت', 'The easy way: a prompt appears on the screen and you accept it with the remote')),
                _way(true, Icons.bolt_rounded, t('مباشرة بلا سؤال', 'Direct, without asking'),
                    t('تحتاج «تصحيح الأخطاء» من خيارات المطوّر. أوقفه بعد التثبيت', 'Needs debugging from the developer options. Turn it off afterwards')),
              ]),
              FilledButton.icon(onPressed: app == null ? null : _send, icon: const Icon(Icons.send_rounded), label: Text(t('إرسال وتثبيت', 'Send and install'))),
            ],
    );
  }
}

/// The install's progress as water rising in a round glass.
class _Water extends StatefulWidget {
  final int percent;
  final String text;
  const _Water(this.percent, this.text);
  @override
  State<_Water> createState() => _WaterState();
}

class _WaterState extends State<_Water> with SingleTickerProviderStateMixin {
  late final _wave = AnimationController(vsync: this, duration: const Duration(milliseconds: 1800));

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    MediaQuery.disableAnimationsOf(context) ? _wave.stop() : _wave.repeat();
  }

  @override
  void dispose() {
    _wave.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Semantics(
        liveRegion: true,
        label: '${widget.percent}% ${widget.text}',
        child: SoftCard(
          padding: const EdgeInsets.all(24),
          child: Column(children: [
            SizedBox.square(
              dimension: 190,
              child: ClipOval(
                child: TweenAnimationBuilder<double>(
                  tween: Tween(end: widget.percent / 100),
                  duration: const Duration(milliseconds: 600),
                  curve: Curves.easeOut,
                  builder: (_, level, _) => CustomPaint(
                    painter: _WaterPainter(_wave, level, AppColors.fillOf(context), AppColors.accentOf(context).withValues(alpha: .45)),
                    child: Center(child: Text('${widget.percent}%', style: const TextStyle(fontSize: 36, fontWeight: FontWeight.w800))),
                  ),
                ),
              ),
            ),
            const SizedBox(height: 16),
            Text(widget.text.isEmpty ? t('جارٍ تجهيز حزمة التلفزيون…', 'Preparing TV package…') : widget.text, textAlign: TextAlign.center),
          ]),
        ),
      );
}

class _WaterPainter extends CustomPainter {
  final Animation<double> wave;
  final double level;
  final Color glass, water;
  _WaterPainter(this.wave, this.level, this.glass, this.water) : super(repaint: wave);

  @override
  void paint(Canvas canvas, Size size) {
    canvas.drawRect(Offset.zero & size, Paint()..color = glass);
    final top = size.height * (1 - level);
    final path = Path()..moveTo(0, size.height);
    for (var x = 0.0; x <= size.width; x += 4) {
      path.lineTo(x, top + 6 * math.sin((x / size.width + wave.value) * 2 * math.pi));
    }
    canvas.drawPath(path..lineTo(size.width, size.height), Paint()..color = water);
  }

  @override
  bool shouldRepaint(_WaterPainter old) => old.level != level || old.water != water || old.glass != glass;
}

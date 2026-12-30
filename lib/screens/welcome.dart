import 'dart:async';
import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../i18n.dart';
import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../widgets/app_shimmer.dart';
import '../widgets/common.dart';
import '../widgets/folding_page.dart';
import '../widgets/ip_capsule.dart';
import '../widgets/page.dart';
import '../widgets/sheet.dart';
import '../widgets/toast.dart';
import '../widgets/motion_60fps/morphing_otp_pill.dart';
import '../widgets/staggered_item.dart';
import '../widgets/success_moment.dart';
import '../widgets/theme_reveal.dart';
import 'install.dart';
import 'maintenance.dart';
import 'shell.dart';

/// A local IPv4 address, as the engine accepts it.
bool validIp(String ip) {
  if (!RegExp(r'^(10|192\.168|172\.(1[6-9]|2\d|3[01]))(\.(0|[1-9]\d{0,2})){2,3}$').hasMatch(ip)) return false;
  final parts = ip.split('.');
  return parts.length == 4 && parts.every((p) => int.parse(p) <= 255);
}

void openShell(BuildContext context, String ip) =>
    startAgainAt(context, WavePageRoute(page: Shell(ip: ip)));

Future<String?> showPairSheet(BuildContext context, Widget child) =>
    showSheet<String>(context, null, SingleChildScrollView(padding: const EdgeInsets.fromLTRB(20, 0, 20, 24), child: child));

/// Opens a television already set up; asks for its code when the pairing is gone.
Future<void> connectTv(BuildContext context, String ip) async {
  showTopToast(context, t('جارٍ الاتصال بـ \u2068$ip\u2069', 'Connecting to \u2068$ip\u2069'), icon: Icons.wifi_tethering_rounded, autoCloseDuration: const Duration(seconds: 2));
  final r = await Engine.ask('probe', ip);
  if (!context.mounted) return;
  if (r['offline'] == true) {
    await noteError('connect', 'TV did not answer', ip: ip);
    if (!context.mounted) return;
    return offerReport(context, t('تعذّر الوصول للتلفزيون', 'Cannot reach the TV'),
        t('تأكد أن التلفزيون يعمل، وأن سِدرة مفتوحة عليه، وأنكما على نفس شبكة الواي فاي. وإن كان عنوانه قد تغيّر فابحث من جديد.', 'Check that the TV is on with Sidra open and both are on the same Wi-Fi. If its address changed, search again.'), 'Connecting: TV did not answer');
  }
  if (r['auth'] == true) {
    final paired = await showPairSheet(context, PairForm(ip: ip));
    if (paired != null && context.mounted) openShell(context, paired);
    return;
  }
  await Engine.use(ip);
  if (context.mounted) openShell(context, ip);
}

class WelcomeScreen extends StatefulWidget {
  const WelcomeScreen({super.key});
  @override
  State<WelcomeScreen> createState() => _WelcomeScreenState();
}

class _WelcomeScreenState extends State<WelcomeScreen> {
  List<({String ip, String name})> _saved = const [];

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    final saved = await Engine.savedTvs();
    if (mounted) setState(() => _saved = saved);
  }

  Widget _choice(BuildContext context, int i, IconData icon, String title, String sub, VoidCallback onTap, {VoidCallback? more}) => StaggeredItem(
        index: i,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(20, 0, 20, 12),
          child: Press(
            onTap: onTap,
            child: SoftCard(
              padding: const EdgeInsets.all(14),
              child: Row(children: [
                IconBox(Icon(icon)),
                const SizedBox(width: 14),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text(title, style: const TextStyle(fontSize: 16.5, fontWeight: FontWeight.w700)),
                    Text(sub, style: TextStyle(fontSize: 12.5, color: AppColors.textSecondaryOf(context))),
                  ]),
                ),
                more == null
                    ? const Icon(Icons.chevron_right_rounded)
                    : IconButton(onPressed: more, tooltip: t('خيارات التلفزيون', 'TV options'), icon: const Icon(Icons.more_vert_rounded)),
              ]),
            ),
          ),
        ),
      );

  @override
  Widget build(BuildContext context) => Scaffold(
        body: FoldingPage(
          title: t('سِدرة', 'Sidra'),
          subtitle: t('تلفزيونك بين يديك', 'Your TV, in your hands'),
          centred: true,
          markSize: 104,
          titleSize: 36,
          actions: [_language()],
          children: [
          const Padding(padding: EdgeInsets.fromLTRB(20, 16, 20, 14), child: SizedBox(height: 200, child: _Artwork())),
          if (_saved.isNotEmpty) ...[
            Padding(padding: EdgeInsets.fromLTRB(20, 0, 20, 10), child: Heading(t('التلفزيونات المحفوظة', 'Saved TVs'))),
            for (final (i, tv) in _saved.indexed)
              _choice(context, 3 + i, Icons.connected_tv_rounded, tv.name, '\u2068${tv.ip}\u2069', () => connectTv(context, tv.ip),
                  more: () => showTvActions(context, tv.ip, tv.name, saved: true, onChanged: (_) => _load())),
          ],
          _choice(context, 3, Icons.tv_rounded, t('الاتصال بالتلفزيون', 'Connect to TV'), t('ابحث عن شاشة عليها سِدرة', 'Find a TV running Sidra'), _find),
          _choice(context, 4, Icons.install_mobile_rounded, t('تثبيت على التلفزيون', 'Install on TV'), t('ضع سِدرة على تلفزيونك من الهاتف', 'Put Sidra on your TV from the phone'),
              () => Navigator.of(context).push(AppPageRoute(page: const InstallPage()))),
          _choice(context, 5, Icons.dialpad_rounded, t('عنوان IP يدويًا', 'Enter IP manually'), t('إن لم تظهر الشاشة', 'If the TV does not show up'), () => _manual(context)),
          const SizedBox(height: 14),
          Center(child: TextButton(onPressed: () => openShell(context, ''), child: Text(t('معاينة التطبيق بدون تلفزيون', 'Preview app without TV')))),
          ],
        ),
      );

  Widget _language() => Builder(
        builder: (button) => TextButton.icon(
          style: TextButton.styleFrom(foregroundColor: Colors.white, backgroundColor: Colors.white.withValues(alpha: .15), shape: const StadiumBorder(), minimumSize: const Size(64, 42)),
          onPressed: () => switchLanguage(button, !english),
          icon: const Icon(Icons.language_rounded, size: 18),
          label: Text(english ? 'العربية' : 'English'),
        ),
      );

  Future<void> _find() async {
    ({String ip, String name})? picked;
    await showPairSheet(context, Builder(builder: (c) => TvSearch(onPick: (ip, name) {
          picked = (ip: ip, name: name);
          Navigator.pop(c);
        })));
    if (picked != null && mounted) await showTvActions(context, picked!.ip, picked!.name, onChanged: (_) => _load());
  }

  Future<void> _manual(BuildContext context) async {
    final ip = await showPairSheet(context, const PairForm());
    if (ip != null && context.mounted) openShell(context, ip);
  }
}

/// A small drawing of Sidra's television and the phone beside it.
class _Artwork extends StatelessWidget {
  const _Artwork();
  @override
  Widget build(BuildContext context) => Semantics(
        label: t('معاينة مصغرة لواجهة تلفزيون سِدرة والريموت', 'Miniature preview of Sidra TV and mobile remote'),
        child: CustomPaint(size: Size.infinite, painter: _ArtworkPainter(AppColors.primaryLight, english)),
      );
}

class _ArtworkPainter extends CustomPainter {
  final Color accent;
  final bool en;
  const _ArtworkPainter(this.accent, this.en);

  @override
  void paint(Canvas canvas, Size size) {
    final w = size.width, h = size.height;
    final tv = Rect.fromLTRB(w * .05, h * .05, w * .80, h * .78);
    Paint fill(Color c) => Paint()..color = c;
    Paint line(Color c, [double width = 1]) => Paint()
      ..color = c
      ..style = PaintingStyle.stroke
      ..strokeWidth = width
      ..strokeCap = StrokeCap.round;
    void box(Rect r, double radius, Paint p) => canvas.drawRRect(RRect.fromRectAndRadius(r, Radius.circular(radius)), p);
    Rect part(double l, double top, double r, double b) =>
        Rect.fromLTRB(tv.left + tv.width * l, tv.top + tv.height * top, tv.left + tv.width * r, tv.top + tv.height * b);
    void words(String text, Offset at, double fontSize, Color color, double max) {
      final p = TextPainter(
        text: TextSpan(text: text, style: TextStyle(fontFamily: AppTheme.fontArabic, fontSize: fontSize, fontWeight: FontWeight.w700, color: color)),
        textDirection: en ? TextDirection.ltr : TextDirection.rtl,
      )..layout();
      final scale = math.min(1.0, max / p.width);
      canvas
        ..save()
        ..translate(at.dx, at.dy)
        ..scale(scale);
      p.paint(canvas, Offset(-p.width / 2, -p.height / 2));
      canvas.restore();
    }

    box(tv, 16, Paint()..shader = const LinearGradient(colors: [Color(0xFF2E9C92), Color(0xFF1B6E7E), Color(0xFF175272)]).createShader(tv));
    box(tv, 16, line(const Color(0x45FFFFFF), 1.5));
    words(en ? '12:30' : '١٢:٣٠', part(.72, .2, .72, .2).topLeft, tv.height * .175, const Color(0xFFF5F9F9), tv.width * .4);
    words(t('سِدرة للتلفزيون', 'Sidra TV'), part(.72, .35, .72, .35).topLeft, tv.height * .068, const Color(0xC2C7DCDE), tv.width * .4);

    const glass = Color(0x26FFFFFF);
    final prayers = part(.05, .14, .54, .44);
    box(prayers, 10, fill(glass));
    final slot = (prayers.width - 24) / 5;
    for (var i = 0; i < 5; i++) {
      final x = prayers.left + 12 + i * slot;
      box(Rect.fromLTRB(x + 3, prayers.top + prayers.height * .25, x + slot - 3, prayers.bottom - prayers.height * .22), 5,
          fill(i == 2 ? accent.withValues(alpha: .42) : const Color(0x1EFFFFFF)));
    }
    final mushaf = part(.06, .50, .62, .72);
    box(mushaf, 10, fill(glass));
    words(t('المصحف الشريف · الأذكار', 'Noble Mushaf · Adhkar'), mushaf.center, tv.height * .07, const Color(0xDDF4F8F7), mushaf.width - 16);

    final dock = part(.08, .79, .68, .94);
    box(dock, 12, fill(glass));
    final tile = (dock.width - 30) / 4;
    const colours = [Color(0x9953B8A6), Color(0x995B8ED6), Color(0x999B6B7F), Color(0x99989060)];
    for (var i = 0; i < 4; i++) {
      box(Rect.fromLTWH(dock.left + 6 + i * (tile + 6), dock.top + dock.height * .16, tile, dock.height * .68), 6, fill(colours[i]));
    }

    // the waves between the phone and the television
    for (var i = 0; i < 2; i++) {
      final r = 30.0 + i * 20;
      canvas.drawArc(Rect.fromCircle(center: Offset(w * .78, h * .62), radius: r), 195 * math.pi / 180, 65 * math.pi / 180, false,
          line(accent.withValues(alpha: .45 - i * .2), 1.8));
    }

    final phone = Rect.fromLTRB(w * .70, h * .34, w * .94, h * .95);
    box(phone, 16, fill(const Color(0xFF14506A)));
    box(phone, 16, line(accent.withValues(alpha: .58), 1.8));
    final centre = Offset(phone.center.dx, phone.top + phone.height * .44);
    final r = math.min(phone.width, phone.height) * .28;
    canvas
      ..drawCircle(centre, r, fill(const Color(0x28FFFFFF)))
      ..drawCircle(centre, r, line(const Color(0x40FFFFFF), 1.2))
      ..drawCircle(centre, r * .42, fill(accent.withValues(alpha: .40)));
    final pill = Rect.fromLTRB(phone.left + phone.width * .16, phone.bottom - phone.height * .18, phone.right - phone.width * .16, phone.bottom - phone.height * .08);
    box(pill, 20, fill(AppColors.accentGreen.withValues(alpha: .30)));
    canvas.drawCircle(pill.center, 3, fill(AppColors.accentGreen));
  }

  @override
  bool shouldRepaint(_ArtworkPainter old) => old.accent != accent || old.en != en;
}

/// Listens on the home network and lists the screens it hears.
class TvSearch extends StatefulWidget {
  final void Function(String ip, String name) onPick;
  const TvSearch({super.key, required this.onPick});
  @override
  State<TvSearch> createState() => _TvSearchState();
}

class _TvSearchState extends State<TvSearch> {
  late var _found = Engine.discover();
  // whether each screen heard already answers as Sidra
  final _probes = <String, Future<Json>>{};

  /// One screen found: its name, its address and whether Sidra is already on it.
  Widget _tv(String name, String ip, VoidCallback? onTap, [String? note, bool ready = false]) => Builder(builder: (context) {
        final tone = ready ? AppColors.readable(context, AppColors.primary) : AppColors.textSecondaryOf(context);
        return Padding(
          padding: const EdgeInsets.only(top: 10),
          child: Press(
            onTap: onTap,
            child: SoftCard(
              padding: const EdgeInsets.all(14),
              child: Row(children: [
                IconBox(const Icon(Icons.tv_rounded), size: 52, filled: ready),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Text(name, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w800)),
                    Text(ip, textDirection: TextDirection.ltr, style: TextStyle(fontSize: 12.5, color: AppColors.textSecondaryOf(context))),
                    if (note != null)
                      Container(
                        margin: const EdgeInsets.only(top: 6),
                        padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 3),
                        decoration: ShapeDecoration(color: AppColors.softTintOf(context), shape: const StadiumBorder()),
                        child: Text(note, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 11.5, fontWeight: FontWeight.w700, color: tone)),
                      ),
                  ]),
                ),
                const SizedBox(width: 8),
                Icon(Icons.arrow_forward_ios_rounded, size: 16, color: AppColors.accentOf(context)),
              ]),
            ),
          ),
        );
      });

  @override
  Widget build(BuildContext context) {
    return FutureBuilder(
      future: _found,
      builder: (context, snap) {
        if (snap.connectionState != ConnectionState.done) {
          return Column(mainAxisSize: MainAxisSize.min, children: [
            Text(t('جارٍ البحث عن الشاشات في شبكتك…', 'Scanning your Wi-Fi for TVs…')),
            AppShimmer(enabled: true, child: Column(children: [_tv(t('تلفزيون الصالة', 'Living room TV'), '192.168.0.10', null), _tv(t('شاشة الغرفة', 'Room TV'), '192.168.0.11', null)])),
          ]);
        }
        final list = snap.data ?? const [];
        if (list.isEmpty) {
          return Column(mainAxisSize: MainAxisSize.min, children: [
            Text(t('لم نعثر على شاشة. تأكد أن الهاتف والشاشة على نفس شبكة الواي فاي.', 'No TV found. Make sure your phone and TV share the same Wi-Fi.'), textAlign: TextAlign.center),
            const SizedBox(height: 14),
            FilledButton(onPressed: () => setState(() {
              _probes.clear();
              _found = Engine.discover();
            }), child: Text(t('إعادة البحث', 'Search again'))),
          ]);
        }
        return Column(mainAxisSize: MainAxisSize.min, children: [
          for (final (i, tv) in list.indexed) StaggeredItem(
              index: i,
              child: FutureBuilder(
                future: _probes[tv.ip] ??= Engine.ask('probe', tv.ip),
                builder: (_, p) => _tv(
                    tv.name,
                    tv.ip,
                    () => widget.onPick(tv.ip, tv.name),
                    !p.hasData
                        ? t('جهاز على الشبكة', 'Discovered on Wi-Fi')
                        : p.data!['offline'] == true
                            ? t('جاهز لتثبيت سِدرة', 'Ready to Install Sidra')
                            : t('سِدرة جاهزة', 'Sidra Ready'),
                    p.hasData && p.data!['offline'] != true),
              ),
            ),
          TextButton.icon(onPressed: () => setState(() {
              _probes.clear();
              _found = Engine.discover();
            }), icon: const Icon(Icons.refresh_rounded), label: Text(t('تحديث', 'Refresh'))),
        ]);
      },
    );
  }
}

/// The four figures the television shows, and the address when it was not found.
class PairForm extends StatefulWidget {
  final String? ip;

  /// Runs after pairing; left out, the sheet holding the form closes with the address.
  final ValueChanged<String>? onDone;
  const PairForm({super.key, this.ip, this.onDone});
  @override
  State<PairForm> createState() => _PairFormState();
}

class _PairFormState extends State<PairForm> {
  late final _ip = TextEditingController(text: widget.ip ?? '');
  IpState _state = IpState.writing;
  String? _said, _problem;
  bool _found = false; // by the search; the keyboard then moves to the code
  Timer? _wait;

  void _show(IpState state, [String? said]) {
    if (mounted) setState(() {
      _state = state;
      _said = said;
    });
  }

  /// Once the address stops changing, asks whether a television is there.
  void _typed(String ip) {
    _wait?.cancel();
    _problem = null;
    _found = false;
    _show(IpState.writing);
    if (ip.split('.').length < 4 || ip.endsWith('.')) return;
    _wait = Timer(const Duration(milliseconds: 900), () async {
      if (!validIp(ip)) return _show(IpState.bad, t('هذا ليس عنوانًا في شبكة البيت', 'Not a home network address'));
      _show(IpState.checking, t('جارٍ البحث عن التلفزيون…', 'Looking for the TV…'));
      final r = await Engine.ask('probe', ip);
      if (!mounted || _ip.text.trim() != ip) return;
      if (r['offline'] == true) return _show(IpState.bad, t('لا يوجد تلفزيون على هذا العنوان', 'No TV at this address'));
      _found = true;
      _show(IpState.ok, t('وجدنا التلفزيون، اكتب الرمز', 'TV found, enter the code'));
    });
  }

  @override
  void dispose() {
    _wait?.cancel();
    _ip.dispose();
    super.dispose();
  }

  Future<String?> _check(String code) async {
    final ip = _ip.text.trim();
    if (!validIp(ip)) return t('اكتب عنوان التلفزيون أولًا', 'Enter the TV address first');
    final r = await Engine.ask('pair', ip, code);
    if (r['ok'] != true) {
      if (r['offline'] != true) return t('الرمز غير صحيح', 'Wrong or expired code');
      _show(IpState.bad, t('فشل الاتصال بالتلفزيون', 'Could not connect to the TV'));
      return t('التلفزيون لا يرد', 'The TV is not answering');
    }
    _show(IpState.ok, t('تم الاتصال بنجاح', 'Connected'));
    await Engine.use(ip);
    return null;
  }

  Widget _label(String text) => Padding(
        padding: const EdgeInsets.only(bottom: 8),
        child: Align(alignment: AlignmentDirectional.centerStart, child: Text(text, style: const TextStyle(fontSize: 13.5, fontWeight: FontWeight.w700))),
      );

  Future<void> _done() async {
    await showSuccessMoment(context, t('تم الربط بالتلفزيون', 'Paired successfully'));
    if (!mounted) return;
    final done = widget.onDone;
    done == null ? Navigator.pop(context, _ip.text.trim()) : done(_ip.text.trim());
  }

  @override
  Widget build(BuildContext context) => Column(mainAxisSize: MainAxisSize.min, children: [
        Text(t('ربط الهاتف بالتلفزيون', 'Pair with the TV'), style: TextStyle(fontSize: 18, fontWeight: FontWeight.w800)),
        Text(t('على التلفزيون: الإعدادات ← الهاتف', 'On the TV: Settings → Phone'), style: TextStyle(fontSize: 12.5)),
        const SizedBox(height: 14),
        if (widget.ip == null) ...[
          _label(t('عنوان التلفزيون', 'TV address')),
          IpCapsule(controller: _ip, state: _state, message: _said, autofocus: true, onChanged: _typed),
          const SizedBox(height: 16),
        ],
        _label(t('رمز الاقتران: ٤ أرقام تظهر على التلفزيون', 'Pairing code: 4 digits shown on the TV')),
        // made again when the television is found, so that the keyboard moves to the code
        MorphingOtpPill(
          key: ValueKey(_found),
          autofocus: widget.ip != null || _found,
          check: _check,
          onVerified: _done,
          onProblem: (p) => setState(() => _problem = p),
        ),
        if (_problem != null)
          Padding(
            padding: const EdgeInsets.only(top: 8),
            child: Text(_problem!, textAlign: TextAlign.center, style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: AppColors.readable(context, AppColors.accentRed))),
          ),
        const SizedBox(height: 10),
      ]);
}

import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_svg/flutter_svg.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../i18n.dart';
import '../app/theme.dart';
import '../bridge.dart';
import '../widgets/common.dart';
import '../widgets/folding_page.dart';
import '../widgets/header_button.dart';
import '../widgets/maker_sign.dart';
import '../widgets/staggered_item.dart';
import '../widgets/toast.dart';

/// The version these lines were written for; rewrite both with every release.
const _whatsNewFor = '0.6.0';
List<(IconData, String)> get _whatsNew => [
      (Icons.send_to_mobile_rounded, t('أرسل تطبيقًا من هاتفك وثبّته على التلفزيون، من الإعدادات.', 'Send an app from your phone and install it on the TV, from Settings.')),
      (Icons.verified_user_rounded, t('اختر الطريقة: بموافقة على التلفزيون، أو مباشرة بلا سؤال.', 'Choose how: approve on the TV, or direct without asking.')),
      (Icons.smart_button_rounded, t('أزرار أوضح في كل الصفحات.', 'Clearer buttons on every page.')),
      (Icons.install_mobile_rounded, t('تثبيت سِدرة على التلفزيون أصبح أثبت.', 'Installing Sidra on the TV is more reliable.')),
    ];

Future<void> showWhatsNew(BuildContext context) => showModalBottomSheet<void>(
      context: context,
      showDragHandle: true,
      isScrollControlled: true,
      builder: (c) => SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(20, 0, 20, 16),
          child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            StaggeredItem(
              child: Container(
                padding: const EdgeInsets.all(18),
                decoration: BoxDecoration(gradient: AppColors.headerGradient, borderRadius: BorderRadius.circular(24)),
                child: Row(children: [
                  Image.asset('assets/brand/logo_mark.png', width: 46),
                  const SizedBox(width: 14),
                  Expanded(
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Text(t('ما الجديد', 'What is new'), style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800, color: Colors.white)),
                      Text('${t('الإصدار', 'Version')} $_whatsNewFor', style: const TextStyle(fontSize: 13, color: Colors.white)),
                    ]),
                  ),
                ]),
              ),
            ),
            for (final (i, (icon, text)) in _whatsNew.indexed)
              StaggeredItem(
                index: i + 1,
                child: Padding(
                  padding: const EdgeInsets.only(top: 10),
                  child: SoftCard(
                    padding: const EdgeInsets.all(14),
                    child: Row(children: [
                      IconBox(Icon(icon)),
                      const SizedBox(width: 12),
                      Expanded(child: Text(text, style: const TextStyle(fontSize: 14, height: 1.6))),
                    ]),
                  ),
                ),
              ),
            const SizedBox(height: 14),
            FilledButton(onPressed: () => Navigator.pop(c), child: Text(t('حسنًا', 'OK'))),
          ]),
        ),
      ),
    );

/// Shown once after an update.
Future<void> showWhatsNewOnce(BuildContext context) async {
  final store = await SharedPreferences.getInstance();
  if (store.getString('whats_new_seen') == _whatsNewFor || !context.mounted) return;
  await store.setString('whats_new_seen', _whatsNewFor);
  if (context.mounted) await showWhatsNew(context);
}

class AboutPage extends StatefulWidget {
  static const mail = 'tarek.sadek44@gmail.com';
  static const site = 'https://diagoo1.github.io/Sidra-Mobile/';
  static const siteFallback = 'https://github.com/Diagoo1/Sidra-Mobile';
  static const paypal = 'https://paypal.me/Diagoo1';
  static const whatsapp = '966533721123';
  static const whatsappShown = '+966 53 372 1123';

  const AboutPage({super.key});
  @override
  State<AboutPage> createState() => _AboutPageState();
}

class _AboutPageState extends State<AboutPage> {
  Future<bool> _try(String url) async {
    try {
      await Engine.open(url);
      return true;
    } catch (_) {
      return false;
    }
  }

  Future<void> _open(String url, String otherwise) async {
    if (!await _try(url) && mounted) showTopToast(context, otherwise);
  }

  Widget _round(String art, String label, VoidCallback onTap) => Expanded(
        child: Press(
          onTap: onTap,
          child: Semantics(
            button: true,
            child: Column(children: [
              Container(
                width: 60,
                height: 60,
                alignment: Alignment.center,
                decoration: BoxDecoration(color: AppColors.cardOf(context), shape: BoxShape.circle, boxShadow: AppColors.cardShadow(context)),
                child: _Art(art, size: 26, color: AppColors.accentOf(context)),
              ),
              const SizedBox(height: 9),
              Text(label, maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 12.5, fontWeight: FontWeight.w600, color: AppColors.textSecondaryOf(context))),
            ]),
          ),
        ),
      );

  // his page as in the Daleel app: his cover, his picture, four quiet buttons
  // and his signature, on Sidra's own ground
  @override
  Widget build(BuildContext context) {
    final screen = MediaQuery.sizeOf(context);
    final cover = (screen.width * .86).clamp(240.0, math.min(420.0, screen.height * .46)).roundToDouble();
    final noBrowser = t('لا يوجد متصفح لفتح الرابط', 'No browser available');
    return AnnotatedRegion<SystemUiOverlayStyle>(
      value: SystemUiOverlayStyle.light.copyWith(statusBarColor: Colors.transparent, systemNavigationBarColor: Colors.transparent),
      child: Scaffold(
        body: Stack(children: [
          ListView(padding: EdgeInsets.only(bottom: 36 + MediaQuery.paddingOf(context).bottom), children: [
            SizedBox(
              height: cover,
              // the picture itself melts away, so it lies on any ground
              child: ShaderMask(
                blendMode: BlendMode.dstIn,
                shaderCallback: (r) => const LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [Colors.white, Colors.white, Color(0x8CFFFFFF), Color(0x00FFFFFF)],
                  stops: [0, .5, .76, 1],
                ).createShader(r),
                child: HeadSurface(child: Align(alignment: const Alignment(0, -.35), child: Image.asset('assets/brand/logo_mark.png', height: cover * .42, opacity: const AlwaysStoppedAnimation(.22), excludeFromSemantics: true))),
              ),
            ),
            Transform.translate(
              offset: const Offset(0, -72),
              child: Column(children: [
                StaggeredItem(
                  child: Container(
                    padding: const EdgeInsets.all(4),
                    decoration: BoxDecoration(color: AppColors.cardOf(context), shape: BoxShape.circle, boxShadow: AppColors.cardShadow(context)),
                    child: ClipOval(child: Image.asset('assets/brand/maker.jpg', width: 118, height: 118, fit: BoxFit.cover, cacheWidth: (118 * MediaQuery.devicePixelRatioOf(context)).round(), semanticLabel: t('صورة طارق صادق', 'Photo of Tarek Sadek'))),
                  ),
                ),
                const SizedBox(height: 12),
                StaggeredItem(child: Text(t('م. طارق صادق', 'Tarek Sadek'), style: TextStyle(fontSize: 24, height: 1.4, fontWeight: FontWeight.w800, color: AppColors.textPrimaryOf(context)))),
                StaggeredItem(child: Text(t('تصميم وتطوير سِدرة', 'Design and development of Sidra'), style: TextStyle(fontSize: 14, height: 1.5, color: AppColors.accentOf(context)))),
                const SizedBox(height: 26),
                StaggeredItem(
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 18),
                    child: Row(children: [
                      _round(_Art.mail, t('البريد', 'Email'), () => _open('mailto:${AboutPage.mail}?subject=Sidra%20Mobile', t('لا يوجد تطبيق بريد لفتحه', 'No email app installed'))),
                      _round(_Art.whatsapp, t('واتساب', 'WhatsApp'), () => _open('https://wa.me/${AboutPage.whatsapp}', '${t('رقم واتساب', 'WhatsApp number')}: \u2068${AboutPage.whatsappShown}\u2069')),
                      _round(_Art.globe, t('الموقع', 'Website'), () async {
                        if (!await _try(AboutPage.site)) await _open(AboutPage.siteFallback, noBrowser);
                      }),
                      _round(_Art.cup, t('الدعم', 'Support'), () => _open(AboutPage.paypal, noBrowser)),
                    ]),
                  ),
                ),
                const SizedBox(height: 46),
                const Padding(padding: EdgeInsets.symmetric(horizontal: 24), child: StaggeredItem(child: MakerSign())),
              ]),
            ),
          ]),
          PositionedDirectional(
            top: MediaQuery.paddingOf(context).top + 9,
            start: 12,
            child: DecoratedBox(decoration: const BoxDecoration(color: Color(0x66102433), shape: BoxShape.circle), child: HeaderButton.back(context)),
          ),
          PositionedDirectional(
            top: MediaQuery.paddingOf(context).top + 9,
            end: 12,
            child: const DecoratedBox(decoration: BoxDecoration(color: Color(0x66102433), shape: BoxShape.circle), child: ThemeButton()),
          ),
        ]),
      ),
    );
  }
}

/// The signs of this page: a thin line over a soft body, as in the Daleel app.
class _Art extends StatelessWidget {
  final String art;
  final double size;
  final Color color;
  const _Art(this.art, {required this.size, required this.color});

  static const _line = 'viewBox="0 0 24 24" fill="none" stroke="#fff" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"';
  static const whatsapp =
      '<svg viewBox="0 0 16 16"><path d="M13.601 2.326A7.85 7.85 0 0 0 7.994 0C3.627 0 .068 3.558.064 7.926c0 1.399.366 2.76 1.057 3.965L0 16l4.204-1.102a7.9 7.9 0 0 0 3.79.965h.004c4.368 0 7.926-3.558 7.93-7.93A7.9 7.9 0 0 0 13.6 2.326zM7.994 14.521a6.6 6.6 0 0 1-3.356-.92l-.24-.144-2.494.654.666-2.433-.156-.251a6.56 6.56 0 0 1-1.007-3.505c0-3.626 2.957-6.584 6.591-6.584a6.56 6.56 0 0 1 4.66 1.931 6.56 6.56 0 0 1 1.928 4.66c-.004 3.639-2.961 6.592-6.592 6.592m3.615-4.934c-.197-.099-1.17-.578-1.353-.646-.182-.065-.315-.099-.445.099-.133.197-.513.646-.627.775-.114.133-.232.148-.43.05-.197-.1-.836-.308-1.592-.985-.59-.525-.985-1.175-1.103-1.372-.114-.198-.011-.304.088-.403.087-.088.197-.232.296-.346.1-.114.133-.198.198-.33.065-.134.034-.248-.015-.347-.05-.099-.445-1.076-.612-1.47-.16-.389-.323-.335-.445-.34-.114-.007-.247-.007-.38-.007a.73.73 0 0 0-.529.247c-.182.198-.691.677-.691 1.654s.71 1.916.81 2.049c.098.133 1.394 2.132 3.383 2.992.47.205.84.326 1.129.418.475.152.904.129 1.246.08.38-.058 1.171-.48 1.338-.943.164-.464.164-.86.114-.943-.049-.084-.182-.133-.38-.232"/></svg>';
  static const mail =
      '<svg $_line><g stroke="none" fill="#fff" fill-opacity=".22"><rect x="3" y="5" width="18" height="14" rx="4"/></g><rect x="3" y="5" width="18" height="14" rx="4"/><path d="M7 9.4l3.5 2.7a2.45 2.45 0 0 0 3 0L17 9.4"/></svg>';
  static const globe =
      '<svg $_line><circle cx="12" cy="12" r="8.7" stroke="none" fill="#fff" fill-opacity=".22"/><circle cx="12" cy="12" r="8.7"/><path d="M3.6 12h16.8M12 3.3c2.5 2.4 3.8 5.3 3.8 8.7s-1.3 6.300-3.8 8.700c-2.500-2.400-3.800-5.300-3.800-8.700s1.300-6.300 3.800-8.700z"/></svg>';
  static const cup =
      '<svg $_line><g stroke="none" fill="#fff" fill-opacity=".22"><path d="M4 10h13v5.5A4.500 4.500 0 0 1 12.500 20h-4A4.500 4.500 0 0 1 4 15.500z"/></g><path d="M4 10h13v5.500a4.500 4.500 0 0 1-4.500 4.500h-4A4.500 4.500 0 0 1 4 15.500zM17 11.500h1.300a2.700 2.700 0 0 1 0 5.400H17M8.300 6.800c-.900-1 .900-1.900 0-3.100M12.700 6.800c-.900-1 .900-1.900 0-3.100"/></svg>';

  @override
  Widget build(BuildContext context) => SvgPicture.string(art, width: size, height: size, colorFilter: ColorFilter.mode(color, BlendMode.srcIn));
}

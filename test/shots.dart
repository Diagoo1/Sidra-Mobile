// Pictures of every page, for looking at them: flutter test test/shots.dart (SHOTS=folder, NIGHT=1, EN=1, TV=1 for the television's answers).
import 'dart:io';
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sidra_mobile/app/theme.dart';
import 'package:sidra_mobile/i18n.dart';
import 'package:sidra_mobile/look.dart';
import 'package:sidra_mobile/screens/about.dart';
import 'package:sidra_mobile/screens/addons.dart';
import 'package:sidra_mobile/screens/design.dart';
import 'package:sidra_mobile/screens/floating.dart';
import 'package:sidra_mobile/screens/home.dart';
import 'package:sidra_mobile/screens/home_config.dart';
import 'package:sidra_mobile/screens/install.dart';
import 'package:sidra_mobile/screens/library.dart';
import 'package:sidra_mobile/screens/maintenance.dart';
import 'package:sidra_mobile/screens/prayer.dart';
import 'package:sidra_mobile/screens/remote.dart';
import 'package:sidra_mobile/screens/saver.dart';
import 'package:sidra_mobile/screens/scenes.dart';
import 'package:sidra_mobile/screens/settings.dart';
import 'package:sidra_mobile/screens/studio/studio.dart';
import 'package:sidra_mobile/screens/tv_features.dart';
import 'package:sidra_mobile/screens/welcome.dart';
import 'package:sidra_mobile/widgets/common.dart';

import 'connected_pages_test.dart' show answer;

void main() {
  final env = Platform.environment, out = env['SHOTS']!, night = env['NIGHT'] == '1', only = env['ONLY']?.split(',');
  final ip = env['TV'] == '1' ? '10.0.2.15' : '';
  final pages = <String, Widget>{
    'welcome': const WelcomeScreen(),
    'home': Scaffold(body: HomeTab(ip: ip, online: ip.isEmpty ? null : true, go: (_) {})),
    'remote': Scaffold(body: RemotePage(ip: ip)),
    'library': Scaffold(body: LibraryTab(ip: ip)),
    'settings': Scaffold(body: SettingsTab(ip: ip)),
    'homecfg': HomeConfigPage(ip: ip),
    'design': DesignPage(ip: ip),
    'floating': FloatingPage(ip: ip),
    'scenes': ScenesPage(ip: ip),
    'saver': SaverPage(ip: ip),
    'prayer': PrayerPage(ip: ip),
    'studio': StudioPage(ip: ip),
    'tv': TvFeaturesPage(ip: ip),
    'addons': AddonsPage(ip: ip),
    'device': DevicePage(ip: ip),
    'access': AccessibilityPage(ip: ip),
    'install': InstallPage(ip: ip),
    'sendapp': SendAppPage(ip: ip),
    'about': const AboutPage(),
  };

  setUpAll(() async {
    SharedPreferences.setMockInitialValues({});
    await Look.load();
    english = env['EN'] == '1';
    for (final (family, files) in [
      ('SidraPro', ['Regular', 'Medium', 'SemiBold', 'Bold', 'ExtraBold'].map((w) => 'assets/fonts/SidraPro-$w.ttf')),
      ('MaterialIcons', ['D:/TV/tools/flutter/bin/cache/artifacts/material_fonts/MaterialIcons-Regular.otf']),
    ]) {
      final loader = FontLoader(family);
      for (final f in files) {
        loader.addFont(File(f).readAsBytes().then((b) => ByteData.sublistView(b)));
      }
      await loader.load();
    }
  });

  for (final page in pages.entries) {
    if (only != null && !only.contains(page.key)) continue;
    testWidgets(page.key, (t) async {
      debugDisableShadows = false;
      FlutterError.onError = (_) {};
      AppColors.isDark = night;
      t.view.physicalSize = const Size(1080, 2400);
      t.view.devicePixelRatio = 2.625;
      t.view.padding = const FakeViewPadding(top: 110, bottom: 50);
      addTearDown(t.view.reset);
      t.binding.defaultBinaryMessenger.setMockMethodCallHandler(const MethodChannel('sidra'), (c) async {
        final arg = '${(c.arguments as Map?)?['arg'] ?? ''}';
        return switch (c.method) {
          'get' => answer(arg.startsWith('extra:') ? 'extra_${arg.substring(6)}' : arg),
          'design' || 'layout' || 'apps' || 'stations' || 'homeLive' || 'sound' => answer(c.method),
          'savedTvs' || 'buttons' || 'discover' => '[]',
          'token' || 'version' || 'current' => '1',
          'cacheBytes' => 0,
          _ => null,
        };
      });
      final key = GlobalKey();
      await t.pumpWidget(RepaintBoundary(
        key: key,
        child: MaterialApp(
          debugShowCheckedModeBanner: false,
          theme: night ? AppTheme.dark : AppTheme.light,
          locale: Locale(english ? 'en' : 'ar'),
          supportedLocales: const [Locale('ar'), Locale('en')],
          localizationsDelegates: GlobalMaterialLocalizations.delegates,
          home: AppBackdrop(child: page.value),
        ),
      ));
      Future<void> settle(int n) async {
        for (var i = 0; i < n; i++) {
          await t.pump(const Duration(milliseconds: 200));
          await t.runAsync(() => Future<void>.delayed(const Duration(milliseconds: 12)));
        }
      }

      final shots = <ui.Image>[];
      Future<void> shoot() async => shots.add((await t.runAsync(() => (key.currentContext!.findRenderObject()! as RenderRepaintBoundary).toImage(pixelRatio: .98)))!);
      await settle(18);
      await shoot();
      final to = page.key == 'studio' ? null : find.byType(Scrollable).evaluate().isEmpty ? null : find.byType(Scrollable).first;
      for (final by in page.key == 'welcome' ? const [-90.0, -400.0] : const [-560.0, -640.0]) {
        if (to == null) break;
        await t.drag(to, Offset(0, by), warnIfMissed: false);
        await settle(8);
        await shoot();
      }
      await t.runAsync(() async {
        final r = ui.PictureRecorder(), c = Canvas(r);
        for (final (i, s) in shots.indexed) {
          c.drawImage(s, Offset(i * (s.width + 10.0), 0), Paint());
        }
        final all = await r.endRecording().toImage(shots.length * (shots.first.width + 10), shots.first.height);
        await File('$out/${page.key}${night ? '_night' : ''}.png').writeAsBytes((await all.toByteData(format: ui.ImageByteFormat.png))!.buffer.asUint8List());
      });
      await t.pumpWidget(const SizedBox());
      await t.pump(const Duration(seconds: 9));
      debugDisableShadows = true;
    });
  }
}

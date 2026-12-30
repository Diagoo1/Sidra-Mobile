import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sidra_mobile/app/theme.dart';
import 'package:sidra_mobile/look.dart';
import 'package:sidra_mobile/screens/addons.dart';
import 'package:sidra_mobile/screens/design.dart';
import 'package:sidra_mobile/screens/floating.dart';
import 'package:sidra_mobile/screens/home.dart';
import 'package:sidra_mobile/screens/home_config.dart';
import 'package:sidra_mobile/screens/library.dart';
import 'package:sidra_mobile/screens/maintenance.dart';
import 'package:sidra_mobile/screens/prayer.dart';
import 'package:sidra_mobile/screens/remote.dart';
import 'package:sidra_mobile/screens/saver.dart';
import 'package:sidra_mobile/screens/scenes.dart';
import 'package:sidra_mobile/screens/settings.dart';
import 'package:sidra_mobile/screens/studio/studio.dart';
import 'package:sidra_mobile/screens/tv_features.dart';

/// Every page fed with what a real television answered (test/tv/), so a value of an unexpected kind fails here.
String answer(String name) {
  final f = File('test/tv/$name.json');
  return f.existsSync() ? f.readAsStringSync() : '{"ok":true}';
}

void main() {
  const ip = '10.0.2.15';
  final pages = <String, Widget>{
    'home': Scaffold(body: HomeTab(ip: ip, online: true, go: (_) {})),
    'remote': const RemotePage(ip: ip),
    'library': const Scaffold(body: LibraryTab(ip: ip)),
    'settings': const Scaffold(body: SettingsTab(ip: ip)),
    'home config': const HomeConfigPage(ip: ip),
    'design': const DesignPage(ip: ip),
    'floating': const FloatingPage(ip: ip),
    'scenes': const ScenesPage(ip: ip),
    'saver': const SaverPage(ip: ip),
    'prayer': const PrayerPage(ip: ip),
    'studio': const StudioPage(ip: ip),
    'tv features': const TvFeaturesPage(ip: ip),
    'addons': const AddonsPage(ip: ip),
    'device': const DevicePage(ip: ip),
    'accessibility': const AccessibilityPage(ip: ip),
  };

  setUpAll(() async {
    SharedPreferences.setMockInitialValues({});
    await Look.load();
  });

  for (final page in pages.entries) {
    testWidgets('${page.key} with the television\'s own answers', (t) async {
      SharedPreferences.setMockInitialValues({});
      t.view.physicalSize = const Size(1080, 2400);
      t.view.devicePixelRatio = 2.625;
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
      final errors = <String>[];
      final old = FlutterError.onError;
      FlutterError.onError = (d) {
        if (!'${d.exception}'.contains('NetworkImage') && d.library != 'image resource service') errors.add('${d.exception}\n${d.stack.toString().split('\n').where((l) => l.contains('sidra_mobile')).take(3).join('\n')}');
      };
      await t.pumpWidget(MaterialApp(
        theme: AppTheme.light,
        locale: const Locale('ar'),
        supportedLocales: const [Locale('ar')],
        localizationsDelegates: GlobalMaterialLocalizations.delegates,
        home: page.value,
      ));
      for (var i = 0; i < 10; i++) {
        await t.pump(const Duration(milliseconds: 300));
      }
      for (var i = 0; i < 8 && find.byType(Scrollable).evaluate().isNotEmpty; i++) {
        await t.drag(find.byType(Scrollable).first, const Offset(0, -500), warnIfMissed: false);
        await t.pump(const Duration(milliseconds: 500));
      }
      await t.pumpWidget(const SizedBox());
      await t.pump(const Duration(seconds: 9));
      FlutterError.onError = old;
      expect(errors, isEmpty);
    });
  }
}

import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sidra_mobile/app/theme.dart';
import 'package:sidra_mobile/screens/addons.dart';
import 'package:sidra_mobile/screens/design.dart';
import 'package:sidra_mobile/screens/floating.dart';
import 'package:sidra_mobile/screens/home_config.dart';
import 'package:sidra_mobile/screens/library.dart';
import 'package:sidra_mobile/screens/maintenance.dart';
import 'package:sidra_mobile/screens/prayer.dart';
import 'package:sidra_mobile/screens/saver.dart';
import 'package:sidra_mobile/screens/scenes.dart';
import 'package:sidra_mobile/screens/tv_features.dart';

void main() {
  const pages = <String, Widget>{
    'home config': HomeConfigPage(ip: ''),
    'design': DesignPage(ip: ''),
    'floating': FloatingPage(ip: ''),
    'scenes': ScenesPage(ip: ''),
    'saver': SaverPage(ip: ''),
    'prayer': PrayerPage(ip: ''),
    'library': Scaffold(body: LibraryTab(ip: '')),
    'tv features': TvFeaturesPage(ip: ''),
    'addons': AddonsPage(ip: ''),
    'device': DevicePage(ip: ''),
    'accessibility': AccessibilityPage(ip: ''),
  };
  // the narrow phone the design asks for, with larger text
  for (final page in pages.entries) {
    testWidgets('${page.key} opens in preview without overflow', (t) async {
      SharedPreferences.setMockInitialValues({});
      t.view.physicalSize = const Size(320, 700);
      t.view.devicePixelRatio = 1;
      addTearDown(t.view.reset);
      await t.pumpWidget(MaterialApp(
        theme: AppTheme.light,
        locale: const Locale('ar'),
        supportedLocales: const [Locale('ar')],
        localizationsDelegates: GlobalMaterialLocalizations.delegates,
        builder: (c, child) => MediaQuery(data: MediaQuery.of(c).copyWith(textScaler: const TextScaler.linear(1.3)), child: child!),
        home: page.value,
      ));
      for (var i = 0; i < 8; i++) {
        await t.pump(const Duration(milliseconds: 300));
      }
      for (var i = 0; i < 6 && find.byType(Scrollable).evaluate().isNotEmpty; i++) {
        await t.drag(find.byType(Scrollable).first, const Offset(0, -500), warnIfMissed: false);
        await t.pump(const Duration(milliseconds: 500));
      }
    });
  }
}

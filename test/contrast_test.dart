import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:sidra_mobile/app/theme.dart';

double _ratio(a, b) {
  final x = a.computeLuminance() + .05, y = b.computeLuminance() + .05;
  return x > y ? x / y : y / x;
}

void main() {
  test('words on buttons stay readable in all six palettes', () {
    for (final p in AppBrandPalette.all) {
      AppColors.setPaletteById(p.id);
      AppColors.isDark = false;
      expect(_ratio(const Color(0xFFFFFFFF), AppColors.mainButton), greaterThan(4.5), reason: p.id);
      expect(_ratio(AppColors.scaffoldBg, AppColors.mainButton), greaterThan(3), reason: '${p.id}: the button stands out from the page');
      for (final dark in [false, true]) {
        AppColors.isDark = dark;
        expect(_ratio(AppColors.onAction, AppColors.action), greaterThan(4.5), reason: '${p.id} dark=$dark');
      }
    }
  });
}

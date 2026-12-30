import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sidra_mobile/i18n.dart';
import 'package:sidra_mobile/screens/studio/layout.dart';
import 'package:sidra_mobile/screens/studio/preview.dart';
import 'package:sidra_mobile/screens/studio/studio.dart';

void main() {
  test('dock sizes follow the television', () {
    expect(dockSizes('m', 0).sublist(0, 4), [5, 203, 114, 150]);
    expect(dockSizes('m', 12).sublist(0, 4), [12, 79, 44, 80]);
    expect(dockSizes('s', 4).sublist(0, 4), [4, 170, 96, 132]);
    expect(designEdge(true, 'l'), 457);
    expect(designEdge(false, 'l'), 632);
    expect(placeX(false, 48, 747), 485);
  });

  test('studio grid encodes, reads and keeps its limits', () {
    final g = StudioGrid.defaults();
    expect(g.encode(), '1|21120231|');
    expect(StudioGrid.read(g.encode()).encode(), g.encode());
    expect(StudioGrid.read('nonsense').encode(), g.encode());
    expect(StudioGrid.read('1|23|').encode(), g.encode()); // wider than allowed
    // a full row takes a slot from a neighbour
    expect(g.resize(2, 1), isTrue);
    expect([g.span[2], g.span[1], g.used(g.first)], [2, 1, 6]);
    expect(g.move(3, 0, 1), isTrue);
    expect(g.two, isTrue);
    expect(g.move(3, 0, -1), isTrue);
    expect(g.two, isFalse);
    expect(StudioGrid.read('1|01|;free').encode(), '1|01|');
  });

  testWidgets('the editor opens in preview mode, upright and sideways, on every tab', (t) async {
    SharedPreferences.setMockInitialValues({});
    addTearDown(t.view.reset);
    t.view.devicePixelRatio = 1;
    for (final size in const [Size(360, 740), Size(800, 360)]) {
      t.view.physicalSize = size;
      await t.pumpWidget(MaterialApp(key: ValueKey(size), home: const Directionality(textDirection: TextDirection.rtl, child: StudioPage(ip: ''))));
      await t.pumpAndSettle();
      for (final tab in ['العناصر', 'الخلفية', 'الساعة', 'التطبيقات', 'المظهر', 'الكروت']) {
        await t.ensureVisible(find.text(tab));
        await t.tap(find.text(tab));
        await t.pumpAndSettle();
      }
      await t.tap(find.text('استوديو مخصص'));
      await t.pumpAndSettle();
      expect(find.text('مسودة غير محفوظة'), findsOneWidget);
      await t.tap(find.byTooltip('تراجع'));
      await t.pumpAndSettle();
      expect(find.text('وضع المعاينة'), findsOneWidget);
      expect(t.takeException(), isNull);
    }
  });

  testWidgets('English reads left to right with no Arabic left in the controls', (t) async {
    SharedPreferences.setMockInitialValues({});
    english = true;
    addTearDown(() => english = false);
    addTearDown(t.view.reset);
    t.view.devicePixelRatio = 1;
    t.view.physicalSize = const Size(360, 740);
    await t.pumpWidget(const MaterialApp(home: StudioPage(ip: '')));
    await t.pumpAndSettle();
    final arabic = find.textContaining(RegExp('[\u0621-\u064A]'));
    for (final tab in ['Elements', 'Backdrop', 'Clock', 'Apps', 'Look', 'Cards']) {
      await t.ensureVisible(find.text(tab));
      await t.tap(find.text(tab));
      await t.pumpAndSettle();
      expect(arabic, findsNothing);
    }
    await t.tap(find.text('Custom Grid'));
    await t.pumpAndSettle();
    expect(arabic, findsNothing);
    await t.pumpWidget(const MaterialApp(home: Center(child: TvPreview(ip: ''))));
    expect(t.takeException(), isNull);
  });
}

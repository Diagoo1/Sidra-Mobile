import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:sidra_mobile/screens/library.dart';

void main() {
  testWidgets('the reading card adds up each span and tells a bar its number', (t) async {
    final days = [for (var i = 0; i < 30; i++) [i == 0 ? 100 : i >= 28 ? 10 : 0, i == 29 ? 4 : 0]];
    await t.pumpWidget(MaterialApp(
      home: Scaffold(
        body: SingleChildScrollView(
          child: ReadingStats({
            'today': '2027-01-01',
            'hour': 9,
            'streak': 2,
            'hours': [for (var i = 0; i < 24; i++) [i == 9 ? 10 : 0, 0]],
            'days': days,
          }),
        ),
      ),
    ));
    expect(find.text('10'), findsOneWidget); // today
    expect(find.text('20'), findsOneWidget); // the week
    expect(find.text('120'), findsOneWidget); // the month
    await t.tap(find.bySemanticsLabel(RegExp(r'1/1: ')));
    await t.pump();
    expect(find.textContaining(RegExp(r'1/1 · .* 10 · .* 4')), findsOneWidget);
    await t.tap(find.text('الشهر'));
    await t.pumpAndSettle();
    expect(find.bySemanticsLabel(RegExp(r': ')), findsNWidgets(30));
    expect(t.takeException(), isNull);
  });
}

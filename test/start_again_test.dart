import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:sidra_mobile/app/transitions.dart';

void main() {
  testWidgets('the old page stays under the way in, then goes for good', (t) async {
    final nav = GlobalKey<NavigatorState>();
    await t.pumpWidget(MaterialApp(navigatorKey: nav, home: const Text('old')));
    nav.currentState!.push(AppPageRoute<void>(page: const Text('between')));
    await t.pumpAndSettle();
    startAgainAt(t.element(find.text('between')), WavePageRoute<void>(page: const Text('new')));
    await t.pump();
    await t.pump(const Duration(milliseconds: 300));
    expect(find.text('between'), findsOneWidget);
    expect(find.text('new'), findsOneWidget);
    await t.pumpAndSettle();
    expect(nav.currentState!.canPop(), isFalse);
    expect(find.text('old', skipOffstage: false), findsNothing);
  });
}

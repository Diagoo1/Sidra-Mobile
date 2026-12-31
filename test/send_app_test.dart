import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sidra_mobile/app/theme.dart';
import 'package:sidra_mobile/screens/install.dart';

void main() {
  testWidgets('the app goes by the way that was picked, and a refusal is said', (t) async {
    SharedPreferences.setMockInitialValues({});
    final ways = <String>[];
    t.binding.defaultBinaryMessenger.setMockMethodCallHandler(const MethodChannel('sidra'), (c) async {
      if (c.method == 'pickApp') return '{"ok":true,"name":"VLC","version":"3.6","size":2097152}';
      if (c.method != 'sendApp') return null;
      ways.add(c.arguments['arg'] as String);
      return '{"ok":false,"why":"declined","problem":"not approved"}';
    });
    await t.pumpWidget(MaterialApp(theme: AppTheme.light, home: const SendAppPage(ip: '192.168.1.5')));
    await t.pumpAndSettle();
    final send = find.byIcon(Icons.send_rounded);
    await t.ensureVisible(send);
    await t.tap(send);
    expect(ways, isEmpty, reason: 'nothing is chosen yet');

    await t.ensureVisible(find.byIcon(Icons.folder_open_rounded));
    await t.tap(find.byIcon(Icons.folder_open_rounded));
    await t.pumpAndSettle();
    expect(find.text('VLC'), findsOneWidget);
    for (final way in [null, Icons.bolt_rounded]) {
      if (way != null) {
        await t.ensureVisible(find.byIcon(way));
        await t.tap(find.byIcon(way));
        await t.pumpAndSettle();
      }
      await t.ensureVisible(send);
      await t.tap(send);
      await t.pumpAndSettle();
    }
    expect(ways, ['ask', 'direct']);
    expect(find.text('not approved'), findsOneWidget);
    expect(find.text('VLC'), findsOneWidget, reason: 'the file stays for another try');
  });
}

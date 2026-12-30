import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:sidra_mobile/app/theme.dart';
import 'package:sidra_mobile/screens/remote_sheets.dart';
import 'package:sidra_mobile/widgets/live_dot.dart';
import 'package:sidra_mobile/widgets/motion_60fps/morphing_otp_pill.dart';

void main() {
  testWidgets('the frame lies exactly on the box to be written', (t) async {
    await t.pumpWidget(MaterialApp(theme: AppTheme.light, home: Scaffold(body: Center(child: MorphingOtpPill(check: (_) async => null)))));
    await t.pump(const Duration(milliseconds: 500));
    await t.pump(const Duration(milliseconds: 600));
    for (var n = 0; n < 4; n++) {
      if (n > 0) await t.enterText(find.byType(TextField), '298'.substring(0, n));
      await t.pump();
      await t.pump(const Duration(milliseconds: 500));
      final frame = t.getRect(find.byKey(const ValueKey('otp-frame')));
      final box = t.getRect(find.ancestor(of: find.text('•').first, matching: find.byType(AnimatedContainer)).first);
      expect((frame.left - box.left).abs() + (frame.right - box.right).abs(), lessThan(1), reason: 'box $n: $frame on $box');
    }
  });

  testWidgets('a sheet with few words is as wide as the screen', (t) async {
    await t.pumpWidget(MaterialApp(home: Builder(builder: (c) => TextButton(onPressed: () => showRadioSheet(c, ''), child: const Text('open')))));
    await t.tap(find.text('open'));
    await t.pumpAndSettle();
    expect(t.getSize(find.byType(BottomSheet)).width, greaterThanOrEqualTo(640));
  });

  testWidgets('the live dot comes to rest while it is on', (t) async {
    await t.pumpWidget(const MaterialApp(home: LiveDot(on: true)));
    expect(t.hasRunningAnimations, isTrue);
    await t.pump();
    await t.pump(const Duration(seconds: 6));
    await t.pump();
    expect(t.hasRunningAnimations, isFalse);
  });
}

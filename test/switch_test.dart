import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sidra_mobile/look.dart';
import 'package:sidra_mobile/screens/shell.dart';
import 'package:sidra_mobile/widgets/bottom_nav.dart';
import 'package:sidra_mobile/widgets/motion_60fps/gooey_toggle_switch.dart';

void main() {
  testWidgets('a refused switch goes back', (t) async {
    late StateSetter redraw;
    await t.pumpWidget(MaterialApp(
      home: StatefulBuilder(builder: (_, set) {
        redraw = set;
        return Center(child: GooeyToggleSwitch(value: false, onChanged: (_) => redraw(() {})));
      }),
    ));
    await t.tap(find.byType(GooeyToggleSwitch));
    await t.pumpAndSettle();
    final dynamic state = t.state(find.byType(GooeyToggleSwitch));
    expect(state.place as double, closeTo(0, .01));
  });

  testWidgets('the bar steps aside while reading down and comes back', (t) async {
    SharedPreferences.setMockInitialValues({'asked_old': true});
    await Look.load();
    t.binding.defaultBinaryMessenger.setMockMethodCallHandler(const MethodChannel('sidra'), (c) async => c.method == 'version' ? '1' : null);
    t.view.physicalSize = const Size(400, 800);
    t.view.devicePixelRatio = 1;
    addTearDown(t.view.reset);
    await t.pumpWidget(const MaterialApp(home: Shell(ip: '')));
    await t.pump(const Duration(milliseconds: 600));
    final slide = find.ancestor(of: find.byType(AppBottomNav), matching: find.byType(AnimatedSlide)).last;
    await t.dragFrom(const Offset(200, 500), const Offset(0, -200));
    await t.pump();
    expect(t.widget<AnimatedSlide>(slide).offset.dy, greaterThan(1));
    await t.dragFrom(const Offset(200, 300), const Offset(0, 60));
    await t.pump();
    expect(t.widget<AnimatedSlide>(slide).offset.dy, 0);
    await t.pumpWidget(const SizedBox());
    await t.pump(const Duration(seconds: 9));
  });
}

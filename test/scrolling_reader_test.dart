import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:sidra_mobile/screens/library.dart';

void main() {
  testWidgets('the scrolling card asks for what is pressed, and stops at the ends', (t) async {
    final sent = <Map<String, dynamic>>[];
    Future<void> show(String state, int speed) => t.pumpWidget(MaterialApp(
          home: Scaffold(
            body: ScrollingReader({'state': state, 'speed': speed, 'speeds': 9, 'size': 2, 'sizes': 6}, (body, [ok]) async {
              sent.add(body);
              return true;
            }),
          ),
        ));
    await show('off', 8);
    await t.tap(find.byIcon(Icons.keyboard_double_arrow_down_rounded));
    await t.tap(find.byIcon(Icons.graphic_eq_rounded));
    await t.tap(find.byIcon(Icons.add_rounded).first, warnIfMissed: false); // already the fastest
    await t.tap(find.byIcon(Icons.remove_rounded).last);
    await show('listen', 0);
    await t.tap(find.byIcon(Icons.stop_rounded));
    expect(sent, [
      {'reader': 'run'},
      {'reader': 'listen'},
      {'reader_size': 1},
      {'reader': 'stop'},
    ]);
  });
}

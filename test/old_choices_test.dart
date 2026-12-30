import 'package:flutter/services.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sidra_mobile/i18n.dart';
import 'package:sidra_mobile/look.dart';

void main() {
  test('the update from the Java edition keeps the language and the touch', () async {
    TestWidgetsFlutterBinding.ensureInitialized();
    SharedPreferences.setMockInitialValues({});
    TestDefaultBinaryMessengerBinding.instance.defaultBinaryMessenger
        .setMockMethodCallHandler(const MethodChannel('sidra'), (c) async => c.method == 'oldLook' ? '{"english":true,"haptics":false}' : null);
    await Look.load();
    expect((english, Look.it.haptics, Look.it.reduceMotion), (true, false, false));
  });
}

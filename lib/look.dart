import 'dart:convert';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'app/theme.dart';
import 'i18n.dart';

/// How the person wants the app: palette, day or night, language, touch and motion. Kept on the phone.
class Look extends ChangeNotifier {
  Look._(this._store)
      : dark = _store.getBool('dark') ?? false,
        haptics = _store.getBool('haptics') ?? true,
        reduceMotion = _store.getBool('reduce_motion') ?? false,
        blur = _store.getBool('blur') ?? false {
    english = _store.getBool('english') ?? false;
    AppColors.setPaletteById(_store.getString('palette') ?? 'sidra');
    _feel();
    _speak();
  }

  static late final Look it;
  static Future<void> load() async {
    final store = await SharedPreferences.getInstance();
    // the first start after the update from the Java edition: its choices stay
    if (!store.containsKey('asked_old')) {
      try {
        final old = jsonDecode(await const MethodChannel('sidra').invokeMethod<String>('oldLook').timeout(const Duration(seconds: 1)) ?? '{}') as Map;
        for (final MapEntry(:key, :value) in old.entries) {
          if (value is bool && !store.containsKey('$key')) await store.setBool('$key', value);
        }
        await store.setBool('asked_old', true);
      } catch (_) {} // not told in time: asked again at the next start
    }
    it = Look._(store);
  }

  final SharedPreferences _store;
  bool dark, haptics, reduceMotion, blur;

  /// The vibration is switched off where Android plays it, so every button obeys without asking.
  void _feel() => const MethodChannel('sidra').invokeMethod('haptics', {'arg': '$haptics'}).catchError((_) => null);

  /// The engine writes its own failure sentences, so it must know the language too.
  void _speak() => const MethodChannel('sidra').invokeMethod('lang', {'arg': english ? 'en' : 'ar'}).catchError((_) => null);

  void set({bool? dark, String? palette, bool? english_, bool? haptics, bool? reduceMotion, bool? blur}) {
    if (dark != null) _store.setBool('dark', this.dark = dark);
    if (english_ != null) {
      _store.setBool('english', english = english_);
      _speak();
    }
    if (haptics != null) {
      _store.setBool('haptics', this.haptics = haptics);
      _feel();
    }
    if (reduceMotion != null) _store.setBool('reduce_motion', this.reduceMotion = reduceMotion);
    if (blur != null) _store.setBool('blur', this.blur = blur);
    if (palette != null) {
      _store.setString('palette', palette);
      AppColors.setPaletteById(palette);
    }
    notifyListeners();
  }
}

import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:flutter/services.dart';

/// What the television answered. `ok` says it did it; `problem` is the sentence
/// to show when it did not (null when all is well).
typedef Json = Map<String, dynamic>;

/// The phone app's own Java engine, reached from Flutter.
abstract final class Engine {
  static const _ch = MethodChannel('sidra');

  static Future<Json> _json(String method, String ip, [String arg = '', String? domain]) async {
    final s = await _ch.invokeMethod<String>(method, {'ip': ip, 'arg': arg, 'domain': domain});
    return s == null ? <String, dynamic>{} : jsonDecode(s) as Json;
  }

  static Future<List<dynamic>> _list(String method, [String ip = '']) async =>
      jsonDecode(await _ch.invokeMethod<String>(method, {'ip': ip}) ?? '[]') as List;

  /// The chosen screen's address, as last read or set.
  static String ip = '';
  static Future<String> current() async => ip = await _ch.invokeMethod<String>('current') ?? '';
  static Future<void> use(String ip) => _ch.invokeMethod('use', {'arg': Engine.ip = ip});

  static Future<List<({String ip, String name})>> discover() async =>
      [for (final e in await _list('discover')) (ip: e['ip'] as String, name: e['name'] as String)];
  static Future<List<({String ip, String name})>> savedTvs() async =>
      [for (final e in await _list('savedTvs')) (ip: e['ip'] as String, name: e['name'] as String)];
  static Future<void> renameTv(String ip, String name) => _ch.invokeMethod('renameTv', {'ip': ip, 'arg': name});
  static Future<void> removeTv(String ip) => _ch.invokeMethod('removeTv', {'ip': ip});

  /// The plain verbs: pair(code), probe, key(left|right|up|down|ok|back|home|menu),
  /// vol(up|down|mute), sound, apps, launch(pkg), stations, radio(index), stop,
  /// send(text), homeLive.
  static Future<Json> ask(String method, String ip, [String arg = '']) => _json(method, ip, arg);

  /// The television's control pages, as `TvApiClient.controlGet/controlPost`.
  static Future<Json> get(String ip, String domain) => _json('get', ip, domain);
  static Future<Json> post(String ip, String domain, Json body) => _json('post', ip, jsonEncode(body), domain);
  static Future<Json> control(String ip, String domain, String action) => post(ip, domain, {'action': action});

  static Future<Json> design(String ip, [Json? body]) => _json('design', ip, body == null ? '' : jsonEncode(body));
  static Future<Json> layout(String ip, [Json? body]) => _json('layout', ip, body == null ? '' : jsonEncode(body));
  static Future<Json> message(String ip, {required String name, required int seconds, required String text}) =>
      _json('message', ip, jsonEncode({'n': name, 'd': seconds, 'm': text}));

  /// Opens the phone's picker; an empty map when the person backed out.
  static Future<Json> pickPhoto(String ip) => _json('pickPhoto', ip);
  /// {ok, name, version, size} of the APK chosen on the phone, kept until it is sent.
  static Future<Json> pickApp() => _json('pickApp', '');

  /// [direct]: over debugging, without asking. Otherwise Sidra on the television takes it and Android asks there.
  static Future<Json> sendApp(String ip, {required bool direct}) {
    progress.value = (percent: 0, text: '');
    _listen();
    return _json('sendApp', ip, direct ? 'direct' : 'ask');
  }

  static Future<Json> saveBackup(String ip) => _json('saveBackup', ip);
  static Future<Json> restoreBackup(String ip) => _json('restoreBackup', ip);

  /// An image the television serves, e.g. image(ip, 'appicon?pkg=x'), 'backdrop',
  /// 'mushaf_preview?style=print', 'photo_thumb?name=x', 'scene_thumb?id=x'.
  static Future<String> image(String ip, String path) async {
    final token = await _ch.invokeMethod<String>('token', {'ip': ip}) ?? '';
    return 'http://$ip:8765/api/$path${path.contains('?') ? '&' : '?'}t=${Uri.encodeComponent(token)}';
  }

  /// How far the install has come, while [install] runs.
  static final progress = ValueNotifier<({int percent, String text})>((percent: 0, text: ''));

  /// {ok, message, detail}. ok with detail 'home' means installed but the home key needs a look.
  static Future<Json> install(String ip) {
    progress.value = (percent: 0, text: '');
    _listen();
    return _json('install', ip);
  }

  /// 'ok' when the phone took over, 'permission' when it must be allowed first, else what went wrong.
  static Future<String> update(String url, String digest) async {
    progress.value = (percent: 0, text: '');
    _listen();
    return await _ch.invokeMethod<String>('update', {'arg': url, 'digest': digest}) ?? '';
  }

  /// {phone, android, network, crash} for a problem report.
  static Future<Json> deviceInfo() => _json('deviceInfo', '');
  static Future<int> cacheBytes() async => await _ch.invokeMethod<int>('cacheBytes') ?? 0;
  static Future<void> clearCache() => _ch.invokeMethod('clearCache');

  static void _listen() => _ch.setMethodCallHandler((c) async {
        if (c.method == 'progress') progress.value = (percent: c.arguments['percent'] as int, text: c.arguments['text'] as String);
      });

  static Future<void> cancelInstall() => _ch.invokeMethod('cancelInstall');
  static Future<Json> repairHome(String ip) => _json('repairHome', ip);

  static Future<void> open(String url) => _ch.invokeMethod('open', {'arg': url});
  static Future<String> version() async => await _ch.invokeMethod<String>('version') ?? '';

  static Future<List<Shortcut>> buttons(String ip) async => [for (final e in await _list('buttons', ip)) Shortcut.from(e)];
  static Future<void> saveButtons(String ip, List<Shortcut> list) =>
      _ch.invokeMethod('saveButtons', {'ip': ip, 'arg': jsonEncode([for (final b in list) b.toJson()])});
}

/// One of the person's own keys under the remote, kept by the same store as the phone app's.
class Shortcut {
  final String id, label, kind, target, icon;
  const Shortcut(this.id, this.label, this.kind, this.target, [this.icon = 'squares_four']);
  Shortcut.from(dynamic j) : this(j['id'] ?? '', j['labelAr'] ?? '', j['kind'] ?? 'sidra', j['target'] ?? '', j['icon'] ?? '');
  Map<String, String> toJson() => {'id': id, 'labelAr': label, 'labelEn': label, 'kind': kind, 'target': target, 'icon': icon};
}

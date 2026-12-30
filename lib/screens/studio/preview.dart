/// The television's screen as it is now, read-only; and what it shares with the editor.
library;

import 'dart:async';
import 'dart:ui' as ui;

import 'package:flutter/material.dart';

import '../../bridge.dart';
import '../../i18n.dart';
import 'canvas.dart';
import 'layout.dart';

/// Bumped after a layout is applied, so previews read the television again.
final tvDesignChanged = ValueNotifier<int>(0);

/// The keys of /api/design this editor owns, with the television's defaults.
const designDefaults = {
  'show_prayer': '1', 'show_verse': '1', 'show_adhkar': '1', 'show_weather': '1', 'show_device': '1',
  'show_clock': '1', 'show_date': '1', 'show_greeting': '1', 'show_dock': '1',
  'show_banner': '0', 'show_quick': '0', 'show_recent': '0', 'glass_blur': '1',
  'theme': 'gold', 'tiles': 'm', 'dock_count': '0', 'home_clock': 'digital', 'home_clock_size': '100',
  'cards_order': '0', 'depth_cards': 'prayer,verse', //
  'depth_home_size': '100', 'depth_home_dx': '0', 'depth_home_dy': '0',
};
const _numbers = ['dock_count', 'home_clock_size', 'cards_order', 'depth_home_size', 'depth_home_dx', 'depth_home_dy'];

/// Everything undo and the draft remember: the design values plus
/// `_depth`, `_custom` and `_grid`.
Map<String, String> freshDesign() => {...designDefaults, '_depth': '0', '_custom': '0', '_grid': StudioGrid.defaults().encode()};

void takeValues(Map<String, String> v, Map from, Iterable<String> keys) {
  for (final k in keys) {
    final value = from[k];
    if (value == null) continue;
    if (_numbers.contains(k)) {
      final n = int.tryParse('$value');
      if (n != null) v[k] = '$n';
    } else if (designDefaults[k] == '0' || designDefaults[k] == '1') {
      v[k] = (designDefaults[k] == '1' ? '$value' != '0' : '$value' == '1') ? '1' : '0';
    } else {
      v[k] = '$value';
    }
  }
}

void takeScene(Map<String, String> v, Map from) {
  final depth = '${from['depth_home'] ?? ''}'.isNotEmpty;
  v['_depth'] = depth ? '1' : '0';
  final grid = '${from[depth ? 'studio_depth' : 'studio_home'] ?? ''}';
  v['_custom'] = grid.isEmpty ? '0' : '1';
  if (grid.isNotEmpty) v['_grid'] = StudioGrid.read(grid).encode();
}

/// Lays a /api/home_live reply over what is already shown.
void mergeLive(Map<String, dynamic> into, Json live) {
  for (final e in live.entries) {
    if (e.value == null) continue;
    switch (e.key) {
      case 'verse_text' || 'verse_ref' || 'adhkar_text' || 'adhkar_source':
        if ('${e.value}'.isNotEmpty) into[e.key] = e.value;
      case 'prayers':
        if (e.value is List && (e.value as List).length >= 5) into[e.key] = (e.value as List).take(5).toList();
      case 'dock_apps':
        if (e.value is List && (e.value as List).isNotEmpty) into[e.key] = e.value;
      case 'weather':
        if (e.value is Map) into[e.key] = {...into['weather'] as Map, ...e.value as Map};
      default:
        into[e.key] = e.value;
    }
  }
  for (final (key, a, b) in [('date_ar', 'gregorian', 'hijri'), ('date_en', 'gregorian_en', 'hijri_en')]) {
    final parts = ['${live[a] ?? ''}', '${live[b] ?? ''}'].where((s) => s.isNotEmpty);
    if (parts.isNotEmpty) into[key] = parts.join(' – ');
  }
}

/// The backdrop and the dock icons, fetched from the television.
class TvPictures {
  final VoidCallback changed;
  TvPictures(this.changed);

  ui.Image? backdrop;
  final icons = <String, ui.Image>{};
  final tints = <String, Color>{};
  bool _gone = false;

  void dispose() {
    _gone = true;
    backdrop?.dispose();
    for (final i in icons.values) {
      i.dispose();
    }
  }

  Future<ui.Image?> _fetch(String ip, String path) async {
    final url = await Engine.image(ip, path);
    if (_gone) return null;
    final done = Completer<ui.Image?>();
    final stream = NetworkImage(url).resolve(ImageConfiguration.empty);
    late final ImageStreamListener listener;
    listener = ImageStreamListener((info, _) {
      if (!done.isCompleted) done.complete(info.image.clone());
      info.dispose();
      stream.removeListener(listener);
    }, onError: (_, _) {
      if (!done.isCompleted) done.complete(null);
      stream.removeListener(listener);
    });
    stream.addListener(listener);
    return done.future;
  }

  Future<void> loadBackdrop(String ip) async {
    final image = await _fetch(ip, 'backdrop');
    if (_gone || image == null) return image?.dispose();
    backdrop?.dispose();
    backdrop = image;
    changed();
  }

  Future<void> loadIcons(String ip, Map<String, dynamic> live) async {
    for (final app in (live['dock_apps'] as List).cast<Map>()) {
      final pkg = '${app['pkg'] ?? ''}';
      if (pkg.isEmpty || isAddonsTile(app) || icons.containsKey(pkg)) continue;
      final image = await _fetch(ip, 'appicon?pkg=${Uri.encodeComponent(pkg)}');
      if (_gone) return image?.dispose();
      if (image == null) continue;
      final tint = await _tint(image);
      if (_gone) return image.dispose();
      icons[pkg] = image;
      tints[pkg] = tint;
      changed();
    }
  }

  /// The icon's dominant muted colour, for the glass tile behind it.
  static Future<Color> _tint(ui.Image image) async {
    final data = await image.toByteData(format: ui.ImageByteFormat.rawStraightRgba);
    if (data == null) return const Color(0x99424652);
    final w = image.width, h = image.height;
    final stepX = (w ~/ 8).clamp(1, w), stepY = (h ~/ 8).clamp(1, h);
    var r = 0, g = 0, b = 0, n = 0;
    for (var y = stepY ~/ 2; y < h; y += stepY) {
      for (var x = stepX ~/ 2; x < w; x += stepX) {
        final at = (y * w + x) * 4;
        final pr = data.getUint8(at), pg = data.getUint8(at + 1), pb = data.getUint8(at + 2);
        if (data.getUint8(at + 3) < 140) continue;
        final spread = [pr, pg, pb].reduce((a, c) => a > c ? a : c) - [pr, pg, pb].reduce((a, c) => a < c ? a : c);
        final weight = spread > 28 ? 3 : 1;
        r += pr * weight;
        g += pg * weight;
        b += pb * weight;
        n += weight;
      }
    }
    if (n == 0) return const Color(0x994A545E);
    int channel(int sum) => (sum ~/ n * .72).toInt().clamp(38, 180);
    return Color.fromARGB(0xA6, channel(r), channel(g), channel(b));
  }
}

/// The home screen of the television at `ip` (16:9, no touches of its own); '' draws the sample screen.
class TvPreview extends StatefulWidget {
  final String ip;
  const TvPreview({super.key, required this.ip});
  @override
  State<TvPreview> createState() => _TvPreviewState();
}

class _TvPreviewState extends State<TvPreview> {
  var _v = freshDesign();
  var _live = defaultLive();
  bool _tvAr = true;
  late TvPictures _pictures;

  @override
  void initState() {
    super.initState();
    _pictures = TvPictures(_redraw);
    tvDesignChanged.addListener(_load);
    _load();
  }

  @override
  void didUpdateWidget(TvPreview old) {
    super.didUpdateWidget(old);
    if (old.ip == widget.ip) return;
    _pictures.dispose();
    _pictures = TvPictures(_redraw);
    _v = freshDesign();
    _live = defaultLive();
    _tvAr = true;
    _load();
  }

  @override
  void dispose() {
    tvDesignChanged.removeListener(_load);
    _pictures.dispose();
    super.dispose();
  }

  void _redraw() {
    if (mounted) setState(() {});
  }

  Future<void> _load() async {
    final ip = widget.ip, pictures = _pictures;
    if (ip.isEmpty) return;
    pictures.loadBackdrop(ip);
    final answers = await Future.wait([Engine.ask('homeLive', ip), Engine.design(ip)]);
    if (!mounted || ip != widget.ip) return;
    final live = answers[0], design = answers[1];
    setState(() {
      if (live['ok'] == true) {
        mergeLive(_live, live);
        takeValues(_v, live, designDefaults.keys);
        takeScene(_v, live);
        if (live['tv_ar'] is bool) _tvAr = live['tv_ar'] as bool;
      }
      final values = design['values'];
      if (values is Map) {
        takeValues(_v, values, designDefaults.keys);
        takeScene(_v, values);
        if (design['ar'] is bool) _tvAr = design['ar'] as bool;
      }
    });
    await pictures.loadIcons(ip, _live);
  }

  @override
  Widget build(BuildContext context) => Semantics(
        image: true,
        label: t('معاينة حية لشاشة تلفزيون سِدرة', 'Live SIDRA TV screen preview'),
        child: AspectRatio(
          aspectRatio: 16 / 9,
          child: ClipRRect(
            borderRadius: BorderRadius.circular(14),
            child: CustomPaint(
              size: Size.infinite,
              painter: TvPainter(
                TvScene(
                  d: _v,
                  live: _live,
                  grid: StudioGrid.read(_v['_grid']!),
                  backdrop: _pictures.backdrop,
                  icons: _pictures.icons,
                  tints: _pictures.tints,
                  ar: widget.ip.isEmpty ? !english : _tvAr,
                  depth: _v['_depth'] == '1',
                  custom: _v['_custom'] == '1',
                  guides: false,
                  selected: -1,
                  dragX: null,
                ),
                [],
              ),
            ),
          ),
        ),
      );
}

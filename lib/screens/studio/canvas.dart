/// The 16:9 picture of the television screen, ported from TvSceneCanvasView.java.
/// Its colours are the television's own, not the phone's theme.
library;

import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/material.dart';

import '../../app/theme.dart';
import 'layout.dart';

const _text = Color(0xFFF5F1E8), _sub = Color(0xB3F5F1E8), _white = Colors.white;

/// {gold, soft} of the TV's accent themes.
const tvTones = {
  'gold': (Color(0xFFD9B25F), Color(0xFFD9CDA8)),
  'silver': (Color(0xFFC3D1EA), Color(0xFFD3DBEA)),
  'emerald': (Color(0xFF7DD3AE), Color(0xFFBCDDCE)),
  'rose': (Color(0xFFE9AF9F), Color(0xFFE8CEC6)),
};

const _studioIcons = [
  Icons.mosque_rounded, Icons.menu_book_rounded, Icons.wb_sunny_rounded, Icons.auto_awesome_rounded, Icons.schedule_rounded,
  Icons.image_rounded, Icons.sensors_rounded, Icons.play_arrow_rounded, Icons.calendar_month_rounded, Icons.storage_rounded, Icons.timer_rounded //
];

/// What the television shows until it says otherwise; keys are those of /api/home_live.
Map<String, dynamic> defaultLive() => {
      'clock': '٩:٤٣', 'clock_en': '9:43', 'clock_ampm': 'ص', 'clock_ampm_en': 'AM',
      'greeting': 'صباح الخير', 'greeting_en': 'Good Morning',
      'date_ar': 'السبت، ١٩ ديسمبر – ١٠ رجب ١٤٤٨ هـ', 'date_en': 'Sat, 19 Dec – 10 Rajab 1448 AH',
      'next_prayer_rem_ar': 'الظهر بعد ٢ س و ٣٦ د', 'next_prayer_rem_en': 'Dhuhr in 2h 36m',
      'reading_label': '', 'next_prayer_slot': 1, 'mushaf_page': 1,
      'verse_text': '﴿وَلِرَبِّكَ فَاصْبِرْ﴾', 'verse_ref': 'سورة المدثر · ٧',
      'adhkar_period_ar': 'أذكار الصباح', 'adhkar_period_en': 'Morning Adhkar',
      'adhkar_when_ar': 'حتى الضحى', 'adhkar_when_en': 'Until Duha',
      'adhkar_text': 'اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ لَهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ',
      'adhkar_source': 'سورة البقرة · ٢٥٥', 'adhkar_count': '',
      'place_ar': 'مكة المكرمة', 'place_en': 'Makkah',
      'weather': <String, dynamic>{'temp': 25, 'hi': 32, 'lo': 20, 'desc': 'صافي'},
      'ram_used_mb': 1024, 'ram_total_mb': 1945, 'disk_used_mb': 820, 'disk_total_mb': 5940,
      'prayers': [
        for (final p in const [
          ['الفجر', 'Fajr', '٥:٣١ ص', '5:31 AM'],
          ['الظهر', 'Dhuhr', '١٢:١٩ م', '12:19 PM'],
          ['العصر', 'Asr', '٣:٢٢ م', '3:22 PM'],
          ['المغرب', 'Maghrib', '٥:٤٣ م', '5:43 PM'],
          ['العشاء', 'Isha', '٧:١٣ م', '7:13 PM'],
        ])
          {'ar': p[0], 'en': p[1], 'time': p[2], 'time_en': p[3]},
      ],
      'dock_apps': [
        for (final d in const [
          ['com.google.android.katniss', 'البحث الصوتي'],
          ['com.android.settings', 'الإعدادات'],
          ['sidra.addons', 'الإضافات'],
          ['com.google.android.videos', 'أفلام Play'],
          ['com.android.chrome', 'Chrome'],
        ])
          {'pkg': d[0], 'name': d[1]},
      ],
    };

int toInt(Object? v, int fallback) => v is num ? v.toInt() : int.tryParse('${v ?? ''}') ?? fallback;

bool isAddonsTile(Map app) => app['is_addons'] == true || '${app['pkg']}'.contains('addons') || app['name'] == 'الإضافات';

String _ar(Object s) => '$s'.replaceAllMapped(RegExp('[0-9]'), (m) => String.fromCharCode(0x660 + int.parse(m[0]!)));

/// Everything one frame is drawn from.
class TvScene {
  final Map<String, String> d; // design values, the keys of /api/design
  final Map<String, dynamic> live;
  final StudioGrid grid;
  final ui.Image? backdrop;
  final Map<String, ui.Image> icons;
  final Map<String, Color> tints;
  final bool ar, depth, custom, guides;
  final int selected;
  final double? dragX;
  const TvScene({
    required this.d,
    required this.live,
    required this.grid,
    required this.backdrop,
    required this.icons,
    required this.tints,
    required this.ar,
    required this.depth,
    required this.custom,
    required this.guides,
    required this.selected,
    required this.dragX,
  });

  bool on(String key) => d[key] == '1';
}

/// A card's place on the 1280x720 plane, filled by the painter for the touches.
typedef Hit = ({int id, Rect rect});

class TvPainter extends CustomPainter {
  final TvScene s;
  final List<Hit> hits;
  TvPainter(this.s, this.hits);

  late Canvas c;
  final p = Paint()..isAntiAlias = true;

  @override
  bool shouldRepaint(TvPainter old) => true;

  String _str(String key) => '${s.live[key] ?? ''}';
  String _pick(String arKey, String enKey) => _str(s.ar ? arKey : enKey);

  Color get gold => (tvTones[s.d['theme']] ?? tvTones['gold']!).$1;
  Color get soft => (tvTones[s.d['theme']] ?? tvTones['gold']!).$2;

  TextPainter _layout(String text, double size, Color color, FontWeight weight,
          {double maxWidth = double.infinity, int lines = 1, List<TextSpan>? spans}) =>
      TextPainter(
        text: TextSpan(text: spans == null ? text : null, children: spans, style: TextStyle(fontFamily: AppTheme.fontArabic, fontSize: size, color: color, fontWeight: weight)),
        textDirection: RegExp('[\u0600-\u06FF]').hasMatch(text) ? TextDirection.rtl : TextDirection.ltr,
        textAlign: lines > 1 ? TextAlign.center : TextAlign.start,
        maxLines: lines,
        ellipsis: '…',
      )..layout(minWidth: lines > 1 ? maxWidth : 0, maxWidth: maxWidth);

  /// An ayah's number sits inside its ornament, as in the Mushaf: the Hafs font draws it around the digits.
  List<TextSpan>? _numbered(String text) => !text.contains('\u0671') // only the Quran's script
      ? null
      : [
          for (final m in RegExp('([\u0660-\u0669]+)|[^\u0660-\u0669]+').allMatches(text.replaceAll('\u06dd', '')))
            TextSpan(text: m[0], style: m[1] == null ? null : const TextStyle(fontFamily: 'MushafHafs')),
        ];

  /// Text on a baseline; [at] is -1 when x is its left edge, 0 its middle, 1 its right edge.
  void _line(String text, double x, double base, double size, Color color, {FontWeight w = FontWeight.w400, int at = 0}) {
    final t = _layout(text, size, color, w);
    t.paint(c, Offset(x - t.width * (at + 1) / 2, base - t.computeDistanceToActualBaseline(TextBaseline.alphabetic)));
  }

  /// At the side the language starts from (or the far side when [end]).
  void _side(String text, double x, double w, double pad, double base, double size, Color color,
          {FontWeight weight = FontWeight.w400, bool end = false}) =>
      _line(text, s.ar != end ? x + w - pad : x + pad, base, size, color, w: weight, at: s.ar != end ? 1 : -1);

  /// Centred in the box, shrunk to fit and then cut.
  void _fit(String text, double x, double y, double w, double h, double size, Color color, {bool bold = false}) {
    if (text.isEmpty || w <= 4) return;
    final weight = bold ? FontWeight.w700 : FontWeight.w600;
    var t = _layout(text, size, color, weight);
    if (t.width > w) t = _layout(text, math.max(math.max(9, size * .68), size * (w - 2) / t.width), color, weight, maxWidth: w);
    t.paint(c, Offset(x + (w - t.width) / 2, y + (h - t.height) / 2));
  }

  void _icon(IconData icon, double x, double y, double size, Color color) {
    final t = TextPainter(
      text: TextSpan(text: String.fromCharCode(icon.codePoint), style: TextStyle(fontFamily: icon.fontFamily, fontSize: size, color: color)),
      textDirection: TextDirection.ltr,
    )..layout();
    t.paint(c, Offset(x, y));
  }

  void _box(double x, double y, double w, double h, double r, Color fill, [Color? stroke]) {
    final box = RRect.fromRectAndRadius(Rect.fromLTWH(x, y, w, h), Radius.circular(r));
    c.drawRRect(box, p..style = PaintingStyle.fill..color = fill);
    if (stroke != null) c.drawRRect(box, p..style = PaintingStyle.stroke..strokeWidth = 1.5..color = stroke);
  }

  void _image(ui.Image image, Rect to) => c.drawImageRect(
      image, Rect.fromLTWH(0, 0, image.width.toDouble(), image.height.toDouble()), to, Paint()..filterQuality = FilterQuality.medium);

  void _card(int id, double x, double y, double w, double h) {
    final sel = s.guides && id == s.selected;
    hits.add((id: id, rect: Rect.fromLTWH(x, y, w, h)));
    _box(x, y, w, h, 18, s.on('glass_blur') ? const Color(0x7A24333C) : const Color(0x48101820), sel ? gold : const Color(0x36FFFFFF));
    if (!sel) return;
    c.drawRRect(RRect.fromRectAndRadius(Rect.fromLTWH(x + 1.5, y + 1.5, w - 3, h - 3), const Radius.circular(17)),
        p..style = PaintingStyle.stroke..strokeWidth = 3.2..color = gold);
    p..style = PaintingStyle.fill..color = _white;
    for (final dot in [Offset(x + 10, y + 10), Offset(x + w - 10, y + 10), Offset(x + 10, y + h - 10), Offset(x + w - 10, y + h - 10)]) {
      c.drawCircle(dot, 5.5, p);
    }
  }

  void _verse(int id, double x, double y, double w, double h) {
    _card(id, x, y, w, h);
    final label = _str('reading_label');
    final page = toInt(s.live['mushaf_page'], 1);
    final pill = label.isNotEmpty ? label : (s.ar ? 'تابع القراءة · صفحة ${_ar(page)}' : 'Continue · Page $page');
    final pillX = s.ar ? x + 14 : x + w - 146;
    _box(pillX, y + 12, 132, 24, 12, const Color(0x38FFFFFF), const Color(0x26FFFFFF));
    _fit(pill, pillX + 4, y + 12, 124, 24, 11, _text);
    _icon(Icons.menu_book_rounded, s.ar ? x + w - 30 : x + 14, y + 15, 16, _text);
    _side(s.ar ? 'المصحف الشريف' : 'Holy Mushaf', x, w, 34, y + 28, 13, _sub, weight: FontWeight.w600);
    _fit(_str('verse_text'), x + 16, y + 48, w - 32, h - 78, 22, _text, bold: true);
    _side(s.ar ? _ar(_str('verse_ref')) : _str('verse_ref'), x, w, 16, y + h - 14, 12, _sub);
  }

  void _prayer(int id, double x, double y, double w, double h) {
    _card(id, x, y, w, h);
    final summary = _str('live_prayer_summary');
    _side(s.ar && summary.isNotEmpty ? summary : _pick('next_prayer_rem_ar', 'next_prayer_rem_en'), x, w, 16, y + 27, 13, _text,
        weight: FontWeight.w600);
    c.drawRect(Rect.fromLTWH(x + 16, y + 36, w - 32, 1.5), p..style = PaintingStyle.fill..color = const Color(0x28FFFFFF));
    final prayers = s.live['prayers'] as List;
    final count = math.min(5, prayers.length);
    if (count == 0) return;
    final cellW = (w - 28) / count, cellY = y + 46, cellH = h - 58;
    for (var i = 0; i < count; i++) {
      final one = prayers[i] as Map;
      final cx = x + 14 + (s.ar ? count - 1 - i : i) * cellW;
      final active = i == toInt(s.live['next_prayer_slot'], 1);
      if (active) _box(cx + 2, cellY, cellW - 4, cellH, 12, const Color(0x36FFFFFF), const Color(0x88FFFFFF));
      final time = '${one['time'] ?? ''}';
      _fit('${one[s.ar ? 'ar' : 'en'] ?? ''}', cx + 2, cellY + cellH * .12, cellW - 4, cellH * .38, 13.5, active ? _white : _sub, bold: active);
      _fit(s.ar ? time : '${one['time_en'] ?? time}', cx + 2, cellY + cellH * .54, cellW - 4, cellH * .36, 11.5,
          active ? _white : const Color(0x99F5F1E8));
    }
  }

  void _adhkar(int id, double x, double y, double w, double h) {
    _card(id, x, y, w, h);
    _icon(Icons.wb_twilight_rounded, s.ar ? x + w - 32 : x + 16, y + 14, 16, _text);
    _side(_pick('adhkar_period_ar', 'adhkar_period_en'), x, w, 38, y + 27, 13.5, _text, weight: FontWeight.w600);
    _side(_pick('adhkar_when_ar', 'adhkar_when_en'), x, w, 18, y + 27, 11.5, _sub, end: true);
    // on the short studio card the TV has room for one line only
    final words = _str('adhkar_text');
    _layout(words.replaceAll('\u06dd', ''), 16.5, _text, FontWeight.w400,
            maxWidth: math.max(40, w - 40), lines: h < 140 ? 1 : 2, spans: _numbered(words))
        .paint(c, Offset(x + 20, y + 40));
    final dotX = s.ar ? x + 22 : x + w - 88;
    p.style = PaintingStyle.fill;
    for (var i = 0; i < 8; i++) {
      c.drawCircle(Offset(dotX + i * 10, y + h - 18), i == 0 ? 3.5 : 2.5, p..color = i == 0 ? _white : const Color(0x55FFFFFF));
    }
    final count = _str('adhkar_count');
    if (count.isNotEmpty) _line(s.ar ? _ar(count) : count, x + w / 2, y + h - 14, 11.5, _sub);
    _side(s.ar ? _ar(_str('adhkar_source')) : _str('adhkar_source'), x, w, 18, y + h - 14, 11.5, _sub);
  }

  void _weather(int id, double x, double y, double w, double h) {
    _card(id, x, y, w, h);
    final wx = s.live['weather'] as Map;
    final iconX = s.ar ? x + 14 : x + w - 50;
    c.drawCircle(Offset(iconX + 18, y + h / 2), 13, p..style = PaintingStyle.fill..color = const Color(0xFFF6C244));
    _icon(Icons.wb_twilight_rounded, iconX, y + h / 2 - 18, 36, const Color(0xFFF6C244));
    final temp = toInt(wx['temp'], 25), hi = toInt(wx['hi'], 32), lo = toInt(wx['lo'], 20);
    final sent = '${wx['temp_str'] ?? ''}';
    _line(s.ar ? (sent.isNotEmpty ? sent : _ar('$temp°')) : '$temp°', s.ar ? x + 76 : x + w - 76, y + h / 2 + 8, 24, _text, w: FontWeight.w700);
    _side('${wx['desc'] ?? ''}', x, w, 14, y + 29, 14, _text, weight: FontWeight.w600);
    _side(s.ar ? '${_str('place_ar')} ${_ar('↑$hi° ↓$lo°')}' : '${_str('place_en')} ↑$hi° ↓$lo°', x, w, 14, y + 51, 10.5, _sub);
  }

  void _device(int id, double x, double y, double w, double h) {
    _card(id, x, y, w, h);
    _side(s.ar ? 'حالة الجهاز' : 'Device status', x, w, 14, y + 26, 14, _text, weight: FontWeight.w600);
    double gb(String key, int fallback) => toInt(s.live[key], fallback) / 1024;
    final ramUsed = gb('ram_used_mb', 1024), ramTotal = math.max(1.0, gb('ram_total_mb', 1945));
    final diskUsed = gb('disk_used_mb', 820), diskTotal = math.max(1.0, gb('disk_total_mb', 5940));
    String amount(String key, double used, double total) {
      if (!s.ar) return '${used.toStringAsFixed(1)} / ${total.toStringAsFixed(1)} GB';
      final sent = _str(key);
      return sent.isNotEmpty ? sent : _ar('${used.toStringAsFixed(1)} جيجا من ${total.toStringAsFixed(1)} جيجا'.replaceAll('.', '٫'));
    }

    final labels = s.ar ? ['المعالج', 'الذاكرة', 'المساحة'] : ['CPU', 'Memory', 'Storage'];
    final values = ['—', amount('ram_label_ar', ramUsed, ramTotal), amount('disk_label_ar', diskUsed, diskTotal)];
    final parts = [.14, math.min(1.0, ramUsed / ramTotal), math.min(1.0, diskUsed / diskTotal)];
    for (var i = 0; i < 3; i++) {
      final ry = y + 48 + i * 32;
      _side(labels[i], x, w, 14, ry, 11, _sub);
      _side(values[i], x, w, 14, ry, 11, _sub, end: true);
      final bx = x + 14, bw = w - 28;
      _box(bx, ry + 7, bw, 5, 2.5, const Color(0x26FFFFFF));
      final fw = math.max(8.0, bw * parts[i]);
      _box(s.ar ? bx + bw - fw : bx, ry + 7, fw, 5, 2.5, gold);
    }
    _box(x + 14, y + h - 46, w - 28, 34, 10, soft);
    _fit(s.ar ? 'تنظيف' : 'Clean', x + 14, y + h - 46, w - 28, 34, 14, const Color(0xFF1B1710), bold: true);
  }

  void _dial(double x, double y, double side) {
    final at = Offset(x + side / 2, y + side / 2);
    final r = side * .48;
    c.drawCircle(at, r, p..style = PaintingStyle.fill..color = const Color(0x52000000));
    c.drawCircle(at, r, p..style = PaintingStyle.stroke..strokeWidth = 2.5..color = const Color(0x88FFFFFF));
    p.strokeCap = StrokeCap.round;
    c.drawLine(at, at + Offset(-r * .42, -r * .25), p..strokeWidth = 4..color = _white);
    c.drawLine(at, at + Offset(r * .20, -r * .62), p..strokeWidth = 2.8..color = gold);
    c.drawCircle(at, 4, p..style = PaintingStyle.fill);
  }

  void _studio(bool depth) {
    final grid = s.grid;
    final edge = designEdge(s.on('show_dock'), s.d['tiles']!);
    final area = depth ? 1176.0 : 900.0;
    final left = depth ? 52.0 : (s.ar ? 45.0 : 335.0);
    final step = (area + 14) / 6;
    final top = edge - (grid.two ? 246.0 : 116.0);
    for (var row = 0; row < 2; row++) {
      final group = row == 0 ? grid.first : grid.second;
      var pos = (6 - grid.used(group)) * step / 2;
      for (final id in group) {
        final w = step * grid.span[id] - 14;
        final x = left + (s.ar ? area - pos - w : pos);
        final y = top + row * 130;
        const h = 116.0;
        switch (id) {
          case 0:
            _prayer(id, x, y, w, h);
          case 1:
            _verse(id, x, y, w, h);
          case 2:
            _weather(id, x, y, w, h);
          case 3:
            _adhkar(id, x, y, w, h);
          default:
            _card(id, x, y, w, h);
            _icon(_studioIcons[id], x + w / 2 - 14, y + 18, 28, s.guides && id == s.selected ? gold : _text);
            _fit(s.ar ? studioNames[id] : studioNamesEn[id], x + 10, y + 54, w - 20, 34, 16, _text, bold: true);
        }
        pos += w + 14;
      }
    }
  }

  void _dock(double y, double h, List<int> sz) {
    final apps = s.live['dock_apps'] as List;
    // as the television does it: the shelf is only as wide as what stands on it, in the middle
    final count = apps.isEmpty ? sz[0] : math.min(sz[0], apps.length);
    final tw = sz[1].toDouble(), th = sz[2].toDouble(), gap = sz[8].toDouble();
    final w = count * tw + (count - 1) * gap + 44, x = (tvW - w) / 2;
    _box(x, y, w, h, 26, s.on('glass_blur') ? const Color(0x6E1B2830) : const Color(0x4C0A1216), const Color(0x38FFFFFF));
    final startX = x + 22;
    final ty = y + (h - th) / 2;
    const tileTints = [0x998C887E, 0x994173B4, 0x99424652, 0x998E6C7C, 0x9974744F, 0x994B7C7E, 0x996B5E8B, 0x998B6A50];
    for (var i = 0; i < count; i++) {
      final tx = startX + (s.ar ? count - 1 - i : i) * (tw + gap);
      final app = i < apps.length ? apps[i] as Map : null;
      final pkg = '${app?['pkg'] ?? ''}', name = '${app?['name'] ?? ''}';
      final addons = app != null && isAddonsTile(app);
      _box(tx, ty, tw, th, 16, addons ? const Color(0x99343C46) : s.tints[pkg] ?? Color(tileTints[i % tileTints.length]),
          const Color(0x26FFFFFF));
      final side = math.min(th * .54, tw * .42);
      final ix = tx + (tw - side) / 2, iy = ty + (th - side) * .38;
      final icon = s.icons[pkg];
      if (addons) {
        final at = Offset(ix + side / 2, iy + side / 2);
        final arm = side * .34;
        p..style = PaintingStyle.stroke..strokeCap = StrokeCap.round..strokeWidth = 4.2..color = const Color(0xEEFFFFFF);
        c.drawLine(at - Offset(arm, 0), at + Offset(arm, 0), p);
        c.drawLine(at - Offset(0, arm), at + Offset(0, arm), p);
      } else if (icon != null) {
        _image(icon, Rect.fromLTWH(ix, iy, side, side));
      } else {
        _icon(Icons.grid_view_rounded, ix, iy, side, const Color(0xEEFFFFFF));
      }
      if (name.isNotEmpty) _fit(name, tx + 6, ty + th - 24, tw - 12, 20, 11.5, const Color(0xEEFFFFFF));
    }
  }

  @override
  void paint(Canvas canvas, Size size) {
    if (size.isEmpty) return;
    c = canvas;
    hits.clear();
    c.save();
    c.clipRect(Offset.zero & size);
    c.scale(size.width / tvW);
    const all = Rect.fromLTWH(0, 0, tvW, tvH);

    final back = s.backdrop;
    if (back != null) {
      final k = math.max(tvW / back.width, tvH / back.height);
      _image(back, Rect.fromCenter(center: all.center, width: back.width * k, height: back.height * k));
    } else {
      c.drawRect(all, Paint()..shader = ui.Gradient.linear(Offset.zero, const Offset(tvW, tvH),
          const [Color(0xFF1A5A75), Color(0xFF236674), Color(0xFF132D35)], const [0, .5, 1]));
    }
    c.drawRect(all, Paint()..shader = ui.Gradient.linear(Offset.zero, const Offset(0, tvH),
        const [Color(0x22000000), Color(0x10000000), Color(0x48000000)], const [0, .5, 1]));

    final profile = placeX(s.ar, 26, 42);
    _box(profile, 20, 42, 42, 21, const Color(0x52101A20), const Color(0x44FFFFFF));
    _icon(Icons.groups_rounded, profile + 10, 30, 22, _text);

    final colX = placeX(s.ar, 995, 249), colCx = colX + 124.5;
    final clockPct = toInt(s.d['home_clock_size'], 100);
    final dial = !s.depth && s.on('show_clock') && s.d['home_clock'] == 'analog';
    final across = 110 * clockPct / 100;
    final lower = dial ? across - 82 : 0.0;
    final date = _pick('date_ar', 'date_en');
    if (s.on('show_greeting')) _line(_pick('greeting', 'greeting_en'), colCx, 38, 18, gold, w: FontWeight.w600);

    final time = _pick('clock', 'clock_en');
    if (s.depth) {
      if (s.on('show_clock')) {
        _line(time, tvW / 2 + toInt(s.d['depth_home_dx'], 0) * 12, 225 + toInt(s.d['depth_home_dy'], 0) * 14.0,
            128 * toInt(s.d['depth_home_size'], 100) / 100, const Color(0xF6FFFFFF), w: FontWeight.w700);
      }
      if (s.on('show_date')) _line(date, colCx, 82, 17, _text, w: FontWeight.w600);
    } else {
      if (dial) {
        _dial(colCx - across / 2, 56, across);
      } else if (s.on('show_clock')) {
        final sz = 84 * (clockPct / 100).clamp(.75, 1.25);
        final cx = colCx + (s.ar ? 10 : -10);
        final tw = _layout(time, sz, _white, FontWeight.w700).width;
        final colon = time.indexOf(':');
        if (colon > 0 && colon < time.length - 1) {
          var at = cx - tw / 2;
          for (final (part, color, base) in [
            (time.substring(0, colon), _white, 124.0),
            (':', gold, 122.0),
            (time.substring(colon + 1), _white, 124.0),
          ]) {
            _line(part, at, base, sz, color, w: FontWeight.w700, at: -1);
            at += _layout(part, sz, color, FontWeight.w700).width;
          }
        } else {
          _line(time, cx, 124, sz, _white, w: FontWeight.w700);
        }
        _line(_pick('clock_ampm', 'clock_ampm_en'), s.ar ? cx - tw / 2 - 18 : cx + tw / 2 + 22, 120, 18, gold, w: FontWeight.w600);
      }
      if (s.on('show_date')) _fit(date, colX, 140 + lower, 249, 30, 15.5, _text);
      // in the custom studio these two belong to the column, not to the grid's ids
      final columnHits = hits.length;
      if (s.on('show_weather')) _weather(s.custom ? -1 : 3, colX, 178 + lower, 249, 69);
      if (s.on('show_device') && 263 + lower + 200 <= 498) _device(s.custom ? -1 : 4, colX, 263 + lower, 249, 200);
      if (s.custom) hits.length = columnHits;
    }

    final dock = dockSizes(s.d['tiles']!, toInt(s.d['dock_count'], 0));
    final shelfH = math.min(dock[3], dock[2] + 36).toDouble();
    final shelfY = 660 - shelfH;

    if (s.custom) {
      _studio(s.depth);
    } else if (s.depth) {
      final dockTop = s.on('show_dock') ? shelfY : 690.0;
      final parts = s.d['depth_cards']!.isEmpty ? <String>[] : s.d['depth_cards']!.split(',');
      final n = math.min(3, parts.length);
      const cw = 380.0, ch = 112.0, gap = 20.0;
      final x0 = (tvW - n * cw - math.max(0, n - 1) * gap) / 2;
      final ry = dockTop - 32 - ch;
      for (var i = 0; i < n; i++) {
        final rx = x0 + i * (cw + gap);
        switch (parts[i].trim()) {
          case 'prayer':
            _prayer(0, rx, ry, cw, ch);
          case 'verse':
            _verse(1, rx, ry, cw, ch);
          case 'adhkar':
            _adhkar(2, rx, ry, cw, ch);
        }
      }
    } else {
      final verse = s.on('show_verse'), prayer = s.on('show_prayer'), adhkar = s.on('show_adhkar');
      final order = toInt(s.d['cards_order'], 0);
      final both = verse && prayer;
      final cw = both ? 366.0 : 747.0;
      final dhikrFirst = adhkar && order & 2 != 0;
      final swap = both && order & 1 != 0;
      final pairY = dhikrFirst ? 289.0 : 107.0;
      if (verse) _verse(1, placeX(s.ar, swap ? 429 : 48, cw), pairY, cw, 150);
      if (prayer) _prayer(0, placeX(s.ar, verse && !swap ? 429 : 48, cw), pairY, cw, 150);
      if (adhkar) _adhkar(2, placeX(s.ar, 48, 747), dhikrFirst ? 107 : 273, 747, 166);
    }

    final drag = s.dragX;
    if (drag != null) {
      p..style = PaintingStyle.stroke..strokeWidth = 1.5..color = const Color(0x66FFFFFF);
      final mid = placeX(s.ar, 421.5, 0);
      c.drawLine(Offset(mid, 92), Offset(mid, shelfY - 14), p);
      c.drawLine(Offset(drag, 92), Offset(drag, shelfY - 14), p);
    }
    if (s.on('show_dock')) _dock(shelfY, shelfH, dock);
    c.restore();
  }
}

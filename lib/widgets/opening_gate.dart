import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/foundation.dart';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../i18n.dart' as i18n;

/// The opening, built as the Daleel app's gate is: it takes over Android's own
/// opening screen without a seam (same colour, same mark), the sprout inside
/// the frame rises and settles, the name comes out beside the mark, then the
/// view walks in through the frame to the page that waits behind it.
///
/// Once, at a cold start. A tap hurries it.
class OpeningGate extends StatefulWidget {
  final Widget child;
  const OpeningGate({super.key, required this.child});

  static ui.Image? _frame, _plant;
  static bool _played = false;

  /// While it covers the page.
  static final showing = ValueNotifier(false);

  /// Before the first frame, so the mark is there from the start.
  static Future<void> prepare() async {
    Future<ui.Image> read(String name) async {
      final data = await rootBundle.load('assets/brand/$name.png');
      return (await (await ui.instantiateImageCodec(data.buffer.asUint8List())).getNextFrame()).image;
    }

    try {
      _frame = await read('mark_frame');
      _plant = await read('mark_plant');
    } catch (_) {
      // No pictures: the app simply opens.
    }
  }

  @override
  State<OpeningGate> createState() => _OpeningGateState();
}

class _OpeningGateState extends State<OpeningGate> with SingleTickerProviderStateMixin {
  final _t = ValueNotifier(0.0);
  late final _ticker = createTicker(_tick);
  Duration _last = Duration.zero;
  bool _done = OpeningGate._plant == null || OpeningGate._played;

  @override
  void initState() {
    super.initState();
    if (_done) return;
    OpeningGate._played = true;
    OpeningGate.showing.value = true;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (!mounted) return;
      MediaQuery.disableAnimationsOf(context) ? _finish() : _ticker.start();
    });
  }

  /// A late frame waits for its turn instead of making the mark jump ahead.
  void _tick(Duration now) {
    final step = math.min((now - _last).inMicroseconds, 40000);
    _last = now;
    _t.value = math.min(1, _t.value + step / 2300000);
    if (_t.value == 1) _finish();
  }

  void _finish() {
    _ticker.stop();
    OpeningGate.showing.value = false;
    setState(() => _done = true);
  }

  @override
  void dispose() {
    _ticker.dispose();
    _t.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Stack(textDirection: TextDirection.rtl, children: [
        widget.child,
        if (!_done)
          Positioned.fill(
            // the system bars stay on the ground's colour until the page takes over
            child: AnnotatedRegion<SystemUiOverlayStyle>(
              value: SystemUiOverlayStyle.light.copyWith(statusBarColor: Colors.transparent, systemNavigationBarColor: _GatePainter._ground, systemNavigationBarIconBrightness: Brightness.light),
              child: GestureDetector(
              behavior: HitTestBehavior.opaque,
              onTap: () {
                if (_t.value < _GatePainter.nameUntil) _t.value = _GatePainter.nameUntil;
              },
              child: RepaintBoundary(child: CustomPaint(painter: _GatePainter(OpeningGate._frame!, OpeningGate._plant!, _t))),
            ),
            ),
          ),
      ]);
}

class _GatePainter extends CustomPainter {
  final ui.Image frame, plant;
  final ValueListenable<double> t;
  _GatePainter(this.frame, this.plant, this.t) : super(repaint: t);

  static const nameUntil = .60;
  static const zoomFrom = .70;
  static const _ground = Color(0xFF0F766E);
  static const _width = 144.0;

  // on the board of the picture: the middle of the room inside the frame, the
  // circle that fits in it, and the foot of the stem
  static const _heart = Offset(162, 238);
  static const _room = 128.0;
  static const _foot = Offset(108, 388);

  /// The edge of the room inside the frame, traced from the picture and taken a
  /// hair wide so that it lies under the frame.
  static final _inside = Path()
    ..addPolygon(const [
      Offset(70, 23), Offset(110, 37), Offset(187, 79), Offset(265, 121), Offset(342, 163), Offset(419, 205), Offset(443, 237),
      Offset(419, 273), Offset(334, 311), Offset(260, 353), Offset(186, 395), Offset(112, 437), Offset(76, 453), Offset(41, 438),
      Offset(28, 405), Offset(28, 69), Offset(39, 37),
    ], true);

  double _part(double from, double to, [Curve curve = Curves.easeInOutCubic]) => curve.transform(((t.value - from) / (to - from)).clamp(0.0, 1.0));

  @override
  void paint(Canvas canvas, Size size) {
    final rise = math.sin(_part(0, .30, Curves.easeOutSine) * math.pi);
    final aside = _part(.20, .42) * (1 - _part(.62, .76));
    final walk = _part(zoomFrom, 1, Curves.easeInQuad);

    final name = TextPainter(
      textDirection: i18n.english ? TextDirection.ltr : TextDirection.rtl,
      text: TextSpan(text: i18n.t('سِدرة', 'Sidra'), style: const TextStyle(fontFamily: 'SidraPro', fontSize: 40, fontWeight: FontWeight.w800, color: Colors.white)),
    )..layout();
    const small = .55, gap = 14.0;
    const mark = _width * small;
    final row = mark + gap + name.width;

    // the mark stands on the right of the name
    final middle = size.center(Offset.zero);
    final place = middle.translate((row - mark) / 2 * aside + 4 * (1 - aside) * (1 - walk), 0);
    final k = _width / frame.width;
    final last = size.bottomRight(Offset.zero).distance / 2 / (_room * k) * 1.15;
    final scale = (1 - (1 - small) * aside) * math.pow(last, walk);

    // from the middle of the picture to the heart of the room while walking in
    final centre = Offset(frame.width / 2, frame.height / 2);
    final hold = Offset.lerp(centre, _heart, _part(zoomFrom, .9))!;
    final board = Matrix4.translationValues(place.dx, place.dy, 0)
      ..scaleByDouble(k * scale, k * scale, 1, 1)
      ..translateByDouble(-hold.dx, -hold.dy, 0, 1);

    final inside = _inside.transform(board.storage);
    final open = _part(zoomFrom, zoomFrom + .14, Curves.easeOut);
    canvas
      ..drawPath(
        Path()
          ..fillType = PathFillType.evenOdd
          ..addRect(Offset.zero & size)
          ..addPath(inside, Offset.zero),
        Paint()..color = _ground,
      )
      ..drawPath(inside, Paint()..color = _ground.withValues(alpha: 1 - open));

    final smooth = Paint()..filterQuality = FilterQuality.medium;
    canvas
      ..save()
      ..transform(board.storage)
      ..drawImage(frame, Offset.zero, smooth);
    // the sprout grows from its foot, then steps out of the way as the room opens
    if (open < 1) {
      final grown = 1 + .12 * rise + .25 * open;
      canvas
        ..translate(_foot.dx, _foot.dy)
        ..scale(grown)
        ..translate(-_foot.dx, -_foot.dy)
        ..drawImage(
          plant,
          Offset.zero,
          Paint()
            ..filterQuality = FilterQuality.medium
            ..color = Color.fromRGBO(0, 0, 0, 1 - open),
        );
    }
    canvas.restore();

    final shown = _part(.30, .46) * (1 - _part(nameUntil, .68));
    if (aside > 0 && walk == 0 && shown > 0) {
      canvas
        ..saveLayer(Offset.zero & size, Paint()..color = Color.fromRGBO(0, 0, 0, shown))
        ..translate(middle.dx - row / 2 + 26 * (1 - _part(.30, .48, Curves.easeOutCubic)), middle.dy - name.height / 2);
      name.paint(canvas, Offset.zero);
      canvas.restore();
    }
    name.dispose();
  }

  @override
  bool shouldRepaint(_GatePainter old) => false;
}

import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../app/theme.dart';
import '../i18n.dart';

/// Tarek's own signature: a small line with a heart that beats and a thin,
/// calm pulse on each side of it. The same drawing as on his project pages.
class MakerSign extends StatefulWidget {
  const MakerSign({super.key});

  @override
  State<MakerSign> createState() => _MakerSignState();
}

class _MakerSignState extends State<MakerSign> with TickerProviderStateMixin {
  late final AnimationController _beat = AnimationController(
      vsync: this, duration: const Duration(milliseconds: 1300));
  late final AnimationController _line = AnimationController(
      vsync: this, duration: const Duration(milliseconds: 1100));

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    if (MediaQuery.maybeDisableAnimationsOf(context) ?? false) {
      _beat.stop();
      _line.value = 1;
    } else {
      if (!_beat.isAnimating) _beat.repeat();
      if (_line.value == 0) _line.forward();
    }
  }

  @override
  void dispose() {
    _beat.dispose();
    _line.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final words = TextStyle(fontSize: 14.5, height: 1.4, color: AppColors.textSecondaryOf(context));
    Widget pulse(bool flip) => Expanded(
          child: Transform.flip(
            flipX: flip,
            child: CustomPaint(
              size: const Size.fromHeight(44),
              painter: _PulsePainter(_line),
            ),
          ),
        );
    return Semantics(
      label: t('صُنع بكل حب بواسطة طارق صادق', 'Made with love by Tarek Sadek'),
      child: ExcludeSemantics(
        child: RepaintBoundary(
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Row(
                children: [
                  // the beat stays beside the words, on both sides
                  pulse(!english),
                  const SizedBox(width: 10),
                  Text(t('صُنع بكل', 'Made with'), style: words),
                  const SizedBox(width: 8),
                  CustomPaint(
                    size: const Size.square(34),
                    painter: _HeartPainter(_beat),
                  ),
                  const SizedBox(width: 8),
                  Text(t('بواسطة', 'love by'), style: words),
                  const SizedBox(width: 10),
                  pulse(english),
                ],
              ),
              const SizedBox(height: 2),
              Text(
                t('طارق صادق', 'Tarek Sadek'),
                style: TextStyle(fontSize: 21, height: 1.5, fontWeight: FontWeight.w700, color: AppColors.textPrimaryOf(context)),
              ),
            ],
          ),
        ),
      ),
    );
  }
}

class _PulsePainter extends CustomPainter {
  final Animation<double> drawn;
  _PulsePainter(this.drawn) : super(repaint: drawn);

  static const _points = [
    (0.0, 105.0), (250.0, 105.0), (266.0, 85.0), (282.0, 105.0), //
    (316.0, 105.0), (328.0, 117.0), (348.0, 37.0), (374.0, 173.0),
    (396.0, 81.0), (410.0, 105.0), (454.0, 105.0), (468.0, 89.0),
    (484.0, 105.0), (596.0, 105.0),
  ];

  @override
  void paint(Canvas canvas, Size size) {
    // The beat stays beside the words; the flat part fades away outwards.
    const k = .27;
    final path = Path();
    for (final (i, (x, y)) in _points.indexed) {
      final at = Offset(
          size.width - (596 - x) * k, size.height / 2 + (y - 105) * k);
      i == 0 ? path.moveTo(at.dx, at.dy) : path.lineTo(at.dx, at.dy);
    }
    if (size.width > 596 * k) {
      path.moveTo(0, size.height / 2);
      path.lineTo(size.width - 596 * k, size.height / 2);
    }
    canvas.save();
    canvas.clipRect(Offset.zero & size);
    final shown = Path();
    final t = Curves.easeInOut.transform(drawn.value);
    for (final m in path.computeMetrics()) {
      shown.addPath(m.extractPath(0, m.length * t), Offset.zero);
    }
    Paint pen(Color c, double w) => Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = w
      ..strokeCap = StrokeCap.round
      ..strokeJoin = StrokeJoin.round
      ..shader = LinearGradient(colors: [c.withValues(alpha: 0), c],
              stops: const [0, .5])
          .createShader(Offset.zero & size);
    canvas
      ..drawPath(shown, pen(const Color(0x40FF5A78), 4.8))
      ..drawPath(shown, pen(const Color(0xFFFF6F88), 1.6))
      ..restore();
  }

  @override
  bool shouldRepaint(_PulsePainter old) => old.drawn != drawn;
}

class _HeartPainter extends CustomPainter {
  final Animation<double> beat;
  _HeartPainter(this.beat) : super(repaint: beat);

  static final _heart = Path()
    ..moveTo(50, 88)
    ..cubicTo(16, 62, 6, 46, 6, 30)
    ..arcToPoint(const Offset(50, 22), radius: const Radius.circular(22.4))
    ..arcToPoint(const Offset(94, 30), radius: const Radius.circular(22.4))
    ..cubicTo(94, 46, 84, 62, 50, 88)
    ..close();

  /// Two quick beats and a rest.
  static final _scale = TweenSequence<double>([
    for (final (a, b, w) in const [
      (1.0, 1.17, 10.0), (1.17, 1.02, 10.0), (1.02, 1.1, 10.0), //
      (1.1, 1.0, 16.0),
    ])
      TweenSequenceItem(
          tween: Tween(begin: a, end: b)
              .chain(CurveTween(curve: Curves.easeInOut)),
          weight: w),
    TweenSequenceItem(tween: ConstantTween(1.0), weight: 54),
  ]);

  @override
  void paint(Canvas canvas, Size size) {
    final s = _scale.transform(beat.value);
    final c = size.center(Offset.zero);
    final glow = size.width * (1.05 + (s - 1) * 2);
    canvas.drawCircle(
      c,
      glow,
      Paint()
        ..shader = RadialGradient(colors: [
          Color.fromRGBO(255, 77, 111, .30 + (s - 1) * 1.6),
          const Color(0x00FF4D6F),
        ]).createShader(Rect.fromCircle(center: c, radius: glow)),
    );
    void at(double scale, void Function() draw) {
      canvas
        ..save()
        ..translate(c.dx, c.dy)
        ..scale(size.width / 100 * scale)
        ..translate(-50, -50);
      draw();
      canvas.restore();
    }

    // A thin ring of the same shape leaves with every beat.
    final away = ((beat.value - .1) / .6).clamp(0.0, 1.0);
    if (away > 0 && away < 1) {
      at(1 + 1.0 * Curves.easeOut.transform(away), () {
        canvas.drawPath(
          _heart,
          Paint()
            ..style = PaintingStyle.stroke
            ..strokeWidth = 1.6
            ..color = Color.fromRGBO(255, 127, 151, .6 * math.pow(1 - away, 1.4).toDouble()),
        );
      });
    }
    at(s, () {
      canvas
        ..drawPath(
          _heart,
          Paint()
            ..shader = const LinearGradient(
              begin: Alignment(-.6, -1),
              end: Alignment(.4, 1),
              colors: [Color(0xFFFF9DB0), Color(0xFFFF4D6D), Color(0xFFC81E4A)],
              stops: [0, .45, 1],
            ).createShader(const Rect.fromLTWH(6, 8, 88, 80)),
        )
        ..drawPath(
          Path()
            ..moveTo(16, 31)
            ..arcToPoint(const Offset(26, 19),
                radius: const Radius.circular(13)),
          Paint()
            ..style = PaintingStyle.stroke
            ..strokeWidth = 4
            ..strokeCap = StrokeCap.round
            ..color = const Color(0x8CFFFFFF),
        );
    });
  }

  @override
  bool shouldRepaint(_HeartPainter old) => old.beat != beat;
}

import 'package:flutter/material.dart';

/// The dot of something live. As it comes on, a soft ring leaves it three times
/// and it rests: a pulse without end draws the whole screen anew all the time.
/// Paused, it is a faint dot that does not move.
class LiveDot extends StatefulWidget {
  final bool on;

  /// Of the dot at rest.
  final Color idle;

  const LiveDot({super.key, required this.on, this.idle = Colors.white54, this.color = red});

  final Color color;

  static const red = Color(0xFFFF5964);

  @override
  State<LiveDot> createState() => _LiveDotState();
}

class _LiveDotState extends State<LiveDot> with SingleTickerProviderStateMixin {
  late final _pulse = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 1800),
  );

  bool _pulsed = false;

  void _follow() {
    final move =
        widget.on && !(MediaQuery.maybeDisableAnimationsOf(context) ?? false);
    if (move && !_pulsed) {
      _pulse.repeat(count: 3);
    } else if (!move) {
      _pulse
        ..stop()
        ..value = 0;
    }
    _pulsed = move;
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    _follow();
  }

  @override
  void didUpdateWidget(LiveDot old) {
    super.didUpdateWidget(old);
    _follow();
  }

  @override
  void dispose() {
    _pulse.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => RepaintBoundary(
    child: CustomPaint(
      size: const Size.square(18),
      painter: _DotPainter(_pulse, widget.on, widget.idle, widget.color),
    ),
  );
}

class _DotPainter extends CustomPainter {
  final Animation<double> pulse;
  final bool on;
  final Color idle, color;

  _DotPainter(this.pulse, this.on, this.idle, this.color) : super(repaint: pulse);

  @override
  void paint(Canvas canvas, Size size) {
    final middle = size.center(Offset.zero);
    if (!on) {
      canvas.drawCircle(middle, 3.5, Paint()..color = idle);
      return;
    }
    // The ring spreads and melts in the first part; then a short rest.
    final p = (pulse.value / .85).clamp(0.0, 1.0);
    final spread = Curves.easeOut.transform(p);
    canvas
      ..drawCircle(
        middle,
        3.5 + 5.5 * spread,
        Paint()..color = color.withValues(alpha: .7 * (1 - p)),
      )
      ..drawCircle(middle, 3.5, Paint()..color = color);
  }

  @override
  bool shouldRepaint(_DotPainter old) => 
      old.on != on || old.idle != idle || old.pulse != pulse;
}

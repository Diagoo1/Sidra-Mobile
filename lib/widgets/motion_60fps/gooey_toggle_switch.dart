import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/physics.dart';
import 'package:flutter/services.dart';

import '../../app/theme.dart';

/// Gooey Rubber Switch Toggle (replaces standard switches across Settings):
/// - Resting white pill (`len` spring 420/26) shrinks into a crisp round ball on press/hold.
/// - On release, slingshots across the track (`x` spring 520/34) with a velocity-driven
///   pointed liquid droplet tail (`tail`), then regrows into the pill with elastic bounce.
/// - Dragging past either track wall squashes the ball into a curved crescent pressed
///   flush against the track's rounded end (`squash = 1 - exp(-d / 45)`), clipped cleanly
///   to the track, and slingshots to the opposite side on release!
/// - Dynamically adopts [AppColors.primary] (Honk Theme Picker) when ON!
class GooeyToggleSwitch extends StatefulWidget {
  final bool value;
  final ValueChanged<bool> onChanged;
  final Color? activeColor;
  final double width;
  final double height;

  const GooeyToggleSwitch({
    super.key,
    required this.value,
    required this.onChanged,
    this.activeColor,
    this.width = 50,
    this.height = 28,
  });

  @override
  State<GooeyToggleSwitch> createState() => _GooeyToggleSwitchState();
}

class _GooeyToggleSwitchState extends State<GooeyToggleSwitch>
    with TickerProviderStateMixin {
  // 0.0 = OFF (left), 1.0 = ON (right)
  late final AnimationController _xCtrl;
  late final AnimationController _lenCtrl; // 1.0 = pill, 0.0 = ball
  late final AnimationController _colorCtrl;
  late final AnimationController _heightCtrl; // 1.0 = normal, >1 = bounce tall

  late bool _shown = widget.value;

  @visibleForTesting
  double get place => _xCtrl.value;

  bool _pressed = false;
  bool _dragging = false;
  double _wallOverpull = 0.0; // negative = left wall, positive = right wall
  double _dragStartVal = 0.0;
  double _dragAccumDx = 0.0;

  @override
  void initState() {
    super.initState();
    final v = widget.value ? 1.0 : 0.0;
    _xCtrl = AnimationController.unbounded(vsync: this, value: v);
    _lenCtrl = AnimationController.unbounded(vsync: this, value: 1.0);
    _colorCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 140),
      value: v,
    );
    _heightCtrl = AnimationController.unbounded(vsync: this, value: 1.0);
  }

  @override
  void didUpdateWidget(covariant GooeyToggleSwitch oldWidget) {
    super.didUpdateWidget(oldWidget);
    // also when the change was refused and the value stayed as it was
    if (_shown != widget.value && !_dragging) {
      _flyTo(widget.value);
    }
  }

  void _springLen(double target) {
    const spring = SpringDescription(mass: 1.0, stiffness: 420, damping: 26);
    _lenCtrl.animateWith(
      SpringSimulation(spring, _lenCtrl.value, target, _lenCtrl.velocity),
    );
  }

  void _flyTo(bool nextOn, {bool fromWall = false}) {
    _shown = nextOn;
    final target = nextOn ? 1.0 : 0.0;
    final reduced = MediaQuery.maybeDisableAnimationsOf(context) ?? false;
    if (reduced) {
      _xCtrl.value = target;
      _colorCtrl.value = target;
      _lenCtrl.value = 1.0;
      _heightCtrl.value = 1.0;
      return;
    }

    _colorCtrl.animateTo(target, duration: const Duration(milliseconds: 130));
    const flightSpring =
        SpringDescription(mass: 1.0, stiffness: 520, damping: 34);
    _xCtrl.animateWith(
      SpringSimulation(flightSpring, _xCtrl.value, target, _xCtrl.velocity),
    );
    _springLen(1.0);

    // Arrival vertical bounce (stronger after slingshot from wall!)
    const hSpring = SpringDescription(mass: 1.0, stiffness: 260, damping: 16);
    _heightCtrl.value = fromWall ? 1.24 : 1.08;
    _heightCtrl.animateWith(SpringSimulation(hSpring, _heightCtrl.value, 1.0, 0));
  }

  @override
  void dispose() {
    _xCtrl.dispose();
    _lenCtrl.dispose();
    _colorCtrl.dispose();
    _heightCtrl.dispose();
    super.dispose();
  }

  void _onTapDown(TapDownDetails _) {
    setState(() => _pressed = true);
    _springLen(0.0); // draw pill into round ball on press!
  }

  void _onTapCancel() {
    if (!_dragging) {
      setState(() => _pressed = false);
      _springLen(1.0);
    }
  }

  void _onTapUp(TapUpDetails _) {
    setState(() => _pressed = false);
    HapticFeedback.lightImpact();
    final next = !widget.value;
    _flyTo(next);
    widget.onChanged(next);
  }

  void _onDragStart(DragStartDetails _) {
    _dragging = true;
    _pressed = true;
    _dragStartVal = _xCtrl.value.clamp(0.0, 1.0);
    _dragAccumDx = 0.0;
    _wallOverpull = 0.0;
    _springLen(0.0);
  }

  void _onDragUpdate(DragUpdateDetails d) {
    final travel = widget.width - widget.height;
    _dragAccumDx += d.delta.dx;
    final raw = _dragStartVal + _dragAccumDx / travel;
    if (raw < 0.0) {
      _xCtrl.value = 0.0;
      setState(() => _wallOverpull = raw * travel); // negative px past left wall
    } else if (raw > 1.0) {
      _xCtrl.value = 1.0;
      setState(
        () => _wallOverpull = (raw - 1.0) * travel, // positive px past right wall
      );
    } else {
      _xCtrl.value = raw;
      if (_wallOverpull != 0.0) setState(() => _wallOverpull = 0.0);
    }
  }

  void _onDragEnd(DragEndDetails _) {
    _dragging = false;
    _pressed = false;
    final wasOverpulled = _wallOverpull.abs() > 3.0;
    // Slingshot rule from brief: release from right wall shoots OFF, from left wall shoots ON!
    final bool nextOn;
    if (_wallOverpull > 3.0) {
      nextOn = false;
    } else if (_wallOverpull < -3.0) {
      nextOn = true;
    } else {
      nextOn = _xCtrl.value >= 0.5;
    }
    setState(() => _wallOverpull = 0.0);
    HapticFeedback.lightImpact();
    _flyTo(nextOn, fromWall: wasOverpulled);
    if (nextOn != widget.value) {
      widget.onChanged(nextOn);
    }
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final onColor = widget.activeColor ?? AppColors.switchOn;
    // Grey with a touch of the palette, so it belongs to the card it is on.
    final offColor = Color.lerp(
      isDark ? const Color(0xFF4A646E) : const Color(0xFFC3D8DC),
      onColor,
      .12,
    )!;

    return Semantics(
      toggled: widget.value,
      child: GestureDetector(
        onTapDown: _onTapDown,
        onTapUp: _onTapUp,
        onTapCancel: _onTapCancel,
        onHorizontalDragStart: _onDragStart,
        onHorizontalDragUpdate: _onDragUpdate,
        onHorizontalDragEnd: _onDragEnd,
        child: SizedBox(
          width: widget.width,
          height: widget.height,
          child: AnimatedBuilder(
            animation: Listenable.merge([
              _xCtrl,
              _lenCtrl,
              _colorCtrl,
              _heightCtrl,
            ]),
            builder: (_, __) => CustomPaint(
              painter: _GooeyTogglePainter(
                x: _xCtrl.value.clamp(0.0, 1.0),
                velocity: _xCtrl.velocity,
                lenFactor: _lenCtrl.value.clamp(0.0, 1.2),
                colorT: _colorCtrl.value,
                heightScale: _heightCtrl.value.clamp(0.85, 1.3),
                overpullPx: _wallOverpull,
                pressed: _pressed,
                onColor: onColor,
                offColor: offColor,
              ),
            ),
          ),
        ),
      ),
    );
  }
}

class _GooeyTogglePainter extends CustomPainter {
  final double x;
  final double velocity;
  final double lenFactor;
  final double colorT;
  final double heightScale;
  final double overpullPx;
  final bool pressed;
  final Color onColor;
  final Color offColor;

  _GooeyTogglePainter({
    required this.x,
    required this.velocity,
    required this.lenFactor,
    required this.colorT,
    required this.heightScale,
    required this.overpullPx,
    required this.pressed,
    required this.onColor,
    required this.offColor,
  });

  @override
  void paint(Canvas canvas, Size size) {
    final r = size.height / 2;
    final trackRRect =
        RRect.fromRectAndRadius(Offset.zero & size, Radius.circular(r));

    // 1. Silky anti-aliased track with subtle soft lighting gradient
    final baseTrack = Color.lerp(offColor, onColor, colorT)!;
    final rightTrack = Color.lerp(
      offColor,
      Color.lerp(onColor, Colors.white, 0.14)!,
      colorT,
    )!;
    canvas.drawRRect(
      trackRRect,
      Paint()
        ..isAntiAlias = true
        ..shader = LinearGradient(
          colors: [baseTrack, rightTrack],
          begin: Alignment.centerLeft,
          end: Alignment.centerRight,
        ).createShader(Offset.zero & size),
    );

    // 2. Symmetric, sleek mobile knob geometry (uniform 3.0px margin all around!)
    const pad = 3.0;
    final ballD = (size.height - pad * 2) * heightScale;
    final ballR = ballD / 2;
    // A true circle at rest; it stretches a little while held.
    final extraPillLen = pressed ? 5.0 * (1 - lenFactor).clamp(0.0, 1.0) : 0.0;

    // Wall squash factor: 1 - exp(-d / 22)
    final squash = overpullPx.abs() > 0.5
        ? (1.0 - math.exp(-overpullPx.abs() / 22.0)).clamp(0.0, 1.0)
        : 0.0;

    final knobPaint = Paint()
      ..isAntiAlias = true
      ..color = Colors.white;

    if (squash > 0.05) {
      // ONLY clip to track during crescent wall-squash so normal states stay 100% crisp!
      canvas.save();
      canvas.clipRRect(trackRRect, doAntiAlias: true);

      final isRight = overpullPx > 0;
      final cy = size.height / 2;
      final crescentH = ballD + (size.height - ballD) * squash;
      final thick = (ballD * (1.0 - squash * 0.56)).clamp(7.0, ballD);
      final edgeX = isRight ? size.width - 1.5 : 1.5;
      final innerX = isRight ? edgeX - thick : edgeX + thick;

      final path = Path()
        ..moveTo(edgeX, cy - crescentH / 2)
        ..quadraticBezierTo(
          isRight ? edgeX + 3 : edgeX - 3,
          cy,
          edgeX,
          cy + crescentH / 2,
        )
        ..quadraticBezierTo(
          innerX,
          cy + crescentH * 0.28,
          innerX,
          cy,
        )
        ..quadraticBezierTo(
          innerX,
          cy - crescentH * 0.28,
          edgeX,
          cy - crescentH / 2,
        )
        ..close();

      canvas.drawPath(path, knobPaint);
      canvas.restore();
    } else {
      // Symmetric ball/capsule + smooth velocity droplet tail (zero edge clipping!)
      final leftCenter = pad + ballR;
      final rightCenter = size.width - pad - ballR;
      final cx = leftCenter + (rightCenter - leftCenter) * x;
      final cy = size.height / 2;

      final growLeft = x > 0.5 ? extraPillLen : 0.0;
      final growRight = x <= 0.5 ? extraPillLen : 0.0;

      final speedTail = (velocity.abs() * 2.0).clamp(0.0, size.width * 0.20);
      final dir = velocity >= 0 ? 1.0 : -1.0;

      final pillRect = Rect.fromLTRB(
        (cx - ballR - growLeft).clamp(pad, size.width - pad - ballD),
        cy - ballR,
        (cx + ballR + growRight).clamp(pad + ballD, size.width - pad),
        cy + ballR,
      );

      // Soft natural elevation shadow
      canvas.drawRRect(
        RRect.fromRectAndRadius(
          pillRect.shift(const Offset(0, 1.4)),
          Radius.circular(ballR),
        ),
        Paint()
          ..isAntiAlias = true
          ..color = Colors.black.withValues(alpha: 0.14)
          ..maskFilter = const MaskFilter.blur(BlurStyle.normal, 3.0),
      );

      if (speedTail > 1.5 && lenFactor < 0.65) {
        final tipX = (cx - dir * (ballR + speedTail)).clamp(pad, size.width - pad);
        final drop = Path()
          ..addOval(Rect.fromCircle(center: Offset(cx, cy), radius: ballR));
        final tail = Path()
          ..moveTo(cx, cy - ballR)
          ..cubicTo(
            cx - dir * ballR * 0.82,
            cy - ballR,
            tipX + dir * 2,
            cy - 2.0,
            tipX,
            cy,
          )
          ..cubicTo(
            tipX + dir * 2,
            cy + 2.0,
            cx - dir * ballR * 0.82,
            cy + ballR,
            cx,
            cy + ballR,
          )
          ..close();
        drop.addPath(tail, Offset.zero);
        canvas.drawPath(drop, knobPaint);
      } else {
        canvas.drawRRect(
          RRect.fromRectAndRadius(pillRect, Radius.circular(ballR)),
          knobPaint,
        );
      }
    }
  }

  @override
  bool shouldRepaint(covariant _GooeyTogglePainter old) =>
      old.x != x ||
      old.velocity != velocity ||
      old.lenFactor != lenFactor ||
      old.colorT != colorT ||
      old.heightScale != heightScale ||
      old.overpullPx != overpullPx ||
      old.pressed != pressed ||
      old.offColor != offColor ||
      old.onColor != onColor;
}

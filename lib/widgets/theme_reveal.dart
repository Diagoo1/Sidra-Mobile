import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';

import '../look.dart';

/// The same circle for a change of language: the app turns round inside it.
void switchLanguage(BuildContext button, bool english) {
  ThemeReveal.of(button).change(Look.it.dark, button: button, grows: true, apply: () => Look.it.set(english_: english));
}

/// Changes between light and dark the way Telegram does: a circle grows from
/// the button to dark, and shrinks back into it to light.
///
/// The app itself never moves in the tree: it takes the new colours at once,
/// under a picture of how it looked, and the circle eats that picture. So
/// nothing is built from scratch, no scroll is lost, and nothing flashes.
class ThemeReveal extends StatefulWidget {
  final bool dark;
  final Widget Function(BuildContext context, bool dark) builder;

  const ThemeReveal({super.key, required this.dark, required this.builder});

  static ThemeRevealState of(BuildContext context) =>
      context.findAncestorStateOfType<ThemeRevealState>()!;

  @override
  State<ThemeReveal> createState() => ThemeRevealState();
}

class ThemeRevealState extends State<ThemeReveal>
    with SingleTickerProviderStateMixin {
  static const duration = Duration(milliseconds: 520);

  final _shot = GlobalKey();
  late bool _dark = widget.dark;
  ui.Image? _before;
  Offset _from = Offset.zero;
  bool _grows = true;
  late final _run = AnimationController(vsync: this, duration: duration);
  late final _curve = CurvedAnimation(parent: _run, curve: Curves.easeInOutCubic);

  bool get isDark => _dark;
  bool get isRunning => _before != null;

  /// Turns [dark] on or off, from the middle of [button]. [apply] is where the
  /// rest of the app is told: it runs once the old look has been kept. False
  /// when a change is still running.
  bool change(bool dark, {BuildContext? button, VoidCallback? apply, bool? grows}) {
    if (isRunning) return false;
    final view = context.findRenderObject() as RenderBox?;
    final box = button?.findRenderObject();
    _from = box is RenderBox && box.attached && box.hasSize
        ? box.localToGlobal(box.size.center(Offset.zero), ancestor: view)
        : (view?.size ?? Size.zero).center(Offset.zero);
    ui.Image? before;
    if (!MediaQuery.of(context).disableAnimations) {
      try {
        before = (_shot.currentContext!.findRenderObject()!
                as RenderRepaintBoundary)
            .toImageSync(pixelRatio: MediaQuery.devicePixelRatioOf(context));
      } catch (_) {
        // Without the picture the colours simply change.
      }
    }
    apply?.call();
    setState(() {
      _dark = dark;
      _grows = grows ?? dark;
      _before = before;
      _run.value = 0;
    });
    if (before != null) {
      // The first frame builds everything in the new colours and may be slow;
      // the circle waits for it.
      WidgetsBinding.instance.addPostFrameCallback((_) async {
        if (!mounted) return;
        await _run.forward().orCancel.catchError((Object _) {});
        if (!mounted) return;
        setState(() => _before = null);
        before!.dispose();
      });
    }
    return true;
  }

  @override
  void dispose() {
    _curve.dispose();
    _run.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Stack(
        textDirection: TextDirection.ltr,
        fit: StackFit.expand,
        children: [
          RepaintBoundary(key: _shot, child: widget.builder(context, _dark)),
          if (_before case final image?)
            IgnorePointer(
              child: CustomPaint(
                painter: _RevealPainter(image, _from, _curve, grows: _grows),
              ),
            ),
        ],
      );
}

class _RevealPainter extends CustomPainter {
  final ui.Image before;
  final Offset from;
  final Animation<double> t;

  /// The new look grows out of the button; else the old one shrinks into it.
  final bool grows;

  _RevealPainter(this.before, this.from, this.t, {required this.grows})
      : super(repaint: t);

  @override
  void paint(Canvas canvas, Size size) {
    final all = Offset.zero & size;
    final far = [all.topLeft, all.topRight, all.bottomLeft, all.bottomRight]
        .map((c) => (c - from).distance)
        .reduce(math.max);
    final circle = Rect.fromCircle(
      center: from,
      radius: far * (grows ? t.value : 1 - t.value),
    );
    final path = Path()..addOval(circle);
    if (grows) {
      path
        ..addRect(all)
        ..fillType = PathFillType.evenOdd;
    }
    canvas
      ..clipPath(path)
      ..drawImageRect(
        before,
        Offset.zero &
            Size(before.width.toDouble(), before.height.toDouble()),
        all,
        Paint(),
      );
  }

  @override
  bool shouldRepaint(_RevealPainter old) =>
      old.before != before || old.from != from || old.grows != grows;
}

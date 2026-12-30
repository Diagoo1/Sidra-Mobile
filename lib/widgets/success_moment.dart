import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../i18n.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';

/// A tick that draws itself with a burst of confetti, shown only after the
/// server has really accepted what the user sent. Closes by itself.
Future<void> showSuccessMoment(BuildContext context, String message) {
  HapticFeedback.mediumImpact();
  return showGeneralDialog<void>(
    context: context,
    barrierDismissible: true,
    barrierLabel: t('إغلاق', 'Close'),
    barrierColor: Colors.black38,
    transitionDuration: const Duration(milliseconds: 220),
    transitionBuilder: (_, a, __, child) => FadeTransition(
      opacity: a,
      child: ScaleTransition(
        scale: CurvedAnimation(parent: a, curve: Curves.easeOutBack)
            .drive(Tween(begin: .85, end: 1)),
        child: child,
      ),
    ),
    pageBuilder: (_, __, ___) => _SuccessMoment(message),
  );
}

class _SuccessMoment extends StatefulWidget {
  final String message;

  const _SuccessMoment(this.message);

  @override
  State<_SuccessMoment> createState() => _SuccessMomentState();
}

class _SuccessMomentState extends State<_SuccessMoment>
    with SingleTickerProviderStateMixin {
  late final AnimationController _c = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 2200),
  );

  @override
  void initState() {
    super.initState();
    _c.forward().whenComplete(() {
      if (mounted && (ModalRoute.of(context)?.isCurrent ?? false)) {
        Navigator.of(context).pop();
      }
    });
  }

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => Center(
        child: Material(
          color: AppColors.cardOf(context),
          borderRadius: BorderRadius.circular(30),
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 300),
            child: Padding(
              padding: const EdgeInsets.fromLTRB(26, 20, 26, 26),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  SizedBox(
                    width: 170,
                    height: 130,
                    child: CustomPaint(
                      painter: _TickPainter(_c, AppColors.primary),
                    ),
                  ),
                  Text(
                    widget.message,
                    textAlign: TextAlign.center,
                    textDirection: english ? TextDirection.ltr : TextDirection.rtl,
                    style: TextStyle(
                      fontSize: 15.5,
                      height: 1.5,
                      fontWeight: FontWeight.w700,
                      color: AppColors.textPrimaryOf(context),
                    ),
                  ),
                ],
              ),
            ),
          ),
        ),
      );
}

class _TickPainter extends CustomPainter {
  final Animation<double> t;
  final Color brand;

  _TickPainter(this.t, this.brand) : super(repaint: t);

  @override
  void paint(Canvas canvas, Size size) {
    final c = size.center(Offset.zero);
    double part(double from, double to) =>
        ((t.value - from) / (to - from)).clamp(0.0, 1.0);

    final pop = Curves.easeOutBack.transform(part(0, .22));
    canvas.drawCircle(c, 38 * pop, Paint()..color = AppColors.accentGreen);

    final path = Path()
      ..moveTo(c.dx - 16, c.dy + 1)
      ..lineTo(c.dx - 4, c.dy + 13)
      ..lineTo(c.dx + 17, c.dy - 12);
    final m = path.computeMetrics().first;
    canvas.drawPath(
      m.extractPath(0, m.length * Curves.easeOut.transform(part(.16, .36))),
      Paint()
        ..color = Colors.white
        ..style = PaintingStyle.stroke
        ..strokeWidth = 6
        ..strokeCap = StrokeCap.round
        ..strokeJoin = StrokeJoin.round,
    );

    final fly = part(.2, .85);
    if (fly == 0 || fly == 1) return;
    final colors = [brand, AppColors.accentGold, AppColors.accentGreen, AppColors.accentRed];
    for (var i = 0; i < 22; i++) {
      final angle = i / 22 * math.pi * 2 + (i.isEven ? .1 : 0);
      final reach = 48 + (i * 17 % 34);
      final out = Curves.easeOutCubic.transform(fly) * reach;
      canvas
        ..save()
        ..translate(c.dx + math.cos(angle) * out,
            c.dy + math.sin(angle) * out + fly * fly * 26)
        ..rotate(angle + fly * 5);
      canvas.drawRRect(
        RRect.fromRectAndRadius(
            const Rect.fromLTWH(-3.5, -2, 7, 4), const Radius.circular(1.5)),
        Paint()..color = colors[i % 4].withValues(alpha: 1 - fly * fly),
      );
      canvas.restore();
    }
  }

  @override
  bool shouldRepaint(_TickPainter old) => false;
}

import 'dart:async';
import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../../app/theme.dart';
import '../../i18n.dart';

/// The four boxes and the ways between them, inside the pill.
const _boxes = 302.0;

enum _OtpState { idle, input, verifying, error, verified }

/// One-Time Code (OTP) Morphing White Pill with All 5 States:
/// 1) Idle: compact white pill («إدخال الرمز» + lock icon)
/// 2) Input: springs out smoothly into 6 crisp digit boxes (fully rounded outer
///    ends) with a sliding active black cursor frame & real numeric keyboard!
/// 3) Verifying: boxes pull together & melt into compact «جاري التحقق» + spinner.
/// 4) Error (the server said no): expands red with flickering horizontal glitch
///    strips (250ms) and staggered falling digits, then resets cleanly!
/// 5) Verified: turns emerald green (#1DB054) «تم التحقق»
///    with check icon + 60 animated confetti pieces bursting from pill edges!
class MorphingOtpPill extends StatefulWidget {
  /// Asks the server about the six digits; null means they are right, else
  /// what to tell the person.
  final Future<String?> Function(String code) check;

  /// After the green moment has been seen.
  final VoidCallback? onVerified;

  /// What the server said, or null while a new code is written.
  final ValueChanged<String?>? onProblem;

  /// Off: the keyboard comes with the first touch, not with the page.
  final bool autofocus;

  const MorphingOtpPill({
    super.key,
    required this.check,
    this.autofocus = true,
    this.onVerified,
    this.onProblem,
  });

  @override
  State<MorphingOtpPill> createState() => _MorphingOtpPillState();
}

class _ConfettiBit {
  final double angle;
  final double dist;
  final double size;
  final bool isBar;
  final Color color;
  final double spin;

  const _ConfettiBit({
    required this.angle,
    required this.dist,
    required this.size,
    required this.isBar,
    required this.color,
    required this.spin,
  });
}

class _MorphingOtpPillState extends State<MorphingOtpPill>
    with TickerProviderStateMixin {
  _OtpState _state = _OtpState.idle;
  final TextEditingController _ctrl = TextEditingController();
  final FocusNode _focusNode = FocusNode();
  late final AnimationController _confettiCtrl;
  late final AnimationController _glitchCtrl;
  late final List<_ConfettiBit> _confetti;
  Timer? _verifyTimer;
  Timer? _errorTimer;

  @override
  void initState() {
    super.initState();
    // Opens into its boxes by itself, so the digits can be written at once.
    _verifyTimer = Timer(const Duration(milliseconds: 420), () {
      if (mounted && _state == _OtpState.idle) _openInput(widget.autofocus);
    });
    _focusNode.addListener(() {
      if (mounted) setState(() {});
    });
    _confettiCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 950),
    );
    _glitchCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 280),
    );
    final rng = math.Random(17);
    const colors = [
      Color(0xFF1DB054),
      Color(0xFF7FD3A6),
      Color(0xFF0E7F3D),
      Color(0xFFA3E635),
    ];
    _confetti = List.generate(60, (i) {
      return _ConfettiBit(
        angle: (i / 60.0) * math.pi * 2 + (rng.nextDouble() - 0.5) * 0.2,
        dist: 42 + rng.nextDouble() * 54,
        size: 4 + rng.nextDouble() * 3.2,
        isBar: i.isOdd,
        color: colors[i % colors.length],
        spin: (rng.nextDouble() - 0.5) * 6,
      );
    });
  }

  @override
  void dispose() {
    _verifyTimer?.cancel();
    _errorTimer?.cancel();
    _ctrl.dispose();
    _focusNode.dispose();
    _confettiCtrl.dispose();
    _glitchCtrl.dispose();
    super.dispose();
  }

  void _openInput([bool focus = true]) {
    if (focus) HapticFeedback.lightImpact();
    setState(() {
      _ctrl.clear();
      _state = _OtpState.input;
    });
    if (!focus) return;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      if (mounted) _focusNode.requestFocus();
    });
  }

  void _onChanged(String raw) {
    final digits = raw
        .replaceAllMapped(
          RegExp('[٠-٩]'),
          (m) => '${m[0]!.codeUnitAt(0) - 0x660}',
        )
        .replaceAll(RegExp(r'[^0-9]'), '');
    if (digits.length == 1) widget.onProblem?.call(null);
    if (digits != _ctrl.text) {
      _ctrl.value = TextEditingValue(
        text: digits.length > 4 ? digits.substring(0, 4) : digits,
        selection: TextSelection.collapsed(
          offset: math.min(digits.length, 4),
        ),
      );
    }
    setState(() {});
    if (_ctrl.text.length == 4 && _state == _OtpState.input) {
      _startVerify(_ctrl.text);
    }
  }

  Future<void> _startVerify(String code) async {
    // The keyboard stays for another try, so nothing jumps.
    HapticFeedback.selectionClick();
    setState(() => _state = _OtpState.verifying);
    // Never quicker than the eye can follow.
    final (problem, _) = await (
      widget.check(code),
      Future<void>.delayed(const Duration(milliseconds: 600)),
    ).wait;
    if (!mounted) return;
    if (problem != null) {
      HapticFeedback.heavyImpact();
      widget.onProblem?.call(problem);
      setState(() => _state = _OtpState.error);
      _glitchCtrl.forward(from: 0.0);
      _errorTimer?.cancel();
      _errorTimer = Timer(const Duration(milliseconds: 750), () {
        if (!mounted) return;
        setState(() {
          _ctrl.clear();
          _state = _OtpState.input;
        });
        _focusNode.requestFocus();
      });
      return;
    }
    HapticFeedback.mediumImpact();
    _focusNode.unfocus();
    setState(() => _state = _OtpState.verified);
    _confettiCtrl.forward(from: 0.0);
    _verifyTimer = Timer(const Duration(milliseconds: 1000), () {
      if (mounted) widget.onVerified?.call();
    });
  }

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final pillBg = AppColors.fillOf(context);
    final boxBg = isDark ? AppColors.darkSurface : Colors.white;

    final targetWidth = switch (_state) {
      _OtpState.idle => 224.0,
      _OtpState.input || _OtpState.error => 318.0,
      _OtpState.verifying => 204.0,
      _OtpState.verified => 210.0,
    };

    return Directionality(
      textDirection: TextDirection.ltr,
      child: FittedBox(
        fit: BoxFit.scaleDown,
        child: Stack(
          alignment: Alignment.center,
          clipBehavior: Clip.none,
          children: [
            // 60-Piece Emerald Confetti Burst Canvas Underneath the Pill!
            if (_state == _OtpState.verified)
              IgnorePointer(
                child: AnimatedBuilder(
                  animation: _confettiCtrl,
                  builder: (_, __) => CustomPaint(
                    size: const Size(340, 170),
                    painter: _OtpConfettiPainter(
                      progress: _confettiCtrl.value,
                      bits: _confetti,
                    ),
                  ),
                ),
              ),

            // Invisible Real Numeric TextField for Native Keyboard + Paste Support
            SizedBox(
              width: 1,
              height: 1,
              child: Opacity(
                opacity: 0.0,
                child: TextField(
                  key: const ValueKey('otp-input'),
                  controller: _ctrl,
                  focusNode: _focusNode,
                  keyboardType: TextInputType.number,
                  maxLength: 4,
                  autofillHints: const [AutofillHints.oneTimeCode],
                  onChanged: _onChanged,
                  decoration: const InputDecoration(counterText: ''),
                ),
              ),
            ),

            // Single Morphing White Pill Container
            AnimatedContainer(
              duration: const Duration(milliseconds: 380),
              curve: Curves.easeOutBack,
              width: targetWidth,
              height: 66,
              padding: const EdgeInsets.all(6),
              clipBehavior: Clip.antiAlias,
              decoration: BoxDecoration(
                color: _state == _OtpState.verified
                    ? const Color(0xFF1DB054)
                    : pillBg,
                borderRadius: BorderRadius.circular(32),
                border: Border.all(color: _state == _OtpState.error ? AppColors.accentRed : Colors.transparent, width: 2),
                boxShadow: [
                  BoxShadow(
                    color: (_state == _OtpState.verified
                            ? const Color(0xFF1DB054)
                            : Colors.black)
                        .withValues(alpha: 0.10),
                    blurRadius: 20,
                    offset: const Offset(0, 8),
                  ),
                ],
              ),
              child: AnimatedSwitcher(
                duration: const Duration(milliseconds: 220),
                switchInCurve: Curves.easeOutCubic,
                switchOutCurve: Curves.easeInCubic,
                child: switch (_state) {
                  _OtpState.idle => GestureDetector(
                      key: const ValueKey('idle'),
                      onTap: () => _openInput(),
                      child: Container(
                        decoration: BoxDecoration(
                          color: boxBg,
                          borderRadius: BorderRadius.circular(26),
                        ),
                        child: Directionality(
                          textDirection: english ? TextDirection.ltr : TextDirection.rtl,
                          child: FittedBox(fit: BoxFit.scaleDown, child: Row(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              Icon(
                                Icons.lock_outline_rounded,
                                size: 18,
                                color: AppColors.accentOf(context),
                              ),
                              const SizedBox(width: 8),
                              Text(
                                t('إدخال الرمز', 'Enter code'),
                                style: TextStyle(
                                  fontSize: 13.8,
                                  fontWeight: FontWeight.w800,
                                  color: AppColors.textPrimaryOf(context),
                                ),
                              ),
                            ],
                          )),
                        ),
                      ),
                    ),
                  _OtpState.input || _OtpState.error => GestureDetector(
                      key: const ValueKey('input'),
                      // Between two boxes counts too.
                      behavior: HitTestBehavior.opaque,
                      onTap: () => _focusNode.requestFocus(),
                      // The boxes keep their size while the pill grows to them.
                      child: OverflowBox(
                        minWidth: _boxes,
                        maxWidth: _boxes,
                        child: _buildDigitBoxes(
                          context: context,
                          boxBg: boxBg,
                          isError: _state == _OtpState.error,
                        ),
                      ),
                    ),
                  _OtpState.verifying => Directionality(
                      key: const ValueKey('verifying'),
                      textDirection: english ? TextDirection.ltr : TextDirection.rtl,
                      child: FittedBox(fit: BoxFit.scaleDown, child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          SizedBox(
                            width: 18,
                            height: 18,
                            child: CircularProgressIndicator(
                              strokeWidth: 2.4,
                              color: AppColors.accentOf(context),
                            ),
                          ),
                          const SizedBox(width: 10),
                          Text(
                            t('جارٍ التحقق...', 'Checking...'),
                            style: TextStyle(
                              fontSize: 13.8,
                              fontWeight: FontWeight.w800,
                              color: AppColors.textPrimaryOf(context),
                            ),
                          ),
                        ],
                      )),
                    ),
                  _OtpState.verified => Directionality(
                      key: const ValueKey('verified'),
                      textDirection: english ? TextDirection.ltr : TextDirection.rtl,
                      child: FittedBox(fit: BoxFit.scaleDown, child: Row(
                        mainAxisSize: MainAxisSize.min,
                        children: [
                          const Icon(
                            Icons.check_circle_rounded,
                            color: Colors.white,
                            size: 20,
                          ),
                          const SizedBox(width: 8),
                          Text(
                            t('تم التحقق بنجاح', 'Verified'),
                            style: const TextStyle(
                              color: Colors.white,
                              fontSize: 14,
                              fontWeight: FontWeight.w800,
                            ),
                          ),
                        ],
                      )),
                    ),
                },
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildDigitBoxes({
    required BuildContext context,
    required Color boxBg,
    required bool isError,
  }) {
    final text = _ctrl.text;
    final activeIdx = text.length.clamp(0, 3);
    const gap = 8.0, boxW = (_boxes - 3 * gap) / 4;

    return Stack(
      children: [
        Row(
          spacing: gap,
          children: List.generate(4, (i) {
            final hasChar = i < text.length;
            final char = hasChar ? text[i] : '';
            final isFirst = i == 0;
            final isLast = i == 3;
            final radius = BorderRadius.horizontal(
              left: Radius.circular(isFirst ? 26 : 12),
              right: Radius.circular(isLast ? 26 : 12),
            );

            return AnimatedContainer(
              duration: const Duration(milliseconds: 180),
              width: boxW,
              height: 50,
              alignment: Alignment.center,
              decoration: BoxDecoration(
                color: isError ? const Color(0xFFF9E1E1) : boxBg,
                borderRadius: radius,
              ),
              child: AnimatedSwitcher(
                duration: const Duration(milliseconds: 170),
                transitionBuilder: (child, anim) => FadeTransition(
                  opacity: anim,
                  child: SlideTransition(
                    position: Tween<Offset>(
                      begin: Offset(0, isError ? 0.55 : 0.35),
                      end: Offset.zero,
                    ).animate(anim),
                    child: child,
                  ),
                ),
                child: Text(
                  hasChar ? char : '•',
                  key: ValueKey('${i}_${char}_$isError'),
                  style: TextStyle(
                    fontFamily: AppTheme.fontArabic, fontFamilyFallback: AppTheme.fontLatin,
                    fontSize: 22,
                    fontWeight: FontWeight.w700,
                    color: isError
                        ? const Color(0xFFDC3F4C)
                        : hasChar
                            ? AppColors.textPrimaryOf(context)
                            : AppColors.textMutedOf(context).withValues(alpha: .45),
                  ),
                ),
              ),
            );
          }),
        ),

        // Sliding Active Cursor Frame (glides cleanly across gaps!)
        if (!isError && text.length < 4 && _focusNode.hasFocus)
          AnimatedPositioned(
            key: const ValueKey('otp-frame'),
            duration: const Duration(milliseconds: 210),
            curve: Curves.easeOutCubic,
            left: activeIdx * (boxW + gap),
            top: 0,
            width: boxW,
            height: 50,
            child: IgnorePointer(
              child: Container(
                decoration: BoxDecoration(
                  borderRadius: BorderRadius.horizontal(
                    left: Radius.circular(activeIdx == 0 ? 26 : 12),
                    right: Radius.circular(activeIdx == 3 ? 26 : 12),
                  ),
                  border: Border.all(
                    color: AppColors.primary,
                    width: 2.2,
                  ),
                ),
              ),
            ),
          ),

        // Error Flickering Horizontal Strips (250ms)
        if (isError)
          Positioned.fill(
            child: IgnorePointer(
              child: AnimatedBuilder(
                animation: _glitchCtrl,
                builder: (_, __) => CustomPaint(
                  painter: _ErrorStripsPainter(progress: _glitchCtrl.value),
                ),
              ),
            ),
          ),
      ],
    );
  }
}

class _ErrorStripsPainter extends CustomPainter {
  final double progress;

  _ErrorStripsPainter({required this.progress});

  @override
  void paint(Canvas canvas, Size size) {
    if (progress >= 0.99) return;
    final fade = (1.0 - progress).clamp(0.0, 1.0);
    final seed = (progress * 8).floor();
    final rng = math.Random(seed + 11);
    final paint = Paint()
      ..color = const Color(0xFFE7B9BD).withValues(alpha: 0.72 * fade);
    for (int i = 0; i < 14; i++) {
      final w = 12 + rng.nextDouble() * 28;
      final x = rng.nextDouble() * (size.width - w);
      final y = rng.nextDouble() * (size.height - 4);
      canvas.drawRect(Rect.fromLTWH(x, y, w, 3.5), paint);
    }
  }

  @override
  bool shouldRepaint(covariant _ErrorStripsPainter old) =>
      old.progress != progress;
}

class _OtpConfettiPainter extends CustomPainter {
  final double progress;
  final List<_ConfettiBit> bits;

  _OtpConfettiPainter({required this.progress, required this.bits});

  @override
  void paint(Canvas canvas, Size size) {
    if (progress <= 0.0 || progress >= 1.0) return;
    final cx = size.width / 2;
    final cy = size.height / 2;
    final burst = Curves.easeOutCubic.transform((progress / 0.45).clamp(0.0, 1.0));
    final gravity = Curves.easeIn.transform(((progress - 0.22) / 0.78).clamp(0.0, 1.0));
    final alpha = (1.0 - ((progress - 0.55) / 0.45).clamp(0.0, 1.0));

    for (final b in bits) {
      final rx = math.cos(b.angle) * (62 + b.dist * burst);
      final ry = math.sin(b.angle) * (20 + b.dist * 0.65 * burst) + gravity * 58;
      final paint = Paint()..color = b.color.withValues(alpha: alpha);
      canvas.save();
      canvas.translate(cx + rx, cy + ry);
      canvas.rotate(b.spin * progress);
      if (b.isBar) {
        canvas.drawRRect(
          RRect.fromRectAndRadius(
            Rect.fromCenter(center: Offset.zero, width: 3, height: 8.5),
            const Radius.circular(1.5),
          ),
          paint,
        );
      } else {
        canvas.drawCircle(Offset.zero, b.size * 0.5, paint);
      }
      canvas.restore();
    }
  }

  @override
  bool shouldRepaint(covariant _OtpConfettiPainter old) =>
      old.progress != progress;
}

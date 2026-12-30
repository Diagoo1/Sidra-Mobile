import '../i18n.dart';
import '../look.dart';
import 'dart:ui';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import 'common.dart';

/// Premium Floating Frosted Glass Dock Bar with Smooth Gliding Active Pill!
/// Properly organized 5 Sidra tabs, motion taken from the Daleel app.
class AppBottomNav extends StatelessWidget {
  final int currentIndex;
  final ValueChanged<int> onTap;

  /// The lit one was pressed.
  final VoidCallback? onAgain;

  const AppBottomNav({
    super.key,
    required this.currentIndex,
    required this.onTap,
    this.onAgain,
  });

  static List<({IconData icon, IconData activeIcon, String label})> get _items => [
    (icon: Icons.home_outlined, activeIcon: Icons.home_rounded, label: t('الرئيسية', 'Home')),
    (icon: Icons.settings_remote_outlined, activeIcon: Icons.settings_remote_rounded, label: t('الريموت', 'Remote')),
    (icon: Icons.photo_library_outlined, activeIcon: Icons.photo_library_rounded, label: t('المكتبة', 'Library')),
    (icon: Icons.settings_outlined, activeIcon: Icons.settings_rounded, label: t('الإعدادات', 'Settings')),
  ];

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    final glassFill = isDark
        ? AppColors.darkRaised.withValues(alpha: 0.84)
        : Colors.white.withValues(alpha: 0.93);
    final pillFill = isDark
        ? AppColors.primary.withValues(alpha: 0.20)
        : AppColors.primarySoft;

    return SafeArea(
      top: false,
      child: Padding(
        padding: const EdgeInsets.fromLTRB(14, 0, 14, 12),
        child: Align(alignment: Alignment.bottomCenter, heightFactor: 1, child: ConstrainedBox(constraints: const BoxConstraints(maxWidth: 560), child: Container(
          decoration: BoxDecoration(
            borderRadius: BorderRadius.circular(28),
            boxShadow: [
              BoxShadow(
                color: isDark
                    ? Colors.black.withValues(alpha: 0.5)
                    : AppColors.nightInk.withValues(alpha: 0.13),
                blurRadius: 28,
                offset: const Offset(0, 10),
              ),
            ],
          ),
          child: ClipRRect(
            borderRadius: BorderRadius.circular(28),
            child: BackdropFilter(
              enabled: Look.it.blur,
              filter: ImageFilter.blur(sigmaX: 22, sigmaY: 22),
              child: Container(
                height: 72,
                padding: const EdgeInsets.all(6),
                decoration: BoxDecoration(
                  color: Look.it.blur ? glassFill : glassFill.withValues(alpha: 1),
                  borderRadius: BorderRadius.circular(28),
                  border: Border.all(
                    color: isDark
                        ? Colors.white.withValues(alpha: 0.14)
                        : Colors.white.withValues(alpha: 0.95),
                    width: 1.3,
                  ),
                ),
                child: Builder(
                  builder: (context) {
                    return Stack(
                      children: [
                        Positioned.fill(
                          child: _GlidingPill(
                            index: currentIndex,
                            count: _items.length,
                            color: pillFill,
                          ),
                        ),
                        Row(
                          children: List.generate(_items.length, (i) {
                            final item = _items[i];
                            final active = i == currentIndex;
                            return Expanded(
                              child: GestureDetector(
                                onTap: () {
                                  if (!active) {
                                    HapticFeedback.selectionClick();
                                    onTap(i);
                                  } else {
                                    onAgain?.call();
                                  }
                                },
                                behavior: HitTestBehavior.opaque,
                                child: Column(
                                  mainAxisAlignment: MainAxisAlignment.center,
                                  children: [
                                    AnimatedScale(
                                      scale: active ? 1.12 : 0.96,
                                      duration:
                                          const Duration(milliseconds: 240),
                                      curve: Curves.easeOutCubic,
                                      // the remote is Sidra's own mark
                                      child: i == 1
                                          ? Mark(active ? 'remote_duotone' : 'remote', size: 23, color: active ? AppColors.accentOf(context) : AppColors.textMutedOf(context))
                                          : Icon(active ? item.activeIcon : item.icon, size: 23, color: active ? AppColors.accentOf(context) : AppColors.textMutedOf(context)),
                                    ),
                                    const SizedBox(height: 3),
                                    AnimatedDefaultTextStyle(
                                      duration:
                                          const Duration(milliseconds: 220),
                                      style: TextStyle(
                                        fontFamily: 'SidraPro',
                                        fontSize: active ? 11.2 : 10.6,
                                        fontWeight: active
                                            ? FontWeight.w700
                                            : FontWeight.w500,
                                        color: active
                                            ? AppColors.accentOf(context)
                                            : AppColors.textMutedOf(context),
                                      ),
                                      child: Text(
                                        item.label,
                                        maxLines: 1,
                                        overflow: TextOverflow.ellipsis,
                                      ),
                                    ),
                                  ],
                                ),
                              ),
                            );
                          }),
                        ),
                      ],
                    );
                  },
                ),
              ),
            ),
          ),
        ))),
      ),
    );
  }
}

/// The mark under the chosen tab. Its front edge leaves first and its back edge
/// follows, so it stretches on the way and settles, and it never passes the
/// ends of the bar. As far from the ends as from the top and bottom, with a
/// corner that runs along the corner of the bar.
class _GlidingPill extends StatefulWidget {
  final int index;
  final int count;
  final Color color;

  const _GlidingPill({
    required this.index,
    required this.count,
    required this.color,
  });

  @override
  State<_GlidingPill> createState() => _GlidingPillState();
}

class _GlidingPillState extends State<_GlidingPill>
    with SingleTickerProviderStateMixin {
  late final _move = AnimationController(
    vsync: this,
    duration: const Duration(milliseconds: 420),
    value: 1,
  );
  late double _fromNear = widget.index.toDouble();
  late double _fromFar = widget.index + 1.0;

  static const _front = Cubic(.2, .8, .2, 1);
  static const _back = Cubic(.45, .05, .15, 1);

  /// Both edges, counted in tabs from the right end.
  (double, double) get _edges {
    final v = _move.value, to = widget.index.toDouble();
    final forward = to >= _fromNear;
    final near = (forward ? _back : _front).transform(v);
    final far = (forward ? _front : _back).transform(v);
    return (
      _fromNear + (to - _fromNear) * near,
      _fromFar + (to + 1 - _fromFar) * far,
    );
  }

  @override
  void didUpdateWidget(_GlidingPill old) {
    super.didUpdateWidget(old);
    if (old.index == widget.index) return;
    // From where it is now, also in the middle of a move.
    final v = _move.value, to = old.index.toDouble();
    final forward = to >= _fromNear;
    final near = _fromNear +
        (to - _fromNear) * (forward ? _back : _front).transform(v);
    final far =
        _fromFar + (to + 1 - _fromFar) * (forward ? _front : _back).transform(v);
    _fromNear = near;
    _fromFar = far;
    _move.forward(from: 0);
  }

  @override
  void dispose() {
    _move.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => RepaintBoundary(
        child: CustomPaint(
          painter: _PillPainter(_move, () => _edges, widget.count, widget.color, Directionality.of(context) == TextDirection.rtl),
        ),
      );
}

class _PillPainter extends CustomPainter {
  final (double, double) Function() edges;
  final int count;
  final Color color;

  final bool rtl;

  _PillPainter(Listenable move, this.edges, this.count, this.color, this.rtl)
      : super(repaint: move);

  @override
  void paint(Canvas canvas, Size size) {
    final (near, far) = edges();
    final tab = size.width / count;
    canvas.drawRRect(
      RRect.fromLTRBR(
        (rtl ? size.width - far * tab : near * tab).clamp(0, size.width),
        0,
        (rtl ? size.width - near * tab : far * tab).clamp(0, size.width),
        size.height,
        const Radius.circular(21),
      ),
      Paint()..color = color,
    );
  }

  @override
  bool shouldRepaint(_PillPainter old) =>
      old.color != color || old.count != count || old.rtl != rtl;
}


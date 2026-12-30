import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_svg/flutter_svg.dart';

import '../app/theme.dart';
import 'folding_page.dart';

/// Gives way a little under the finger. [repeats] keeps sending while held.
class Press extends StatefulWidget {
  final Widget child;
  final VoidCallback? onTap;
  final bool repeats;
  const Press({super.key, required this.child, this.onTap, this.repeats = false});
  @override
  State<Press> createState() => _PressState();
}

class _PressState extends State<Press> {
  bool _down = false;
  Timer? _again;
  void _set(bool v) => setState(() => _down = v);
  void _stop() {
    _again?.cancel();
    if (mounted && _down) _set(false);
  }

  @override
  void dispose() {
    _again?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => GestureDetector(
        behavior: HitTestBehavior.opaque,
        onTapDown: (_) => _set(true),
        onTapUp: (_) => _set(false),
        onTapCancel: () => _set(false),
        onTap: widget.onTap == null
            ? null
            : () {
                HapticFeedback.lightImpact();
                widget.onTap!();
              },
        onLongPressStart: !widget.repeats
            ? null
            : (_) {
                _set(true);
                _again = Timer.periodic(const Duration(milliseconds: 160), (_) {
                  HapticFeedback.selectionClick();
                  widget.onTap?.call();
                });
              },
        onLongPressEnd: widget.repeats ? (_) => _stop() : null,
        onLongPressCancel: widget.repeats ? _stop : null,
        child: AnimatedScale(
          scale: _down && !MediaQuery.disableAnimationsOf(context) ? .96 : 1,
          duration: const Duration(milliseconds: 140),
          curve: Curves.easeOut,
          child: widget.child,
        ),
      );
}

class SoftCard extends StatelessWidget {
  final Widget child;
  final EdgeInsets padding;
  const SoftCard({super.key, required this.child, this.padding = const EdgeInsets.all(16)});
  @override
  Widget build(BuildContext context) => Container(
        padding: padding,
        decoration: BoxDecoration(color: AppColors.cardOf(context), borderRadius: BorderRadius.circular(24), boxShadow: AppColors.cardShadow(context)),
        child: child,
      );
}

class IconBox extends StatelessWidget {
  final Widget icon;
  final bool filled;
  final double size;
  const IconBox(this.icon, {super.key, this.filled = false, this.size = 46});
  @override
  Widget build(BuildContext context) {
    Theme.of(context); // a change of palette must redraw the fixed ones too
    return Container(
        width: size,
        height: size,
        alignment: Alignment.center,
        decoration: BoxDecoration(color: filled ? AppColors.action : AppColors.softTintOf(context), borderRadius: BorderRadius.circular(size / 3)),
        child: IconTheme(data: IconThemeData(color: filled ? AppColors.onAction : AppColors.accentOf(context), size: size * .54), child: icon),
      );
  }
}

/// One of Sidra's own marks, in the colour of the icons around it.
class Mark extends StatelessWidget {
  final String name;
  final double? size;
  final Color? color;
  const Mark(this.name, {super.key, this.size, this.color});
  @override
  Widget build(BuildContext context) {
    final t = IconTheme.of(context);
    return SvgPicture.asset('assets/icons/$name.svg',
        width: size ?? t.size, height: size ?? t.size, colorFilter: ColorFilter.mode(color ?? t.color!, BlendMode.srcIn));
  }
}

/// The soft gradient a page lies on; painted with the page, so it moves with it.
class AppBackdrop extends StatelessWidget {
  final Widget child;
  const AppBackdrop({super.key, required this.child});
  @override
  Widget build(BuildContext context) => DecoratedBox(decoration: BoxDecoration(gradient: AppColors.pageGradient(context)), child: child);
}

/// The ground of a card that can be chosen: white like every card, and ringed
/// by the accent when it is the chosen one.
BoxDecoration pickable(BuildContext context, bool on, {double radius = 20}) => BoxDecoration(
      color: AppColors.cardOf(context),
      borderRadius: BorderRadius.circular(radius),
      border: Border.all(color: on ? AppColors.accentOf(context) : Colors.transparent, width: 2),
      boxShadow: AppColors.cardShadow(context),
    );

/// The head of a page that does not scroll.
class CurvedHeader extends StatelessWidget {
  final Widget child;
  final EdgeInsets padding;
  const CurvedHeader({super.key, required this.child, required this.padding});

  @override
  Widget build(BuildContext context) => AnnotatedRegion<SystemUiOverlayStyle>(
        value: SystemUiOverlayStyle.light.copyWith(statusBarColor: Colors.transparent, systemNavigationBarColor: Colors.transparent),
        child: ClipRRect(
          borderRadius: const BorderRadius.vertical(bottom: Radius.circular(32)),
          child: HeadSurface(
            child: SafeArea(
              bottom: false,
              child: Padding(padding: padding, child: SizedBox(width: double.infinity, child: DefaultTextStyle.merge(style: const TextStyle(color: Colors.white), child: child))),
            ),
          ),
        ),
      );
}

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import '../i18n.dart';
import '../look.dart';
import 'theme_reveal.dart';

/// The one round button used on every coloured head: a soft light disc with no
/// frame, that sinks under the finger. Ported from the Daleel app.
class HeaderButton extends StatefulWidget {
  final Widget icon;
  final String tooltip;
  final VoidCallback? onTap;
  const HeaderButton({super.key, required this.icon, required this.tooltip, this.onTap});

  static Widget back(BuildContext context) =>
      HeaderButton(icon: const Icon(Icons.arrow_back_rounded), tooltip: t('رجوع', 'Back'), onTap: () => Navigator.of(context).maybePop());

  @override
  State<HeaderButton> createState() => _HeaderButtonState();
}

class _HeaderButtonState extends State<HeaderButton> {
  bool _down = false;

  void _press(bool down) {
    if (widget.onTap != null && _down != down) setState(() => _down = down);
  }

  @override
  Widget build(BuildContext context) => Semantics(
        button: true,
        label: widget.tooltip,
        child: GestureDetector(
          behavior: HitTestBehavior.opaque,
          onTapDown: (_) => _press(true),
          onTapUp: (_) => _press(false),
          onTapCancel: () => _press(false),
          onTap: widget.onTap == null
              ? null
              : () {
                  HapticFeedback.lightImpact();
                  widget.onTap!();
                },
          child: AnimatedScale(
            scale: _down ? .88 : 1,
            duration: const Duration(milliseconds: 130),
            curve: Curves.easeOut,
            child: AnimatedContainer(
              width: 42,
              height: 42,
              duration: const Duration(milliseconds: 130),
              decoration: BoxDecoration(shape: BoxShape.circle, color: Colors.white.withValues(alpha: _down ? .28 : .15)),
              child: AnimatedSwitcher(
                duration: const Duration(milliseconds: 220),
                transitionBuilder: (child, a) => ScaleTransition(scale: a, child: FadeTransition(opacity: a, child: child)),
                child: IconTheme(key: ValueKey(widget.tooltip), data: const IconThemeData(color: Colors.white, size: 21), child: widget.icon),
              ),
            ),
          ),
        ),
      );
}

/// Day and night: the new look grows out of this button in a circle, and goes
/// back into it. The sun is gold, the moon white, as in the Daleel app.
class ThemeButton extends StatelessWidget {
  const ThemeButton({super.key});

  @override
  Widget build(BuildContext context) {
    final dark = AppColors.dark(context);
    return HeaderButton(
      icon: dark ? const Icon(Icons.light_mode_rounded, color: Color(0xFFFFD27A)) : const Icon(Icons.dark_mode_rounded),
      tooltip: dark ? t('الوضع الفاتح', 'Light mode') : t('الوضع الليلي', 'Dark mode'),
      onTap: () => ThemeReveal.of(context).change(!dark, button: context, apply: () => Look.it.set(dark: !dark)),
    );
  }
}

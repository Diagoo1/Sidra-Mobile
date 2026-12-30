import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../../app/theme.dart';
import '../../i18n.dart';
import 'gooey_toggle_switch.dart';

/// The palettes' names are Arabic in the theme; these are their English ones.
const _englishNames = {
  'indigo': ('Calm violet', 'Elegant and warm'),
  'sapphire': ('Royal blue', 'Calm, clear and modern'),
  'sidra': ('SIDRA green', 'The SIDRA identity'),
  'rose': ('Modern ruby', 'Bold, warm and rich'),
  'amber': ('Gold', 'Warm and bright'),
  'plum': ('Royal plum', 'Deep and rich, for evening and day'),
};
String _name(AppBrandPalette p) => t(p.name, _englishNames[p.id]?.$1 ?? p.name);
String _subtitle(AppBrandPalette p) => t(p.subtitle, _englishNames[p.id]?.$2 ?? p.subtitle);

class HonkThemeSelection {
  final AppBrandPalette palette;
  final bool isDark;

  const HonkThemeSelection({
    required this.palette,
    required this.isDark,
  });
}

/// 60fps.design — Honk Chat Theme Picker Interaction:
/// - Tactile glossy color swatch orbs with elastic spring bounce & active orbital ring.
/// - Live mini-interface preview card that smoothly ripples from the center outward
///   using a radial circular clip-path flood whenever the user selects a new palette.
/// - Returns [HonkThemeSelection] after popping cleanly so ThemeSwitcher always runs
///   outside the modal route (preventing InheritedElement `_dependents.isEmpty` assertions!).
Future<HonkThemeSelection?> showHonkThemePickerSheet(
  BuildContext context, {
  required String currentPaletteId,
}) {
  return showModalBottomSheet<HonkThemeSelection>(
    context: context,
    isScrollControlled: true,
    backgroundColor: Colors.transparent,
    builder: (ctx) => _HonkThemePickerSheet(
      initialPaletteId: currentPaletteId,
    ),
  );
}

class _HonkThemePickerSheet extends StatefulWidget {
  final String initialPaletteId;

  const _HonkThemePickerSheet({
    required this.initialPaletteId,
  });

  @override
  State<_HonkThemePickerSheet> createState() => _HonkThemePickerSheetState();
}

class _HonkThemePickerSheetState extends State<_HonkThemePickerSheet>
    with SingleTickerProviderStateMixin {
  late AppBrandPalette _previous;
  late AppBrandPalette _selected;
  late final AnimationController _rippleCtrl;
  bool? _previewDark;

  @override
  void initState() {
    super.initState();
    _selected = AppBrandPalette.byId(widget.initialPaletteId);
    _previous = _selected;
    _rippleCtrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 520),
      value: 1.0,
    );
  }

  @override
  void dispose() {
    _rippleCtrl.dispose();
    super.dispose();
  }

  void _pick(AppBrandPalette next) {
    if (next.id == _selected.id) return;
    HapticFeedback.selectionClick();
    setState(() {
      _previous = _selected;
      _selected = next;
    });
    _rippleCtrl.forward(from: 0.0);
  }

  @override
  Widget build(BuildContext context) {
    final isDark =
        _previewDark ?? (Theme.of(context).brightness == Brightness.dark);
    Color night(double light) => HSLColor.fromAHSL(
            1, HSLColor.fromColor(_selected.primary).hue, .12, light)
        .toColor();
    final baseBg = isDark ? night(.17) : AppColors.surface;
    final topTint = Color.lerp(baseBg, _selected.primary, isDark ? 0.12 : 0.10)!;
    final titleInk = isDark ? AppColors.darkTextPrimary : AppColors.textPrimary;
    final subInk =
        isDark ? AppColors.darkTextSecondary : AppColors.textSecondary;

    return Directionality(
      textDirection: english ? TextDirection.ltr : TextDirection.rtl,
      child: ClipRRect(
        borderRadius: const BorderRadius.vertical(top: Radius.circular(32)),
        clipBehavior: Clip.antiAliasWithSaveLayer,
        child: AnimatedContainer(
          duration: const Duration(milliseconds: 380),
          curve: Curves.easeOutCubic,
          decoration: BoxDecoration(
            gradient: LinearGradient(
              colors: [topTint, baseBg],
              begin: Alignment.topCenter,
              end: Alignment.bottomCenter,
            ),
          ),
          child: SafeArea(
            top: false,
            child: Padding(
              padding: const EdgeInsets.fromLTRB(20, 14, 20, 22),
              child: Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Container(
                    width: 44,
                    height: 4,
                    decoration: BoxDecoration(
                      color: isDark
                          ? Colors.white.withValues(alpha: 0.28)
                          : AppColors.border,
                      borderRadius: BorderRadius.circular(10),
                    ),
                  ),
                  const SizedBox(height: 16),
                  Text(
                    t('لون واجهة التطبيق', 'App colour'),
                    style: TextStyle(
                      fontSize: 18,
                      fontWeight: FontWeight.w800,
                      color: titleInk,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    t('اختر لون سِدرة المفضل لديك', 'Choose your favourite SIDRA colour'),
                    style: TextStyle(
                      fontSize: 12.2,
                      color: subInk,
                    ),
                  ),
                  const SizedBox(height: 18),

                  // Live Honk Radial-Flood Preview Card (smooth saveLayer anti-aliasing!)
                  ClipRRect(
                    borderRadius: BorderRadius.circular(24),
                    clipBehavior: Clip.antiAliasWithSaveLayer,
                    child: SizedBox(
                      height: 158,
                      width: double.infinity,
                      child: Stack(
                        fit: StackFit.expand,
                        children: [
                          _MiniInterfacePreview(
                            palette: _previous,
                            isDark: isDark,
                          ),
                          AnimatedBuilder(
                            animation: _rippleCtrl,
                            builder: (_, child) {
                              final t = Curves.easeOutCubic
                                  .transform(_rippleCtrl.value);
                              return ClipPath(
                                clipper: _RadialFloodClipper(progress: t),
                                child: child,
                              );
                            },
                            child: _MiniInterfacePreview(
                              palette: _selected,
                              isDark: isDark,
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),

                const SizedBox(height: 14),

                // Clean Standard Brand Switch (GooeyToggleSwitch) for Dark/Light preview
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: [
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Text(
                          t('مظهر الإضاءة', 'Appearance'),
                          style: TextStyle(
                            fontSize: 13.5,
                            fontWeight: FontWeight.w800,
                            color: isDark
                                ? Colors.white
                                : AppColors.textPrimary,
                          ),
                        ),
                        Text(
                          isDark ? t('الوضع الليلي الهادئ', 'Calm night mode') : t('الوضع النهاري المشرق', 'Bright day mode'),
                          style: TextStyle(
                            fontSize: 11,
                            color: isDark
                                ? Colors.white60
                                : AppColors.textSecondary,
                          ),
                        ),
                      ],
                    ),
                    GooeyToggleSwitch(
                      value: isDark,
                      activeColor: _selected.primary,
                      onChanged: (nextDark) {
                        setState(() => _previewDark = nextDark);
                      },
                    ),
                  ],
                ),

                const SizedBox(height: 10),

                // Tactile Honk Swatch Strip with Elastic Spring Bounce
                SizedBox(
                  height: 76,
                  child: Row(
                    mainAxisAlignment: MainAxisAlignment.spaceEvenly,
                    children: AppBrandPalette.all.map((p) {
                      final active = p.id == _selected.id;
                      return GestureDetector(
                        onTap: () => _pick(p),
                        child: AnimatedScale(
                          scale: active ? 1.16 : 0.94,
                          duration: const Duration(milliseconds: 340),
                          curve: Curves.elasticOut,
                          child: Column(
                            mainAxisSize: MainAxisSize.min,
                            children: [
                              AnimatedContainer(
                                duration: const Duration(milliseconds: 260),
                                width: 48,
                                height: 48,
                                padding: const EdgeInsets.all(3.5),
                                decoration: BoxDecoration(
                                  shape: BoxShape.circle,
                                  border: Border.all(
                                    color: active
                                        ? p.primary
                                        : Colors.transparent,
                                    width: 2.5,
                                  ),
                                ),
                                child: Container(
                                  decoration: BoxDecoration(
                                    shape: BoxShape.circle,
                                    gradient: LinearGradient(
                                      colors: [p.primaryLight, p.primaryDeep],
                                      begin: Alignment.topLeft,
                                      end: Alignment.bottomRight,
                                    ),
                                    boxShadow: active
                                        ? [
                                            BoxShadow(
                                              color: p.primary
                                                  .withValues(alpha: 0.42),
                                              blurRadius: 12,
                                              offset: const Offset(0, 4),
                                            ),
                                          ]
                                        : null,
                                  ),
                                  child: active
                                      ? const Icon(
                                          Icons.check_rounded,
                                          color: Colors.white,
                                          size: 22,
                                        )
                                      : null,
                                ),
                              ),
                            ],
                          ),
                        ),
                      );
                    }).toList(),
                  ),
                ),

                // Active Palette Name & Fixed-Sections Clarification
                AnimatedSwitcher(
                  duration: const Duration(milliseconds: 240),
                  child: Column(
                    key: ValueKey(_selected.id),
                    children: [
                      Text(
                        _name(_selected),
                        style: TextStyle(
                          fontSize: 16.5,
                          fontWeight: FontWeight.w800,
                          color: AppColors.readable(context, _selected.primary),
                        ),
                      ),
                      const SizedBox(height: 2),
                      Text(
                        _subtitle(_selected),
                        style: TextStyle(
                          fontSize: 12,
                          color: subInk,
                        ),
                      ),
                    ],
                  ),
                ),
                const SizedBox(height: 16),

                // Uniform 48px/16px Confirm Button
                SizedBox(
                  width: double.infinity,
                  height: 48,
                  child: ElevatedButton.icon(
                    onPressed: () {
                      HapticFeedback.mediumImpact();
                      Navigator.of(context).pop(
                        HonkThemeSelection(
                          palette: _selected,
                          isDark: isDark,
                        ),
                      );
                    },
                    style: ElevatedButton.styleFrom(
                      backgroundColor:
                          AppColors.softPair(_selected, dark: isDark).$1,
                      foregroundColor:
                          AppColors.softPair(_selected, dark: isDark).$2,
                      elevation: 0,
                      shape: RoundedRectangleBorder(
                        borderRadius: BorderRadius.circular(16),
                      ),
                    ),
                    icon: const Icon(Icons.palette_rounded, size: 18),
                    label: Text(
                      t('تطبيق «${_selected.name}»', 'Apply “${_name(_selected)}”'),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(
                        fontSize: 14,
                        fontWeight: FontWeight.w800,
                      ),
                    ),
                  ),
                ),
              ],
            ),
          ),
        ),
        ),
      ),
    );
  }
}

class _MiniInterfacePreview extends StatelessWidget {
  final AppBrandPalette palette;
  final bool isDark;

  const _MiniInterfacePreview({
    required this.palette,
    required this.isDark,
  });

  @override
  Widget build(BuildContext context) {
    Color night(double light) => HSLColor.fromAHSL(
            1, HSLColor.fromColor(palette.primary).hue, .12, light)
        .toColor();
    final surface = isDark ? night(.21) : Colors.white;
    final subBg = isDark ? night(.13) : const Color(0xFFF4F5FB);
    final ink = isDark ? Colors.white : const Color(0xFF14122B);

    return Container(
      color: subBg,
      child: Column(
        children: [
          // Mini Curved Header
          Container(
            height: 76,
            padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
            decoration: BoxDecoration(
              gradient: LinearGradient(
                colors: [palette.primary, palette.primaryLight],
                begin: Alignment.topRight,
                end: Alignment.bottomLeft,
              ),
              borderRadius: const BorderRadius.vertical(
                bottom: Radius.circular(22),
              ),
            ),
            child: Row(
              children: [
                Container(
                  width: 34,
                  height: 34,
                  decoration: BoxDecoration(
                    color: Colors.white.withValues(alpha: 0.22),
                    borderRadius: BorderRadius.circular(11),
                  ),
                  child: const Icon(
                    Icons.home_rounded,
                    color: Colors.white,
                    size: 18,
                  ),
                ),
                const SizedBox(width: 10),
                Expanded(
                  child: Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        t('سِدرة', 'SIDRA'),
                        style: const TextStyle(
                          color: Colors.white,
                          fontSize: 14,
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                      Text(
                        t('معاينة مباشرة للون الواجهة', 'Live colour preview'),
                        style: TextStyle(color: const Color(0xE6FFFFFF), fontSize: 10.5),
                      ),
                    ],
                  ),
                ),
                Container(
                  padding: const EdgeInsets.symmetric(
                    horizontal: 10,
                    vertical: 5,
                  ),
                  decoration: BoxDecoration(
                    color: Colors.white.withValues(alpha: 0.22),
                    borderRadius: BorderRadius.circular(10),
                  ),
                  child: const Icon(
                    Icons.notifications_rounded,
                    color: Colors.white,
                    size: 16,
                  ),
                ),
              ],
            ),
          ),
          // Mini Card Preview inside body
          Expanded(
            child: Padding(
              padding: const EdgeInsets.fromLTRB(14, 10, 14, 10),
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 12),
                decoration: BoxDecoration(
                  color: surface,
                  borderRadius: BorderRadius.circular(16),
                ),
                child: Row(
                  children: [
                    Container(
                      width: 36,
                      height: 36,
                      decoration: BoxDecoration(
                        color: isDark
                            ? palette.primarySoftDark
                            : palette.primarySoft,
                        borderRadius: BorderRadius.circular(11),
                      ),
                      child: Icon(
                        Icons.tv_rounded,
                        color: AppColors.readable(context, palette.primary),
                        size: 20,
                      ),
                    ),
                    const SizedBox(width: 10),
                    Expanded(
                      child: Column(
                        mainAxisAlignment: MainAxisAlignment.center,
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            t('تلفزيون الصالة', 'Living room TV'),
                            style: TextStyle(
                              fontSize: 12.5,
                              fontWeight: FontWeight.w800,
                              color: ink,
                            ),
                          ),
                          Text(
                            t('متصل', 'Connected'),
                            style: TextStyle(
                              fontSize: 10.5,
                              color: ink.withValues(alpha: 0.6),
                            ),
                          ),
                        ],
                      ),
                    ),
                    Container(
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 6,
                      ),
                      decoration: BoxDecoration(
                        color: AppColors.softPair(palette, dark: isDark).$1,
                        borderRadius: BorderRadius.circular(11),
                      ),
                      child: Text(
                        t('تحكّم', 'Control'),
                        style: TextStyle(
                          color: AppColors.softPair(palette, dark: isDark).$2,
                          fontSize: 11,
                          fontWeight: FontWeight.w800,
                        ),
                      ),
                    ),
                  ],
                ),
              ),
            ),
          ),
        ],
      ),
    );
  }
}

class _RadialFloodClipper extends CustomClipper<Path> {
  final double progress;

  _RadialFloodClipper({required this.progress});

  @override
  Path getClip(Size size) {
    final center = Offset(size.width * 0.5, size.height * 0.5);
    final maxR = math.sqrt(size.width * size.width + size.height * size.height);
    return Path()
      ..addOval(Rect.fromCircle(center: center, radius: maxR * progress));
  }

  @override
  bool shouldReclip(covariant _RadialFloodClipper old) =>
      old.progress != progress;
}

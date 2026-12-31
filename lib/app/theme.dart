import 'package:flutter/material.dart';

import '../i18n.dart';

import 'transitions.dart';

/// User-selectable brand color palette (Honk Theme Picker).
/// Applies app-wide while preserving dedicated semantic colors for
/// Religious Hub, Ikram Al-Mawta, Charities, Emergency, and WhatsApp.
class AppBrandPalette {
  final String id;
  final String nameAr;
  final String subtitleAr;
  final Color primary;
  final Color primaryLight;
  final Color primaryDeep;
  final Color primarySoft;
  final Color primarySoftDark;
  final Color onboardingTail;

  const AppBrandPalette({
    required this.id,
    required this.nameAr,
    required this.subtitleAr,
    required this.primary,
    required this.primaryLight,
    required this.primaryDeep,
    required this.primarySoft,
    required this.primarySoftDark,
    required this.onboardingTail,
  });

  String get name => switch (id) { 'indigo' => t(nameAr, 'Calm violet'), 'sapphire' => t(nameAr, 'Royal blue'), 'sidra' => t(nameAr, 'Sidra green'), 'rose' => t(nameAr, 'Modern ruby'), 'amber' => t(nameAr, 'Gold'), _ => t(nameAr, 'Royal plum') };
  String get subtitle => switch (id) { 'indigo' => t(subtitleAr, 'Elegant and warm'), 'sapphire' => t(subtitleAr, 'Calm, clear, modern'), 'sidra' => t(subtitleAr, 'The Sidra identity'), 'rose' => t(subtitleAr, 'Bold, warm, refined'), 'amber' => t(subtitleAr, 'Warm and bright'), _ => t(subtitleAr, 'Deep, for day and evening') };

  static const AppBrandPalette indigo = AppBrandPalette(
    id: 'indigo',
    nameAr: 'بنفسجي هادئ',
    subtitleAr: 'أنيق ودافئ',
    primary: Color(0xFF6B60E6),
    primaryLight: Color(0xFF8C83F0),
    primaryDeep: Color(0xFF5A4FD8),
    primarySoft: Color(0xFFEBE9FD),
    primarySoftDark: Color(0xFF282356),
    onboardingTail: Color(0xFFC5C0FA),
  );

  static const AppBrandPalette sapphire = AppBrandPalette(
    id: 'sapphire',
    nameAr: 'أزرق ملكي',
    subtitleAr: 'هادئ وواضح وعصري',
    primary: Color(0xFF2563EB),
    primaryLight: Color(0xFF558BF5),
    primaryDeep: Color(0xFF1D4ED8),
    primarySoft: Color(0xFFE8F0FE),
    primarySoftDark: Color(0xFF172554),
    onboardingTail: Color(0xFFBFDBFE),
  );

  static const AppBrandPalette sidra = AppBrandPalette(
    id: 'sidra',
    nameAr: 'أخضر سِدرة',
    subtitleAr: 'هوية سِدرة',
    primary: Color(0xFF0D9488),
    primaryLight: Color(0xFF2CB5A8),
    primaryDeep: Color(0xFF0F766E),
    primarySoft: Color(0xFFE5F8F6),
    primarySoftDark: Color(0xFF134E4A),
    onboardingTail: Color(0xFF99F6E4),
  );

  static const AppBrandPalette rose = AppBrandPalette(
    id: 'rose',
    nameAr: 'ياقوتي عصري',
    subtitleAr: 'جريء ودافئ بلمسة فخامة',
    primary: Color(0xFFD6336C),
    primaryLight: Color(0xFFEC5B8B),
    primaryDeep: Color(0xFFB51F55),
    primarySoft: Color(0xFFFDEAF1),
    primarySoftDark: Color(0xFF4A1027),
    onboardingTail: Color(0xFFFBCFE8),
  );

  static const AppBrandPalette amber = AppBrandPalette(
    id: 'amber',
    nameAr: 'ذهبي',
    subtitleAr: 'دافئ ومشرق بلمسة أصيلة',
    primary: Color(0xFFD97706),
    primaryLight: Color(0xFFF09D2D),
    primaryDeep: Color(0xFFB45309),
    primarySoft: Color(0xFFFEF3DC),
    primarySoftDark: Color(0xFF452406),
    onboardingTail: Color(0xFFFDE68A),
  );

  static const AppBrandPalette plum = AppBrandPalette(
    id: 'plum',
    nameAr: 'برقوقي ملكي',
    subtitleAr: 'عميق وفاخر للمساء والنهار',
    primary: Color(0xFF8B3DFF),
    primaryLight: Color(0xFFA96BFF),
    primaryDeep: Color(0xFF6F22E0),
    primarySoft: Color(0xFFF2E8FF),
    primarySoftDark: Color(0xFF2E1454),
    onboardingTail: Color(0xFFDDD6FE),
  );

  static const List<AppBrandPalette> all = [
    sidra,
    indigo,
    sapphire,
    rose,
    amber,
    plum,
  ];

  static AppBrandPalette byId(String id) =>
      all.firstWhere((p) => p.id == id, orElse: () => sidra);
}

/// Live brand color & typography tokens.
/// Switching [activePalette] immediately updates the app's primary interface colors
/// while preserving fixed semantic sections (Religious Hub, Ikram Al-Mawta, Emergency, etc.).
class AppColors {
  AppColors._();

  static AppBrandPalette _activePalette = AppBrandPalette.sidra;

  static AppBrandPalette get activePalette => _activePalette;

  /// For what is drawn outside the pages, such as the player's notification.
  static final ValueNotifier<String> paletteId =
      ValueNotifier(AppBrandPalette.sidra.id);

  static void setPaletteById(String id) {
    _activePalette = AppBrandPalette.byId(id);
    paletteId.value = _activePalette.id;
  }

  // Dynamic Brand Palette (updates live from Honk Theme Picker!)
  static Color get primary => _activePalette.primary;
  static Color get primaryLight => _activePalette.primaryLight;
  static Color get primaryDeep => _activePalette.primaryDeep;
  static Color get primarySoft => _activePalette.primarySoft;
  static Color get primarySoftDark => _dark.tint;

  // Surfaces (Crisp Cool White Canvas + Pure White Floating Cards)
  static bool get _sidra => _activePalette.id == 'sidra';
  static Color get scaffoldBg => Color(_sidra ? 0xFFEAF5F4 : 0xFFEDEFF6);
  static const Color surface = Color(0xFFFFFFFF);
  // a breath of blue, never the accent's own colour: the accent lies on it
  static const Color inputFill = Color(0xFFEDF2F8);
  static const Color border = Color(0xFFDFE7EF);

  // Dark Mode Surfaces
  // A calm charcoal that carries a breath of the chosen colour, light enough
  // for cards to stand out without frames and for small text to stay readable.
  static final Map<String, _DarkTones> _darkTones = {};
  static _DarkTones get _dark =>
      _darkTones[_activePalette.id] ??= _sidra ? _DarkTones.sidra() : _DarkTones(_activePalette.primary);

  static Color get darkScaffoldBg => _dark.scaffold;
  static Color get darkSurface => _dark.surface;
  static Color get darkRaised => _dark.raised;
  static Color get darkBorder => _dark.border;

  /// Near black with a breath of the palette, to lay under text on photos.
  static Color get nightInk => HSLColor.fromAHSL(
          1, HSLColor.fromColor(_activePalette.primary).hue, .42, .12)
      .toColor();

  /// Set by the app while it builds; for the few places without a context.
  static bool isDark = false;

  // Typography Ink
  static const Color textPrimary = Color(0xFF102433);
  static const Color textSecondary = Color(0xFF45606E);
  static const Color textMuted = Color(0xFF5F7883);

  static const Color darkTextPrimary = Color(0xFFF6F6FA);
  static Color get darkTextSecondary => _dark.textSecondary;
  static Color get darkTextMuted => _dark.textMuted;

  // Fixed Semantic Accents (never altered by user theme choice)
  static const Color accentRed = Color(0xFFE6485D);
  static const Color accentRedSoft = Color(0xFFFFF1F3);
  static const Color accentBlue = Color(0xFF3D8BF2);
  static const Color accentGold = Color(0xFFF3B73F);

  /// Gold words on a coloured header: paler in the light theme, where the
  /// header itself may be golden.
  static Color get goldOnHeader =>
      isDark ? const Color(0xFFFAD27F) : const Color(0xFFFFF6DC);
  static const Color accentGoldSoft = Color(0xFFFFF8E6);
  static const Color accentGreen = Color(0xFF18A969);
  static const Color accentGreenSoft = Color(0xFFE6F8EF);
  static const Color callGreen = Color(0xFF26C159);
  static const Color whatsapp = Color(0xFF25D366);
  static const Color darkNavyIcon = Color(0xFF10132A);

  // Dynamic Brand Gradients
  static LinearGradient get onboardingGradient => LinearGradient(
        colors: [
          _under(_activePalette.primaryDeep, 6.4),
          _under(_activePalette.primary, 6),
          _under(_activePalette.primaryLight, 5.6),
        ],
        begin: Alignment.topCenter,
        end: Alignment.bottomCenter,
      );

  // the two colours of the identity, blue into green, in both lights
  static LinearGradient get headerGradient => _sidra
      ? LinearGradient(colors: isDark ? const [Color(0xFF14415C), Color(0xFF115E59)] : const [Color(0xFF12607F), Color(0xFF0F766E), Color(0xFF0D9488)], begin: Alignment.topRight, end: Alignment.bottomLeft)
      : LinearGradient(
        colors: isDark
            ? _dark.header
            : [
                _under(_activePalette.primary, 6.3),
                _under(Color.lerp(_activePalette.primary,
                    _activePalette.primaryLight, .6)!, 5.9),
              ],
        begin: Alignment.topCenter,
        end: Alignment.bottomCenter,
      );

  /// The fill of anything pressed or chosen: a light, quiet touch of the
  /// brand colour rather than the full one, easy on the eye.
  static Color get action => isDark ? _dark.action : _lightAction;

  /// Text and icons on [action] and [buttonGradient].
  static Color get onAction => isDark ? _dark.onAction : _onLightAction;

  static Color get _lightAction =>
      Color.lerp(Colors.white, _activePalette.primary, .24)!;

  static Color get _onLightAction => softPair(_activePalette, dark: false).$2;

  /// A switch that is on: the brand colour, softened.
  static Color get switchOn => isDark
      ? Color.lerp(_dark.action, _dark.accent, .38)!
      : Color.lerp(_activePalette.primary, Colors.white, .22)!;

  /// Soft fill and text for a palette that is only being tried out.
  static (Color, Color) softPair(AppBrandPalette p, {required bool dark}) {
    if (dark) {
      final h = HSLColor.fromColor(p.primary);
      Color t(double s, double l) =>
          HSLColor.fromAHSL(1, h.hue, s, l).toColor();
      return (t((h.saturation * .5).clamp(.26, .44), .37), t(.60, .95));
    }
    final fill = Color.lerp(Colors.white, p.primary, .24)!;
    var ink = HSLColor.fromColor(p.primaryDeep);
    while (_contrast(ink.toColor(), fill) < 5.5 && ink.lightness > .1) {
      ink = ink.withLightness(ink.lightness - .02);
    }
    return (fill, ink.toColor());
  }

  static double _contrast(Color a, Color b) {
    final x = a.computeLuminance() + .05, y = b.computeLuminance() + .05;
    return x > y ? x / y : y / x;
  }

  static LinearGradient get buttonGradient => LinearGradient(
        colors: [
          action,
          Color.lerp(action, isDark ? _dark.accent : Colors.white, .14)!,
        ],
        begin: Alignment.centerRight,
        end: Alignment.centerLeft,
      );

  static LinearGradient get brandGradient => buttonGradient;

  // Fixed Semantic Gradients (Emergency, Prayer/Religious)
  static const LinearGradient emergencyGradient = LinearGradient(
    colors: [Color(0xFFE6485D), Color(0xFFC82848)],
    begin: Alignment.topRight,
    end: Alignment.bottomLeft,
  );

  /// Quiet deep cards: a verse, a card to share. Follows the palette.
  static LinearGradient get prayerGradient => prayerGradientFor(dark: isDark);

  static LinearGradient prayerGradientFor({required bool dark}) =>
      LinearGradient(
        colors: dark
            ? _dark.header
            : [
                _under(_activePalette.primaryDeep, 6.4),
                _under(_activePalette.primary, 6),
              ],
        begin: Alignment.topRight,
        end: Alignment.bottomLeft,
      );

  /// Behind every page: a breath of green into a breath of blue.
  static LinearGradient pageGradient(BuildContext context) {
    final night = Theme.of(context).brightness == Brightness.dark;
    final green = _activePalette.primary, blue = _sidra ? const Color(0xFF2176C7) : _activePalette.primaryLight;
    final base = night ? darkScaffoldBg : Colors.white;
    Color mix(Color c, double a) => Color.alphaBlend(c.withValues(alpha: a), base);
    return LinearGradient(
      begin: Alignment.topRight,
      end: Alignment.bottomLeft,
      colors: [mix(green, night ? .13 : .10), mix(blue, night ? .06 : .05), mix(blue, night ? .16 : .12)],
    );
  }

  static bool dark(BuildContext context) => Theme.of(context).brightness == Brightness.dark;

  static Color bgOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark
          ? darkScaffoldBg
          : scaffoldBg;

  static Color cardOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark ? darkSurface : surface;

  /// Fields, chips and quiet buttons lying on a card.
  static Color fillOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark ? darkRaised : inputFill;

  /// A colour of its own (an icon's, a tag's) lifted at night so it is seen.
  static Color readable(BuildContext context, Color color) {
    if (Theme.of(context).brightness != Brightness.dark) {
      return _under(color, 5.6);
    }
    var h = HSLColor.fromColor(color);
    if (h.lightness < .70) h = h.withLightness(.70);
    while (_contrast(h.toColor(), _dark.raised) < 5 && h.lightness < .95) {
      h = h.withLightness(h.lightness + .02);
    }
    return h.toColor();
  }

  /// The same colour, only as deep as white words need it to be; and the
  /// other way round, deep enough to be read on white.
  static Color _under(Color color, double contrast) {
    var h = HSLColor.fromColor(color);
    while (_contrast(h.toColor(), Colors.white) < contrast &&
        h.lightness > .08) {
      h = h.withLightness(h.lightness - .01);
    }
    return h.toColor();
  }

  /// [color], only as deep as white words on it need.
  static Color get mainButton => deep(_activePalette.primary);
  static Color deep(Color color) => _under(color, 4.7);

  /// Gold for stars: deeper on white, where the bright one gets lost.
  static Color starOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark
          ? accentGold
          : const Color(0xFFC07F04);

  /// A calm button in a colour with a meaning of its own (WhatsApp, a call,
  /// an ambulance): its fill, and the words and icons on it.
  static (Color, Color) softOf(BuildContext context, Color color) {
    final h = HSLColor.fromColor(color);
    if (Theme.of(context).brightness == Brightness.dark) {
      final s = h.saturation.clamp(.0, .46);
      return (
        HSLColor.fromAHSL(1, h.hue, s, .27).toColor(),
        HSLColor.fromAHSL(1, h.hue, h.saturation.clamp(.0, .62), .86).toColor(),
      );
    }
    final fill = Color.lerp(Colors.white, color, .26)!;
    var ink = h;
    while (_contrast(ink.toColor(), fill) < 5.2 && ink.lightness > .08) {
      ink = ink.withLightness(ink.lightness - .01);
    }
    return (fill, ink.toColor());
  }

  /// Words and icons on a full colour: white, or a deep shade of the colour
  /// itself where white would be lost.
  static Color onColour(Color fill) => _contrast(Colors.white, fill) >= 3.4
      ? Colors.white
      : HSLColor.fromColor(fill).withLightness(.13).toColor();

  static ButtonStyle softButton(BuildContext context, Color color) {
    final (fill, ink) = softOf(context, color);
    return ElevatedButton.styleFrom(backgroundColor: fill, foregroundColor: ink);
  }

  /// The chosen one among tabs on a coloured header, and its words. At night
  /// a pale tone instead of glaring white.
  static Color get headerPill => isDark ? _dark.pill : Colors.white;
  static Color get onHeaderPill =>
      isDark ? _dark.onPill : _under(_activePalette.primary, 5.6);

  /// Search fields and choices lying on a coloured header.
  static Color get headerField => isDark ? _dark.surface : Colors.white;

  /// The brand colour for text and icons, readable on the page and on cards.
  static Color accentOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark
          ? _dark.accent
          : _lightInk;

  /// The colour of the app for words on a white thing, in the dark too.
  static Color get accentOnWhite => _lightInk;
  static Color get _lightInk => _under(_activePalette.primary, 5.6);

  static Color borderOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark ? darkBorder : border;

  static Color textPrimaryOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark
          ? darkTextPrimary
          : textPrimary;

  static Color textSecondaryOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark
          ? darkTextSecondary
          : textSecondary;

  static Color textMutedOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark
          ? darkTextMuted
          : textMuted;

  static Color softTintOf(BuildContext context) =>
      Theme.of(context).brightness == Brightness.dark
          ? primarySoftDark
          : primarySoft;

  static List<BoxShadow> cardShadow(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return [
      BoxShadow(
        color: isDark
            ? Colors.black.withValues(alpha: 0.22)
            : _activePalette.primaryDeep.withValues(alpha: 0.12),
        blurRadius: 24,
        offset: const Offset(0, 8),
      ),
    ];
  }

  static List<BoxShadow> softShadow(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return [
      BoxShadow(
        color: isDark
            ? Colors.black.withValues(alpha: 0.16)
            : const Color(0xFF14122B).withValues(alpha: 0.05),
        blurRadius: 16,
        offset: const Offset(0, 5),
      ),
    ];
  }

  static List<BoxShadow> get buttonGlow => [
        BoxShadow(
          color: Colors.black.withValues(alpha: isDark ? .16 : .07),
          blurRadius: 14,
          offset: const Offset(0, 5),
        ),
      ];
}

/// Dark surfaces and inks worked out from one brand colour, so each of the
/// six colours gets a dark mode of its own.
class _DarkTones {
  final Color scaffold, surface, raised, border, tint;
  final Color pill, onPill;
  final Color accent, textSecondary, textMuted, action, onAction;
  final List<Color> header;

  _DarkTones._(HSLColor c, Color brand)
      : scaffold = _tone(c, .15, .135),
        surface = _tone(c, .15, .195),
        raised = _tone(c, .15, .255),
        border = _tone(c, .14, .27),
        tint = Color.alphaBlend(
            brand.withValues(alpha: .26), _tone(c, .15, .20)),
        pill = _tone(c, c.saturation.clamp(.20, .42), .82),
        onPill = _tone(c, c.saturation.clamp(.30, .55), .20),
        accent = _tone(c, c.saturation.clamp(.55, .95), .80),
        action = AppColors._under(
            _tone(c, (c.saturation * .5).clamp(.26, .44), .37), 7.6),
        onAction = _tone(c, .60, .95),
        textSecondary = _tone(c, .14, .82),
        textMuted = _tone(c, .11, .70),
        header = [
          AppColors._under(
              _tone(c, (c.saturation * .62).clamp(.36, .58), .36), 7.6),
          _tone(c, (c.saturation * .52).clamp(.30, .50), .29),
        ];

  /// Sidra's night is the navy of its site, not a shade worked out from the green.
  _DarkTones.sidra()
      : scaffold = const Color(0xFF0C1B27),
        surface = const Color(0xFF163043),
        raised = const Color(0xFF1E3D53),
        border = const Color(0xFF25475E),
        tint = const Color(0xFF17424B),
        pill = const Color(0xFF9DDBD2),
        onPill = const Color(0xFF102433),
        accent = const Color(0xFF9DDBD2),
        action = const Color(0xFF1F5F5B),
        onAction = const Color(0xFFF0FAF9),
        textSecondary = const Color(0xFFC3D8DC),
        textMuted = const Color(0xFFA3BEC5),
        header = const [Color(0xFF102433), Color(0xFF115E59)];

  factory _DarkTones(Color brand) => _DarkTones._(HSLColor.fromColor(brand), brand);

  static Color _tone(HSLColor c, double s, double l) =>
      HSLColor.fromAHSL(1, c.hue, s, l).toColor();
}

class AppTheme {
  AppTheme._();

  static const String fontArabic = 'SidraPro';

  /// Draws every Latin letter, which the two fonts above and below leave out,
  /// and any Arabic letter that would be missing from them.
  static const List<String> fontLatin = ['SidraPro'];

  static ThemeData get light => _build(Brightness.light);
  static ThemeData get dark => _build(Brightness.dark);

  static ThemeData _build(Brightness brightness) {
    final isDark = brightness == Brightness.dark;
    final surface = isDark ? AppColors.darkSurface : AppColors.surface;
    final border = isDark ? AppColors.darkBorder : AppColors.border;
    final textPrimary =
        isDark ? AppColors.darkTextPrimary : AppColors.textPrimary;
    final textMuted = isDark ? AppColors.darkTextMuted : AppColors.textMuted;
    final brand = AppColors.primary;

    final base = ThemeData(
      useMaterial3: true,
      brightness: brightness,
      fontFamily: fontArabic, fontFamilyFallback: fontLatin,
      colorScheme: ColorScheme.fromSeed(
        seedColor: brand,
        brightness: brightness,
        primary: brand,
        secondary: AppColors.accentBlue,
        error: AppColors.accentRed,
        surface: surface,
      ),
      // the gradient of AppBackdrop, painted with each page, shows through
      scaffoldBackgroundColor: Colors.transparent,
      pageTransitionsTheme: const PageTransitionsTheme(
        builders: {
          TargetPlatform.android: AppPageTransitions(),
          TargetPlatform.iOS: AppPageTransitions(),
          TargetPlatform.windows: AppPageTransitions(),
        },
      ),
    );

    final soft = isDark ? AppColors.darkRaised : AppColors.inputFill;
    return base.copyWith(
      // no greys of Material's own: every sheet and dialog is white or the identity's light tint
      colorScheme: base.colorScheme.copyWith(
        surface: surface,
        surfaceTint: Colors.transparent,
        surfaceContainerLowest: surface,
        surfaceContainerLow: surface,
        surfaceContainer: surface,
        surfaceContainerHigh: surface,
        surfaceContainerHighest: soft,
        secondaryContainer: soft,
        outline: border,
        outlineVariant: border,
        onSurface: textPrimary,
        onSurfaceVariant: isDark ? AppColors.darkTextSecondary : AppColors.textSecondary,
      ),
      dialogTheme: DialogThemeData(backgroundColor: surface, shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(28))),
      bottomSheetTheme: BottomSheetThemeData(backgroundColor: surface, modalBackgroundColor: surface, dragHandleColor: border, shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(28)))),
      textTheme: base.textTheme.apply(fontFamily: fontArabic, fontFamilyFallback: fontLatin),
      primaryTextTheme: base.primaryTextTheme.apply(fontFamily: fontArabic, fontFamilyFallback: fontLatin),
      appBarTheme: AppBarTheme(
        backgroundColor: Colors.transparent,
        elevation: 0,
        scrolledUnderElevation: 0,
        centerTitle: true,
        foregroundColor: textPrimary,
        titleTextStyle: TextStyle(
          fontFamily: fontArabic, fontFamilyFallback: fontLatin,
          fontSize: 18,
          fontWeight: FontWeight.w700,
          color: textPrimary,
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: isDark ? AppColors.darkRaised : AppColors.inputFill,
        hintStyle: TextStyle(
          fontFamily: fontArabic, fontFamilyFallback: fontLatin,
          color: textMuted,
          fontSize: 13.5,
        ),
        errorBorder: _FieldBorder(
          borderRadius: BorderRadius.circular(16),
          borderSide: const BorderSide(color: AppColors.accentRed),
        ),
        focusedErrorBorder: _FieldBorder(
          borderRadius: BorderRadius.circular(16),
          borderSide: const BorderSide(color: AppColors.accentRed, width: 1.5),
        ),
        contentPadding:
            const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
        border: _FieldBorder(
          borderRadius: BorderRadius.circular(16),
          borderSide: BorderSide.none,
        ),
        enabledBorder: _FieldBorder(
          borderRadius: BorderRadius.circular(16),
          borderSide: BorderSide.none,
        ),
        focusedBorder: _FieldBorder(
          borderRadius: BorderRadius.circular(16),
          borderSide: BorderSide(color: brand, width: 1.5),
        ),
      ),
      chipTheme: const ChipThemeData(side: BorderSide.none),
      textButtonTheme: TextButtonThemeData(
        style: TextButton.styleFrom(
          foregroundColor:
              isDark ? AppColors._dark.accent : AppColors._lightInk,
        ),
      ),
      // The second button: a white one lifted off the page, so its edges are seen without a frame.
      outlinedButtonTheme: OutlinedButtonThemeData(
        style: OutlinedButton.styleFrom(
          backgroundColor:
              isDark ? AppColors.darkRaised : AppColors.surface,
          disabledBackgroundColor:
              isDark ? AppColors.darkRaised : AppColors.surface,
          foregroundColor:
              isDark ? AppColors._dark.accent : AppColors._lightInk,
          elevation: 3,
          shadowColor: isDark ? Colors.black : AppColors.primaryDeep.withValues(alpha: .55),
          side: BorderSide.none,
          minimumSize: const Size(64, 48),
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
          ),
          textStyle: const TextStyle(
            fontFamily: AppTheme.fontArabic,
            fontSize: 14,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
      elevatedButtonTheme: ElevatedButtonThemeData(
        style: ElevatedButton.styleFrom(
          backgroundColor: isDark ? AppColors._dark.action : AppColors._lightAction,
          foregroundColor:
              isDark ? AppColors._dark.onAction : AppColors._onLightAction,
          elevation: 0,
          minimumSize: const Size(64, 48),
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
          ),
          textStyle: const TextStyle(
            fontFamily: AppTheme.fontArabic,
            fontSize: 14,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
      filledButtonTheme: FilledButtonThemeData(
        style: FilledButton.styleFrom(
          // the page's main step: the full colour, not a tint that melts into the page
          backgroundColor: isDark ? AppColors._dark.action : AppColors.mainButton,
          foregroundColor: isDark ? AppColors._dark.onAction : Colors.white,
          disabledBackgroundColor: isDark ? AppColors.darkRaised : AppColors._lightAction,
          disabledForegroundColor: (isDark ? AppColors._dark.onAction : AppColors._onLightAction).withValues(alpha: .6),
          elevation: 0,
          minimumSize: const Size(64, 48),
          padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(16),
          ),
          textStyle: const TextStyle(
            fontFamily: AppTheme.fontArabic,
            fontSize: 14,
            fontWeight: FontWeight.w700,
          ),
        ),
      ),
    );
  }
}

/// A rounded field whose label rises inside it, above the words, and never
/// lies across its edge.
class _FieldBorder extends OutlineInputBorder {
  const _FieldBorder({super.borderSide, super.borderRadius});

  @override
  bool get isOutline => false;

  @override
  _FieldBorder copyWith({
    BorderSide? borderSide,
    BorderRadius? borderRadius,
    double? gapPadding,
  }) =>
      _FieldBorder(
        borderSide: borderSide ?? this.borderSide,
        borderRadius: borderRadius ?? this.borderRadius,
      );

  // Drawn whole, without the opening left for a label.
  @override
  void paint(
    Canvas canvas,
    Rect rect, {
    double? gapStart,
    double gapExtent = 0,
    double gapPercentage = 0,
    TextDirection? textDirection,
  }) =>
      super.paint(canvas, rect, textDirection: textDirection);
}

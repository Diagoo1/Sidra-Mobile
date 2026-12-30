import 'package:flutter/services.dart';
import 'package:flutter/material.dart';
import 'package:flutter_localizations/flutter_localizations.dart';
import 'package:toastification/toastification.dart';

import 'app/theme.dart';
import 'bridge.dart';
import 'i18n.dart';
import 'look.dart';
import 'screens/shell.dart';
import 'screens/welcome.dart';
import 'widgets/opening_gate.dart';
import 'widgets/theme_reveal.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  await Look.load();
  await OpeningGate.prepare();
  // the pages run under the system's bottom bar instead of leaving a white strip there
  SystemChrome.setEnabledSystemUIMode(SystemUiMode.edgeToEdge);
  await Engine.current();
  runApp(ListenableBuilder(
    listenable: Look.it,
    builder: (_, _) => ThemeReveal(
      dark: Look.it.dark,
      builder: (_, dark) {
        AppColors.isDark = dark;
        return ToastificationWrapper(
          child: MaterialApp(
            // a new language redraws every page from the start
            key: ValueKey(english),
            debugShowCheckedModeBanner: false,
            title: t('سِدرة', 'Sidra'),
            theme: AppTheme.light,
            darkTheme: AppTheme.dark,
            themeMode: dark ? ThemeMode.dark : ThemeMode.light,
            themeAnimationStyle: AnimationStyle.noAnimation,
            locale: Locale(english ? 'en' : 'ar'),
            supportedLocales: const [Locale('ar'), Locale('en')],
            localizationsDelegates: GlobalMaterialLocalizations.delegates,
            builder: (context, child) => AnnotatedRegion<SystemUiOverlayStyle>(
              value: SystemUiOverlayStyle(
                systemNavigationBarColor: Colors.transparent,
                systemNavigationBarContrastEnforced: false,
                systemNavigationBarIconBrightness: dark ? Brightness.light : Brightness.dark,
              ),
              child: MediaQuery(
                data: MediaQuery.of(context).copyWith(disableAnimations: Look.it.reduceMotion || MediaQuery.disableAnimationsOf(context)),
                child: OpeningGate(child: child!),
              ),
            ),
            home: Engine.ip.isEmpty ? const WelcomeScreen() : Shell(ip: Engine.ip),
          ),
        );
      },
    ),
  ));
}

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart' show ScrollDirection;

import '../app/transitions.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/bottom_nav.dart';
import '../widgets/dock_spot.dart';
import '../widgets/opening_gate.dart';
import '../widgets/staggered_item.dart';
import 'about.dart';
import 'home.dart';
import 'library.dart';
import 'prayer.dart';
import 'remote.dart';
import 'settings.dart';

class Shell extends StatefulWidget {
  final String ip;
  const Shell({super.key, required this.ip});
  @override
  State<Shell> createState() => _ShellState();
}

class _ShellState extends State<Shell> {
  // a change of language builds the app anew: the person stays on the tab
  static int _last = 0;
  static String _lastIp = '';
  late int _tab = _lastIp == widget.ip ? _last : 0;
  bool? _online;

  @override
  void initState() {
    super.initState();
    _lastIp = widget.ip;
    _probe();
    WidgetsBinding.instance.addPostFrameCallback((_) => _arrive());
  }

  /// Only the tab in front is built for the way in. When the page stands still
  /// the others are made ready one by one, then the news is told.
  final _built = <int>{};
  final _bar = ValueNotifier(true);

  Future<void> _arrive() async {
    while (mounted && (OpeningGate.showing.value || (ModalRoute.of(context)?.animation?.isAnimating ?? false))) {
      await Future<void>.delayed(const Duration(milliseconds: 120));
    }
    await Future<void>.delayed(const Duration(milliseconds: 900));
    for (var i = 0; i < 4 && mounted; i++) {
      if (_built.add(i)) setState(() {});
      await Future<void>.delayed(const Duration(milliseconds: 180));
    }
    if (mounted) await showWhatsNewOnce(context);
  }

  @override
  void dispose() {
    _bar.dispose();
    super.dispose();
  }

  /// Reading down puts the bar away, a move back up brings it.
  bool _read(UserScrollNotification n) {
    if (n.metrics.axis != Axis.vertical || n.depth != 0) return false;
    if (n.direction == ScrollDirection.forward) {
      _bar.value = true;
    } else if (n.direction == ScrollDirection.reverse && n.metrics.extentAfter > 200) {
      _bar.value = false;
    }
    return false;
  }

  void _probe() {
    if (widget.ip.isEmpty) return;
    Engine.ask('probe', widget.ip).then((r) {
      if (mounted) setState(() => _online = r['offline'] != true);
    });
  }

  void _go(int i) {
    if (i == _tab) return;
    StaggeredItem.comingFrom((i > _tab) == english ? 1 : -1);
    if (i == 0) _probe();
    _bar.value = true;
    setState(() => _tab = _last = i);
  }

  @override
  Widget build(BuildContext context) {
    _built.add(_tab);
    final bar = AppBottomNav(currentIndex: _tab, onTap: _go);
    // back from another tab lands on home before it leaves the app
    return PopScope(
      canPop: _tab == 0,
      onPopInvokedWithResult: (didPop, _) {
        if (!didPop) _go(0);
      },
      child: Scaffold(
        extendBody: true,
        body: NotificationListener<UserScrollNotification>(onNotification: _read, child: IndexedStack(index: _tab, children: [
          for (final (i, page) in [
            HomeTab(ip: widget.ip, online: _online, go: _go),
            RemotePage(ip: widget.ip),
            LibraryTab(ip: widget.ip),
            SettingsTab(
              ip: widget.ip,
              onLibrary: () => _go(2),
              onPrayer: () => Navigator.of(context).push(AppPageRoute(page: PrayerPage(ip: widget.ip))),
            ),
          ].indexed)
            _built.contains(i) ? TickerMode(enabled: i == _tab, child: page) : const SizedBox.shrink(),
        ])),
        bottomNavigationBar: ValueListenableBuilder(
          valueListenable: _bar,
          child: DockSpot(copy: (_) => bar, child: bar),
          builder: (_, up, child) => AnimatedSlide(
            offset: Offset(0, up ? 0 : 1.3),
            duration: MediaQuery.disableAnimationsOf(context) ? Duration.zero : const Duration(milliseconds: 420),
            curve: Curves.easeInOutCubicEmphasized,
            child: child,
          ),
        ),
      ),
    );
  }
}

import 'dart:async';

import 'package:flutter/material.dart';
import 'package:skeletonizer/skeletonizer.dart';
import '../app/theme.dart';

export 'package:skeletonizer/skeletonizer.dart'
    show Bone, BoneMock, Skeleton, Skeletonizer, SwitchAnimationConfig;

/// Auto-matching realistic Shimmer across the entire app powered by `skeletonizer` v3:
/// - Mirrors real blocks automatically (`Skeletonizer(enabled: ...)`)
/// - Supports `Skeleton.replace` (images), `Skeleton.unite`, `Skeleton.keep`, `Skeleton.leaf`,
///   and `BoneMock` fake placeholders
///
/// Skeletonizer puts the content under a different parent when it is switched on
/// or off. Without the [GlobalKey] below, that would throw the whole subtree away:
/// scroll position, text fields and running animations included.
class AppShimmer extends StatefulWidget {
  final bool enabled;
  final Widget child;
  final bool ignoreContainers;

  const AppShimmer({
    super.key,
    required this.enabled,
    required this.child,
    this.ignoreContainers = false,
  });

  @override
  State<AppShimmer> createState() => _AppShimmerState();
}

class _AppShimmerState extends State<AppShimmer> {
  final GlobalKey _contentKey = GlobalKey();

  @override
  Widget build(BuildContext context) {
    final isDark = Theme.of(context).brightness == Brightness.dark;
    return Skeletonizer(
      enabled: widget.enabled,
      ignoreContainers: widget.ignoreContainers,
      effect: ShimmerEffect(
        baseColor: isDark
            ? AppColors.darkRaised
            : Color.lerp(AppColors.primarySoft, const Color(0xFFDFE1EA), .5)!,
        highlightColor: isDark
            ? Color.lerp(AppColors.darkRaised, Colors.white, .12)!
            : Colors.white,
        duration: const Duration(milliseconds: 1150),
      ),
      child: KeyedSubtree(key: _contentKey, child: widget.child),
    );
  }
}

/// Optional screen-entry shimmer wrapper that displays a realistic auto-matched
/// skeleton briefly when a sub-page opens AND whenever [externalLoading] is true.
class AppEntryShimmer extends StatefulWidget {
  final bool externalLoading;
  final bool animateOnEntry;
  final Duration entryDuration;
  final Widget child;

  const AppEntryShimmer({
    super.key,
    required this.child,
    this.externalLoading = false,
    this.animateOnEntry = false,
    this.entryDuration = const Duration(milliseconds: 320),
  });

  @override
  State<AppEntryShimmer> createState() => _AppEntryShimmerState();
}

class _AppEntryShimmerState extends State<AppEntryShimmer> {
  late bool _entering;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    _entering = widget.animateOnEntry;
    if (_entering) {
      _timer = Timer(widget.entryDuration, () {
        if (mounted) {
          setState(() => _entering = false);
        }
      });
    }
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return AppShimmer(
      enabled: _entering || widget.externalLoading,
      child: widget.child,
    );
  }
}

/// Ready-made `BoneMock` placeholder texts for empty/initial async fetches.
class AppBoneMocks {
  AppBoneMocks._();

  static String get title => BoneMock.words(3);
  static String get subtitle => BoneMock.subtitle;
  static String get name => BoneMock.name;
  static String get paragraph => BoneMock.paragraph;
}

import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart' show PredictiveBackEvent;

import '../i18n.dart';
import '../widgets/common.dart' show AppBackdrop;

/// A page of the app. How it comes and goes is [AppPageTransitions], the same
/// for every page however it was opened.
class AppPageRoute<T> extends MaterialPageRoute<T> {
  AppPageRoute({required Widget page, super.fullscreenDialog}) : super(builder: (_) => page);

  /// The first frame of a page is its heaviest: all of it is built at once.
  /// The movement waits for it, or it would be spent before being seen.
  @override
  TickerFuture didPush() {
    final pushed = super.didPush();
    final c = controller;
    if (c == null || !c.isAnimating) return pushed;
    c.stop(canceled: false);
    c.value = 0;
    final frames = WidgetsBinding.instance;
    frames.addPostFrameCallback((_) {
      frames.addPostFrameCallback((_) {
        final c = controller;
        if (isActive && c != null && c.value == 0 && !c.isAnimating) {
          c.forward();
        }
      });
      frames.scheduleFrame();
    });
    return pushed;
  }
}

/// The app pours down over its first page behind a wavy edge, and settles.
/// Ported from the Daleel app, where the way in is the same.
class WavePageRoute<T> extends AppPageRoute<T> {
  /// A full screen dialog to the page below it, which then does not slide aside.
  WavePageRoute({required super.page}) : super(fullscreenDialog: true);

  @override
  Duration get transitionDuration => const Duration(milliseconds: 780);

  @override
  DelegatedTransitionBuilder? get delegatedTransition => null;

  /// The page it covers stays where it is.
  @override
  Widget buildTransitions(BuildContext context, Animation<double> animation, Animation<double> secondaryAnimation, Widget child) {
    final page = _Under(over: secondaryAnimation, child: AppBackdrop(child: child));
    return _calm(context) ? FadeTransition(opacity: animation, child: page) : ClipPath(clipper: _Pour(animation), child: page);
  }
}

class _Pour extends CustomClipper<Path> {
  final Animation<double> t;
  const _Pour(this.t) : super(reclip: t);

  @override
  Path getClip(Size size) {
    if (t.value >= 1) return Path()..addRect(Offset.zero & size);
    final v = Curves.easeInOutCubic.transform(t.value);
    const swell = 46.0;
    // one side runs ahead of the other
    final lean = size.height * .30 * math.sin(v * math.pi);
    final edge = -swell + (size.height + swell * 2) * v;
    final p = Path()
      ..moveTo(0, -200)
      ..lineTo(size.width, -200);
    for (var x = size.width; x >= -8; x -= 8) {
      final u = x / size.width;
      p.lineTo(x, edge + math.sin(u * math.pi * 1.8 + v * 5) * swell * math.sin(v * math.pi) + (u - .5) * lean);
    }
    return p..close();
  }

  @override
  bool shouldReclip(_Pour old) => old.t != t;
}

/// The new page slides in whole from the reading side while the one under it
/// moves back a little and dims. Going back is the same movement turned
/// round, and it follows the finger when the page is pulled from the edge.
class AppPageTransitions extends PageTransitionsBuilder {
  const AppPageTransitions();

  @override
  Duration get transitionDuration => const Duration(milliseconds: 420);

  @override
  Duration get reverseTransitionDuration => const Duration(milliseconds: 360);

  @override
  DelegatedTransitionBuilder? get delegatedTransition =>
      (context, _, secondary, _, child) => _Under(over: secondary, child: child!);

  @override
  Widget buildTransitions<T>(
    PageRoute<T> route,
    BuildContext context,
    Animation<double> animation,
    Animation<double> secondaryAnimation,
    Widget child,
  ) =>
      _Under(
        over: secondaryAnimation,
        child: _PullBack(
          route: route,
          child: _Over(enter: animation, child: AppBackdrop(child: child)),
        ),
      );
}

/// Starts at once and settles softly.
const _curve = Cubic(.2, .82, .16, 1);

/// The app reads from right to left: a new page comes from the left, and is
/// pulled back from the right edge, where its back button is.
double get _side => english ? 1 : -1;

bool _calm(BuildContext context) =>
    MediaQuery.maybeDisableAnimationsOf(context) ?? false;

class _Over extends StatelessWidget {
  final Animation<double> enter;
  final Widget child;

  const _Over({required this.enter, required this.child});

  @override
  Widget build(BuildContext context) {
    if (_calm(context)) return FadeTransition(opacity: enter, child: child);
    return AnimatedBuilder(
      animation: enter,
      child: child,
      builder: (context, child) {
        final v = enter.value;
        // Under the finger the page moves exactly as far as the finger does.
        final held = Navigator.maybeOf(context)?.userGestureInProgress ?? false;
        final shown = held
            ? v
            : enter.status == AnimationStatus.reverse
                ? 1 - _curve.transform(1 - v)
                : _curve.transform(v);
        final away = 1 - shown;
        return FractionalTranslation(
          translation: Offset(_side * away, 0),
          transformHitTests: false,
          child: DecoratedBox(
            decoration: BoxDecoration(
              boxShadow: away <= 0 || away >= 1
                  ? null
                  : [
                      BoxShadow(
                        color: Colors.black.withValues(alpha: .20),
                        blurRadius: 28,
                      ),
                    ],
            ),
            child: child,
          ),
        );
      },
    );
  }
}

class _Under extends StatelessWidget {
  final Animation<double> over;
  final Widget child;

  const _Under({required this.over, required this.child});

  @override
  Widget build(BuildContext context) {
    if (_calm(context)) return child;
    return AnimatedBuilder(
      animation: over,
      child: child,
      builder: (context, child) {
        final v = over.value;
        final held = Navigator.maybeOf(context)?.userGestureInProgress ?? false;
        final covered = held
            ? v
            : over.status == AnimationStatus.reverse
                ? 1 - _curve.transform(1 - v)
                : _curve.transform(v);
        return FractionalTranslation(
          translation: Offset(-_side * .26 * covered, 0),
          transformHitTests: false,
          child: DecoratedBox(
            position: DecorationPosition.foreground,
            decoration: BoxDecoration(
              color: Colors.black.withValues(alpha: .16 * covered),
            ),
            child: child,
          ),
        );
      },
    );
  }
}

/// Lets a page be pulled back: by the phone's own back gesture where the
/// system reports it, and by a drag from the edge everywhere else.
class _PullBack extends StatefulWidget {
  final PageRoute<dynamic> route;
  final Widget child;

  const _PullBack({required this.route, required this.child});

  @override
  State<_PullBack> createState() => _PullBackState();
}

class _PullBackState extends State<_PullBack> with WidgetsBindingObserver {
  double? _shown;

  bool get _free => widget.route.isCurrent && widget.route.popGestureEnabled;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    super.dispose();
  }

  // ---- the phone's own gesture ----

  @override
  bool handleStartBackGesture(PredictiveBackEvent backEvent) {
    if (backEvent.isButtonEvent || !_free) return false;
    widget.route.handleStartBackGesture(progress: 1 - backEvent.progress * .6);
    return true;
  }

  @override
  void handleUpdateBackGestureProgress(PredictiveBackEvent backEvent) =>
      widget.route.handleUpdateBackGestureProgress(
          progress: 1 - backEvent.progress * .6);

  @override
  void handleCancelBackGesture() => widget.route.handleCancelBackGesture();

  @override
  void handleCommitBackGesture() => _leave();

  // ---- a drag from the edge ----

  void _start(DragStartDetails _) {
    if (!_free) return;
    _shown = 1;
    widget.route.handleStartBackGesture(progress: 1);
  }

  void _move(DragUpdateDetails d) {
    final shown = _shown;
    if (shown == null) return;
    final width = context.size?.width ?? 1;
    _shown = (shown - _side * d.primaryDelta! / width).clamp(0, 1);
    widget.route.handleUpdateBackGestureProgress(progress: _shown!);
  }

  void _end(DragEndDetails d) {
    final shown = _shown;
    if (shown == null) return;
    _shown = null;
    final width = context.size?.width ?? 1;
    final speed = _side * (d.primaryVelocity ?? 0) / width;
    if (speed > 1 || (speed > -1 && shown < .5)) {
      _leave();
    } else {
      widget.route.handleCancelBackGesture();
    }
  }

  void _cancel() {
    if (_shown == null) return;
    _shown = null;
    widget.route.handleCancelBackGesture();
  }

  /// Goes on from where the finger left the page; the route's own way would
  /// start the movement again from the beginning.
  void _leave() {
    final route = widget.route;
    final navigator = route.navigator;
    if (navigator == null) return;
    if (!route.isCurrent) return navigator.didStopUserGesture();
    navigator.pop();
    final animation = route.animation;
    if (animation == null || !animation.isAnimating) {
      return navigator.didStopUserGesture();
    }
    late final AnimationStatusListener done;
    done = (_) {
      navigator.didStopUserGesture();
      animation.removeStatusListener(done);
    };
    animation.addStatusListener(done);
  }

  @override
  Widget build(BuildContext context) => Stack(
        fit: StackFit.passthrough,
        children: [
          widget.child,
          Positioned(
            right: english ? null : 0,
            left: english ? 0 : null,
            top: 0,
            bottom: 0,
            width: 20,
            child: GestureDetector(
              behavior: HitTestBehavior.translucent,
              excludeFromSemantics: true,
              onHorizontalDragStart: _start,
              onHorizontalDragUpdate: _move,
              onHorizontalDragEnd: _end,
              onHorizontalDragCancel: _cancel,
            ),
          ),
        ],
      );
}

/// Opens [route] as the only page. The old ones go once it has arrived:
/// `pushAndRemoveUntil` takes them at once, and the way in runs over black.
void startAgainAt(BuildContext context, AppPageRoute<void> route) {
  final navigator = Navigator.of(context);
  navigator.push(route);
  void clear(AnimationStatus status) {
    if (!status.isCompleted) return;
    route.animation!.removeStatusListener(clear);
    // not while the page's own frame is being laid out
    WidgetsBinding.instance.addPostFrameCallback((_) {
      while (route.isActive && !route.isFirst) {
        navigator.removeRouteBelow(route);
      }
    });
  }

  route.animation!.addStatusListener(clear);
}

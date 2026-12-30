import 'dart:async';
import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';

import '../i18n.dart';
import 'dock_spot.dart';

/// A page that grows out of a card. What is on it stands ready from its first
/// picture: the page itself is the movement.
mixin GrownPage<T> on ModalRoute<T> {
  bool get growing;
}

/// Reveals its child when it comes into view.
///
/// * All that comes into view together forms one wave, from the top of the
///   page to its end, whatever order the page was built in.
/// * The wave follows the page: a page that slides in from the side brings its
///   blocks from that side, going back brings them from the other one, and a
///   scroll brings them from the edge they enter by.
/// * A block met while scrolling starts when it is clear of the floating bar,
///   where the eye can follow it. In a fast scroll it comes half visible
///   already, so no page looks empty.
/// * Coming back from a card's page changes nothing on the page below it.
/// * The widget tree is the same before, during and after the animation, so the
///   child keeps its state.
class StaggeredItem extends StatefulWidget {
  /// Kept for call sites; the place on screen decides the actual delay.
  final int index;
  final Widget child;
  final Axis axis;
  final Duration duration;

  const StaggeredItem({
    super.key,
    this.index = 0,
    required this.child,
    this.axis = Axis.vertical,
    this.duration = const Duration(milliseconds: 460),
  });

  /// Pages with a card's page open over them.
  static final Map<ModalRoute<dynamic>, int> _quiet = {};

  /// Told by a card that opens into a page: the page it lies in keeps still
  /// until the returned function is called.
  static VoidCallback keepStill(BuildContext card) {
    final route = ModalRoute.of(card);
    if (route == null) return () {};
    _quiet[route] = (_quiet[route] ?? 0) + 1;
    var done = false;
    return () {
      if (done) return;
      done = true;
      final left = (_quiet[route] ?? 1) - 1;
      left > 0 ? _quiet[route] = left : _quiet.remove(route);
    };
  }

  static int _side = 0;
  static final _sideAge = Stopwatch();

  /// Told by a bar of tabs just before it changes the page: -1 when the new
  /// one lies to the left of the old, 1 when it lies to the right.
  static void comingFrom(int side) {
    _side = side.sign;
    _sideAge
      ..reset()
      ..start();
  }

  @override
  State<StaggeredItem> createState() => _StaggeredItemState();
}

class _StaggeredItemState extends State<StaggeredItem>
    with SingleTickerProviderStateMixin {
  static const _step = 38; // ms between one row and the next
  static const _rows = 7;
  static const _distance = 30.0;

  /// What came into view in this frame.
  static final List<(_StaggeredItemState, Rect, Offset?)> _wave = [];

  late final AnimationController _controller = AnimationController(vsync: this);
  late final _RevealProgress _progress = _RevealProgress(_controller);
  final List<ScrollableState> _scrollables = [];
  final List<ScrollPosition> _positions = [];
  ModalRoute<dynamic>? _route;

  bool _shown = false;
  bool _inner = false;
  Offset _from = Offset.zero;

  /// How much of it is already seen when it starts.
  double _seen = 0;

  /// Whether the page holding it is the one in front.
  bool _front = true;

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final route = _route = ModalRoute.of(context);
    // Coming back to a tab, or from another page, plays the entrance again.
    final front = TickerMode.valuesOf(context).enabled;
    if (front && !_front && !StaggeredItem._quiet.containsKey(route)) {
      _shown = false;
      _controller.value = 0;
    }
    _front = front;
    // Inside a block that reveals itself, only that one moves.
    final outer = context.findAncestorStateOfType<_StaggeredItemState>();
    final inner = outer != null &&
        identical(Scrollable.maybeOf(outer.context), Scrollable.maybeOf(context));
    _inner = inner;
    if (inner || (route is GrownPage && route.growing)) {
      _shown = true;
      _controller.value = 1;
    }
    _detach();
    var scrollable = Scrollable.maybeOf(context);
    while (scrollable != null) {
      _scrollables.add(scrollable);
      _positions.add(scrollable.position);
      scrollable.position.addListener(_scheduleCheck);
      scrollable = Scrollable.maybeOf(scrollable.context);
    }
    // a sheet is still below the screen when its blocks first look for themselves
    _coming = route?.animation?..addStatusListener(_arrived);
    _scheduleCheck();
  }

  Animation<double>? _coming;

  void _arrived(AnimationStatus status) {
    if (status == AnimationStatus.completed) _scheduleCheck();
  }

  bool _checkScheduled = false;

  /// Scroll positions notify before layout, so measure after the frame.
  void _scheduleCheck() {
    if (_checkScheduled) return;
    _checkScheduled = true;
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _checkScheduled = false;
      _check();
    });
  }

  void _detach() {
    for (final p in _positions) {
      p.removeListener(_scheduleCheck);
    }
    _positions.clear();
    _scrollables.clear();
    _coming?.removeStatusListener(_arrived);
    _coming = null;
  }

  @override
  void dispose() {
    _detach();
    _controller.dispose();
    super.dispose();
  }

  static Rect? _rectIn(RenderObject? page, BuildContext context) {
    final box = context.findRenderObject();
    if (box is! RenderBox || !box.attached || !box.hasSize) return null;
    return MatrixUtils.transformRect(
      box.getTransformTo(page),
      Offset.zero & box.size,
    );
  }

  void _check() {
    if (!mounted || !_front || _inner) return;
    // Measured inside the page, not on the glass: a page still on its way in
    // starts its wave with the movement and not after it.
    final inside = _route?.subtreeContext?.findRenderObject();
    final page = inside is RenderBox && inside.attached && inside.hasSize
        ? inside
        : null;
    final me = _rectIn(page, context);
    if (me == null || me.isEmpty) return;

    var view = Offset.zero & (page?.size ?? MediaQuery.sizeOf(context));
    for (final s in _scrollables) {
      if (!s.mounted) continue;
      final r = _rectIn(page, s.context);
      if (r != null) view = view.intersect(r);
    }

    final seen = me.intersect(view);
    final gone = seen.width <= 0 || seen.height <= 0;
    if (gone) {
      if (_shown) {
        _shown = false;
        _controller.value = 0;
      }
      return;
    }
    if (_shown) return;

    final enough = seen.height >= math.min(12, me.height * 0.1) &&
        seen.width >= math.min(12, me.width * 0.1);
    if (!enough) return;

    final moving =
        _positions.where((p) => p.isScrollingNotifier.value).firstOrNull;
    if (moving != null && moving.axis == Axis.vertical) {
      // Behind the bar at the foot of the page nobody would see it move.
      final foot = view.bottom - DockSpot.heightOn(_route) - 18;
      if (me.top > foot && me.bottom > view.bottom - 4) return;
    }

    _shown = true;
    if (MediaQuery.disableAnimationsOf(context)) {
      _controller.value = 1;
      return;
    }
    Offset? way;
    if (moving != null) {
      // A page of tabs pushed aside brings its blocks in a wave of their own;
      // a list, or a strip of cards, brings them one by one.
      final tabs = moving.axis == Axis.horizontal &&
          _positions.length > 1 &&
          moving != _positions.first;
      if (!tabs) return _meet(moving, me, view);
      way = Offset(me.center.dx >= view.center.dx ? 1.4 : -1.4, 0);
    }
    if (_wave.isEmpty) scheduleMicrotask(_start);
    _wave.add((this, me, way));
  }

  /// Met while scrolling: no waiting, and long enough to be seen. It comes in
  /// at the edge, so it needs no fade: a fade is a drawing of its own per card.
  void _meet(ScrollPosition by, Rect me, Rect view) {
    final fast = by.recommendDeferredLoading(context);
    final Offset way;
    if (by.axis == Axis.horizontal) {
      way = Offset(me.center.dx >= view.center.dx ? 1 : -1, 0);
    } else {
      way = Offset(0, me.center.dy >= view.center.dy ? 1 : -1);
    }
    fast
        ? _play(way * 1.1, 0, 380, seen: 1)
        : _play(way * 1.7, 0, 560, seen: 1);
  }

  static void _start() {
    final wave = [
      for (final w in _wave)
        if (w.$1.mounted) w,
    ];
    _wave.clear();
    if (wave.isEmpty) return;
    wave.sort((a, b) => (a.$2.top - b.$2.top).abs() < 10
        ? b.$2.right.compareTo(a.$2.right)
        : a.$2.top.compareTo(b.$2.top));
    var row = -1, col = 0;
    var top = double.negativeInfinity;
    for (final (item, rect, way) in wave) {
      if (rect.top - top >= 10) {
        row++;
        col = 0;
        top = rect.top;
      } else {
        col++;
      }
      item._play(
        way ?? item._way(),
        math.min(row, _rows) * _step + math.min(col, 4) * 18,
        item.widget.duration.inMilliseconds,
      );
    }
  }

  /// Where the page itself is coming from.
  Offset _way() {
    final route = _route;
    // The same sides as in AppPageTransitions.
    if (route is MaterialPageRoute) {
      final side = english ? -1.0 : 1.0;
      if (route.secondaryAnimation?.status == AnimationStatus.reverse) {
        return Offset(1.2 * side, 0);
      }
      if (route.animation?.status == AnimationStatus.forward) {
        return Offset(-1.6 * side, 0);
      }
    }
    if (StaggeredItem._sideAge.isRunning &&
        StaggeredItem._sideAge.elapsedMilliseconds < 500) {
      return Offset(StaggeredItem._side * 1.4, 0);
    }
    if (widget.axis == Axis.horizontal) {
      return Offset(
          Directionality.of(context) == TextDirection.rtl ? -1 : 1, 0);
    }
    return const Offset(0, 1);
  }

  void _play(Offset from, int delay, int length, {double seen = 0}) {
    _from = from * _distance;
    _seen = seen;
    // The delay is part of the animation, not a timer: in a hidden tab the
    // ticker is paused, so the reveal plays when the tab is opened.
    final total = delay + length;
    _progress.delay = delay / total;
    _controller
      ..duration = Duration(milliseconds: total)
      ..forward(from: 0);
  }

  @override
  Widget build(BuildContext context) {
    // The probe is painted when the item comes into view without a scroll (the
    // window changed size, a jump), which the scroll listeners do not tell.
    return _PaintProbe(
      onPaint: () {
        if (!_shown) _scheduleCheck();
      },
      child: FadeTransition(
      opacity: _progress.drive(_Light(this)),
      child: AnimatedBuilder(
        animation: _progress,
        builder: (_, child) {
          final t = Curves.easeOutCubic.transform(_progress.value);
          final away = _from * (1 - t);
          final scale = 0.95 + 0.05 * t;
          return Transform(
            transform: Matrix4.identity()
              ..translateByDouble(away.dx, away.dy, 0, 1)
              ..scaleByDouble(scale, scale, 1, 1),
            alignment: Alignment.center,
            // Taps and visibility use the final position.
            transformHitTests: false,
            child: child,
          );
        },
        child: widget.child,
      ),
      ),
    );
  }
}

class _Light extends Animatable<double> {
  final _StaggeredItemState of;
  _Light(this.of);

  @override
  double transform(double t) =>
      // Before it has been met it is not there at all; waiting for its turn in
      // the wave it is not there either.
      !of._shown || (t == 0 && of._seen == 0)
          ? 0
          : of._seen + (1 - of._seen) * (t / .4).clamp(0.0, 1.0);
}

class _PaintProbe extends SingleChildRenderObjectWidget {
  final VoidCallback onPaint;

  const _PaintProbe({required this.onPaint, super.child});

  @override
  RenderObject createRenderObject(BuildContext context) =>
      _RenderPaintProbe(onPaint);

  @override
  void updateRenderObject(BuildContext context, _RenderPaintProbe box) =>
      box.onPaint = onPaint;
}

class _RenderPaintProbe extends RenderProxyBox {
  VoidCallback onPaint;

  _RenderPaintProbe(this.onPaint);

  @override
  void paint(PaintingContext context, Offset offset) {
    onPaint();
    super.paint(context, offset);
  }
}

/// 0 during the stagger delay, then 0..1.
class _RevealProgress extends Animation<double>
    with AnimationWithParentMixin<double> {
  @override
  final Animation<double> parent;
  double delay = 0;

  _RevealProgress(this.parent);

  @override
  double get value => ((parent.value - delay) / (1 - delay)).clamp(0.0, 1.0);
}

/// Wraps every block of a plain list so each one reveals itself on scroll.
/// Spacers and blocks that already animate are left alone.
List<Widget> revealOnScroll(List<Widget> blocks) => [
      for (final b in blocks)
        b is SizedBox && b.child == null || b is StaggeredItem
            ? b
            // A global key belongs to one widget only.
            : StaggeredItem(
                key: b.key is GlobalKey ? ObjectKey(b.key) : b.key, child: b),
    ];

/// Same for the box slivers of a [CustomScrollView]. The first one is the page
/// header, which is there from the start.
List<Widget> revealSlivers(List<Widget> slivers) => [
      for (final (i, s) in slivers.indexed)
        i > 0 && s is SliverToBoxAdapter && s.child != null
            ? SliverToBoxAdapter(key: s.key, child: StaggeredItem(child: s.child!))
            : s,
    ];

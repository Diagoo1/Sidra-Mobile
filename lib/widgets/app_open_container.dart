import '../i18n.dart';
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';

import '../app/theme.dart';
import 'common.dart';
import 'dock_spot.dart';
import 'staggered_item.dart';

/// A card that grows into its page and folds back into itself.
///
/// The page is built, laid out and drawn once, at its real size; while it
/// grows only that picture is moved, scaled and clipped.
/// It starts moving after its first frame is ready, which is where a heavy
/// page would otherwise drop frames.
class AppOpenContainerCard extends StatefulWidget {
  final Widget Function(BuildContext context, VoidCallback openContainer)
      closedBuilder;
  final WidgetBuilder openBuilder;
  final double borderRadius;
  final Color? closedColor;
  final EdgeInsetsGeometry margin;

  const AppOpenContainerCard({
    super.key,
    required this.closedBuilder,
    required this.openBuilder,
    this.borderRadius = 24,
    this.closedColor,
    this.margin = EdgeInsets.zero,
  });

  @override
  State<AppOpenContainerCard> createState() => _AppOpenContainerCardState();
}

class _AppOpenContainerCardState extends State<AppOpenContainerCard> {
  final _card = GlobalKey();
  bool _open = false;

  /// The card itself is not drawn while its page is on the way: two of it
  /// would be seen, one still and one moving.
  final _away = ValueNotifier(false);

  @override
  void dispose() {
    _away.dispose();
    super.dispose();
  }

  RenderRepaintBoundary? get _box {
    if (!mounted) return null;
    final box = _card.currentContext?.findRenderObject();
    return box is RenderRepaintBoundary && box.attached && box.hasSize
        ? box
        : null;
  }

  /// Where the card is right now, or null when it is no longer there.
  Rect? _place() {
    final box = _box;
    if (box == null) return null;
    final screen = Navigator.of(context, rootNavigator: true)
        .context
        .findRenderObject();
    return MatrixUtils.transformRect(
      box.getTransformTo(screen),
      Offset.zero & box.size,
    );
  }

  /// The part of the card that is not cut off by the list it lies in: under a
  /// header it is seen by half, and only that half may come back.
  Rect? _seen() {
    var part = _place();
    if (part == null) return null;
    final screen = Navigator.of(context, rootNavigator: true)
        .context
        .findRenderObject();
    var list = Scrollable.maybeOf(context);
    while (list != null) {
      final box = list.context.findRenderObject();
      if (box is RenderBox && box.attached && box.hasSize) {
        final view = MatrixUtils.transformRect(
          box.getTransformTo(screen),
          Offset.zero & box.size,
        );
        // Only up and down: strips of cards run to the edges of the screen.
        part = Rect.fromLTRB(
          part!.left,
          part.top.clamp(view.top, view.bottom),
          part.right,
          part.bottom.clamp(view.top, view.bottom),
        );
      }
      list = Scrollable.maybeOf(list.context);
    }
    return part!.height < 1 ? null : part;
  }

  ui.Image? _picture() {
    try {
      return _box?.toImageSync(
        pixelRatio: MediaQuery.devicePixelRatioOf(context),
      );
    } catch (_) {
      return null; // Not painted yet: the page simply fades in.
    }
  }

  Future<void> _show() async {
    if (_open) return;
    final from = _place();
    if (from == null) return;
    _open = true;
    final letGo = StaggeredItem.keepStill(context);
    final picture = _picture();
    final page = ModalRoute.of(context);
    final screen = Navigator.of(context, rootNavigator: true)
        .context
        .findRenderObject();
    await Navigator.of(context, rootNavigator: true).push(_GrowRoute(
      builder: widget.openBuilder,
      from: from,
      seen: _seen() ?? from,
      place: _place,
      placeSeen: _seen,
      dock: DockSpot.copyOn(page),
      dockAt: DockSpot.rectOn(page, screen),
      picture: picture,
      radius: widget.borderRadius,
      color: widget.closedColor ?? AppColors.cardOf(context),
      still: MediaQuery.disableAnimationsOf(context),
      away: _away,
      closed: letGo,
    ));
    _open = false;
  }

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: widget.margin,
      child: ValueListenableBuilder(
        valueListenable: _away,
        builder: (_, away, card) => Opacity(opacity: away ? 0 : 1, child: card),
        // the shadow of every card of the app, outside the picture that grows
        child: DecoratedBox(decoration: BoxDecoration(borderRadius: BorderRadius.circular(widget.borderRadius), boxShadow: AppColors.cardShadow(context)), child: RepaintBoundary(
        key: _card,
        child: Material(
          color: widget.closedColor ?? AppColors.cardOf(context),
          borderRadius: BorderRadius.circular(widget.borderRadius),
          clipBehavior: Clip.antiAlias,
          textStyle: const TextStyle(fontFamily: AppTheme.fontArabic),
          child: Builder(builder: (ctx) => widget.closedBuilder(ctx, _show)),
        ),
      )),
      ),
    );
  }
}

/// Leaves gently and arrives gently, with no jump in between.
const _grow = Cubic(.32, .02, .12, 1);

class _GrowRoute extends PageRoute<void> with GrownPage<void> {
  final WidgetBuilder builder;
  Rect from;

  /// What is to be seen of the card in its list.
  Rect seen;
  final Rect? Function() place;
  final Rect? Function() placeSeen;

  /// The floating bar of the page below: the card lies under it, so it goes
  /// out from under it and comes back under it.
  final WidgetBuilder? dock;
  final Rect? dockAt;
  final ui.Image? picture;
  final double radius;
  final Color color;
  final bool still;
  final ValueNotifier<bool> away;
  final VoidCallback closed;

  /// While it moves, the page is one ready picture and nothing is drawn anew.
  final _sheet = SnapshotController();
  bool _came = false;

  @override
  bool get growing => !_came;

  _GrowRoute({
    required this.builder,
    required this.from,
    required this.seen,
    required this.place,
    required this.placeSeen,
    required this.dock,
    required this.dockAt,
    required this.picture,
    required this.radius,
    required this.color,
    required this.still,
    required this.away,
    required this.closed,
  });

  @override
  Duration get transitionDuration =>
      still ? Duration.zero : const Duration(milliseconds: 460);

  @override
  Duration get reverseTransitionDuration =>
      still ? Duration.zero : const Duration(milliseconds: 400);

  @override
  bool get maintainState => true;

  @override
  Color? get barrierColor => null;

  @override
  String? get barrierLabel => null;

  @override
  TickerFuture didPush() {
    final pushed = super.didPush();
    if (still) {
      _came = true;
      return pushed;
    }
    controller!.addStatusListener(_onStatus);
    // Hold the first position until the page has been built and painted.
    controller!.stop(canceled: false);
    controller!.value = 0;
    _hide(true);
    WidgetsBinding.instance.addPostFrameCallback((_) {
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (!isActive || controller == null) return;
        if (controller!.status == AnimationStatus.reverse) return;
        _sheet.allowSnapshotting = true;
        controller!.forward();
      });
      WidgetsBinding.instance.scheduleFrame();
    });
    return pushed;
  }

  void _onStatus(AnimationStatus status) {
    switch (status) {
      case AnimationStatus.completed:
        _came = true;
        _sheet.allowSnapshotting = false;
      case AnimationStatus.dismissed when _leaving:
        // In the very frame in which the page goes, not in the one after it.
        _set(false);
      case _:
    }
  }

  void _set(bool on) {
    try {
      away.value = on;
    } catch (_) {
      // The list let go of the card meanwhile.
    }
  }

  /// After the frame: the card may not be rebuilt while it is being drawn.
  void _hide(bool on) =>
      WidgetsBinding.instance.addPostFrameCallback((_) => _set(on));

  bool _leaving = false;

  /// The page below is laid out anew when it comes back into view, so the
  /// card is looked for again until it stands still.
  void _follow([int frames = 4]) =>
      WidgetsBinding.instance.addPostFrameCallback((_) {
        if (controller == null || !_leaving) return;
        from = place() ?? from;
        seen = placeSeen() ?? from;
        if (frames > 0) _follow(frames - 1);
      });

  @override
  bool didPop(void result) {
    _leaving = true;
    _came = true;
    from = place() ?? from;
    seen = placeSeen() ?? from;
    if (!still) {
      _sheet.allowSnapshotting = true;
      _follow();
    }
    return super.didPop(result);
  }

  @override
  void dispose() {
    picture?.dispose();
    if (!still) _hide(false);
    closed();
    _sheet.dispose();
    super.dispose();
  }

  @override
  Widget buildPage(BuildContext context, Animation<double> animation,
          Animation<double> secondaryAnimation) =>
      Semantics(
        scopesRoute: true,
        explicitChildNodes: true,
        child: AppBackdrop(child: builder(context)),
      );

  @override
  Widget buildTransitions(BuildContext context, Animation<double> animation,
      Animation<double> secondaryAnimation, Widget child) {
    return LayoutBuilder(builder: (context, box) {
      final full = Offset.zero & box.biggest;
      return AnimatedBuilder(
        animation: animation,
        child: SnapshotWidget(
          controller: _sheet,
          mode: SnapshotMode.permissive,
          autoresize: true,
          child: RepaintBoundary(child: child),
        ),
        builder: (context, page) {
          final v = animation.value;
          final closing = animation.status == AnimationStatus.reverse;
          final t = closing
              ? 1 - _grow.transform(1 - v)
              : _grow.transform(v);
          final rect = Rect.lerp(from, full, t)!;
          final scale = rect.width / full.width;
          // The page and the card are one sheet: going back, the page turns
          // into the picture of the card while both shrink together.
          final shownPage = closing
              ? Curves.easeInOut.transform(((t - .06) / .5).clamp(0.0, 1.0))
              // Never quite nothing: what is not drawn before the first step
              // would have to be drawn during it.
              : ((v - .02) / .3).clamp(.004, 1.0);
          final done = v == 1 && !closing;
          final cut = Rect.lerp(seen, full, t)!;
          final bar = closing
              ? ((.5 - t) / .35).clamp(0.0, 1.0)
              : (1 - t / .3).clamp(0.0, 1.0);
          return Stack(
            fit: StackFit.expand,
            children: [
              if (!done)
                IgnorePointer(
                  child: ColoredBox(
                    color: Colors.black.withValues(alpha: .32 * t),
                  ),
                ),
              ClipRect(
                clipBehavior: done ? Clip.none : Clip.hardEdge,
                clipper: _Cut(cut),
                child: ClipRRect(
                  clipBehavior: done ? Clip.none : Clip.antiAlias,
                  clipper: _Window(rect, radius * (1 - t)),
                  child: Stack(
                    fit: StackFit.expand,
                    children: [
                      if (!done) ColoredBox(color: color),
                      if (shownPage < 1 && picture != null)
                        Positioned(
                          left: rect.left,
                          top: rect.top,
                          width: rect.width,
                          child: RawImage(
                            image: picture,
                            fit: BoxFit.fitWidth,
                          ),
                        ),
                      Opacity(
                        opacity: shownPage,
                        child: Transform(
                          transform: Matrix4.translationValues(
                              rect.left, rect.top, 0)
                            ..scaleByDouble(scale, scale, 1, 1),
                          child: page,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              if (dock != null && dockAt != null && !done && bar > 0)
                Positioned.fromRect(
                  rect: dockAt!,
                  child: IgnorePointer(
                    child: ExcludeSemantics(
                      child: Opacity(
                        opacity: bar,
                        // This layer lies above the pages and has no direction
                        // of its own.
                        child: Directionality(
                          textDirection: english ? TextDirection.ltr : TextDirection.rtl,
                          child: dock!(context),
                        ),
                      ),
                    ),
                  ),
                ),
            ],
          );
        },
      );
    });
  }
}

class _Cut extends CustomClipper<Rect> {
  final Rect rect;

  const _Cut(this.rect);

  @override
  Rect getClip(Size size) => rect;

  @override
  bool shouldReclip(_Cut old) => old.rect != rect;
}

class _Window extends CustomClipper<RRect> {
  final Rect rect;
  final double radius;

  const _Window(this.rect, this.radius);

  @override
  RRect getClip(Size size) =>
      RRect.fromRectAndRadius(rect, Radius.circular(radius));

  @override
  bool shouldReclip(_Window old) => old.rect != rect || old.radius != radius;
}

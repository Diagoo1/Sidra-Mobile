import 'dart:math' as math;
import 'dart:ui' show lerpDouble;

import 'package:flutter/material.dart';
import 'package:flutter/rendering.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import 'header_button.dart';

/// The colour of every head: the blue and the green of the identity, with calm
/// waves in it that settle once as the page opens, then rest.
class HeadSurface extends StatelessWidget {
  final Widget? child;

  /// How far the head is folded: the waves run on with it, under the finger.
  final double folded;
  const HeadSurface({super.key, this.child, this.folded = 0});

  @override
  Widget build(BuildContext context) {
    Theme.of(context); // a change of palette redraws the gradient
    return TweenAnimationBuilder<double>(
      tween: Tween(begin: 0, end: 1),
      duration: MediaQuery.disableAnimationsOf(context) ? Duration.zero : const Duration(milliseconds: 1100),
      curve: Curves.easeOutCubic,
      builder: (_, v, child) => CustomPaint(painter: _Waves(v, folded, AppColors.headerGradient), child: child),
      child: child,
    );
  }
}

class _Waves extends CustomPainter {
  final double settled, folded;
  final Gradient ground;
  const _Waves(this.settled, this.folded, this.ground);

  @override
  void paint(Canvas canvas, Size size) {
    final all = Offset.zero & size;
    canvas.drawRect(all, Paint()..shader = ground.createShader(all));
    final w = size.width, h = size.height, swell = math.min(26.0, h * .12);
    for (final (i, (top, light)) in const [(.42, .055), (.62, .06), (.80, .07)].indexed) {
      final phase = i * 2.1 + (1 - settled + folded) * (i.isOdd ? -2.2 : 2.2);
      final p = Path()..moveTo(0, h);
      for (var x = 0.0; x <= w + 8; x += 8) {
        final u = x / w;
        p.lineTo(x, h * top + math.sin(u * math.pi * 1.7 + phase) * swell + (u - .5) * h * (i.isOdd ? -.16 : .16));
      }
      p
        ..lineTo(w + 8, h)
        ..close();
      canvas.drawPath(p, Paint()..color = Colors.white.withValues(alpha: light));
    }
  }

  @override
  bool shouldRepaint(_Waves old) => old.settled != settled || old.folded != folded || old.ground != ground;
}

/// Sidra's mark, or the sign of a page, on a sheet of glass.
class HeadMark extends StatelessWidget {
  final IconData? icon;
  const HeadMark([this.icon, Key? key]) : super(key: key);

  @override
  Widget build(BuildContext context) => LayoutBuilder(
        builder: (_, box) {
          final size = box.maxWidth;
          return DecoratedBox(
            decoration: BoxDecoration(
              gradient: LinearGradient(begin: Alignment.topLeft, end: Alignment.bottomRight, colors: [Colors.white.withValues(alpha: .26), Colors.white.withValues(alpha: .10)]),
              borderRadius: BorderRadius.circular(size * .31),
            ),
            child: Center(
              child: icon == null
                  ? Image.asset('assets/brand/logo_mark.png', width: size * .62, filterQuality: FilterQuality.medium)
                  : Icon(icon, size: size * .52, color: Colors.white),
            ),
          );
        },
      );
}

/// A page under one head. As the page goes up the head folds into a bar: its
/// mark and its name are the same ones all the way, they grow smaller and
/// settle beside each other in the bar. They follow the finger, both ways.
class FoldingPage extends StatefulWidget {
  final String title;

  /// A quiet line under the name; it fades as the head folds.
  final String? subtitle;

  /// Drawn at [markSize] at the top of the page and at [_small] in the bar.
  final Widget mark;
  final double markSize;
  final double titleSize;

  /// The mark over the name in the middle, or beside it at the start.
  final bool centred;

  /// A back button at the start of the bar.
  final bool back;

  /// Stay in their place whatever the page does; day and night comes after them.
  final List<Widget> actions;

  /// More of the head, under the name.
  final Widget? below;
  final EdgeInsets padding;
  final List<Widget> children;

  const FoldingPage({
    super.key,
    required this.title,
    required this.children,
    this.subtitle,
    this.mark = const HeadMark(),
    this.markSize = 58,
    this.titleSize = 23,
    this.centred = false,
    this.back = false,
    this.actions = const [],
    this.below,
    this.padding = const EdgeInsets.only(bottom: 30),
  });

  @override
  State<FoldingPage> createState() => _FoldingPageState();
}

class _FoldingPageState extends State<FoldingPage> {
  static const _bar = 60.0, _small = 36.0, _barTitle = 17.5, _side = 16.0;
  final _head = GlobalKey();

  TextStyle get _style => TextStyle(fontFamily: AppTheme.fontArabic, fontSize: widget.titleSize, height: 1.35, fontWeight: FontWeight.w800, color: Colors.white);
  static const _quiet = TextStyle(fontSize: 13.5, height: 1.45, color: Color(0xE6FFFFFF));

  Size _measure(String text, TextStyle style, double width) {
    final p = TextPainter(
      text: TextSpan(text: text, style: DefaultTextStyle.of(context).style.merge(style)),
      textDirection: Directionality.of(context),
      textScaler: MediaQuery.textScalerOf(context),
      maxLines: 1,
      ellipsis: '…',
    )..layout(maxWidth: width);
    final size = p.size;
    p.dispose();
    return size;
  }

  @override
  Widget build(BuildContext context) {
    final w = widget, actions = [...w.actions, const ThemeButton()];
    final safe = MediaQuery.paddingOf(context).top;
    final least = safe + _bar;
    return LayoutBuilder(builder: (context, page) {
      final width = page.maxWidth;
      final lead = w.back ? 50.0 : 0.0, tail = actions.length * 50.0;
      // where everything lies while the head is whole
      final markTop = safe + (w.centred ? (w.back ? 12.0 : _bar + 2) : 14.0);
      final markAt = w.centred ? (width - w.markSize) / 2 : _side + lead;
      final nameRoom = w.centred ? width - 2 * _side : width - markAt - w.markSize - 14 - _side - tail;
      final name = _measure(w.title, _style, nameRoom);
      final note = w.subtitle == null ? Size.zero : _measure(w.subtitle!, _quiet, nameRoom);
      final nameAt = w.centred ? (width - name.width) / 2 : markAt + w.markSize + 14;
      final nameTop = w.centred ? markTop + w.markSize + 10 : markTop + (w.markSize - name.height - note.height) / 2;
      final noteTop = nameTop + name.height;
      final belowTop = math.max(noteTop + note.height, markTop + w.markSize) + (w.below == null ? 0 : 14);
      final below = w.below == null
          ? null
          : Padding(
              padding: const EdgeInsets.symmetric(horizontal: _side),
              child: SizedBox(width: double.infinity, child: DefaultTextStyle.merge(style: const TextStyle(color: Colors.white), child: w.below!)),
            );
      // where the mark and the name settle in the bar
      // beside a back arrow there is room for the name alone: two signs in a row confuse
      final barMark = _side + lead, barName = barMark + (w.back ? 2 : _small + 10);
      final barScale = math.min(_barTitle / w.titleSize, (width - barName - _side - tail) / math.max(1, name.width));

      return CustomScrollView(slivers: [
        SliverResizingHeader(
          key: _head,
          minExtentPrototype: SizedBox(height: least),
          // only measured, never seen
          maxExtentPrototype: ExcludeFocus(
            child: ExcludeSemantics(
              child: TickerMode(
                enabled: false,
                child: Column(mainAxisSize: MainAxisSize.min, children: [SizedBox(height: belowTop), ?below, SizedBox(height: w.centred ? 24 : 20)]),
              ),
            ),
          ),
          child: LayoutBuilder(builder: (context, box) {
            final position = Scrollable.of(context).position;
            final gone = position.hasPixels ? math.max(0.0, position.pixels) : 0.0;
            final left = box.maxHeight - least;
            final folded = gone == 0 ? 0.0 : (left <= .5 ? 1.0 : gone / (gone + left));
            // the way there: across a little later than up, so the path bends
            final up = Curves.easeInOutSine.transform(folded), across = Curves.easeInOutCubic.transform(folded);
            final fade = (1 - folded * 1.8).clamp(0.0, 1.0);
            final size = lerpDouble(w.markSize, _small, up)!;
            final scale = lerpDouble(1, barScale, up)!;
            final nameHeight = name.height;
            return AnnotatedRegion<SystemUiOverlayStyle>(
              value: SystemUiOverlayStyle.light.copyWith(statusBarColor: Colors.transparent, systemNavigationBarColor: Colors.transparent),
              child: ClipRRect(
                borderRadius: BorderRadius.vertical(bottom: Radius.circular(lerpDouble(36, 22, folded)!)),
                child: Stack(children: [
                  Positioned.fill(child: RepaintBoundary(child: HeadSurface(folded: folded))),
                  if (below != null && fade > 0)
                    Positioned(top: belowTop - gone * .55, left: 0, right: 0, child: IgnorePointer(ignoring: fade < .6, child: Opacity(opacity: fade, child: below))),
                  if (w.subtitle != null && fade > 0)
                    PositionedDirectional(
                      top: noteTop - gone * .55,
                      start: w.centred ? (width - note.width) / 2 : nameAt,
                      width: note.width + 1,
                      child: Opacity(opacity: fade, child: Text(w.subtitle!, maxLines: 1, overflow: TextOverflow.ellipsis, style: _quiet)),
                    ),
                  PositionedDirectional(
                    start: lerpDouble(markAt, barMark, across)!,
                    top: lerpDouble(markTop, safe + (_bar - _small) / 2, up)!,
                    width: size,
                    height: size,
                    child: w.back ? Opacity(opacity: fade, child: w.mark) : w.mark,
                  ),
                  PositionedDirectional(
                    start: lerpDouble(nameAt, barName, across)!,
                    top: lerpDouble(nameTop, safe + (_bar - nameHeight) / 2, up)!,
                    child: Transform.scale(
                      scale: scale,
                      alignment: AlignmentDirectional.centerStart,
                      child: Semantics(
                        header: true,
                        child: ConstrainedBox(constraints: BoxConstraints(maxWidth: name.width + 1), child: Text(w.title, maxLines: 1, softWrap: false, overflow: TextOverflow.ellipsis, style: _style)),
                      ),
                    ),
                  ),
                  if (w.back) PositionedDirectional(top: safe + (_bar - 42) / 2, start: _side - 4, child: HeaderButton.back(context)),
                  PositionedDirectional(
                      top: safe,
                      end: _side - 4,
                      height: _bar,
                      child: Row(mainAxisSize: MainAxisSize.min, children: [for (final (i, a) in actions.indexed) Padding(padding: EdgeInsetsDirectional.only(start: i > 0 ? 8 : 0), child: a)]),
                    ),
                ]),
              ),
            );
          }),
        ),
        SliverPadding(padding: w.padding, sliver: SliverList.list(children: w.children)),
        // a short page still has the way its head needs to fold
        SliverLayoutBuilder(builder: (_, c) {
          final head = _head.currentContext?.findRenderObject();
          final range = head is RenderSliver ? (head.geometry?.scrollExtent ?? least) - least : 0;
          return SliverToBoxAdapter(child: SizedBox(height: math.max(0, c.viewportMainAxisExtent + range - c.precedingScrollExtent)));
        }),
      ]);
    });
  }
}

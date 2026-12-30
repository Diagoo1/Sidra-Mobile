import 'package:flutter/material.dart';

/// Where the floating bar of a page stands, so that what flies over the page
/// can pass under the bar and blocks can wait until they are clear of it.
class DockSpot extends StatefulWidget {
  /// The bar as it looks now, for a moment above everything else.
  final WidgetBuilder copy;
  final Widget child;

  const DockSpot({super.key, required this.copy, required this.child});

  static final List<_DockSpotState> _all = [];

  static _DockSpotState? _of(ModalRoute<dynamic>? route) {
    if (route == null) return null;
    for (final d in _all) {
      if (d.mounted && d._route == route) return d;
    }
    return null;
  }

  static WidgetBuilder? copyOn(ModalRoute<dynamic>? route) =>
      _of(route)?.widget.copy;

  /// Its place inside [ancestor], or null when the page has none.
  static Rect? rectOn(ModalRoute<dynamic>? route, RenderObject? ancestor) {
    final box = _of(route)?.context.findRenderObject();
    if (box is! RenderBox || !box.attached || !box.hasSize) return null;
    return MatrixUtils.transformRect(
      box.getTransformTo(ancestor),
      Offset.zero & box.size,
    );
  }

  /// Its height, wherever it is hidden at the moment.
  static double heightOn(ModalRoute<dynamic>? route) {
    final box = _of(route)?.context.findRenderObject();
    return box is RenderBox && box.attached && box.hasSize
        ? box.size.height
        : 0;
  }

  @override
  State<DockSpot> createState() => _DockSpotState();
}

class _DockSpotState extends State<DockSpot> {
  ModalRoute<dynamic>? _route;

  @override
  void initState() {
    super.initState();
    DockSpot._all.add(this);
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    _route = ModalRoute.of(context);
  }

  @override
  void dispose() {
    DockSpot._all.remove(this);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) => widget.child;
}

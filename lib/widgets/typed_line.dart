import 'package:flutter/material.dart';

import '../i18n.dart';

/// One quiet line that writes a greeting, wipes it, writes what stays, and
/// rests. It speaks again only after the person has been away for a while.
class TypedLine extends StatefulWidget {
  /// Said once, then wiped.
  final String greeting;

  /// What the line settles on.
  final String rest;
  final TextStyle style;

  const TypedLine({
    super.key,
    required this.greeting,
    required this.rest,
    required this.style,
  });

  @override
  State<TypedLine> createState() => _TypedLineState();
}

class _TypedLineState extends State<TypedLine>
    with SingleTickerProviderStateMixin {
  static const _letter = 62, _wipe = 24, _stay = 2600, _pause = 700;
  static const _again = Duration(minutes: 10);

  late final AnimationController _c = AnimationController(vsync: this);
  DateTime? _spokeAt;
  bool _seen = false;

  int get _hello => widget.greeting.characters.length;
  int get _place => widget.rest.characters.length;
  int get _total =>
      _pause + _hello * (_letter + _wipe) + _stay + _place * _letter;

  void _speak() {
    _spokeAt = DateTime.now();
    if (MediaQuery.maybeDisableAnimationsOf(context) ?? false) {
      _c.value = 1;
      return;
    }
    _c
      ..duration = Duration(milliseconds: _total)
      ..forward(from: 0);
  }

  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final on = TickerMode.valuesOf(context).enabled;
    if (on && !_seen) {
      final last = _spokeAt;
      if (last == null || DateTime.now().difference(last) > _again) _speak();
    }
    _seen = on;
  }

  @override
  void dispose() {
    _c.dispose();
    super.dispose();
  }

  /// The words at this moment, and whether they are still being written.
  (String, bool) get _now {
    if (_c.value == 1) return (widget.rest, false);
    var at = _c.value * _total - _pause;
    String first(String s, double n) =>
        s.characters.take(n.floor().clamp(0, s.characters.length)).toString();
    if (at < _hello * _letter) return (first(widget.greeting, at / _letter), true);
    at -= _hello * _letter;
    if (at < _stay) return (widget.greeting, false);
    at -= _stay;
    if (at < _hello * _wipe) {
      return (first(widget.greeting, _hello - at / _wipe), true);
    }
    return (first(widget.rest, (at - _hello * _wipe) / _letter), true);
  }

  @override
  Widget build(BuildContext context) => Semantics(
        label: '${widget.greeting}${t('،', ',')} ${widget.rest}',
        excludeSemantics: true,
        child: AnimatedBuilder(
          animation: _c,
          builder: (context, _) {
            final (words, writing) = _now;
            return Text.rich(
              TextSpan(
                text: words,
                children: [
                  if (writing)
                    TextSpan(
                      text: ' |',
                      style: TextStyle(
                        color: widget.style.color?.withValues(alpha: .55),
                      ),
                    ),
                ],
              ),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: widget.style,
            );
          },
        ),
      );
}

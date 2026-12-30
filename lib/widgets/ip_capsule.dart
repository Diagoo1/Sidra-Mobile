import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import '../i18n.dart';

enum IpState { writing, checking, ok, bad }

/// What is typed, as at most four parts of at most three figures. A dot (or a
/// comma, or the third figure) moves to the next part; rubbing out comes back.
String formatIp(String raw, {bool erasing = false}) {
  final plain = raw.replaceAllMapped(RegExp('[٠-٩]'), (m) => '${m[0]!.codeUnitAt(0) - 0x660}');
  final parts = [''];
  for (final c in plain.split('')) {
    if (RegExp(r'\d').hasMatch(c)) {
      if (parts.last.length == 3) {
        if (parts.length == 4) continue;
        parts.add('');
      }
      parts.last += c;
    } else if (RegExp(r'[.,٫ -]').hasMatch(c) && parts.last.isNotEmpty && parts.length < 4) {
      parts.add('');
    }
  }
  if (!erasing && parts.last.length == 3 && parts.length < 4) parts.add('');
  return parts.join('.');
}

/// The television's address: four places in one capsule, the dots already there.
class IpCapsule extends StatefulWidget {
  final TextEditingController controller;
  final IpState state;

  /// Said under the capsule: what was found, or what is wrong.
  final String? message;
  final bool autofocus;
  final ValueChanged<String>? onChanged;

  const IpCapsule({super.key, required this.controller, this.state = IpState.writing, this.message, this.autofocus = false, this.onChanged});

  @override
  State<IpCapsule> createState() => _IpCapsuleState();
}

class _IpCapsuleState extends State<IpCapsule> {
  final _focus = FocusNode();
  late String _last = widget.controller.text;

  @override
  void initState() {
    super.initState();
    _focus.addListener(_redraw);
  }

  @override
  void dispose() {
    _focus.dispose();
    super.dispose();
  }

  void _redraw() => setState(() {});

  void _typed(String raw) {
    final text = formatIp(raw, erasing: raw.length < _last.length);
    if (text != raw) widget.controller.value = TextEditingValue(text: text, selection: TextSelection.collapsed(offset: text.length));
    final changed = text != _last;
    _last = text;
    _redraw();
    if (changed) widget.onChanged?.call(text);
  }

  @override
  Widget build(BuildContext context) {
    final parts = widget.controller.text.split('.');
    final active = _focus.hasFocus ? parts.length - 1 : -1;
    final tone = switch (widget.state) {
      IpState.ok => AppColors.accentGreen,
      IpState.bad => AppColors.accentRed,
      _ => _focus.hasFocus ? AppColors.primary : null,
    };
    final ink = tone == null ? AppColors.textSecondaryOf(context) : AppColors.readable(context, tone);
    const quick = Duration(milliseconds: 220);

    return Column(mainAxisSize: MainAxisSize.min, children: [
      Stack(children: [
        // the real field, unseen: it gives the keyboard, pasting and rubbing out
        Positioned(
          width: 1,
          height: 1,
          child: Opacity(
            opacity: 0,
            child: TextField(
              key: const ValueKey('ip-input'),
              controller: widget.controller,
              focusNode: _focus,
              autofocus: widget.autofocus,
              keyboardType: const TextInputType.numberWithOptions(decimal: true),
              onChanged: _typed,
            ),
          ),
        ),
        Semantics(
          textField: true,
          label: t('عنوان IP', 'IP address'),
          value: widget.controller.text,
          child: GestureDetector(
            behavior: HitTestBehavior.opaque,
            onTap: () {
              _focus.requestFocus();
              SystemChannels.textInput.invokeMethod('TextInput.show');
            },
            child: AnimatedContainer(
              duration: quick,
              padding: const EdgeInsets.all(7),
              decoration: BoxDecoration(
                color: tone == null ? AppColors.fillOf(context) : Color.alphaBlend(tone.withValues(alpha: .10), AppColors.cardOf(context)),
                borderRadius: BorderRadius.circular(32),
                border: Border.all(color: tone ?? Colors.transparent, width: 2),
              ),
              child: Directionality(
                textDirection: TextDirection.ltr,
                child: Row(children: [
                  for (var i = 0; i < 4; i++) ...[
                    if (i > 0) Padding(padding: const EdgeInsets.symmetric(horizontal: 3), child: Text('.', style: TextStyle(fontSize: 24, fontWeight: FontWeight.w800, color: ink))),
                    Expanded(
                      child: AnimatedContainer(
                        duration: quick,
                        height: 48,
                        alignment: Alignment.center,
                        decoration: BoxDecoration(
                          color: AppColors.cardOf(context),
                          borderRadius: BorderRadius.horizontal(left: Radius.circular(i == 0 ? 26 : 13), right: Radius.circular(i == 3 ? 26 : 13)),
                          border: Border.all(color: i == active ? AppColors.primary : Colors.transparent, width: 2),
                        ),
                        child: i < parts.length && parts[i].isNotEmpty
                            ? Text(parts[i], textScaler: TextScaler.noScaling, style: TextStyle(fontSize: 20, fontWeight: FontWeight.w700, color: AppColors.textPrimaryOf(context)))
                            : Container(width: 16, height: 3, color: AppColors.textMutedOf(context).withValues(alpha: .45)),
                      ),
                    ),
                  ],
                ]),
              ),
            ),
          ),
        ),
      ]),
      AnimatedSize(
        duration: quick,
        child: widget.message == null
            ? const SizedBox(width: double.infinity)
            : Padding(
                padding: const EdgeInsets.only(top: 8),
                child: Row(mainAxisAlignment: MainAxisAlignment.center, children: [
                  if (widget.state == IpState.checking)
                    SizedBox.square(dimension: 15, child: CircularProgressIndicator(strokeWidth: 2, color: AppColors.primary))
                  else
                    Icon(widget.state == IpState.ok ? Icons.check_circle_rounded : Icons.error_rounded, size: 17, color: ink),
                  const SizedBox(width: 7),
                  Flexible(child: Text(widget.message!, style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: ink))),
                ]),
              ),
      ),
    ]);
  }
}

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import 'common.dart';

/// Every sheet of the app: the full width whatever is in it, its name in the
/// middle, and always above the keyboard.
Future<T?> showSheet<T>(BuildContext context, String? title, Widget child) => showModalBottomSheet<T>(
      context: context,
      isScrollControlled: true,
      showDragHandle: true,
      useSafeArea: true,
      builder: (context) => Padding(
        padding: EdgeInsets.only(bottom: MediaQuery.viewInsetsOf(context).bottom),
        child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          if (title != null)
            Padding(
              padding: const EdgeInsets.fromLTRB(20, 0, 20, 16),
              child: Semantics(header: true, child: Text(title, textAlign: TextAlign.center, style: const TextStyle(fontSize: 18, fontWeight: FontWeight.w800))),
            ),
          Flexible(child: child),
        ]),
      ),
    );

/// One line of a list on a sheet: a soft tile of its own, ringed when chosen.
class SheetRow extends StatelessWidget {
  final Widget? leading, trailing;
  final String title;
  final String? note;
  final bool chosen;
  final Color? color;
  final VoidCallback? onTap;
  const SheetRow({super.key, this.leading, required this.title, this.note, this.trailing, this.chosen = false, this.color, this.onTap});

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.only(bottom: 8),
        child: Material(
          color: AppColors.fillOf(context),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(20),
            side: BorderSide(color: chosen ? AppColors.accentOf(context) : Colors.transparent, width: 2),
          ),
          clipBehavior: Clip.antiAlias,
          child: Semantics(
            button: onTap != null,
            selected: chosen,
            child: InkWell(
              onTap: onTap == null
                  ? null
                  : () {
                      HapticFeedback.selectionClick();
                      onTap!();
                    },
              child: ConstrainedBox(
                constraints: const BoxConstraints(minHeight: 60),
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                  child: Row(children: [
                    if (leading != null) ...[leading!, const SizedBox(width: 12)],
                    Expanded(
                      child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.start, children: [
                        Text(title, maxLines: 2, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 14.2, height: 1.4, fontWeight: FontWeight.w700, color: color ?? AppColors.textPrimaryOf(context))),
                        if (note != null) Text(note!, maxLines: 2, overflow: TextOverflow.ellipsis, style: TextStyle(fontSize: 11.8, height: 1.45, color: AppColors.textSecondaryOf(context))),
                      ]),
                    ),
                    if (trailing != null)
                      Padding(padding: const EdgeInsetsDirectional.only(start: 8), child: IconTheme.merge(data: IconThemeData(size: 22, color: color ?? AppColors.accentOf(context)), child: trailing!)),
                  ]),
                ),
              ),
            ),
          ),
        ),
      );
}

/// What a sheet says when it has nothing to list.
class SheetNote extends StatelessWidget {
  final IconData icon;
  final String text;
  const SheetNote(this.icon, this.text, {super.key});

  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.fromLTRB(32, 12, 32, 40),
        child: Column(mainAxisSize: MainAxisSize.min, children: [
          IconBox(Icon(icon), size: 64),
          const SizedBox(height: 14),
          Text(text, textAlign: TextAlign.center, style: TextStyle(fontSize: 14, height: 1.6, color: AppColors.textSecondaryOf(context))),
        ]),
      );
}

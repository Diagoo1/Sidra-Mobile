import 'package:flutter/material.dart';

import '../app/theme.dart';

/// One choice of an [OptionGroup].
class OptionRow {
  final IconData icon;
  final String label;
  final String? note;

  /// Colour of its icon; the palette's when left out.
  final Color? color;
  final Widget? trailing;
  final VoidCallback? onTap;

  const OptionRow({
    required this.icon,
    required this.label,
    this.note,
    this.color,
    this.trailing,
    this.onTap,
  });
}

/// Choices that belong together: one raised block, a fine line between every
/// two of them, and an arrow on those that open something.
class OptionGroup extends StatelessWidget {
  final String? title;
  final List<OptionRow> rows;

  const OptionGroup({super.key, this.title, required this.rows});

  @override
  Widget build(BuildContext context) {
    final dark = Theme.of(context).brightness == Brightness.dark;
    final onSheet = ModalRoute.of(context) is PopupRoute;
    return Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.stretch,
        mainAxisSize: MainAxisSize.min,
        children: [
          if (title != null)
            Padding(
              padding: const EdgeInsets.fromLTRB(6, 0, 6, 8),
              child: Text(
                title!,
                style: TextStyle(
                  fontSize: 12.8,
                  fontWeight: FontWeight.w700,
                  color: AppColors.textSecondaryOf(context),
                ),
              ),
            ),
          // the one rule of the app: a white card on a page, a soft tint on a sheet that is white itself
          DecoratedBox(
            decoration: BoxDecoration(borderRadius: BorderRadius.circular(24), boxShadow: onSheet ? null : AppColors.cardShadow(context)),
            child: Material(
            color: onSheet ? AppColors.fillOf(context) : AppColors.cardOf(context),
            borderRadius: BorderRadius.circular(24),
            clipBehavior: Clip.antiAlias,
            child: Column(
              children: [
                for (final (i, row) in rows.indexed) ...[
                  if (i > 0)
                    Container(
                      height: 1,
                      margin: const EdgeInsetsDirectional.only(
                          start: 66, end: 14),
                      color: dark
                          ? Colors.white.withValues(alpha: .08)
                          : Colors.black.withValues(alpha: .06),
                    ),
                  _row(context, row),
                ],
              ],
            ),
          )),
        ],
      ),
    );
  }

  Widget _row(BuildContext context, OptionRow row) {
    final color = row.color == null
        ? AppColors.accentOf(context)
        : AppColors.readable(context, row.color!);
    return InkWell(
      onTap: row.onTap,
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
        child: ConstrainedBox(
          constraints: const BoxConstraints(minHeight: 42),
          child: Row(
            children: [
              Container(
                width: 40,
                height: 40,
                decoration: BoxDecoration(
                  color: color.withValues(alpha: .15),
                  borderRadius: BorderRadius.circular(13),
                ),
                child: Icon(row.icon, size: 21, color: color),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Text(
                      row.label,
                      style: TextStyle(
                        fontSize: 14.2,
                        height: 1.4,
                        fontWeight: FontWeight.w700,
                        color: AppColors.textPrimaryOf(context),
                      ),
                    ),
                    if (row.note != null)
                      Text(
                        row.note!,
                        style: TextStyle(
                          fontSize: 11.8,
                          height: 1.45,
                          color: AppColors.textSecondaryOf(context),
                        ),
                      ),
                  ],
                ),
              ),
              const SizedBox(width: 10),
              // a long word on the far side wraps instead of pushing out of the row
              ConstrainedBox(constraints: const BoxConstraints(maxWidth: 104), child: row.trailing ??
                  // Mirrored by itself in Arabic: it points onwards.
                  Icon(
                    Icons.arrow_forward_ios_rounded,
                    size: 15,
                    color: AppColors.textMutedOf(context),
                  )),
            ],
          ),
        ),
      ),
    );
  }
}

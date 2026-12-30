import '../i18n.dart';
import 'package:flutter/material.dart';
import 'package:toastification/toastification.dart';

import '../app/theme.dart';

/// Whether anything is drawn now. Out of sight no frame comes, and a message
/// raised then would run out of time before it is drawn and never close.
bool get _seen => switch (WidgetsBinding.instance.lifecycleState) {
      AppLifecycleState.hidden ||
      AppLifecycleState.paused ||
      AppLifecycleState.detached =>
        false,
      _ => true,
    };

/// Keeps the last message raised out of sight until the app is seen again.
class _HeldToast with WidgetsBindingObserver {
  static final _one = _HeldToast();
  VoidCallback? _last;

  static void keep(VoidCallback show) {
    if (_one._last == null) WidgetsBinding.instance.addObserver(_one);
    _one._last = show;
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state != AppLifecycleState.resumed) return;
    WidgetsBinding.instance.removeObserver(this);
    final show = _last;
    _last = null;
    show?.call();
  }
}

/// A short message at the top. There is one at a time: a new one takes the
/// place of the last. It leaves by itself, or by a press or a drag.
void showTopToast(
  BuildContext context,
  String message, {
  String? description,
  IconData icon = Icons.check_circle_rounded,
  Color? color,
  ToastificationType? type,
  Duration autoCloseDuration = const Duration(seconds: 4),
}) {
  if (!_seen) {
    _HeldToast.keep(() {
      if (!context.mounted) return;
      showTopToast(
        context,
        message,
        description: description,
        icon: icon,
        color: color,
        type: type,
        autoCloseDuration: autoCloseDuration,
      );
    });
    return;
  }
  toastification.dismissAll(delayForAnimation: false);
  final effectiveColor = color ?? AppColors.primary;
  final resolvedType =
      type ??
      (effectiveColor == AppColors.accentRed
          ? ToastificationType.error
          : effectiveColor == AppColors.accentGold
          ? ToastificationType.warning
          : effectiveColor == AppColors.accentGreen
          ? ToastificationType.success
          : ToastificationType.info);

  final isDark = Theme.of(context).brightness == Brightness.dark;
  final item = toastification.show(
    context: context,
    type: resolvedType,
    style: ToastificationStyle
        .flat, // Clean frameless card (no loud colored border!)
    alignment: Alignment.topCenter,
    direction: english ? TextDirection.ltr : TextDirection.rtl,
    primaryColor: effectiveColor,
    backgroundColor: isDark ? AppColors.darkRaised : Colors.white,
    foregroundColor: isDark ? Colors.white : AppColors.textPrimary,
    borderSide: BorderSide.none,
    boxShadow: [
      BoxShadow(
        color: Colors.black.withValues(alpha: isDark ? 0.35 : 0.10),
        blurRadius: 20,
        offset: const Offset(0, 8),
      ),
    ],
    icon: Container(
      width: 34,
      height: 34,
      decoration: BoxDecoration(
        color: effectiveColor.withValues(alpha: 0.14),
        shape: BoxShape.circle,
      ),
      child: Icon(icon, color: effectiveColor, size: 19),
    ),
    title: Text(
      message,
      maxLines: 2,
      overflow: TextOverflow.ellipsis,
      style: TextStyle(
        fontFamily: AppTheme.fontArabic,
        fontFamilyFallback: AppTheme.fontLatin,
        fontSize: 13.2,
        fontWeight: FontWeight.w800,
        color: isDark ? Colors.white : AppColors.textPrimary,
      ),
    ),
    description: description == null
        ? null
        : Text(
            description,
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(
              fontFamily: AppTheme.fontArabic,
              fontFamilyFallback: AppTheme.fontLatin,
              fontSize: 11.6,
              fontWeight: FontWeight.w500,
              color: isDark ? const Color(0xE6FFFFFF) : AppColors.textSecondary,
            ),
          ),
    autoCloseDuration: autoCloseDuration,
    showProgressBar: false,
    closeButton: const ToastCloseButton(showType: CloseButtonShowType.none),
    dragToClose: true,
    pauseOnHover: true,
    closeOnClick: true,
    borderRadius: BorderRadius.circular(18),
    margin: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
  );
  // Drawn only after its time had passed: nothing else would close it.
  WidgetsBinding.instance.addPostFrameCallback((_) {
    if (item.timeStatus == ToastTimeStatus.finished) toastification.dismiss(item);
  });
}

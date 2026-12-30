import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import '../bridge.dart';
import '../i18n.dart';
import 'app_shimmer.dart';
import 'common.dart';
import 'folding_page.dart';
import 'staggered_item.dart';
import 'toast.dart';

/// A page opened over the tabs: the curved head with a back button, then its blocks.
class SubPage extends StatelessWidget {
  final String title;
  final String? subtitle;

  /// The sign of the page; Sidra's own mark when left out.
  final IconData? icon;
  final List<Widget> children;

  /// Lies on the head, under the title (segments, a status line).
  final Widget? below;
  final Widget? foot;

  const SubPage({super.key, required this.title, this.subtitle, this.icon, required this.children, this.below, this.foot});

  @override
  Widget build(BuildContext context) => Scaffold(
        bottomNavigationBar: foot == null ? null : SafeArea(child: Padding(padding: const EdgeInsets.fromLTRB(18, 6, 18, 12), child: SoftCard(padding: const EdgeInsets.all(8), child: foot!))),
        // the page passes under the buttons at its foot, not cut above them
        extendBody: true,
        body: Builder(builder: (context) => FoldingPage(
          title: title,
          subtitle: subtitle,
          mark: HeadMark(icon),
          centred: true,
          back: true,
          below: below,
          padding: EdgeInsets.only(bottom: 30 + MediaQuery.paddingOf(context).bottom),
          children: [for (final (i, c) in children.indexed) StaggeredItem(index: i, child: Padding(padding: const EdgeInsets.fromLTRB(18, 14, 18, 0), child: c))],
        )),
      );
}

/// Shows the television's refusal, or [ok] when it did it. True when it did it.
bool say(BuildContext context, Json answer, [String? ok]) {
  final problem = answer['problem'] as String?;
  if (!context.mounted) return problem == null;
  if (problem != null) {
    HapticFeedback.heavyImpact();
    showTopToast(context, problem, icon: Icons.error_outline_rounded, color: AppColors.accentRed);
  } else if (ok != null) {
    showTopToast(context, ok, color: AppColors.accentGreen, autoCloseDuration: const Duration(seconds: 2));
  }
  return problem == null;
}

/// One control page of the television: loads it, shows a breathing skeleton
/// meanwhile and a retry when it cannot, and redraws from each save's answer.
/// `save` posts to the same domain and returns true when the television did it.
class Domain extends StatefulWidget {
  final String ip, domain;
  final Widget Function(BuildContext context, Json data, Future<bool> Function(Json body, [String? ok]) save) builder;
  const Domain({super.key, required this.ip, required this.domain, required this.builder});
  @override
  State<Domain> createState() => _DomainState();
}

class _DomainState extends State<Domain> {
  Json? _data;
  String? _why;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    setState(() => _why = null);
    // preview: the whole page, at the television's starting values
    if (widget.ip.isEmpty) return setState(() => _data = <String, dynamic>{});
    final r = await Engine.get(widget.ip, widget.domain);
    if (!mounted) return;
    setState(() => r['ok'] == true ? _data = r : _why = r['problem'] as String? ?? t('لم يرسل التلفزيون هذه الصفحة', 'The TV did not send this page'));
  }

  Future<bool> _save(Json body, [String? ok]) async {
    HapticFeedback.selectionClick();
    if (widget.ip.isEmpty) {
      setState(() {}); // a switch goes back to what it was
      return say(context, {'problem': t('وضع المعاينة: اتصل بالتلفزيون لحفظ هذا', 'Preview: connect to a TV to save this')});
    }
    final r = await Engine.post(widget.ip, widget.domain, body);
    if (!mounted) return false;
    final done = say(context, r, ok);
    // the answer is the page as it now is; a refusal is read again so no switch lies
    if (done && r.length > 3) {
      setState(() => _data = r);
    } else {
      await _load();
    }
    return done;
  }

  @override
  Widget build(BuildContext context) {
    if (_why != null) {
      return SoftCard(
        child: Column(children: [
          const Icon(Icons.tv_off_rounded, size: 38),
          const SizedBox(height: 10),
          Text(_why!, textAlign: TextAlign.center),
          const SizedBox(height: 12),
          FilledButton(onPressed: _load, child: Text(t('إعادة المحاولة', 'Try again'))),
        ]),
      );
    }
    if (_data == null) {
      return AppShimmer(
        enabled: true,
        child: Column(children: [
          for (var i = 0; i < 3; i++)
            Padding(
              padding: EdgeInsets.only(bottom: 12),
              child: SoftCard(child: Row(children: [IconBox(Icon(Icons.tv_rounded)), SizedBox(width: 12), Text(t('إعداد من التلفزيون', 'A TV setting'))])),
            ),
        ]),
      );
    }
    return widget.builder(context, _data!, _save);
  }
}

/// Two to four choices in one capsule; the chosen one is slid under.
class Segments<T> extends StatelessWidget {
  final List<(T, String)> options;
  final T? value;
  final ValueChanged<T> onChanged;
  const Segments({super.key, required this.options, required this.value, required this.onChanged});

  @override
  Widget build(BuildContext context) {
    final at = options.indexWhere((o) => o.$1 == value);
    return Container(
      height: 46,
      padding: const EdgeInsets.all(4),
      decoration: BoxDecoration(color: AppColors.fillOf(context), borderRadius: BorderRadius.circular(18)),
      child: Stack(children: [
        if (at >= 0)
          AnimatedAlign(
            alignment: AlignmentDirectional(options.length == 1 ? 0 : -1 + 2 * at / (options.length - 1), 0),
            duration: const Duration(milliseconds: 260),
            curve: Curves.easeOutCubic,
            child: FractionallySizedBox(
              widthFactor: 1 / options.length,
              heightFactor: 1,
              child: DecoratedBox(
                decoration: BoxDecoration(
                  color: AppColors.dark(context) ? Color.lerp(AppColors.darkRaised, Colors.white, .13) : Colors.white,
                  borderRadius: BorderRadius.circular(14),
                  boxShadow: const [BoxShadow(color: Color(0x1F10263A), blurRadius: 8, offset: Offset(0, 2))],
                ),
              ),
            ),
          ),
        Row(children: [
          for (final (i, o) in options.indexed)
            Expanded(
              child: GestureDetector(
                behavior: HitTestBehavior.opaque,
                onTap: () {
                  HapticFeedback.selectionClick();
                  onChanged(o.$1);
                },
                child: Center(
                  child: Text(
                    o.$2,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: i == at ? AppColors.accentOf(context) : AppColors.textSecondaryOf(context)),
                  ),
                ),
              ),
            ),
        ]),
      ]),
    );
  }
}

/// One of a few values, on a card under its name: one capsule while the words
/// fit in it, separate pills when they are many or long.
class Chips extends StatelessWidget {
  final String title, value;
  final List<(String, String)> options;
  final ValueChanged<String> onChanged;
  const Chips(this.title, {super.key, required this.value, required this.options, required this.onChanged});

  @override
  Widget build(BuildContext context) => SoftCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Text(title, style: const TextStyle(fontSize: 14.2, fontWeight: FontWeight.w700)),
          const SizedBox(height: 10),
          if (options.length <= 5 && options.every((o) => o.$2.length * options.length <= 40))
            Segments<String>(options: options, value: value, onChanged: onChanged)
          else
            Pills<String>(options: options, chosen: (v) => v == value, onTap: onChanged),
        ]),
      );
}

/// Choices as soft pills that wrap; the chosen one takes the accent.
class Pills<T> extends StatelessWidget {
  final List<(T, String)> options;
  final bool Function(T) chosen;
  final ValueChanged<T> onTap;

  /// For pills lying on the page itself instead of on a card.
  final bool onPage;
  const Pills({super.key, required this.options, required this.chosen, required this.onTap, this.onPage = false});

  @override
  Widget build(BuildContext context) => Wrap(spacing: 8, runSpacing: 8, children: [
        for (final (value, label) in options)
          Semantics(
            button: true,
            selected: chosen(value),
            child: GestureDetector(
              behavior: HitTestBehavior.opaque,
              onTap: () {
                HapticFeedback.selectionClick();
                onTap(value);
              },
              child: AnimatedContainer(
                duration: const Duration(milliseconds: 220),
                curve: Curves.easeOutCubic,
                constraints: const BoxConstraints(minHeight: 44, minWidth: 54),
                padding: const EdgeInsets.symmetric(horizontal: 15, vertical: 10),
                decoration: BoxDecoration(
                  color: chosen(value) ? AppColors.action : (onPage ? AppColors.cardOf(context) : AppColors.fillOf(context)),
                  borderRadius: BorderRadius.circular(16),
                  boxShadow: onPage ? AppColors.softShadow(context) : null,
                ),
                child: Text(label,
                    textAlign: TextAlign.center,
                    style: TextStyle(fontSize: 13, fontWeight: FontWeight.w700, color: chosen(value) ? AppColors.onAction : AppColors.textPrimaryOf(context))),
              ),
            ),
          ),
      ]);
}

/// A small heading between blocks.
class Heading extends StatelessWidget {
  final String text;
  const Heading(this.text, {super.key});
  @override
  Widget build(BuildContext context) => Padding(
        padding: const EdgeInsets.fromLTRB(4, 6, 4, 0),
        child: Text(text, style: TextStyle(fontSize: 13.5, fontWeight: FontWeight.w700, color: AppColors.textSecondaryOf(context))),
      );
}

/// A number as the television sends it: some of its settings come back as text ("0").
int intOf(Object? v, [int missing = 0]) => v is num ? v.toInt() : int.tryParse('$v') ?? missing;

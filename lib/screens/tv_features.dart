import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../i18n.dart';
import '../app/theme.dart';
import '../app/transitions.dart';
import '../bridge.dart';
import '../widgets/app_shimmer.dart';
import '../widgets/common.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/toast.dart';
import 'maintenance.dart';

/// Every TV setting with no screen of its own here: the TV describes a page as rows and this draws them.
class TvFeaturesPage extends StatefulWidget {
  final String ip, page;
  const TvFeaturesPage({super.key, required this.ip, this.page = ''});
  @override
  State<TvFeaturesPage> createState() => _TvFeaturesPageState();
}

/// The sign of a page of the television, by the start of its id.
IconData _sign(String id) => switch (id.split(':').first) {
      'apps' || 'app' => Icons.apps_rounded,
      'screen' => Icons.palette_rounded,
      'place' => Icons.location_on_rounded,
      'family' => Icons.group_rounded,
      'content' => Icons.download_rounded,
      'auto' => Icons.schedule_rounded,
      'welcome' => Icons.waving_hand_rounded,
      'system' => Icons.settings_rounded,
      'control' => Icons.tune_rounded,
      'more' => Icons.notifications_rounded,
      'pages' => Icons.auto_stories_rounded,
      'sheikhs' || 'sheikh' => Icons.graphic_eq_rounded,
      _ => Icons.folder_open_rounded,
    };

const _previewIds = ['apps', 'screen', 'place', 'family', 'content', 'auto', 'welcome', 'system', 'control', 'more', 'pages'];

/// The root page as the TV sends it, for preview mode.
List<List<String>> get _preview => [
      [t('التطبيقات', 'Apps'), t('الترتيب والاسم واللون والقفل والإزالة', 'Order, name, colour, lock and removal')],
      [t('الشاشة والمظهر', 'Screen and look'), t('الوضع الليلي والضيوف وشكل الرئيسية', 'Night mode, guests and home style')],
      [t('الموقع', 'Location'), t('البحث عن مدينة أو الإحداثيات', 'Search a city or enter coordinates')],
      [t('الملفات الشخصية والرمز', 'Profiles and PIN'), ''],
      [t('التنزيلات والألبومات والابتهالات', 'Downloads, photo sets and ibtihalat'), ''],
      [t('الروتين والقواعد', 'Routines and rules'), ''],
      [t('شاشة الترحيب', 'Welcome screen'), ''],
      [t('النظام', 'System'), t('التحديثات وحجب الإعلانات وواي فاي الضيوف وأزرار الريموت', 'Updates, ad blocking, guest Wi-Fi and remote buttons')],
      [t('مركز التحكم', 'Control centre'), t('الصفوف الظاهرة وترتيبها وزر الترس', 'Rows shown, their order, the cog')],
      [t('المزيد', 'More'), t('التنبيهات والأصوات وجلسة العائلة', 'Alerts, sounds and family sitting')],
      [t('صفحات ورسائل ومناسبات', 'Pages, messages and occasions'), ''],
    ];

class _TvFeaturesPageState extends State<TvFeaturesPage> {
  Json? _data;
  String? _why;

  @override
  void initState() {
    super.initState();
    _load();
  }

  Future<void> _load() async {
    if (widget.ip.isEmpty) return;
    setState(() => _why = null);
    final r = await Engine.get(widget.ip, 'extra:${widget.page}');
    if (!mounted) return;
    setState(() {
      if (r['rows'] is List) {
        _data = r;
      } else {
        _why = r['problem'] as String? ?? t('هذه الصفحة تحتاج إلى تحديث سِدرة على التلفزيون.', 'This page needs a newer Sidra on the TV.');
      }
    });
  }

  Future<void> _send(String id, String value) async {
    HapticFeedback.selectionClick();
    final r = await Engine.post(widget.ip, 'extra:${widget.page}', {'id': id, 'value': value});
    if (!mounted) return;
    final said = r['message'] as String? ?? '';
    final ok = r['ok'] == true;
    showTopToast(context, said.isNotEmpty ? said : r['problem'] as String? ?? t('تم', 'Done'),
        icon: ok ? Icons.check_circle_rounded : Icons.error_outline_rounded, color: ok ? AppColors.accentGreen : AppColors.accentRed);
    await _load();
  }

  Future<void> _sure(Json row, String value) async {
    final question = row['confirm'] as String? ?? '';
    final danger = RegExp('حذف|إزالة|مسح|نسيان|delete|remove|clear|forget', caseSensitive: false).hasMatch('${row['label']} $question');
    if (question.isNotEmpty && !await askSure(context, '${row['label']}', question, danger: danger)) return;
    if (mounted) await _send('${row['id']}', value);
  }

  OptionRow _row(Json r) {
    final label = '${r['label'] ?? ''}';
    String? note(Object? v) => v == null || '$v'.isEmpty ? null : '$v';
    switch (r['type']) {
      case 'info':
        return OptionRow(icon: Icons.info_rounded, label: label, note: note(r['sub']), trailing: const SizedBox());
      case 'open':
        return OptionRow(
          icon: _sign('${r['id']}'),
          label: label,
          note: note(r['sub']),
          onTap: () async {
            await Navigator.of(context).push(AppPageRoute(page: TvFeaturesPage(ip: widget.ip, page: '${r['id']}')));
            if (mounted) _load();
          },
        );
      case 'toggle':
        final on = r['value'] == true;
        return toggleRow(Icons.tune_rounded, label, on, () => _send('${r['id']}', on ? '0' : '1'));
      case 'action':
        return OptionRow(icon: Icons.play_arrow_rounded, label: label, onTap: () => _sure(r, ''), trailing: const SizedBox());
      case 'text':
        return OptionRow(
          icon: Icons.edit_rounded,
          label: label,
          note: note(r['value']),
          onTap: () async {
            final typed = await askText(context, label, '${r['value'] ?? ''}');
            if (typed != null && mounted) await _send('${r['id']}', typed);
          },
        );
      default: // a long list of choices
        final options = _options(r);
        return OptionRow(
          icon: Icons.list_rounded,
          label: label,
          note: note(options.where((o) => o.$1 == '${r['value']}').firstOrNull?.$2),
          onTap: () async {
            final picked = await showBlockSheet<String>(context, label, [
              Builder(
                builder: (c) => OptionGroup(rows: [
                  for (final o in options)
                    OptionRow(icon: o.$1 == '${r['value']}' ? Icons.check_circle_rounded : Icons.circle_rounded, label: o.$2, onTap: () => Navigator.pop(c, o.$1), trailing: const SizedBox()),
                ]),
              ),
            ]);
            if (picked != null && mounted) await _sure(r, picked);
          },
        );
    }
  }

  List<(String, String)> _options(Json r) =>
      [for (final o in (r['options'] as List?) ?? const []) ('${o[0]}', '${o[1]}')];

  /// Rows that belong together share a block; heads and chips break it.
  List<Widget> _blocks(List rows) {
    final out = <Widget>[];
    var group = <OptionRow>[];
    void flush() {
      if (group.isEmpty) return;
      out.add(OptionGroup(rows: group));
      group = [];
    }

    for (final Json r in rows.cast<Json>()) {
      if (r['type'] == 'head') {
        flush();
        out.add(Heading('${r['label']}'));
      } else if (r['type'] == 'choice' && _options(r).length <= 6 && _options(r).any((o) => o.$1 == '${r['value']}')) {
        // a few values with one chosen sit on the page
        flush();
        out.add(Chips(
          '${r['label']}',
          value: '${r['value']}',
          options: _options(r),
          onChanged: (v) {
            if (v != '${r['value']}') _sure(r, v);
          },
        ));
      } else if (const ['info', 'open', 'toggle', 'action', 'text', 'choice'].contains(r['type'])) {
        group.add(_row(r));
      }
    }
    flush();
    return out;
  }

  @override
  Widget build(BuildContext context) {
    final List<Widget> children;
    if (widget.ip.isEmpty) {
      children = [
        OptionGroup(rows: [
          for (final (i, p) in _preview.indexed)
            OptionRow(icon: _sign(_previewIds[i]), label: p[0], note: p[1].isEmpty ? null : p[1], onTap: () => showTopToast(context, t('وضع المعاينة', 'Preview mode'))),
        ]),
      ];
    } else if (_why != null) {
      children = [
        SoftCard(
          child: Column(children: [
            const Icon(Icons.tv_off_rounded, size: 38),
            const SizedBox(height: 10),
            Text(_why!, textAlign: TextAlign.center),
            const SizedBox(height: 12),
            FilledButton(onPressed: _load, child: Text(t('إعادة المحاولة', 'Retry'))),
          ]),
        ),
      ];
    } else if (_data == null) {
      children = [
        for (var i = 0; i < 4; i++)
          AppShimmer(enabled: true, child: SoftCard(child: Row(children: [IconBox(Icon(Icons.tv_rounded)), SizedBox(width: 12), Text(t('إعداد من التلفزيون', 'TV setting'))]))),
      ];
    } else {
      children = [
        if (_data!['writable'] != true) SoftCard(child: Text(t('للعرض فقط. للتعديل افتح «تخصيص سِدرة من الهاتف» على التلفزيون.', 'Read only. To change things, open “Customise Sidra from the phone” on the TV.'))),
        ..._blocks(_data!['rows'] as List),
      ];
    }
    final title = _data?['title'] as String? ?? '';
    return SubPage(icon: Icons.connected_tv_rounded, title: title.isEmpty ? t('خواص التلفزيون', 'TV features') : title, children: children);
  }
}

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/common.dart';
import '../widgets/motion_60fps/gooey_toggle_switch.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/sheet.dart';

typedef Save = Future<bool> Function(Json body, [String? ok]);

// ---- rows shared with the saver and prayer pages ----

/// A setting that is on or off.
OptionRow switchRow(IconData icon, String label, bool value, ValueChanged<bool> onChanged, {String? note}) => OptionRow(
      icon: icon,
      label: label,
      note: note,
      onTap: () => onChanged(!value),
      trailing: GooeyToggleSwitch(value: value, onChanged: onChanged),
    );

/// A setting chosen from a list in a sheet; the choice shows under its name.
OptionRow pickRow(BuildContext context, IconData icon, String label, List<(String, String)> options, String value, ValueChanged<String> onPick,
        {bool search = false}) =>
    OptionRow(
      icon: icon,
      label: label,
      note: options.firstWhere((o) => o.$1 == value, orElse: () => options.first).$2,
      onTap: () async {
        final v = await showPicker(context, label, options, value, search: search);
        if (v != null) onPick(v);
      },
    );

/// The chosen value, or null when the sheet was closed. [also] holds extra words to search by.
Future<String?> showPicker(BuildContext context, String title, List<(String, String)> options, String value,
    {bool search = false, Map<String, String> also = const {}}) {
  var q = '';
  return showSheet<String>(
    context,
    title,
    StatefulBuilder(builder: (context, redraw) {
      final shown = [for (final o in options) if ('${o.$2} ${also[o.$1] ?? ''}'.toLowerCase().contains(q)) o];
      return Column(mainAxisSize: MainAxisSize.min, children: [
        if (search)
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 12),
            child: TextField(
              onChanged: (s) => redraw(() => q = s.trim().toLowerCase()),
              decoration: InputDecoration(hintText: t('ابحث', 'Search'), prefixIcon: Icon(Icons.search_rounded)),
            ),
          ),
        Flexible(
          child: ListView.builder(
            shrinkWrap: true,
            padding: EdgeInsets.fromLTRB(16, 0, 16, 16 + MediaQuery.paddingOf(context).bottom),
            itemCount: shown.length,
            itemBuilder: (context, i) => SheetRow(
              title: shown[i].$2,
              chosen: shown[i].$1 == value,
              trailing: shown[i].$1 == value ? const Icon(Icons.check_circle_rounded) : null,
              onTap: () => Navigator.pop(context, shown[i].$1),
            ),
          ),
        ),
      ]);
    }),
  );
}

/// Asks before something is lost; true when the person went on.
Future<bool> confirmRed(BuildContext context, String question, String yes) async =>
    await showDialog<bool>(
      context: context,
      builder: (context) => AlertDialog(
        content: Text(question),
        actions: [
          TextButton(onPressed: () => Navigator.pop(context, false), child: Text('إلغاء')),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: AppColors.accentRed, foregroundColor: Colors.white),
            onPressed: () => Navigator.pop(context, true),
            child: Text(yes),
          ),
        ],
      ),
    ) ??
    false;

/// Two to four choices under their name.
Widget choice(String title, List<(String, String)> options, String value, ValueChanged<String> onPick) => Padding(
      padding: const EdgeInsets.only(bottom: 14),
      child: Chips(title, options: options, value: value, onChanged: onPick),
    );

/// A number on a track; sent once, when the finger lifts.
class SliderTile extends StatefulWidget {
  final String title;
  final int value, min, max, step;
  final String Function(int) show;
  final Future<bool> Function(int) onSet;
  const SliderTile(this.title,
      {super.key, required this.value, required this.min, required this.max, this.step = 1, required this.show, required this.onSet});
  @override
  State<SliderTile> createState() => _SliderTileState();
}

class _SliderTileState extends State<SliderTile> {
  late int _v = widget.value;

  @override
  void didUpdateWidget(SliderTile old) {
    super.didUpdateWidget(old);
    _v = widget.value;
  }

  @override
  Widget build(BuildContext context) {
    final v = _v.clamp(widget.min, widget.max);
    return Padding(
      padding: EdgeInsets.only(bottom: 10),
      child: SoftCard(
        padding: EdgeInsets.fromLTRB(14, 12, 14, 4),
        child: Column(children: [
          Row(children: [
            Expanded(child: Text(widget.title, style: TextStyle(fontWeight: FontWeight.w700, color: AppColors.textPrimaryOf(context)))),
            Text(widget.show(v), style: TextStyle(fontWeight: FontWeight.w700, color: AppColors.accentOf(context))),
          ]),
          Semantics(
            label: widget.title,
            child: Slider(
              value: v.toDouble(),
              min: widget.min.toDouble(),
              max: widget.max.toDouble(),
              divisions: (widget.max - widget.min) ~/ widget.step,
              semanticFormatterCallback: (x) => widget.show(x.round()),
              onChanged: (x) => setState(() => _v = x.round()),
              onChangeEnd: (x) async {
                final done = await widget.onSet(x.round());
                if (!done && mounted) setState(() => _v = widget.value);
              },
            ),
          ),
        ]),
      ),
    );
  }
}

// ---- backgrounds, atmosphere, family photos, depth scenes ----

class ScenesPage extends StatefulWidget {
  final String ip;

  /// Opens the design page; its row is left out when not given.
  final VoidCallback? onDesign;
  const ScenesPage({super.key, required this.ip, this.onDesign});
  @override
  State<ScenesPage> createState() => _ScenesPageState();
}

class _ScenesPageState extends State<ScenesPage> {
  int _round = 0;

  Future<void> _import() async {
    final r = await Engine.pickPhoto(widget.ip);
    if (!mounted || r.isEmpty) return;
    if (say(context, r, t('أُضيفت الصورة إلى صور البيت', 'Photo added to family photos'))) setState(() => _round++);
  }

  @override
  Widget build(BuildContext context) => SubPage(icon: Icons.image_rounded, title: t('الخلفيات والمشاهد', 'Scenes & Photos'), children: [
        Domain(key: ValueKey(_round), ip: widget.ip, domain: 'scenes', builder: _body),
      ]);

  Widget _body(BuildContext context, Json d, Save save) {
    Future<bool> set(String k, Object v) => save({k: v}, t('تم الحفظ', 'Saved'));
    bool on(String k) => d[k] == true;
    String str(String k, String or) => '${d[k] ?? or}';
    final builtins = [for (final e in d['builtin_scenes'] as List? ?? []) if ('$e'.isNotEmpty) '$e'];
    final photos = [for (final e in d['photos'] as List? ?? []) if ('$e'.isNotEmpty) '$e'];
    final depth = [for (final e in d['depth_catalog'] as List? ?? []) if (e is Map) e];
    final hush = str('hush', '0');

    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      if (builtins.isNotEmpty) ...[
        if (widget.onDesign != null)
          OptionGroup(rows: [
            OptionRow(icon: Icons.wallpaper_rounded, label: t('الخلفيات وشاشة التوقف', 'Backgrounds and screensaver'), note: t('المصدر والترتيب، وصوت التوقف وساعته وصوره', 'Source and order, screensaver sound, clock and photos'), onTap: widget.onDesign),
          ]),
        Heading(t('معاينة خلفيات سِدرة', 'SIDRA Backdrops Gallery')),
        SizedBox(height: 8),
        _strip(110, [for (final id in builtins) _Thumb(widget.ip, 'scene_thumb?id=${Uri.encodeQueryComponent(id)}', width: 196)]),
      ],
      OptionGroup(title: t('الهدوء وصوت المشاهد', 'Cinema, Hush & Audio'), rows: [
        switchRow(Icons.movie_rounded, t('وضع السينما', 'Cinema mode'), on('cinema'), (v) => set('cinema', v), note: t('يوقف التنبيهات لمدة 3 ساعات', 'Pauses alerts for 3 hours')),
      ]),
      choice(t('عدم الإزعاج', 'Do not disturb'), [('0', t('متوقف', 'Off')), ('1', t('ساعة', '1 hour')), ('2', t('ساعتان', '2 hours'))], hush, (v) => set('hush', int.parse(v))),
      OptionGroup(rows: [
        pickRow(context, Icons.graphic_eq_rounded, t('مصدر صوت المشاهد', 'Scene Audio Source'), [
          ('scene', t('صوت المشهد', 'Scene Audio')), ('mix', t('الخلطة', 'Sound Mixer')), ('radio', t('الإذاعة', 'Quran Radio')), ('reciter', t('القارئ', 'Reciter')), ('nature', t('الطبيعة', 'Nature')), ('off', t('صامت', 'Off')),
        ], str('scene_sound', 'scene'), (v) => set('scene_sound', v)),
      ]),
      OptionGroup(title: t('الأجواء الحية', 'Living Atmosphere'), rows: [
        switchRow(Icons.wb_twilight_rounded, t('تفعيل الأجواء الحية', 'Enable Living Atmosphere'), on('atmo'), (v) => set('atmo', v), note: t('تتغير الخلفية والإضاءة حسب الوقت والمناسبة', 'Adapts look to time and occasions')),
        pickRow(context, Icons.palette_rounded, t('الجو النشط حاليًا', 'Active Atmosphere Mood'), [
          ('', t('تلقائي حسب الوقت', 'Auto by Time')), ('dawn', t('الفجر', 'Fajr')), ('day', t('النهار', 'Day')), ('sunset', t('الغروب', 'Sunset')), ('night', t('الليل', 'Night')),
          ('friday', t('الجمعة', 'Friday')), ('ramadan', t('رمضان', 'Ramadan')), ('eid', t('العيد', 'Eid')), ('hajj', t('الحج', 'Hajj')), ('mine', t('صوري', 'My Photos')),
        ], str('atmo_now', ''), (v) => set('atmo_now', v)),
        pickRow(context, Icons.schedule_rounded, t('توقيت عرض صوري تلقائيًا', 'Schedule My Photos'), [
          ('', t('دائمًا', 'Always')), ('5-8', t('5–8 ص', '5–8 AM')), ('12-15', t('12–3 م', '12–3 PM')), ('17-20', t('5–8 م', '5–8 PM')), ('20-23', t('8–11 م', '8–11 PM')), ('22-6', t('10 م – 6 ص', '10 PM–6 AM')),
        ], str('atmo_mine_time', ''), (v) => set('atmo_mine_time', v)),
      ]),
      OptionGroup(title: t('خيارات تفاعل الأجواء الحية', 'Atmosphere Adaptive Controls'), rows: [
        switchRow(Icons.blur_on_rounded, t('لون الزجاج التفاعلي', 'Adaptive glass tint'), on('atmo_glass'), (v) => set('atmo_glass', v)),
        switchRow(Icons.brightness_medium_rounded, t('تخفيف إضاءة الشاشة', 'Ambient screen dimmer'), on('atmo_dim'), (v) => set('atmo_dim', v)),
        switchRow(Icons.color_lens_rounded, t('لون التمييز مع الجو', 'Atmosphere accent color'), on('atmo_accent'), (v) => set('atmo_accent', v)),
        switchRow(Icons.cloud_rounded, t('ربط الأجواء بالطقس', 'Adapt to weather'), on('atmo_weather'), (v) => set('atmo_weather', v)),
        switchRow(Icons.volume_up_rounded, t('أصوات الأجواء التلقائية', 'Adaptive atmosphere sound'), on('atmo_sound'), (v) => set('atmo_sound', v)),
        OptionRow(
          icon: Icons.restart_alt_rounded,
          label: t('إعادة ضبط الأجواء الحية', 'Reset Living Atmosphere'),
          color: AppColors.accentRed,
          onTap: () async {
            if (await confirmRed(context, t('إعادة ضبط كل خيارات الأجواء الحية؟', 'Reset every Living Atmosphere option?'), t('إعادة ضبط', 'Reset')) && context.mounted) await set('atmo_reset', true);
          },
        ),
      ]),
      OptionGroup(title: t('صور البيت والكارت', 'Family Photos & Photo Card'), rows: [
        OptionRow(icon: Icons.add_photo_alternate_rounded, label: t('استيراد صورة جديدة من الهاتف', 'Import New Photo from Phone'), note: t('تُرسل وتُضاف مباشرة إلى صور البيت على التلفزيون', 'Uploads directly to TV family photos'), onTap: _import),
      ]),
      if (photos.isNotEmpty)
        _strip(88, [
          for (final fn in photos)
            Semantics(
              button: true,
              label: t('حذف الصورة $fn', 'Delete photo $fn'),
              child: Press(
                onTap: () async {
                  if (await confirmRed(context, t('حذف هذه الصورة من صور البيت على التلفزيون؟', 'Delete this photo from TV family photos?'), t('حذف الصورة', 'Delete Photo')) && context.mounted) {
                    await set('delete_photo', fn);
                  }
                },
                child: Stack(children: [
                  _Thumb(widget.ip, 'photo_thumb?name=${Uri.encodeQueryComponent(fn)}', width: 144, key: ValueKey(fn)),
                  PositionedDirectional(
                    top: 6,
                    end: 6,
                    child: CircleAvatar(radius: 13, backgroundColor: Colors.black54, child: Icon(Icons.delete_rounded, size: 15, color: Colors.white)),
                  ),
                ]),
              ),
            ),
        ]),
      OptionGroup(rows: [
        pickRow(context, Icons.filter_rounded, t('عدد الصور المعروضة في الكارت', 'Photos Shown in Card'), [('1', '1'), ('2', '2'), ('3', '3'), ('4', '4'), ('5', '5')],
            str('photo_count', '1'), (v) => set('photo_count', int.parse(v))),
      ]),
      choice(t('طريقة عرض صور الكارت', 'Photo Card Display Mode'), [('rotate', t('واحدة بالدور', 'Rotate')), ('grid', t('المجموعة معًا', 'Collage')), ('row', t('تتابع الصف', 'Row strip')), ('fixed', t('ثابتة', 'Fixed'))],
          str('photo_mode', 'rotate'), (v) => set('photo_mode', v)),
      if (depth.isNotEmpty)
        OptionGroup(title: t('مكتبة مشاهد العمق', 'Depth Scenes Library'), rows: [for (final sc in depth) _depthRow(context, sc, d, save)]),
    ]);
  }

  OptionRow _depthRow(BuildContext context, Map sc, Json d, Save save) {
    final id = '${sc['id'] ?? ''}';
    final label = t('${sc['ar'] ?? id}', '${sc['en'] ?? id}');
    final ready = sc['ready'] == true;
    return OptionRow(
      icon: ready ? Icons.layers_rounded : Icons.download_rounded,
      label: label,
      note: ready
          ? '${d['depth_home'] == id ? t('نشط في الرئيسية · ', 'Active Home · ') : ''}${d['depth_saver'] == id ? t('نشط بالتوقف · ', 'Active Saver · ') : ''}${t('مثبّت وجاهز', 'Installed & Ready')}'
          : t('متاح للتنزيل', 'Available to download'),
      onTap: () async {
        if (!ready) {
          await save({'depth_download': id}, t('بدأ التنزيل على التلفزيون', 'Download started on TV'));
          return;
        }
        final what = await showPicker(context, label,
            [('depth_home', t('تعيين كخلفية الرئيسية', 'Set as Home Scene')), ('depth_saver', t('تعيين كشاشة التوقف', 'Set as Screen Saver')), ('depth_delete', t('حذف ملفات المشهد', 'Delete Scene Files'))], '');
        if (what == null || !context.mounted) return;
        if (what == 'depth_delete' && !await confirmRed(context, t('حذف ملفات مشهد «$label» من التلفزيون؟', 'Delete the files of “$label” from the TV?'), t('حذف', 'Delete'))) return;
        if (context.mounted) await save({what: id}, t('تم الحفظ', 'Saved'));
      },
    );
  }

  Widget _strip(double height, List<Widget> children) => Padding(
        padding: EdgeInsets.only(bottom: 14),
        child: SizedBox(
          height: height,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            clipBehavior: Clip.none,
            itemCount: children.length,
            separatorBuilder: (_, _) => SizedBox(width: 10),
            itemBuilder: (_, i) => children[i],
          ),
        ),
      );
}

class _Thumb extends StatefulWidget {
  final String ip, path;
  final double width;
  const _Thumb(this.ip, this.path, {super.key, required this.width});
  @override
  State<_Thumb> createState() => _ThumbState();
}

class _ThumbState extends State<_Thumb> {
  late final Future<String> _url = Engine.image(widget.ip, widget.path);

  @override
  Widget build(BuildContext context) {
    final blank = ColoredBox(color: AppColors.fillOf(context), child: Center(child: Icon(Icons.image_rounded, color: AppColors.textMutedOf(context))));
    return ClipRRect(
      borderRadius: BorderRadius.circular(16),
      child: SizedBox(
        width: widget.width,
        height: double.infinity,
        child: FutureBuilder<String>(
          future: _url,
          builder: (_, s) => s.data == null ? blank : Image.network(s.data!, fit: BoxFit.cover, errorBuilder: (_, _, _) => blank),
        ),
      ),
    );
  }
}

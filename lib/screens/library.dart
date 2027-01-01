import 'dart:convert';
import 'dart:io';
import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../app/theme.dart';
import '../bridge.dart';
import '../i18n.dart';
import '../widgets/app_shimmer.dart';
import '../widgets/common.dart';
import '../widgets/folding_page.dart';
import '../widgets/motion_60fps/gooey_toggle_switch.dart';
import '../widgets/option_group.dart';
import '../widgets/page.dart';
import '../widgets/sheet.dart';
import '../widgets/staggered_item.dart';
import '../widgets/toast.dart';
import 'remote_sheets.dart';

const _surahs = 'الفاتحة,البقرة,آل عمران,النساء,المائدة,الأنعام,الأعراف,الأنفال,التوبة,يونس,هود,يوسف,الرعد,إبراهيم,الحجر,النحل,الإسراء,الكهف,مريم,طه,الأنبياء,الحج,المؤمنون,النور,الفرقان,الشعراء,النمل,القصص,العنكبوت,الروم,لقمان,السجدة,الأحزاب,سبأ,فاطر,يس,الصافات,ص,الزمر,غافر,فصلت,الشورى,الزخرف,الدخان,الجاثية,الأحقاف,محمد,الفتح,الحجرات,ق,الذاريات,الطور,النجم,القمر,الرحمن,الواقعة,الحديد,المجادلة,الحشر,الممتحنة,الصف,الجمعة,المنافقون,التغابن,الطلاق,التحريم,الملك,القلم,الحاقة,المعارج,نوح,الجن,المزمل,المدثر,القيامة,الإنسان,المرسلات,النبأ,النازعات,عبس,التكوير,الانفطار,المطففين,الانشقاق,البروج,الطارق,الأعلى,الغاشية,الفجر,البلد,الشمس,الليل,الضحى,الشرح,التين,العلق,القدر,البينة,الزلزلة,العاديات,القارعة,التكاثر,العصر,الهمزة,الفيل,قريش,الماعون,الكوثر,الكافرون,النصر,المسد,الإخلاص,الفلق,الناس';
const _surahsEn = 'Al-Fatihah,Al-Baqarah,Aal-E-Imran,An-Nisa,Al-Maidah,Al-Anam,Al-Araf,Al-Anfal,At-Tawbah,Yunus,Hud,Yusuf,Ar-Rad,Ibrahim,Al-Hijr,An-Nahl,Al-Isra,Al-Kahf,Maryam,Ta-Ha,Al-Anbiya,Al-Hajj,Al-Muminun,Al-Nur,Al-Furqan,Ash-Shuara,An-Naml,Al-Qasas,Al-Ankabut,Ar-Rum,Luqman,As-Sajdah,Al-Ahzab,Saba,Fatir,Ya-Sin,As-Saffat,Sad,Az-Zumar,Ghafir,Fussilat,Ash-Shura,Az-Zukhruf,Ad-Dukhan,Al-Jathiyah,Al-Ahqaf,Muhammad,Al-Fath,Al-Hujurat,Qaf,Adh-Dhariyat,At-Tur,An-Najm,Al-Qamar,Ar-Rahman,Al-Waqiah,Al-Hadid,Al-Mujadila,Al-Hashr,Al-Mumtahanah,As-Saff,Al-Jumuah,Al-Munafiqun,At-Taghabun,At-Talaq,At-Tahrim,Al-Mulk,Al-Qalam,Al-Haqqah,Al-Maarij,Nuh,Al-Jinn,Al-Muzzammil,Al-Muddaththir,Al-Qiyamah,Al-Insan,Al-Mursalat,An-Naba,An-Naziat,Abasa,At-Takwir,Al-Infitar,Al-Mutaffifin,Al-Inshiqaq,Al-Buruj,At-Tariq,Al-Ala,Al-Ghashiyah,Al-Fajr,Al-Balad,Ash-Shams,Al-Layl,Ad-Duha,Ash-Sharh,At-Tin,Al-Alaq,Al-Qadr,Al-Bayyinah,Az-Zalzalah,Al-Adiyat,Al-Qariah,At-Takathur,Al-Asr,Al-Humazah,Al-Fil,Quraysh,Al-Maun,Al-Kawthar,Al-Kafirun,An-Nasr,Al-Masad,Al-Ikhlas,Al-Falaq,An-Nas';
final _names = _surahs.split(','), _namesEn = _surahsEn.split(',');
String _surah(int n) {
  final i = n.clamp(1, 114) - 1;
  return t('سورة ${_names[i]}', 'Surah ${_namesEn[i]}');
}

String _juz(Object n) => '${t('جزء', 'Juz')} $n';
String _nameOf(Json o) => english ? '${o['en'] ?? o['name']}' : '${o['name']}';

const _juzPages = [1, 22, 42, 62, 82, 102, 121, 142, 162, 182, 201, 222, 242, 262, 282, 302, 322, 342, 362, 382, 402, 422, 442, 462, 482, 502, 522, 542, 562, 582];
List<String> get _verseReciters => [t('الحصري', 'Al-Husary'), t('المنشاوي', 'Al-Minshawi'), t('عبد الباسط', 'Abdul Basit'), t('العفاسي', 'Al-Afasy'), t('السديس', 'As-Sudais'), t('المعيقلي', 'Al-Muaiqly'), t('الشريم', 'Ash-Shuraym'), t('الشاطري', 'Ash-Shatri'), t('الحذيفي', 'Al-Hudhaify'), t('العجمي', 'Al-Ajamy'), t('محمد أيوب', 'Muhammad Ayyub'), t('جبريل', 'Jibreel'), t('الحصري المجوّد', 'Husary Mujawwad')];

/// Page colours of the mushaf themes: id, name, paper, border, ink, heading.
List<(int, String, Color, Color, Color, Color)> get _mushafThemes => [
  (-1, t('تلقائي', 'Auto'), const Color(0xFF1C2E33), Color(0xFF6B8B92), Color(0xFFE2EEF0), Color(0xFF9AD2C7)),
  (0, t('كلاسيك', 'Classic'), const Color(0xFFF3E8D2), Color(0xFFB89A67), Color(0xFF2A2014), Color(0xFF8D6A36)),
  (1, t('ليلي', 'Midnight'), const Color(0xFF18202C), Color(0xFF485E7E), Color(0xFFDDE5F0), Color(0xFF7BA3D6)),
  (2, t('زمردي', 'Emerald'), const Color(0xFF103026), Color(0xFF3A8268), Color(0xFFDEF2EA), Color(0xFF62C29E)),
  (3, t('ياقوتي', 'Sapphire'), const Color(0xFF12243E), Color(0xFF3B69A8), Color(0xFFDFECFC), Color(0xFF74A8EB)),
  (5, t('مخطوطة', 'Vintage'), const Color(0xFFE2CFA8), Color(0xFF9D7D4C), Color(0xFF332412), Color(0xFF7A5828)),
];

List<Json> _maps(Object? v) => [for (final e in v as List? ?? const []) if (e is Map) e.cast<String, dynamic>()];

Future<bool> _confirm(BuildContext context, String title, String body, String yes) async =>
    await showDialog<bool>(
      context: context,
      builder: (c) => AlertDialog(
        title: Text(title),
        content: Text(body),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c, false), child: Text(t('إلغاء', 'Cancel'))),
          TextButton(onPressed: () => Navigator.pop(c, true), child: Text(yes, style: const TextStyle(color: AppColors.accentRed))),
        ],
      ),
    ) ??
    false;

Future<String?> _input(BuildContext context, String title, String hint, String value, String yes) {
  var text = value;
  return showDialog<String>(
    context: context,
    builder: (c) => AlertDialog(
      title: Text(title),
      content: TextFormField(initialValue: value, autofocus: true, onChanged: (v) => text = v, decoration: InputDecoration(hintText: hint)),
      actions: [
        TextButton(onPressed: () => Navigator.pop(c), child: Text(t('إلغاء', 'Cancel'))),
        TextButton(onPressed: () => Navigator.pop(c, text.trim()), child: Text(yes)),
      ],
    ),
  );
}

/// Choices under their name: on a card of their own, or straight on a sheet.
class _Chips<T> extends StatelessWidget {
  final String title;
  final List<(T, String)> options;
  final T? value;
  final ValueChanged<T> onChanged;
  const _Chips({required this.title, required this.options, this.value, required this.onChanged});

  @override
  Widget build(BuildContext context) {
    final all = Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      Text(title, style: const TextStyle(fontSize: 14.2, fontWeight: FontWeight.w700)),
      const SizedBox(height: 10),
      Pills<T>(options: options, chosen: (v) => v == value, onTap: onChanged),
    ]);
    return ModalRoute.of(context) is PopupRoute ? all : SoftCard(child: all);
  }
}

/// The mushaf, the reciters, radio, khatma and the playlists of the television.
class LibraryTab extends StatefulWidget {
  final String ip;
  const LibraryTab({super.key, required this.ip});
  @override
  State<LibraryTab> createState() => _LibraryTabState();
}

class _LibraryTabState extends State<LibraryTab> {
  Json? _d;
  String? _why;
  bool _visible = false;
  String get ip => widget.ip;

  /// Read again each time the tab comes back into view.
  @override
  void didChangeDependencies() {
    super.didChangeDependencies();
    final now = TickerMode.valuesOf(context).enabled;
    if (now && !_visible) _load();
    _visible = now;
  }

  Future<void> _load() async {
    if (ip.isEmpty) {
      _d = <String, dynamic>{};
      return;
    }
    final r = await Engine.get(ip, 'quran');
    if (!mounted) return;
    setState(() {
      if (r['ok'] == true) {
        _d = r;
        _why = null;
      } else {
        _d = null;
        _why = r['problem'] as String? ?? t('لم يرسل التلفزيون هذه الصفحة', 'The TV did not send this page');
      }
    });
  }

  Future<bool> _save(Json body, [String? ok]) async {
    HapticFeedback.selectionClick();
    if (ip.isEmpty) {
      showTopToast(context, t('وضع المعاينة', 'Preview mode'), icon: Icons.tv_off_rounded, autoCloseDuration: const Duration(seconds: 2));
      return false;
    }
    final r = await Engine.post(ip, 'quran', body);
    if (!mounted) return false;
    final done = say(context, r, ok);
    // the answer is the page as it now is; a refusal is read again so no switch lies
    if (done && r.length > 3) {
      setState(() => _d = r);
    } else {
      await _load();
    }
    return done;
  }

  void _act(String action, [String? key, Object? value]) => _save({'action': action, key ?? '': ?value});

  @override
  Widget build(BuildContext context) {
    final d = _d;
    final blocks = d != null
        ? _blocks(d)
        : <Widget>[
            if (_why != null)
              SoftCard(
                child: Column(children: [
                  const Icon(Icons.tv_off_rounded, size: 38),
                  const SizedBox(height: 10),
                  Text(_why!, textAlign: TextAlign.center),
                  const SizedBox(height: 12),
                  FilledButton(
                    onPressed: () {
                      setState(() => _why = null);
                      _load();
                    },
                    child: Text(t('إعادة المحاولة', 'Try again')),
                  ),
                ]),
              )
            else
              AppShimmer(
                enabled: true,
                child: Column(children: [
                  for (var i = 0; i < 4; i++)
                    Padding(
                      padding: EdgeInsets.only(bottom: 12),
                      child: SoftCard(child: Row(children: [IconBox(Icon(Icons.menu_book_rounded)), SizedBox(width: 12), Text(t('المكتبة من التلفزيون', 'Library from the TV'))])),
                    ),
                ]),
              ),
          ];
    return FoldingPage(
      title: t('المكتبة', 'Library'),
      padding: EdgeInsets.only(bottom: MediaQuery.paddingOf(context).bottom + 20),
      subtitle: t('القرآن والتلاوات على شاشتك', 'Quran & recitations on your TV'),
      children: [
        for (final (i, b) in blocks.indexed)
          StaggeredItem(index: i < 6 ? i : 6, child: Padding(padding: const EdgeInsets.fromLTRB(18, 14, 18, 0), child: b)),
      ],
    );
  }

  Widget _group(List<OptionRow> rows) => OptionGroup(rows: rows);

  Widget _progress(String title, String value, int percent) => SoftCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Row(children: [
            Expanded(child: Text(title, style: const TextStyle(fontWeight: FontWeight.w700))),
            Text(value),
          ]),
          const SizedBox(height: 10),
          LinearProgressIndicator(value: percent / 100, minHeight: 8, borderRadius: BorderRadius.circular(4), color: AppColors.action),
        ]),
      );

  List<Widget> _blocks(Json d) {
    final surah = intOf(d['mushaf_surah'], 1).clamp(1, 114);
    final ayah = intOf(d['mushaf_ayah'], 1);
    final page = intOf(d['mushaf_page'], 1);
    final reciter = d['reciter_name'] as String? ?? '';
    final recId = d['reciter_id'] as String? ?? '';
    final reciters = _maps(d['reciters']);
    final khatmas = _maps(d['khatmas']);
    final names = [for (final n in d['khatma_names'] as List? ?? const []) '$n'];
    final juzs = _maps(d['khatma_juzs']);
    final mark = int.tryParse('${d['mushaf_mark'] ?? 0}') ?? 0;
    final quranOn = d['quran_active'] == true, ibtihalOn = d['ibtihal_active'] == true;
    final active = quranOn || ibtihalOn;
    final paused = (d['quran_paused'] ?? d['ibtihal_paused']) == true;
    final label = quranOn ? '${d['quran_label'] ?? ''}' : ibtihalOn ? '${d['ibtihal_title'] ?? ''}' : '';
    final style = d['mushaf_style'] as String? ?? 'plain';
    final theme = intOf(d['mushaf_theme3'], -1);
    final archived = khatmas.any((k) => k['current'] == true && k['archived'] == true);
    final done = juzs.where((j) => j['done'] == true).length;

    return [
      if (active)
        SoftCard(
          child: Row(children: [
            const IconBox(Icon(Icons.graphic_eq_rounded)),
            const SizedBox(width: 12),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(label.isEmpty ? t('جاري التشغيل على التلفزيون', 'Playing on TV') : label, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w700)),
                Text(paused ? t('متوقف مؤقتًا على التلفزيون', 'Paused on TV') : t('قيد التشغيل الآن على التلفزيون', 'Playing live on TV'), style: TextStyle(fontSize: 11.5, color: AppColors.textSecondaryOf(context))),
              ]),
            ),
            IconButton(
              tooltip: paused ? t('استئناف التشغيل', 'Resume') : t('إيقاف مؤقت', 'Pause'),
              icon: Icon(paused ? Icons.play_arrow_rounded : Icons.pause_rounded),
              onPressed: () => _save({'action': 'toggle_play'}, paused ? t('استئناف التشغيل', 'Resume') : t('إيقاف مؤقت', 'Pause')),
            ),
          ]),
        ),
      Heading(t('المصحف والقراءة', 'Mushaf & Reading')),
      SoftCard(
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Row(children: [
            const IconBox(Icon(Icons.menu_book_rounded), filled: true),
            const SizedBox(width: 12),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(t('المصحف الشريف', 'The Noble Mushaf'), style: TextStyle(fontSize: 18, fontWeight: FontWeight.w700)),
                Text('${_surah(surah)} · ${t('صفحة', 'Page')} $page${reciter.isEmpty ? '' : ' · $reciter'}', style: TextStyle(fontSize: 12.5, color: AppColors.textSecondaryOf(context))),
              ]),
            ),
          ]),
          const SizedBox(height: 14),
          FilledButton(onPressed: () => _save({'action': 'open_mushaf', 'surah': surah, 'from': ayah}, t('فُتح المصحف على التلفزيون', 'Mushaf opened on TV')), child: Text(t('متابعة القراءة', 'Resume Reading'))),
          const SizedBox(height: 8),
          Row(children: [
            Expanded(child: OutlinedButton.icon(onPressed: () => _pickSurah(false), icon: const Icon(Icons.list_rounded), label: FittedBox(child: Text(t('السور (114)', 'Surahs (114)'))))),
            const SizedBox(width: 10),
            Expanded(child: OutlinedButton.icon(onPressed: _pickJuz, icon: const Icon(Icons.auto_stories_rounded), label: FittedBox(child: Text(t('الأجزاء (30)', 'Juz (30)'))))),
          ]),
        ]),
      ),
      // a television older than 0.26 does not know the scrolling page's commands
      if (d['reader'] is Map) ...[
        Heading(t('القراءة بنزول تلقائي', 'Automatic Scrolling')),
        ScrollingReader(d['reader'] as Json, _save),
      ],
      // nor one older than 0.27 the ayat it has counted
      if (d['stats'] is Map) ...[
        Heading(t('إحصائيات القراءة', 'Reading Statistics')),
        ReadingStats(d['stats'] as Json),
      ],
      Heading(t('القراء والتلاوات', 'Reciters & Recitations')),
      if (reciters.isNotEmpty)
        SizedBox(
          height: 128 * MediaQuery.textScalerOf(context).scale(1),
          child: ListView(scrollDirection: Axis.horizontal, clipBehavior: Clip.none, children: [for (final r in reciters.take(10)) _portrait(r, r['id'] == recId)]),
        ),
      _group([
        OptionRow(icon: Icons.graphic_eq_rounded, label: reciter.isEmpty ? t('عرض جميع القراء (43)', 'Browse All Reciters (43)') : reciter, note: t('تصفّح واختر من بين 43 قارئًا', 'Browse and select from 43 reciters'), onTap: () => _pickReciter(reciters, recId)),
        OptionRow(icon: Icons.play_arrow_rounded, label: t('تشغيل سورة للتلاوة الآن', 'Play Surah Recitation'), note: t('اختر أي سورة لتشغيلها بصوت القارئ المختار', 'Pick any surah to play with selected reciter'), onTap: () => _pickSurah(true)),
        OptionRow(
          icon: Icons.record_voice_over_rounded,
          label: t('قارئ الآيات في المصحف', 'Mushaf verse reciter'),
          note: _verseReciters.elementAtOrNull(intOf(d['mushaf_reciter'], 0)),
          onTap: () => _pickVerseReciter(intOf(d['mushaf_reciter'], 0)),
        ),
      ]),
      Heading(t('إذاعات القرآن', 'Quran Radio')),
      _group([OptionRow(icon: Icons.radio_rounded, label: t('محطات إذاعة القرآن المباشرة', 'Live Quran Radio Stations'), note: t('تشغيل البث المباشر على التلفزيون فورًا', 'Stream live radio stations on TV'), onTap: () => showRadioSheet(context, ip))]),
      Heading(t('التفسير ومعاني الكلمات', 'Tafsir & Word Meanings')),
      SoftCard(padding: const EdgeInsets.all(8), child: Segments<int>(options: [(0, t('التفسير الميسّر', 'Al-Muyassar')), (1, t('المختصر في التفسير', 'Al-Mukhtasar'))], value: intOf(d['mushaf_tafsir'], 0), onChanged: (v) => _save({'mushaf_tafsir': v}))),
      Heading(t('الختمة والعلامات', 'Khatma & Bookmarks')),
      _group([
        OptionRow(
          icon: Icons.bookmark_rounded,
          label: t('العلامة الذكية', 'Smart Bookmark'),
          note: mark >= 1001 ? '${_surah(mark ~/ 1000)} · ${t('آية', 'Ayah')} ${mark % 1000}' : t('لا توجد علامة محفوظة', 'No bookmark saved'),
          trailing: Text(mark >= 1001 ? t('حذف', 'Delete') : t('حفظ الحالية', 'Save'), style: TextStyle(fontWeight: FontWeight.w700, color: mark >= 1001 ? AppColors.accentRed : AppColors.accentOf(context))),
          onTap: () async {
            if (mark >= 1001 && !await _confirm(context, t('حذف العلامة؟', 'Clear the bookmark?'), '${_surah(mark ~/ 1000)} · ${t('آية', 'Ayah')} ${mark % 1000}', t(t('حذف', 'Delete'), 'Delete'))) return;
            _save({'mushaf_mark': mark >= 1001 ? 0 : surah * 1000 + ayah});
          },
        ),
        OptionRow(icon: Icons.group_add_rounded, label: t('إنشاء ختمة بيت جديدة', 'Create New Household Khatma'), note: t('وزّع الـ 30 جزءًا على أفراد البيت أو ابدأ ختمة فردية', 'Share 30 juz with family or solo'), onTap: _newKhatma),
      ]),
      if (khatmas.isNotEmpty) ...[
        _Chips<String>(
          title: t('الختمات', 'Khatmas'),
          value: '${d['khatma_cur']}',
          options: [for (final k in khatmas) ('${k['id']}', '${k['title']}${k['finished'] == true ? ' ✓' : ''}${k['archived'] == true ? t(' (مؤرشفة)', ' (archived)') : ''}')],
          onChanged: (v) => _act('khatma_select', 'id', v),
        ),
        _group([
          OptionRow(
            icon: archived ? Icons.unarchive_rounded : Icons.archive_rounded,
            label: archived ? t('استعادة الختمة الحالية', 'Bring this khatma back') : t('أرشفة الختمة الحالية', 'Archive this khatma'),
            onTap: () => _act('khatma_archive', 'on', !archived),
          ),
          OptionRow(
            icon: Icons.delete_rounded,
            color: AppColors.accentRed,
            label: t('حذف الختمة الحالية', 'Delete this khatma'),
            onTap: () async {
              if (await _confirm(context, t('حذف الختمة', 'Delete khatma'), t('يُحذف تقدّم هذه الختمة نهائيًا.', 'Its progress is removed for good.'), t('حذف', 'Delete')) && mounted) _act('khatma_delete', 'id', '${d['khatma_cur']}');
            },
          ),
        ]),
      ],
      if (names.isNotEmpty) _group([OptionRow(icon: Icons.person_add_rounded, label: t('إسناد جزء لفرد', 'Give a juz to someone'), onTap: () => _giveJuz(names))]),
      if (juzs.isNotEmpty) ...[
        _progress(t('تقدّم ختمة البيت', 'Household Khatma Progress'), '$done / ${juzs.length} (${(done * 100 / juzs.length).round()}%)', (done * 100 / juzs.length).round()),
        _Chips<int>(
          title: t('أجزاء الختمة الحالية', 'Current Khatma Juzs'),
          options: [
            for (final (i, j) in juzs.indexed)
              (j['j'] as int? ?? i + 1, '${_juz(j['j'] ?? i + 1)}${'${j['who'] ?? ''}'.isEmpty ? '' : ' (${j['who']})'}${j['done'] == true ? ' ✓' : ''}'),
          ],
          onChanged: (n) => _save({'action': 'khatma_mark', 'juz': n, 'read': !juzs.any((j) => j['j'] == n && j['done'] == true)}),
        ),
      ],
      Heading(t('مظهر المصحف وإعداداته', 'Mushaf Appearance & Settings')),
      Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Expanded(child: _edition('print', t('الاحترافي', 'Professional'), t('خط مجمع الملك فهد', "King Fahd Complex's lettering"), style == 'print')),
        const SizedBox(width: 10),
        Expanded(child: _edition('plain', t('العادي', 'Standard'), t('خط أخف، بنفس الزخارف', 'A lighter lettering, same border'), style == 'plain')),
      ]),
      SoftCard(padding: const EdgeInsets.all(8), child: Segments<String>(options: [('', t('صفحتان متقابلتان', 'Two Pages')), ('single', t('صفحة واحدة', 'Single Page'))], value: d['mushaf_view'] as String? ?? '', onChanged: (v) => _save({'mushaf_view': v}))),
      Heading(t('حركة تقليب الصفحات', 'Page Turn Effect')),
      SoftCard(padding: const EdgeInsets.all(8), child: Segments<String>(options: [('', t('تلقائي', 'Auto')), ('curl', t('طي الصفحة', 'Page Curl')), ('flat', t('انتقال ناعم', 'Smooth Flat'))], value: d['mushaf_turn'] as String? ?? '', onChanged: (v) => _save({'mushaf_turn': v}))),
      Heading(t('لون الصفحة', 'Page colour')),
      GridView.count(
        crossAxisCount: 3,
        shrinkWrap: true,
        padding: EdgeInsets.zero,
        physics: const NeverScrollableScrollPhysics(),
        mainAxisSpacing: 10,
        crossAxisSpacing: 10,
        childAspectRatio: .82 / MediaQuery.textScalerOf(context).scale(1),
        children: [for (final t in _mushafThemes) _themeCard(t, theme == t.$1)],
      ),
      // only a television older than 0.23 still has to download it
      if (d['print_running'] == true)
        _progress(t('جارٍ تنزيل المصحف الاحترافي على التلفزيون', 'Downloading Professional Mushaf on TV'), '${d['print_percent'] ?? 0}%', intOf(d['print_percent'], 0))
      else if (d['print_ready'] == false)
        _group([OptionRow(icon: Icons.cloud_download_rounded, label: t('تنزيل المصحف الاحترافي على التلفزيون', 'Download Professional Mushaf'), note: t('صفحات مطبوعة عالية الدقة تعمل بدون إنترنت', 'High-res offline Mushaf pages'), onTap: () => _act('download_print'))]),
      Heading(t('التشغيل', 'Playback')),
      _player(active, paused, label, intOf(d['ibtihal_repeat'], 0)),
      _group([
        OptionRow(icon: Icons.queue_music_rounded, label: t('قوائم القرآن', 'Quran playlists'), onTap: () => _playlists(true)),
        OptionRow(icon: Icons.library_music_rounded, label: t('قوائم الابتهالات', 'Ibtihal playlists'), onTap: () => _playlists(false)),
        OptionRow(
          icon: Icons.shuffle_rounded,
          label: t('تشغيل عشوائي للابتهالات', 'Shuffle playback'),
          trailing: GooeyToggleSwitch(value: d['ibtihal_shuffle'] == true, onChanged: (_) => _act('ibtihal_shuffle')),
        ),
      ]),
    ];
  }

  /// What plays now: its name, its keys, and how it goes on after the end.
  Widget _player(bool active, bool paused, String label, int repeat) {
    Widget key(IconData icon, String action, String name, {bool main = false}) => Semantics(
          button: true,
          label: name,
          child: Press(
            onTap: () => _act(action),
            child: Container(
              width: main ? 68 : 52,
              height: main ? 68 : 52,
              decoration: BoxDecoration(color: main ? AppColors.action : AppColors.fillOf(context), shape: BoxShape.circle),
              child: Icon(icon, size: main ? 36 : 26, color: main ? AppColors.onAction : AppColors.accentOf(context)),
            ),
          ),
        );
    final quiet = AppColors.textSecondaryOf(context);
    return SoftCard(
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Row(children: [
          IconBox(Icon(active ? Icons.graphic_eq_rounded : Icons.music_off_rounded)),
          const SizedBox(width: 12),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(active && label.isNotEmpty ? label : active ? t('جاري التشغيل على التلفزيون', 'Playing on TV') : t('لا يوجد تشغيل حالي', 'Nothing playing'), maxLines: 2, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 15, fontWeight: FontWeight.w700)),
              Text(t('التحكم في التلاوة والإذاعة', 'Recitation & radio controls'), style: TextStyle(fontSize: 12.5, color: quiet)),
            ]),
          ),
        ]),
        const SizedBox(height: 18),
        // the keys of a player keep their sides in every language
        Row(textDirection: TextDirection.ltr, mainAxisAlignment: MainAxisAlignment.center, spacing: 14, children: [
          key(Icons.skip_previous_rounded, 'ibtihal_prev', t('السابق', 'Previous')),
          key(active && !paused ? Icons.pause_rounded : Icons.play_arrow_rounded, 'toggle_play', t('تشغيل أو إيقاف مؤقت', 'Play or pause'), main: true),
          key(Icons.skip_next_rounded, 'ibtihal_next', t('التالي', 'Next')),
          key(Icons.stop_rounded, 'stop_all', t('إيقاف', 'Stop')),
        ]),
        const SizedBox(height: 20),
        Text(t('وضع التكرار', 'Repeat Mode'), style: const TextStyle(fontSize: 14.2, fontWeight: FontWeight.w700)),
        const SizedBox(height: 10),
        for (final pair in [
          [(0, Icons.playlist_play_rounded, t('بالترتيب', 'In order')), (1, Icons.repeat_rounded, t('تكرار الكل', 'Repeat All'))],
          [(2, Icons.repeat_one_rounded, t('تكرار واحد', 'Repeat One')), (3, Icons.looks_one_outlined, t('هذا المقطع فقط', 'This one only'))],
        ])
          Padding(
            padding: const EdgeInsets.only(bottom: 8),
            child: Row(spacing: 8, children: [
              for (final (value, icon, name) in pair)
                Expanded(
                  child: Semantics(
                    button: true,
                    selected: value == repeat,
                    child: Press(
                      onTap: () => _save({'action': 'ibtihal_repeat', 'repeat': value}),
                      child: AnimatedContainer(
                        duration: const Duration(milliseconds: 220),
                        constraints: const BoxConstraints(minHeight: 50),
                        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                        decoration: BoxDecoration(color: value == repeat ? AppColors.action : AppColors.fillOf(context), borderRadius: BorderRadius.circular(16)),
                        child: Row(spacing: 8, children: [
                          Icon(icon, size: 21, color: value == repeat ? AppColors.onAction : quiet),
                          Expanded(child: Text(name, style: TextStyle(fontSize: 13, height: 1.35, fontWeight: FontWeight.w700, color: value == repeat ? AppColors.onAction : AppColors.textPrimaryOf(context)))),
                        ]),
                      ),
                    ),
                  ),
                ),
            ]),
          ),
      ]),
    );
  }

  Widget _face(String photo, double size) {
    final none = IconBox(const Icon(Icons.graphic_eq_rounded), size: size);
    if (!photo.startsWith('https://')) return none;
    return ClipOval(child: Image.network(photo, width: size, height: size, fit: BoxFit.cover, cacheWidth: 200, errorBuilder: (_, _, _) => none));
  }

  Widget _portrait(Json r, bool on) => Padding(
        padding: const EdgeInsetsDirectional.only(end: 10),
        child: Semantics(
          button: true,
          selected: on,
          child: Press(
            onTap: () => _save({'reciter_id': r['id']}),
            child: Container(
              width: 102,
              padding: const EdgeInsets.all(8),
              decoration: pickable(context, on, radius: 20),
              child: Column(children: [
                _face('${r['photo'] ?? ''}', 60),
                const SizedBox(height: 6),
                Text('${r['name']}', maxLines: 2, overflow: TextOverflow.ellipsis, textAlign: TextAlign.center, style: TextStyle(fontSize: 11, height: 1.3, fontWeight: on ? FontWeight.w800 : FontWeight.w600)),
              ]),
            ),
          ),
        ),
      );

  Widget _edition(String style, String label, String note, bool on) => Semantics(
        button: true,
        selected: on,
        child: Press(
          onTap: () => _save({'mushaf_style': style}),
          child: Container(
            padding: const EdgeInsets.fromLTRB(8, 8, 8, 12),
            decoration: pickable(context, on, radius: 22),
            child: Column(children: [
              ClipRRect(
                borderRadius: BorderRadius.circular(15),
                child: AspectRatio(aspectRatio: 611 / 800, child: Image.asset('assets/brand/mushaf_$style.webp', fit: BoxFit.cover, excludeFromSemantics: true)),
              ),
              const SizedBox(height: 10),
              Row(mainAxisAlignment: MainAxisAlignment.center, spacing: 5, children: [
                Flexible(child: Text(label, style: const TextStyle(fontSize: 14.5, fontWeight: FontWeight.w800))),
                if (on) Icon(Icons.check_circle_rounded, size: 18, color: AppColors.accentOf(context)),
              ]),
              Text(note, textAlign: TextAlign.center, style: TextStyle(fontSize: 11.8, height: 1.45, color: AppColors.textSecondaryOf(context))),
            ]),
          ),
        ),
      );

  Widget _themeCard((int, String, Color, Color, Color, Color) t, bool on) {
    final (id, name, paper, border, ink, head) = t;
    Widget bar(double w, Color c, double h) => Container(width: w, height: h, margin: const EdgeInsets.only(top: 4), decoration: BoxDecoration(color: c, borderRadius: BorderRadius.circular(2)));
    return Semantics(
      button: true,
      selected: on,
      child: Press(
        onTap: () => _save({'mushaf_theme3': id}),
        child: Container(
          decoration: pickable(context, on, radius: 20),
          child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
            // the page itself, edge and all
            Container(
              width: 56,
              height: 68,
              decoration: BoxDecoration(color: paper, border: Border.all(color: border), borderRadius: BorderRadius.circular(7)),
              child: Column(children: [
                bar(40, head.withValues(alpha: .35), 9),
                for (final w in const [28.0, 30.0, 26.0, 30.0, 21.0]) bar(w, ink.withValues(alpha: .72), 3),
              ]),
            ),
            const SizedBox(height: 8),
            Text(name, style: TextStyle(fontSize: 12.5, fontWeight: on ? FontWeight.w800 : FontWeight.w600)),
          ]),
        ),
      ),
    );
  }

  void _pickVerseReciter(int current) => showSheet(
        context,
        t('قارئ الآيات', 'Verse reciter'),
        Builder(
          builder: (sheet) => SizedBox(
            height: MediaQuery.sizeOf(context).height * .72,
            child: ListView(padding: const EdgeInsets.fromLTRB(16, 0, 16, 24), children: [
              for (final (i, name) in _verseReciters.indexed)
                SheetRow(
                  leading: const IconBox(Icon(Icons.record_voice_over_rounded), size: 42),
                  title: name,
                  chosen: i == current,
                  trailing: i == current ? const Icon(Icons.check_circle_rounded) : null,
                  onTap: () {
                    Navigator.pop(sheet);
                    _save({'mushaf_reciter': i});
                  },
                ),
            ]),
          ),
        ),
      );

  void _pickReciter(List<Json> reciters, String current) {
    var q = '';
    showSheet(
      context,
      t('اختيار القارئ', 'Select Reciter'),
      StatefulBuilder(builder: (sheet, set) {
        final shown = [for (final r in reciters) if ('${r['name']}\n${r['en']}\n${r['id']}'.toLowerCase().contains(q)) r];
        return SizedBox(
          height: MediaQuery.sizeOf(context).height * .72,
          child: Column(children: [
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: TextField(onChanged: (v) => set(() => q = v.trim().toLowerCase()), decoration: InputDecoration(hintText: t('ابحث باسم القارئ...', 'Search reciter...'), prefixIcon: Icon(Icons.search_rounded))),
            ),
            Expanded(
              child: shown.isEmpty
                  ? SingleChildScrollView(padding: const EdgeInsets.only(top: 24), child: reciters.isEmpty ? SheetNote(Icons.tv_off_rounded, t('اتصل بالتلفزيون لتظهر قائمة القراء', 'Connect to the TV to see the reciters')) : SheetNote(Icons.search_off_rounded, t('لا توجد نتائج مطابقة', 'No matching reciters')))
                  : ListView.builder(
                      padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
                      itemCount: shown.length,
                      itemBuilder: (_, i) {
                        final r = shown[i];
                        final on = r['id'] == current;
                        return SheetRow(
                          leading: _face('${r['photo'] ?? ''}', 44),
                          title: '${r['name']}',
                          note: on ? t('القارئ النشط حاليًا', 'Active reciter') : null,
                          chosen: on,
                          trailing: on ? const Icon(Icons.check_circle_rounded) : null,
                          onTap: () {
                            Navigator.pop(sheet);
                            _save({'reciter_id': r['id']});
                          },
                        );
                      },
                    ),
            ),
          ]),
        );
      }),
    );
  }

  void _pickSurah(bool play) {
    var q = '';
    showSheet(
      context,
      play ? t('تشغيل تلاوة سورة', 'Play Surah Recitation') : t('فهرس السور (114)', 'Surah Index (114)'),
      StatefulBuilder(builder: (sheet, set) {
        final shown = [for (var n = 1; n <= 114; n++) if (q.isEmpty || _surah(n).toLowerCase().contains(q) || '$n' == q) n];
        return SizedBox(
          height: MediaQuery.sizeOf(context).height * .72,
          child: Column(children: [
            Padding(
              padding: const EdgeInsets.symmetric(horizontal: 16),
              child: TextField(onChanged: (v) => set(() => q = v.trim().toLowerCase()), decoration: InputDecoration(hintText: t('ابحث باسم السورة أو رقمها...', 'Search surah name or number...'), prefixIcon: Icon(Icons.search_rounded))),
            ),
            Expanded(
              child: ListView.builder(
                padding: const EdgeInsets.fromLTRB(16, 12, 16, 24),
                itemCount: shown.length,
                itemBuilder: (_, i) {
                  final n = shown[i];
                  return SheetRow(
                    leading: IconBox(Text('$n', style: TextStyle(fontWeight: FontWeight.w700, color: AppColors.accentOf(context))), size: 42),
                    title: _surah(n),
                    trailing: Icon(play ? Icons.play_circle_rounded : Icons.menu_book_rounded),
                    onTap: () {
                      Navigator.pop(sheet);
                      _save(
                        play ? {'action': 'play_surah', 'surah': n} : {'action': 'open_mushaf', 'surah': n, 'from': 1},
                        '${play ? t('بدأ تشغيل', 'Playing') : t('فُتحت', 'Opened')} ${_surah(n)}',
                      );
                    },
                  );
                },
              ),
            ),
          ]),
        );
      }),
    );
  }

  void _pickJuz() => showSheet(
        context,
        t('أجزاء القرآن الكريم (30)', 'Quran Juz Index (30)'),
        Builder(
          builder: (sheet) => SingleChildScrollView(
            padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
            child: _Chips<int>(
              title: t('اختر الجزء للانتقال المباشر على التلفزيون', 'Select Juz to jump on TV'),
              options: [for (var j = 1; j <= 30; j++) (j, _juz(j))],
              onChanged: (j) {
                Navigator.pop(sheet);
                _save({'action': 'open_mushaf', 'page': _juzPages[j - 1]}, '${t('الانتقال إلى الجزء', 'Jumped to Juz')} $j');
              },
            ),
          ),
        ),
      );

  void _newKhatma() {
    var title = '', names = '';
    showSheet(
      context,
      t('ختمة بيت جديدة', 'New Household Khatma'),
      Builder(
        builder: (sheet) => SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
          child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            TextField(onChanged: (v) => title = v.trim(), decoration: InputDecoration(hintText: t('اسم الختمة (مثال: ختمة رمضان)', 'Khatma title (e.g. Ramadan)'))),
            const SizedBox(height: 10),
            TextField(onChanged: (v) => names = v.trim(), decoration: InputDecoration(hintText: t('أسماء أهل البيت مفصولة بفاصلة (اتركه فارغًا لختمة فردية)', 'Family names separated by comma (blank for solo)'), hintMaxLines: 2)),
            const SizedBox(height: 14),
            FilledButton(
              onPressed: () {
                Navigator.pop(sheet);
                _save({'action': 'khatma_create', 'title': title.isEmpty ? t('ختمة البيت', 'Household Khatma') : title, 'names': names, 'self': names.isEmpty}, t('تم إنشاء الختمة', 'Khatma created'));
              },
              child: Text(t('إنشاء الختمة', 'Create Khatma')),
            ),
          ]),
        ),
      ),
    );
  }

  void _giveJuz(List<String> names) {
    var who = names.first;
    int? given;
    showSheet(
      context,
      t('إسناد جزء', 'Give a juz'),
      StatefulBuilder(
        builder: (_, set) => SingleChildScrollView(
          padding: const EdgeInsets.fromLTRB(16, 0, 16, 24),
          child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            _Chips<String>(title: t('الاسم', 'Name'), value: who, options: [for (final n in names) (n, n)], onChanged: (v) => set(() => who = v)),
            const SizedBox(height: 10),
            _Chips<int>(
              title: t('الجزء', 'Juz'),
              value: given,
              options: [for (var j = 1; j <= 30; j++) (j, _juz(j))],
              onChanged: (j) {
                set(() => given = j);
                _save({'action': 'khatma_give', 'juz': j, 'name': who});
              },
            ),
          ]),
        ),
      ),
    );
  }

  /// Reads the lists again each time, so what was changed on the television is not written over.
  Future<void> _playlists(bool quran) async {
    final r = ip.isEmpty ? <String, dynamic>{'quran_lists': [], 'ibtihal_lists': []} : await Engine.get(ip, 'quran');
    if (!mounted) return;
    final lists = r[quran ? 'quran_lists' : 'ibtihal_lists'];
    if (lists is! List) {
      showTopToast(context, t('تعذّر الوصول إلى التلفزيون', 'Could not reach the TV'), icon: Icons.tv_off_rounded, color: AppColors.accentRed);
      return;
    }
    await showSheet(context, quran ? t('قوائم القرآن', 'Quran playlists') : t('قوائم الابتهالات', 'Ibtihal playlists'), _Playlists(quran: quran, lists: _maps(lists), save: _save));
  }
}

// ---------- playlists ----------

const _ibtihalIndex = 'https://raw.githubusercontent.com/Diagoo1/Sidra-Ibtihalat-Library/main/index.json';
const _quranIndex = 'https://raw.githubusercontent.com/Diagoo1/Sidra-Quran-Library/main/index.json';

typedef _Person = ({String name, Map<String, String> tracks});

/// Java's String.hashCode in hex: a track's key must be the one the television makes.
String _hash(String s) {
  var h = 0;
  for (final c in s.codeUnits) {
    h = (31 * h + c) & 0xffffffff;
  }
  return h.toRadixString(16);
}

Future<Json> _fetch(String url) async {
  final http = HttpClient()..connectionTimeout = const Duration(seconds: 12);
  try {
    final res = await (await http.getUrl(Uri.parse(url))).close().timeout(const Duration(seconds: 20));
    if (res.statusCode != 200) throw HttpException('${res.statusCode}');
    return jsonDecode(await res.transform(utf8.decoder).join().timeout(const Duration(seconds: 20))) as Json;
  } finally {
    http.close(force: true);
  }
}

/// Everyone who has recordings, by id, as the television knows them.
Future<Map<String, _Person>> _catalogue(bool quran) async {
  final got = <String, _Person>{};
  if (!quran) {
    for (final o in _maps((await _fetch(_ibtihalIndex))['ibtihalat'])) {
      got['${o['id']}'] = (name: '${o['name']}', tracks: {for (final x in _maps(o['tracks'])) '${o['folder']}/${x['file']}': '${x['title']}'});
    }
    return got;
  }
  Future<List<Json>> asset(String name) async => _maps((jsonDecode(await rootBundle.loadString('assets/data/$name')) as Json)['reciters']);
  String surahKey(Json o, int n) => 'surahs/${_hash('${o['server']}')}/$n.mp3';
  for (final o in await asset('quran_extra.json')) {
    got['${o['id']}'] = (
      name: _nameOf(o),
      tracks: {
        for (final n in o['have'] as List) surahKey(o, n as int): _surah(n),
        for (final x in _maps(o['tracks'])) 'quranx/${o['id']}/${_hash('${x['u']}')}.mp3': '${x['t']}',
      },
    );
  }
  for (final o in await asset('quran_reciters.json')) {
    got['${o['id']}'] = (name: _nameOf(o), tracks: {for (var n = 1; n <= 114; n++) surahKey(o, n): _surah(n)});
  }
  // recordings the library has of its own take the place of a reciter's, as on the television
  try {
    for (final o in _maps((await _fetch(_quranIndex))['reciters'])) {
      got['${o['id']}']?.tracks
        ?..clear()
        ..addAll({for (final x in _maps(o['tracks'])) 'quranx/${x['file']}': '${x['title']}'});
    }
  } on IOException catch (_) {}
  return got;
}

/// The lists, one list, the people, one person's recordings.
class _Playlists extends StatefulWidget {
  final bool quran;
  final List<Json> lists;
  final Future<bool> Function(Json body, [String? ok]) save;
  const _Playlists({required this.quran, required this.lists, required this.save});
  @override
  State<_Playlists> createState() => _PlaylistsState();
}

class _PlaylistsState extends State<_Playlists> {
  late List<Json> _lists = widget.lists;
  Map<String, _Person> _people = const {};
  int? _at;
  bool _adding = false;
  _Person? _who;

  @override
  void initState() {
    super.initState();
    _catalogue(widget.quran).then((v) {
      if (mounted) setState(() => _people = v);
    }).catchError((_) {
      if (mounted) showTopToast(context, t('تعذّر تحميل أسماء التلاوات، تأكد من الإنترنت', 'Could not load the recordings. Check the internet'), color: AppColors.accentRed, icon: Icons.wifi_off_rounded);
    });
  }

  void _tell(String m) => showTopToast(context, m, icon: Icons.info_rounded);

  List<Json> _copy() => _maps(jsonDecode(jsonEncode(_lists)));

  Future<bool> _keep(List<Json> next) async {
    if (!await widget.save({widget.quran ? 'quran_lists' : 'ibtihal_lists': next}, t('تم الحفظ', 'Saved')) || !mounted) return false;
    setState(() => _lists = next);
    return true;
  }

  bool _taken(String name) {
    final taken = _lists.any((l) => l['name'] == name);
    if (taken) _tell(t('توجد قائمة بهذا الاسم', 'A list already has that name'));
    return taken;
  }

  List<String> _tracks(Json l) => [for (final k in l['tracks'] as List? ?? const []) '$k'];

  Future<void> _toggle(String key) {
    final next = _copy();
    final t = _tracks(next[_at!]);
    if (!t.remove(key)) t.add(key);
    next[_at!]['tracks'] = t;
    return _keep(next);
  }

  String _title(String key) {
    for (final p in _people.values) {
      final t = p.tracks[key];
      if (t != null) return '$t · ${p.name}';
    }
    return key.substring(key.lastIndexOf('/') + 1);
  }

  Future<void> _new() async {
    if (_lists.length >= 20) return _tell(t('بلغت القوائم حدها الأقصى (20)', 'There are already 20 lists'));
    final name = await _input(context, t('قائمة جديدة', 'New list'), t('اسم القائمة', 'List name'), '', t('إنشاء', 'Create'));
    if (name == null || name.isEmpty || !mounted || _taken(name)) return;
    await _keep(_copy()..add({'name': name, 'tracks': <String>[]}));
  }

  Future<void> _rename() async {
    final old = '${_lists[_at!]['name']}';
    final name = await _input(context, t('تغيير الاسم', 'Rename'), t('اسم القائمة', 'List name'), old, t('حفظ', 'Save'));
    if (name == null || name.isEmpty || name == old || !mounted || _taken(name)) return;
    final next = _copy();
    next[_at!]['name'] = name;
    await _keep(next);
  }

  Future<void> _delete() async {
    final at = _at!;
    if (!await _confirm(context, t('حذف القائمة؟', 'Delete the list?'), '${_lists[at]['name']}', t('حذف', 'Delete')) || !mounted) return;
    final next = _copy()..removeAt(at);
    setState(() => _at = null);
    if (!await _keep(next) && mounted) setState(() => _at = at);
  }

  Widget _row(IconData icon, String title, VoidCallback onTap, {String? note, IconData? end, Color? color}) => SheetRow(
        leading: IconBox(Icon(icon, color: color), size: 42),
        title: title,
        note: note,
        color: color,
        trailing: end == null ? null : Icon(end),
        onTap: onTap,
      );

  List<Widget> _page() {
    final at = _at;
    if (at == null) {
      return [
        _row(Icons.add_rounded, t('قائمة جديدة', 'New list'), _new),
        for (final (i, l) in _lists.indexed) _row(Icons.queue_music_rounded, '${l['name']}', () => setState(() => _at = i), note: '${t('عدد المقاطع', 'Tracks')}: ${_tracks(l).length}'),
      ];
    }
    final list = _lists[at];
    final who = _who;
    if (who != null) {
      final has = _tracks(list).toSet();
      return [
        _row(Icons.arrow_back_rounded, who.name, () => setState(() => _who = null)),
        for (final e in who.tracks.entries)
          _row(Icons.music_note_rounded, e.value, () => _toggle(e.key), note: has.contains(e.key) ? t('في القائمة', 'In the list') : null, end: has.contains(e.key) ? Icons.remove_circle_outline_rounded : Icons.add_circle_rounded),
      ];
    }
    if (_adding) {
      return [
        _row(Icons.arrow_back_rounded, widget.quran ? t('اختر القارئ', 'Choose a reciter') : t('اختر المنشد', 'Choose a munshid'), () => setState(() => _adding = false)),
        for (final p in _people.values) _row(Icons.person_rounded, p.name, () => setState(() => _who = p)),
      ];
    }
    return [
      _row(Icons.arrow_back_rounded, '${list['name']}', () => setState(() => _at = null)),
      _row(Icons.add_rounded, widget.quran ? t('إضافة تلاوة', 'Add a recording') : t('إضافة ابتهال', 'Add an ibtihal'), () {
        if (_people.isEmpty) return _tell(t('الأسماء لم تُحمَّل بعد، حاول بعد لحظة', 'Names are not loaded yet. Try again in a moment'));
        setState(() => _adding = true);
      }),
      _row(Icons.edit_rounded, t('تغيير اسم القائمة', 'Rename the list'), _rename),
      _row(Icons.delete_rounded, t('حذف القائمة', 'Delete the list'), _delete, color: AppColors.accentRed),
      for (final k in _tracks(list)) _row(Icons.music_note_rounded, _title(k), () => _toggle(k), end: Icons.remove_circle_outline_rounded),
    ];
  }

  @override
  Widget build(BuildContext context) {
    final rows = _page();
    return SizedBox(
      height: MediaQuery.sizeOf(context).height * .72,
      // a new page starts at its top
      child: ListView.builder(key: ValueKey((_at, _adding, _who?.name)), padding: const EdgeInsets.fromLTRB(16, 0, 16, 24), itemCount: rows.length, itemBuilder: (_, i) => rows[i]),
    );
  }
}

/// The Mushaf that scrolls by itself: start, listen, stop, its speed and the size of its letters.
class ScrollingReader extends StatelessWidget {
  final Json reader;
  final Future<bool> Function(Json body, [String? ok]) save;
  const ScrollingReader(this.reader, this.save, {super.key});

  @override
  Widget build(BuildContext context) {
    final state = reader['state'];
    Widget button(String does, String name, IconData icon) {
      final on = state == does;
      final style = on ? FilledButton.styleFrom(backgroundColor: AppColors.accentRed, foregroundColor: Colors.white) : null;
      void tap() => save({'reader': on ? 'stop' : does});
      final label = FittedBox(child: Text(on ? t('إيقاف', 'Stop') : name));
      return Expanded(
        child: on || does == 'run'
            ? FilledButton.icon(style: style, onPressed: tap, icon: Icon(on ? Icons.stop_rounded : icon), label: label)
            : OutlinedButton.icon(onPressed: tap, icon: Icon(icon), label: label),
      );
    }

    Widget steps(String key, String name, String less, String more) {
      final at = intOf(reader[key], 0), last = intOf(reader['${key}s'], 1) - 1;
      return Row(children: [
        Expanded(child: Text(name, style: const TextStyle(fontWeight: FontWeight.w700))),
        IconButton(tooltip: less, onPressed: at > 0 ? () => save({'reader_$key': at - 1}) : null, icon: const Icon(Icons.remove_rounded)),
        SizedBox(width: 34, child: Text('${at + 1}', textAlign: TextAlign.center, style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w700))),
        IconButton(tooltip: more, onPressed: at < last ? () => save({'reader_$key': at + 1}) : null, icon: const Icon(Icons.add_rounded)),
      ]);
    }

    return SoftCard(
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Text(t('ينزل المصحف وحده على التلفزيون، أو يتبع القارئ آية بآية.', 'The Mushaf scrolls by itself on the TV, or follows the reciter ayah by ayah.'), style: TextStyle(fontSize: 12.5, color: AppColors.textSecondaryOf(context))),
        const SizedBox(height: 12),
        Row(children: [
          button('run', t('ابدأ النزول', 'Start'), Icons.keyboard_double_arrow_down_rounded),
          const SizedBox(width: 10),
          button('listen', t('مع القارئ', 'With reciter'), Icons.graphic_eq_rounded),
        ]),
        const SizedBox(height: 10),
        steps('speed', t('سرعة النزول', 'Speed'), t('أبطأ', 'Slower'), t('أسرع', 'Faster')),
        steps('size', t('حجم الخط', 'Letter size'), t('أصغر', 'Smaller'), t('أكبر', 'Larger')),
      ]),
    );
  }
}

/// The ayat read and heard in the television's Mushaf: a bar for each hour of today, or each of the last 7 or 30 days.
class ReadingStats extends StatefulWidget {
  final Json stats;
  const ReadingStats(this.stats, {super.key});
  @override
  State<ReadingStats> createState() => _ReadingStatsState();
}

class _ReadingStatsState extends State<ReadingStats> {
  int _span = 1;
  int? _picked;

  static List<(int, int)> _bars(Object? v) => [for (final b in v as List? ?? const []) if (b is List && b.length == 2) (intOf(b[0]), intOf(b[1]))];

  @override
  Widget build(BuildContext context) {
    final days = _bars(widget.stats['days']), today = DateTime.tryParse('${widget.stats['today']}') ?? DateTime.now();
    final week = days.length > 7 ? days.sublist(days.length - 7) : days;
    final bars = switch (_span) { 0 => _bars(widget.stats['hours']), 1 => week, _ => days };
    final now = _span == 0 ? intOf(widget.stats['hour']) : bars.length - 1;
    int read(List<(int, int)> b) => b.fold(0, (n, x) => n + x.$1);
    final most = bars.fold(1, (n, x) => math.max(n, x.$1 + x.$2));
    final dark = AppColors.dark(context);
    final colours = dark ? const [Color(0xFF2FA583), Color(0xFFC48A2C)] : const [Color(0xFF0F7A5A), Color(0xFFAB7419)];
    final quiet = TextStyle(fontSize: 11.5, color: AppColors.textSecondaryOf(context));

    String name(int i, {bool full = false}) {
      if (_span == 0) return '${i % 12 == 0 ? 12 : i % 12} ${i < 12 ? t('ص', 'am') : t('م', 'pm')}';
      final d = DateTime(today.year, today.month, today.day - (bars.length - 1 - i));
      final weekday = [t('الإثنين', 'Mon'), t('الثلاثاء', 'Tue'), t('الأربعاء', 'Wed'), t('الخميس', 'Thu'), t('الجمعة', 'Fri'), t('السبت', 'Sat'), t('الأحد', 'Sun')][d.weekday - 1];
      return full ? '$weekday ${d.day}/${d.month}' : _span == 1 ? weekday : '${d.day}/${d.month}';
    }

    bool named(int i) => _span == 1 || (_span == 0 ? i % 6 == 0 : (bars.length - 1 - i) % 7 == 0);
    Widget number(int value, String label) => Expanded(
          child: Column(children: [
            FittedBox(child: Text('$value', style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w700))),
            Text(label, textAlign: TextAlign.center, style: quiet),
          ]),
        );
    Widget key(int which, String label) => Row(mainAxisSize: MainAxisSize.min, children: [
          Container(width: 10, height: 10, decoration: BoxDecoration(color: colours[which], shape: BoxShape.circle)),
          const SizedBox(width: 6),
          Text('$label ${bars.fold(0, (n, x) => n + (which == 0 ? x.$1 : x.$2))}', style: quiet),
        ]);
    Widget part(int which, int value, double high, bool top) => value == 0
        ? const SizedBox.shrink()
        : Container(
            height: math.max(3, high * value / most),
            margin: EdgeInsets.only(top: which == 0 && !top ? 2 : 0),
            decoration: BoxDecoration(color: colours[which], borderRadius: BorderRadius.vertical(top: Radius.circular(top ? 4 : 0))),
          );

    final at = _picked != null && _picked! < bars.length ? _picked : null;
    return SoftCard(
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
          number(days.isEmpty ? 0 : days.last.$1, t('آيات اليوم', 'Ayat today')),
          number(read(week), t('آخر 7 أيام', 'Last 7 days')),
          number(read(days), t('آخر 30 يومًا', 'Last 30 days')),
          number(intOf(widget.stats['streak']), t('أيام متتالية', 'Days in a row')),
        ]),
        const SizedBox(height: 14),
        Segments<int>(
          options: [(0, t('اليوم', 'Day')), (1, t('الأسبوع', 'Week')), (2, t('الشهر', 'Month'))],
          value: _span,
          onChanged: (v) => setState(() {
            _span = v;
            _picked = null;
          }),
        ),
        const SizedBox(height: 14),
        if (bars.every((b) => b.$1 + b.$2 == 0))
          SizedBox(height: 120, child: Center(child: Text(t('لا توجد قراءة مسجّلة في هذه المدة', 'Nothing was recorded in this time'), textAlign: TextAlign.center, style: quiet)))
        else ...[
          Wrap(spacing: 18, runSpacing: 6, children: [key(0, t('قراءة', 'Read')), key(1, t('استماع', 'Heard'))]),
          const SizedBox(height: 8),
          Text(
            at == null ? t('اضغط على عمود لترى عدده', 'Tap a bar to see its number') : '${name(at, full: true)} · ${t('قراءة', 'Read')} ${bars[at].$1} · ${t('استماع', 'Heard')} ${bars[at].$2}',
            style: quiet,
          ),
          const SizedBox(height: 8),
          Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
            for (final (i, b) in bars.indexed)
              Expanded(
                child: Semantics(
                  button: true,
                  label: '${name(i, full: true)}: ${t('قراءة', 'Read')} ${b.$1}، ${t('استماع', 'Heard')} ${b.$2}',
                  excludeSemantics: true,
                  child: GestureDetector(
                    behavior: HitTestBehavior.opaque,
                    onTap: () {
                      HapticFeedback.selectionClick();
                      setState(() => _picked = i);
                    },
                    child: Container(
                      height: 150,
                      padding: EdgeInsets.symmetric(horizontal: _span == 1 ? 9 : 1.5),
                      decoration: BoxDecoration(color: i == (at ?? now) ? AppColors.fillOf(context) : null, borderRadius: BorderRadius.circular(8)),
                      child: Column(mainAxisAlignment: MainAxisAlignment.end, children: [part(1, b.$2, 138, true), part(0, b.$1, 138, b.$2 == 0)]),
                    ),
                  ),
                ),
              ),
          ]),
          Divider(height: 1, thickness: 1, color: AppColors.borderOf(context)),
          const SizedBox(height: 6),
          SizedBox(
            height: 18 * MediaQuery.textScalerOf(context).scale(1),
            child: Row(children: [
              for (var i = 0; i < bars.length; i++)
                Expanded(
                  child: !named(i)
                      ? const SizedBox.shrink()
                      : _span == 1
                          ? FittedBox(fit: BoxFit.scaleDown, child: Text(name(i), style: quiet))
                          : OverflowBox(maxWidth: 60, child: Text(name(i), textAlign: TextAlign.center, style: quiet)),
                ),
            ]),
          ),
        ],
      ]),
    );
  }
}

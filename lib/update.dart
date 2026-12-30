import 'dart:convert';
import 'dart:io';

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import 'app/theme.dart';
import 'bridge.dart';
import 'i18n.dart';
import 'widgets/toast.dart';

/// Where new releases are told. The define is only for testing against a local server.
const _latest = String.fromEnvironment('UPDATE_API', defaultValue: 'https://api.github.com/repos/Diagoo1/Sidra-Mobile/releases/latest');

/// The Light edition takes its own file from the release.
const _apk = bool.fromEnvironment('SIDRA_LITE') ? 'Sidra-Mobile-Lite.apk' : 'Sidra-Mobile.apk';

/// True when version [a] is after [b] (1.2.10 is after 1.2.9).
bool newerVersion(String a, String b) {
  List<int> parts(String v) => [for (final p in '${v.replaceFirst(RegExp('^[vV]'), '').split(RegExp(r'[ -]')).first}.0.0'.split('.').take(3)) int.tryParse(p) ?? 0];
  final x = parts(a), y = parts(b);
  for (var i = 0; i < 3; i++) {
    if (x[i] != y[i]) return x[i] > y[i];
  }
  return false;
}

/// «تحديثات سِدرة»: asks the releases page, and downloads and installs inside the app.
Future<void> checkForUpdate(BuildContext context) async {
  final version = await Engine.version();
  if (!context.mounted) return;
  showTopToast(context, t('جارٍ التحقق من التحديثات…', 'Checking for updates…'), autoCloseDuration: const Duration(seconds: 2));
  Map<String, dynamic> release;
  try {
    final http = HttpClient()..connectionTimeout = const Duration(seconds: 10);
    final request = await http.getUrl(Uri.parse(_latest));
    request.headers.set('User-Agent', 'SidraMobile/$version');
    final response = await request.close().timeout(const Duration(seconds: 12));
    if (response.statusCode != 200) throw const HttpException('status');
    release = jsonDecode(await response.transform(utf8.decoder).join()) as Map<String, dynamic>;
    http.close();
  } catch (_) {
    if (context.mounted) showTopToast(context, t('تعذر الاتصال للتحقق من التحديثات', 'Could not reach GitHub for updates'), color: AppColors.accentRed);
    return;
  }
  if (!context.mounted) return;
  final tag = '${release['tag_name'] ?? ''}';
  final file = (release['assets'] as List? ?? const []).cast<Map>().where((a) => a['name'] == _apk).firstOrNull;
  if (!newerVersion(tag, version) || file == null) {
    showTopToast(context, t('لديك أحدث إصدار ($version)', 'You are on the latest version ($version)'), color: AppColors.accentGreen);
    return;
  }
  await showDialog<void>(context: context, barrierDismissible: false, builder: (_) => _Update(tag, version, '${file['browser_download_url']}', '${file['digest'] ?? ''}'));
}

class _Update extends StatefulWidget {
  final String tag, version, url, digest;
  const _Update(this.tag, this.version, this.url, this.digest);
  @override
  State<_Update> createState() => _UpdateState();
}

class _UpdateState extends State<_Update> {
  bool _busy = false;
  String _problem = '';

  Future<void> _go() async {
    HapticFeedback.mediumImpact();
    setState(() {
      _busy = true;
      _problem = '';
    });
    final answer = await Engine.update(widget.url, widget.digest);
    if (!mounted) return;
    if (answer == 'ok') return Navigator.of(context).pop();
    setState(() {
      _busy = false;
      _problem = answer == 'permission'
          ? t('اسمح لسِدرة بتثبيت التحديثات ثم أعد المحاولة', 'Allow Sidra to install updates, then try again')
          : t('تعذّر التحديث، تأكد من الاتصال بالإنترنت', 'Update failed, check the internet');
    });
  }

  @override
  Widget build(BuildContext context) => PopScope(
        canPop: !_busy,
        child: AlertDialog(
          title: Text(t('تحديث جديد متاح', 'New update available')),
          content: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('${t('الإصدار المتاح', 'Available')}: ${widget.tag}\n${t('الإصدار الحالي', 'Installed')}: ${widget.version}'),
            if (_busy)
              Padding(
                padding: const EdgeInsets.only(top: 16),
                child: ValueListenableBuilder(
                  valueListenable: Engine.progress,
                  builder: (_, p, _) => Column(children: [
                    LinearProgressIndicator(value: p.percent / 100, minHeight: 10, borderRadius: BorderRadius.circular(5), color: AppColors.primary, backgroundColor: AppColors.primary.withValues(alpha: .15)),
                    const SizedBox(height: 6),
                    Text('${p.percent}%'),
                  ]),
                ),
              ),
            if (_problem.isNotEmpty) Padding(padding: const EdgeInsets.only(top: 12), child: Text(_problem, style: const TextStyle(color: AppColors.accentRed))),
          ]),
          actions: _busy
              ? null
              : [
                  TextButton(onPressed: () => Navigator.of(context).pop(), child: Text(t('لاحقًا', 'Later'))),
                  FilledButton(onPressed: _go, child: Text(t('تحديث الآن', 'Update now'))),
                ],
        ),
      );
}

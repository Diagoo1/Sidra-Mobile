/// The television's 1280x720 plane, ported from the phone app's TvLayoutEngine.java
/// (which mirrors the TV's MainActivity, StudioLayout and Glass).
library;

const double tvW = 1280, tvH = 720;

/// {dockCount, tileW, tileH, shelfH, rowsPerRow, rw, rh, rgap, dockGap} for s, m, l.
const _sizes = [
  [6, 170, 96, 132, 7, 146, 82, 24, 26],
  [5, 203, 114, 150, 6, 170, 96, 28, 28],
  [4, 240, 135, 171, 5, 208, 117, 32, 32],
];

const studioMaxSpan = [3, 2, 2, 2, 2, 2, 2, 2, 2, 2, 2];
const studioDefSpan = [2, 2, 1, 1, 1, 1, 1, 1, 1, 1, 1];
const studioNames = [
  'مواقيت الصلاة', 'القرآن الكريم', 'الطقس', 'الأذكار', 'الساعة',
  'الصور', 'إذاعات القرآن', 'المشغّل الحالي', 'التاريخ الهجري', 'حالة الجهاز', 'العدّ التنازلي' //
];

const studioNamesEn = [
  'Prayer times', 'Quran', 'Weather', 'Adhkar', 'Clock',
  'Photos', 'Quran Radio', 'Now playing', 'Hijri date', 'Device status', 'Countdown' //
];

/// Mirroring rule of the TV: Arabic keeps x, English flips it.
double placeX(bool ar, double x, double w) => ar ? x : tvW - x - w;

int _sizeIndex(String tiles) => tiles == 's' ? 0 : (tiles == 'l' ? 2 : 1);

List<int> dockSizes(String tiles, int dockCount) {
  final size = [..._sizes[_sizeIndex(tiles)]];
  if (dockCount >= 4 && dockCount <= 12) {
    size[0] = dockCount;
    size[8] = (140 ~/ dockCount).clamp(10, 26);
    final avail = 1070 - (dockCount - 1) * size[8];
    final fit = avail ~/ dockCount;
    final wide = fit < 76 ? 76 : fit;
    final tw = wide < size[1] ? wide : size[1];
    final th = (tw * (9 / 16)).round();
    size[1] = tw;
    size[2] = th;
    if (th + 36 < size[3]) size[3] = th + 36;
  }
  return size;
}

int designShelf(String tiles) => 628 - _sizes[_sizeIndex(tiles)][3];
int designEdge(bool showDock, String tiles) => showDock ? designShelf(tiles) : 632;

/// The TV's StudioLayout: two rows of six slots, saved as e.g. `1|21120131|`.
class StudioGrid {
  static const slots = 6;
  final List<int> first = [], second = [];
  final List<int> span = [...studioDefSpan];
  bool two = false;

  StudioGrid();
  factory StudioGrid.defaults() => StudioGrid()..first.addAll([2, 1, 0, 3]);

  StudioGrid copy() => StudioGrid()
    ..first.addAll(first)
    ..second.addAll(second)
    ..span.setAll(0, span)
    ..two = two;

  List<int> row(int id) => second.contains(id) ? second : first;
  int used(List<int> r) => r.fold(0, (n, i) => n + span[i]);
  bool has(int id) => first.contains(id) || second.contains(id);

  bool add(int id, List<int> target) {
    if (has(id) || used(target) >= slots || (identical(target, second) && !two)) return false;
    final free = slots - used(target);
    if (free < span[id]) span[id] = free;
    target.add(id);
    return true;
  }

  bool remove(int id) {
    if (first.length + second.length <= 1) return false;
    return first.remove(id) || second.remove(id);
  }

  bool resize(int id, int delta) {
    final n = span[id] + delta;
    if (!has(id) || n < 1 || n > studioMaxSpan[id]) return false;
    final r = row(id);
    if (used(r) + delta > slots) {
      final other = r.indexWhere((i) => i != id && span[i] > 1);
      if (other < 0) return false;
      span[r[other]]--;
    }
    span[id] = n;
    return true;
  }

  bool move(int id, int dx, int dy) {
    final r = row(id);
    final pos = r.indexOf(id);
    if (pos < 0) return false;
    if (dy != 0) {
      if (dy > 0) two = true;
      final target = dy > 0 ? second : first;
      if (identical(target, r) || used(target) + span[id] > slots) return false;
      r.removeAt(pos);
      target.insert(pos < target.length ? pos : target.length, id);
      if (second.isEmpty) two = false;
    } else {
      if (pos + dx < 0 || pos + dx >= r.length) return false;
      final t = r[pos];
      r[pos] = r[pos + dx];
      r[pos + dx] = t;
    }
    return true;
  }

  String encode() {
    final b = StringBuffer(two ? '2' : '1');
    for (final r in [first, second]) {
      b.write('|');
      for (final i in r) {
        b.write('${i.toRadixString(36)}${span[i]}');
      }
    }
    return b.toString();
  }

  /// Anything unreadable is the default layout, as on the TV.
  static StudioGrid read(String value) {
    final parts = value.split(';').first.split('|');
    if (parts.length != 3 || (parts[0] != '1' && parts[0] != '2')) return StudioGrid.defaults();
    final l = StudioGrid()..two = parts[0] == '2';
    for (var r = 1; r <= 2; r++) {
      final s = parts[r];
      if (s.length.isOdd) return StudioGrid.defaults();
      for (var p = 0; p < s.length; p += 2) {
        final id = int.tryParse(s[p], radix: 36) ?? -1;
        final size = s.codeUnitAt(p + 1) - 48;
        if (id < 0 || id >= studioMaxSpan.length || size < 1 || size > studioMaxSpan[id]) return StudioGrid.defaults();
        l.span[id] = size;
        if (!l.add(id, r == 1 ? l.first : l.second) || l.span[id] != size) return StudioGrid.defaults();
      }
    }
    return l.first.isEmpty && l.second.isEmpty ? StudioGrid.defaults() : l;
  }
}

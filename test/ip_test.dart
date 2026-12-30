import 'package:flutter_test/flutter_test.dart';
import 'package:sidra_mobile/widgets/ip_capsule.dart';

void main() => test('the address is shaped as it is typed', () {
      expect(formatIp('192'), '192.');
      expect(formatIp('192.168.1.5'), '192.168.1.5');
      expect(formatIp('1921681105'), '192.168.110.5');
      expect(formatIp('10,0..2.15'), '10.0.2.15');
      expect(formatIp('١٠.٠'), '10.0');
      expect(formatIp('192', erasing: true), '192');
      expect(formatIp('192.168.100.1234'), '192.168.100.123');
    });

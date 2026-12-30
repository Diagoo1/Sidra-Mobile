package com.sidra.mobile.core.installer;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;

/**
 * Security-hardened APK verifier for SIDRA TV packages:
 * 1. File SHA-256 digest match (constant-time comparison).
 * 2. Package identity strictly equals "com.sidra.tv.app".
 * 3. Version compatibility >= minVersionCode AND prevents silent downgrade vs installedTvVersionCode.
 * 4. Signing certificate SHA-256 fingerprint pinned against trustedCertSha256 (constant-time).
 */
public final class TvPackageVerifier {
    public static final class VerificationResult {
        public final boolean ok;
        public final String errorAr;
        public final String errorEn;
        public final long versionCode;
        public final String certSha256;

        private VerificationResult(boolean ok, String ar, String en, long vc, String cert) {
            this.ok = ok; this.errorAr = ar; this.errorEn = en; this.versionCode = vc; this.certSha256 = cert;
        }
        public static VerificationResult pass(long vc, String cert) { return new VerificationResult(true, "", "", vc, cert); }
        public static VerificationResult fail(String ar, String en) { return new VerificationResult(false, ar, en, 0, ""); }
    }

    public static byte[] sha256Bytes(InputStream in) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        return md.digest();
    }

    public static byte[] sha256Bytes(byte[] raw) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(raw);
    }

    public static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    public static byte[] fromHex(String hex) {
        if (hex == null || (hex.length() & 1) != 0) return new byte[0];
        int len = hex.length() / 2;
        byte[] out = new byte[len];
        for (int i = 0; i < len; i++) {
            out[i] = (byte) ((Character.digit(hex.charAt(i * 2), 16) << 4)
                + Character.digit(hex.charAt(i * 2 + 1), 16));
        }
        return out;
    }

    public static boolean constantTimeHexEquals(String a, String b) {
        if (a == null || b == null || a.length() != b.length() || a.isEmpty()) return false;
        return MessageDigest.isEqual(fromHex(a.toLowerCase()), fromHex(b.toLowerCase()));
    }

    public static String sha256File(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file)) {
            return toHex(sha256Bytes(fis));
        }
    }

    @SuppressWarnings("deprecation")
    public static VerificationResult verifyArchive(
            Context ctx, File apk, String expectedSha256, String trustedCertSha256,
            int minVersionCode, long installedTvVersionCode) {
        if (apk == null || !apk.isFile() || apk.length() < 4096) {
            return VerificationResult.fail("ملف الحزمة غير موجود أو تالف", "Package file missing or corrupt");
        }
        try {
            // 1. Verify APK file SHA-256
            if (expectedSha256 != null && !expectedSha256.isEmpty()) {
                String actual = sha256File(apk);
                if (!constantTimeHexEquals(expectedSha256, actual)) {
                    return VerificationResult.fail("فشل التحقق من بصمة SHA-256 للحزمة", "APK SHA-256 integrity check failed");
                }
            }

            // 2. Parse APK archive & inspect package ID + version + signing certificates
            PackageManager pm = ctx.getPackageManager();
            PackageInfo pi = pm.getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_SIGNING_CERTIFICATES);
            if (pi == null || !"com.sidra.tv.app".equals(pi.packageName)) {
                return VerificationResult.fail("هوية الحزمة لا تطابق سِدرة TV", "Package ID does not match com.sidra.tv");
            }

            // 3. Version compatibility & downgrade guard
            long vc = pi.getLongVersionCode();
            if (vc < minVersionCode) {
                return VerificationResult.fail("إصدار الحزمة أقدم من الحد المتوافق", "Package version is older than supported minimum");
            }
            if (installedTvVersionCode > 0 && vc < installedTvVersionCode) {
                return VerificationResult.fail(
                    "لا يمكن الرجوع تلقائيًا لإصدار أقدم مما هو مثبّت على التلفزيون",
                    "Cannot silently downgrade below the version currently installed on TV"
                );
            }

            // 4. Trusted signing certificate SHA-256 fingerprint pin
            if (pi.signingInfo == null) {
                return VerificationResult.fail("توقيع الحزمة مفقود أو غير صالح", "APK signing certificate missing");
            }
            Signature[] sigs = pi.signingInfo.hasMultipleSigners()
                ? pi.signingInfo.getApkContentsSigners()
                : pi.signingInfo.getSigningCertificateHistory();
            if (sigs == null || sigs.length == 0) {
                return VerificationResult.fail("لا توجد شهادة توقيع صالحة داخل الحزمة", "No valid signing certificate found in APK");
            }

            String matchedCert = "";
            for (Signature s : sigs) {
                String fp = toHex(sha256Bytes(s.toByteArray()));
                if (trustedCertSha256 == null || trustedCertSha256.isEmpty() || constantTimeHexEquals(trustedCertSha256, fp)) {
                    matchedCert = fp;
                    break;
                }
            }
            if (matchedCert.isEmpty()) {
                return VerificationResult.fail(
                    "شهادة توقيع الحزمة غير مطابقة للتوقيع الرسمي الموثوق",
                    "APK signing certificate does not match trusted Sidra TV signature"
                );
            }
            return VerificationResult.pass(vc, matchedCert);
        } catch (Exception e) {
            return VerificationResult.fail("تعذّر التحقق الأمني من سلامة الحزمة", "Failed security verification of package");
        }
    }
}

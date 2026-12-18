package com.sidra.mobile.core.installer;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;

/**
 * Verifies SIDRA TV APK integrity before installation:
 * - SHA-256 digest match
 * - Package identity (com.sidra.tv)
 * - Minimum compatible versionCode (prevents silent downgrade)
 * - Valid APK signing certificate presence
 */
public final class TvPackageVerifier {
    public static final class VerificationResult {
        public final boolean ok;
        public final String errorAr;
        public final String errorEn;
        public final long versionCode;

        private VerificationResult(boolean ok, String ar, String en, long vc) {
            this.ok = ok; this.errorAr = ar; this.errorEn = en; this.versionCode = vc;
        }
        public static VerificationResult pass(long vc) { return new VerificationResult(true, "", "", vc); }
        public static VerificationResult fail(String ar, String en) { return new VerificationResult(false, ar, en, 0); }
    }

    public static String sha256(InputStream in) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        StringBuilder sb = new StringBuilder(64);
        for (byte b : md.digest()) sb.append(String.format("%02x", b & 0xff));
        return sb.toString();
    }

    public static String sha256(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file)) {
            return sha256(fis);
        }
    }

    @SuppressWarnings("deprecation")
    public static VerificationResult verifyArchive(Context ctx, File apk, String expectedSha256, int minVersionCode) {
        if (apk == null || !apk.isFile() || apk.length() < 1024) {
            return VerificationResult.fail("ملف الحزمة غير موجود أو تالف", "Package file missing or corrupt");
        }
        try {
            if (expectedSha256 != null && !expectedSha256.isEmpty()) {
                String actual = sha256(apk);
                if (!expectedSha256.equalsIgnoreCase(actual)) {
                    return VerificationResult.fail("فشل التحقق من بصمة SHA-256 للحزمة", "SHA-256 integrity check failed");
                }
            }
            PackageManager pm = ctx.getPackageManager();
            int flags = PackageManager.GET_SIGNING_CERTIFICATES;
            PackageInfo pi = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
            if (pi == null || !"com.sidra.tv".equals(pi.packageName)) {
                return VerificationResult.fail("هوية الحزمة لا تطابق سِدرة TV", "Package ID does not match com.sidra.tv");
            }
            long vc = pi.getLongVersionCode();
            if (vc < minVersionCode) {
                return VerificationResult.fail("إصدار الحزمة أقدم من الحد المتوافق", "Package version is older than supported minimum");
            }
            if (pi.signingInfo == null) {
                return VerificationResult.fail("توقيع الحزمة غير صالح", "APK signing certificate missing");
            }
            return VerificationResult.pass(vc);
        } catch (Exception e) {
            return VerificationResult.fail("تعذّر التحقق من سلامة الحزمة", "Failed to verify package integrity");
        }
    }

    public static boolean verifyStreamSha256(InputStream in, String expectedSha256) throws IOException {
        if (expectedSha256 == null || expectedSha256.isEmpty()) return true;
        try {
            return expectedSha256.equalsIgnoreCase(sha256(in));
        } catch (Exception e) {
            throw new IOException("SHA-256 check error", e);
        }
    }
}

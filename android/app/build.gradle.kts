import java.util.Base64

plugins {
    id("com.android.application")
    // The Flutter Gradle Plugin must be applied after the Android and Kotlin Gradle plugins.
    id("dev.flutter.flutter-gradle-plugin")
}

// The phone app's own release key, given by the environment exactly as for the Java build.
// With it this is the real app (same id and key: an upgrade); without it, a trial that installs beside it.
val keyStore: String = System.getenv("SIDRA_KEYSTORE_PATH") ?: ""
val signed = keyStore.isNotEmpty() && file(keyStore).isFile && !System.getenv("SIDRA_KEY_PASS").isNullOrEmpty()

// Two editions from one source. Full carries the television app inside; Light (--dart-define=SIDRA_LITE=true,
// the same flag the screens read) leaves it out and downloads and checks it when it is first needed.
val lite = (project.findProperty("dart-defines") as String? ?: "").split(",")
    .any { it.isNotEmpty() && String(Base64.getDecoder().decode(it)) == "SIDRA_LITE=true" }

android {
    if (signed) signingConfigs.create("sidra") {
        storeFile = file(keyStore)
        storePassword = System.getenv("SIDRA_KEYSTORE_PASS")
        keyAlias = System.getenv("SIDRA_KEY_ALIAS")
        keyPassword = System.getenv("SIDRA_KEY_PASS")
    }
    namespace = "com.sidra.sidra_mobile"
    compileSdk = flutter.compileSdkVersion
    ndkVersion = flutter.ndkVersion

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        // the ids the two Java editions already use, so each one upgrades its own
        applicationId = "com.sidra.mobile.app" + (if (lite) ".lite" else "") + (if (signed) "" else ".preview")
        manifestPlaceholders["appName"] = if (signed) (if (lite) "@string/app_name_lite" else "@string/app_name") else (if (lite) "Sidra Lite (Beta)" else "Sidra (Beta)")
        minSdk = 28
        targetSdk = flutter.targetSdkVersion
        // Uses the version code from pubspec.yaml. When using split APKs, 1000 * ABI_VERSION
        // is added automatically by Flutter. (https://developer.android.com/studio/build/configure-apk-splits#configure-APK-versions)
        // You can force using the value of versionCode by specifying the `-P force-version-code-ignoring-abi=true`
        // flag during build.
        versionCode = flutter.versionCode
        versionName = flutter.versionName
        // only the processors Flutter itself was built for: a stray library of another one
        // makes the phone take the app for that one, and it cannot start there
        val abis = mapOf("android-arm" to "armeabi-v7a", "android-arm64" to "arm64-v8a", "android-x64" to "x86_64")
        (project.findProperty("target-platform") as String?)?.split(",")?.mapNotNull { abis[it] }?.let { ndk { abiFilters.clear(); abiFilters.addAll(it) } }
        // what the installer checks the television's package against; tools\build-release.ps1 rewrites these
        buildConfigField("String", "TV_RELEASE_URL", "\"https://github.com/Diagoo1/Sidra-TV/releases/download/v0.23.3-small/Sidra.apk\"")
        buildConfigField("String", "TV_EXPECTED_SHA256", "\"dab2b2b50814703865fde8719b978a8e5af2c34c2c7f596baa59b89caaf4bdd4\"")
        buildConfigField("String", "TV_TRUSTED_CERT_SHA256", "\"c23d2b546de97b28826e23d2736a0bc54e64208a1226439b8caec2a70c13cb45\"")
        buildConfigField("int", "TV_MIN_VERSION_CODE", "2303")
    }

    // each edition's own way to the television's package; Full carries it in its assets (tv.bin)
    sourceSets["main"].java.srcDir(if (lite) "src/lite/java" else "src/full/java")
    if (!lite) sourceSets["main"].assets.srcDir("src/full/assets")
    androidResources { noCompress.add("bin") }
    buildFeatures { buildConfig = true }
    // native code goes compressed into the APK: a much smaller download, unpacked once at install
    packaging { jniLibs { useLegacyPackaging = true } }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (signed) "sidra" else "debug")
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
    }
}

flutter {
    source = "../.."
}

// the "what is new" lines must be rewritten for every version
tasks.named("preBuild") {
    val news = file("../../lib/screens/about.dart")
    val version = flutter.versionName
    doFirst { check("_whatsNewFor = '$version'" in news.readText()) { "Rewrite the lines of lib/screens/about.dart for $version and set _whatsNewFor to it" } }
}

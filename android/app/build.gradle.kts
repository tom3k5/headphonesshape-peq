import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

providers.gradleProperty("hspeq.buildRoot").orNull?.let { layout.buildDirectory.set(file("$it/app")) }

// Release signing, maintainer only: -Phspeq.signing=<file.properties> with storeFile (relative to that file),
// storePassword, keyAlias and keyPassword. Without it the release APK comes out unsigned - sign it with your own key.
val signingFile = providers.gradleProperty("hspeq.signing").orNull?.let { file(it) }
val signing = signingFile?.let { f -> Properties().apply { f.inputStream().use { load(it) } } }

android {
    namespace = "io.github.tom3k5.headphonesshapepeq"
    // Current Compose BOM and AndroidX libraries require compiling against API 37. The Play target remains 36.
    compileSdk = 37
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "io.github.tom3k5.headphonesshapepeq"
        minSdk = 28
        // Compile against API 37 while the Google Play target remains 36.
        //noinspection OldTargetApi
        targetSdk = 36
        // Monotonic code above 79 so updates over v1.9.8-test6 preserve app data during `install -r`.
        versionCode = 100
        versionName = "1.0.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "SHOW_DONATE_LINKS", "true")
        buildConfigField("boolean", "IS_PLAY_DISTRIBUTION", "false")
    }

    signingConfigs {
        if (signingFile != null && signing != null) {
            create("release") {
                storeFile = signingFile.parentFile.resolve(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            // Unused resources of the libraries out of the APK (Google Play, Release dashboard 1.8.3: "Resource shrinking isn't enabled").
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        // Canonical review build: the release code - R8, not debuggable - that the shell can still profile
        // (src/perf/AndroidManifest.xml), with its own package and launcher name:
        //   android/wsl-build.sh :app:assemblePerf  ->  io.github.tom3k5.headphonesshapepeq.perf, "HeadphonesShape PEQ Private"
        // Review hooks in MainActivity work only here and in debug builds. Signed with the build machine's debug key.
        create("perf") {
            initWith(getByName("release"))
            applicationIdSuffix = ".perf"
            versionNameSuffix = "-perf"
            manifestPlaceholders["perfLabel"] = "HeadphonesShape PEQ Private"
            // release renames (proguard-rules.pro); the review build keeps the source names
            proguardFile("proguard-perf.pro")
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
        }
        // "HeadphonesShape PEQ Beta": pre-release channel. The release build under its own package and name, installed next to
        // release builds and used to test the next version before release:
        //   android/wsl-build.sh :app:assembleBeta  ->  io.github.tom3k5.headphonesshapepeq.beta, "HeadphonesShape PEQ Beta"
        create("beta") {
            initWith(getByName("release"))
            applicationIdSuffix = ".beta"
            versionNameSuffix = "-beta"
            manifestPlaceholders["betaLabel"] = "HeadphonesShape PEQ Beta"
            matchingFallbacks += "release"
        }
        // Google Play channel: matches release (same applicationId, R8, shrinking, release DAC policy) while enabling
        // Play Billing (`Pro Lifetime`), hiding external donation/source links (`SHOW_DONATE_LINKS = false`, `IS_PLAY_DISTRIBUTION = true`).
        //   android/wsl-build.sh :app:bundlePlay  ->  app/build/outputs/bundle/play/app-play.aab
        create("play") {
            initWith(getByName("release"))
            // Include native debug information when a dependency supplies it.
            ndk { debugSymbolLevel = "FULL" }
            buildConfigField("boolean", "SHOW_DONATE_LINKS", "false")
            buildConfigField("boolean", "IS_PLAY_DISTRIBUTION", "true")
            matchingFallbacks += "release"
        }
    }

    // DAC simulation stubs live in src/noSim/kotlin (shared by release, beta and play), while perf and debug compile the
    // real simulator from src/perf/kotlin. Billing gateways are isolated per distribution: release and beta share the FOSS
    // no-op gateway from src/release/kotlin, play compiles Google Play Billing from src/play/kotlin, and debug/perf share
    // the switchable review gateway from src/perf/kotlin.
    sourceSets {
        getByName("debug").kotlin.directories.add("src/perf/kotlin")
        getByName("release").kotlin.directories.add("src/noSim/kotlin")
        getByName("beta").kotlin.directories.addAll(listOf("src/noSim/kotlin", "src/release/kotlin"))
        getByName("play").kotlin.directories.add("src/noSim/kotlin")
    }

    // No AGP dependency-info block in the APK signature (it is encrypted for Google Play only; F-Droid rejects it).
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    androidResources {
        localeFilters += listOf("en", "pl", "zh")
    }

    bundle {
        language {
            // Keep all three bundled locales together in Play AABs because MainActivity builds Latin-digit Configuration contexts.
            enableSplit = false
        }
    }

    packaging {
        resources {
            excludes += setOf("DebugProbesKt.bin", "META-INF/*.version")
        }
    }
}

/** Copies the repo's licence files and variant-specific PRIVACY.md into the APK (assets/licences/), for the in-app about, privacy and licences screen. */
abstract class CopyLicences : DefaultTask() {
    @get:InputFiles
    abstract val sources: ConfigurableFileCollection

    @get:InputFile
    abstract val privacyFile: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val out = outputDir.get().asFile.resolve("licences")
        out.deleteRecursively()
        out.mkdirs()
        sources.files.forEach { it.copyTo(out.resolve(it.name), overwrite = true) }
        privacyFile.get().asFile.copyTo(out.resolve("PRIVACY.md"), overwrite = true)
    }
}

val copyLicences = tasks.register<CopyLicences>("copyLicences") {
    val repo = rootProject.projectDir.parentFile
    sources.from(repo.resolve("NOTICE"), repo.resolve("THIRD_PARTY_NOTICES.md"), repo.resolve("LICENSE"))
    privacyFile.set(repo.resolve("PRIVACY.md"))
}

val copyPlayLicences = tasks.register<CopyLicences>("copyPlayLicences") {
    val repo = rootProject.projectDir.parentFile
    sources.from(repo.resolve("NOTICE"), repo.resolve("THIRD_PARTY_NOTICES.md"), repo.resolve("LICENSE"))
    privacyFile.set(projectDir.resolve("src/play/PRIVACY_PLAY.md"))
}

/** Only the shared refusal list goes into the asset root. */
abstract class CopyRejectedDevices : DefaultTask() {
    @get:InputFile
    abstract val source: RegularFileProperty

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun copy() {
        val file = source.get().asFile
        file.copyTo(outputDir.get().asFile.resolve(file.name), overwrite = true)
    }
}

val copyRejectedDevices = tasks.register<CopyRejectedDevices>("copyRejectedDevices") {
    source.set(rootProject.projectDir.parentFile.resolve("docs/shared/rejected-devices.json"))
}

/**
 * Writes the Android USB attach filter (res/xml/device_filter.xml, decimal ids as the platform requires) from the device records in <repo>/devices:
 * one `<usb-device>` per distinct VID:PID, in `usb.listOrder` (records that share a VID:PID share the line of the first). The records are the only place a VID:PID is typed (core's GeneratedDevices.USB_IDS comes from
 * the same files), so the filter and the app's recognition cannot drift apart. Offline: groovy.json.JsonSlurper ships with Gradle.
 */
abstract class GenerateUsbDeviceFilter : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val records: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        class Row(val order: Int, val vid: Int, val pid: Int, val name: String, val productName: String?)
        fun usbId(v: Any?, at: String): Int = when (v) {
            is Int -> v
            is String -> runCatching { Integer.decode(v) }.getOrNull() ?: throw GradleException("devices/$at \"$v\" is not a number")
            else -> throw GradleException("devices/$at must be a hex string or an integer")
        }
        val rows = records.files.sortedBy { it.name }.flatMap { f ->
            val rec = groovy.json.JsonSlurper().parse(f) as? Map<*, *> ?: throw GradleException("${f.name}: not a JSON object")
            val usb = rec["usb"] as? Map<*, *> ?: throw GradleException("${f.name}: no usb section")
            val name = rec["name"] as? String ?: throw GradleException("${f.name}: no name")
            val vid = usbId(usb["vid"], "${f.name}: usb.vid")
            // Only opt in where the platform must also check the exact name before offering the app.
            fun filterName(identity: Map<*, *>): String? {
                if (usb["filterByProductName"] != true) return null
                val product = identity["productName"] as? String ?: throw GradleException("${f.name}: missing USB productName")
                return product.replace("&", "&amp;").replace("<", "&lt;").replace("\"", "&quot;")
            }
            // `usb.altIds`: the same unit under another VID:PID (the KA15 in UAC 1.0 mode), each with its own place in the filter; core's generator checks the rest.
            val alts = (usb["altIds"] as? List<*>).orEmpty().mapIndexed { i, a ->
                val alt = a as? Map<*, *> ?: throw GradleException("${f.name}: usb.altIds[$i] must be an object")
                Row((alt["listOrder"] as? Int) ?: throw GradleException("${f.name}: usb.altIds[$i].listOrder must be an integer"),
                    if ("vid" in alt) usbId(alt["vid"], "${f.name}: usb.altIds[$i].vid") else vid,
                    usbId(alt["pid"], "${f.name}: usb.altIds[$i].pid"), "$name, alternate id", filterName(alt))
            }
            listOf(Row((usb["listOrder"] as? Int) ?: throw GradleException("${f.name}: usb.listOrder must be an integer"),
                vid, usbId(usb["pid"], "${f.name}: usb.pid"), name, filterName(usb))) + alts
        }.sortedBy { it.order }
        if (rows.isEmpty()) throw GradleException("no device records in <repo>/devices")
        if (rows.map { it.order }.toSet().size != rows.size) throw GradleException("usb.listOrder is not unique across the device records")
        // The platform filter is per VID:PID: records that share one (told apart by the USB name in core's generator, which enforces the rule) get the first one's line.
        val listed = rows.distinctBy { it.vid to it.pid }
        val out = outputDir.get().asFile.resolve("xml")
        out.deleteRecursively()
        out.mkdirs()
        val xml = buildString {
            append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\n<resources>\n")
            append("    <!-- GENERATED by :app:generateUsbDeviceFilter from the device records (devices folder) - do not edit; change the record. -->\n")
            for (r in listed) {
                append("    <!-- ${r.name}: USB 0x%04X:0x%04X -->\n".format(r.vid, r.pid))
                append("    <usb-device\n        vendor-id=\"${r.vid}\"\n        product-id=\"${r.pid}\"")
                r.productName?.let { append("\n        product-name=\"$it\"") }
                append(" />\n")
            }
            append("</resources>\n")
        }
        out.resolve("device_filter.xml").writeText(xml)
    }
}

val generateUsbDeviceFilter = tasks.register<GenerateUsbDeviceFilter>("generateUsbDeviceFilter") {
    // Same root rule as repoRoot in core/build.gradle.kts: the repo root is android/.. .
    records.from(fileTree(rootProject.projectDir.parentFile.resolve("devices")) { include("*.json") })
}

androidComponents {
    beforeVariants(selector().withBuildType("play")) { variantBuilder ->
        variantBuilder.hostTests[com.android.build.api.variant.HostTestBuilder.UNIT_TEST_TYPE]?.enable = true
    }
    onVariants { variant ->
        val licencesTask = if (variant.buildType == "play") copyPlayLicences else copyLicences
        variant.sources.assets?.addGeneratedSourceDirectory(licencesTask, CopyLicences::outputDir)
        variant.sources.assets?.addGeneratedSourceDirectory(copyRejectedDevices, CopyRejectedDevices::outputDir)
        variant.sources.res?.addGeneratedSourceDirectory(generateUsbDeviceFilter, GenerateUsbDeviceFilter::outputDir)
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.core.ktx)
    implementation(libs.lifecycle.runtime.compose)
    implementation(platform(libs.coroutines.bom))
    constraints {
        implementation(libs.androidx.graphics.path)
        // Keep transitive modules on their latest stable releases without adding unused libraries.
        listOf(
            "androidx.annotation:annotation:1.11.0",
            "androidx.annotation:annotation-experimental:1.6.0",
            "androidx.autofill:autofill:1.3.0",
            "androidx.collection:collection:1.7.0",
            "androidx.collection:collection-ktx:1.7.0",
            "androidx.concurrent:concurrent-futures:1.3.0",
            "androidx.concurrent:concurrent-futures-ktx:1.3.0",
            "androidx.customview:customview:1.2.0",
            "androidx.customview:customview-poolingcontainer:1.1.0",
            "androidx.graphics:graphics-shapes:1.1.0",
            "androidx.loader:loader:1.2.0",
            "androidx.navigationevent:navigationevent:1.2.0",
            "androidx.navigationevent:navigationevent-compose:1.2.0",
            "androidx.profileinstaller:profileinstaller:1.4.1",
            "androidx.startup:startup-runtime:1.2.0",
            "androidx.tracing:tracing:2.0.5",
            "androidx.versionedparcelable:versionedparcelable:1.2.1",
            "androidx.viewpager:viewpager:1.1.0",
            "androidx.window:window:1.5.1",
            "androidx.window:window-core:1.5.1",
            "com.google.android.datatransport:transport-api:5.0.0",
            "com.google.android.datatransport:transport-backend-cct:5.0.1",
            "com.google.android.datatransport:transport-runtime:5.0.1",
            "com.google.android.gms:play-services-base:18.11.1",
            "com.google.android.gms:play-services-basement:18.12.1",
            "com.google.android.gms:play-services-location:21.4.0",
            "com.google.android.gms:play-services-places-placereport:17.1.0",
            "com.google.android.gms:play-services-tasks:18.4.1",
            "com.google.firebase:firebase-encoders:18.0.0",
            "com.google.firebase:firebase-encoders-json:19.0.0",
            "com.google.firebase:firebase-encoders-proto:17.0.0",
            "org.jetbrains:annotations:26.1.0",
            "org.jspecify:jspecify:1.0.1",
        ).forEach { implementation(it) }
        add("androidTestImplementation", "com.google.errorprone:error_prone_annotations:2.54.0")
        add("androidTestImplementation", "org.hamcrest:hamcrest-core:3.0")
        add("androidTestImplementation", "org.hamcrest:hamcrest-library:3.0")
    }
    "playImplementation"(libs.play.billing.ktx)
    // Upgrade transitive fragment:1.0.0 pulled by play-services-base (billing-ktx) so ActivityResult APIs pass lint.
    "playImplementation"(libs.androidx.fragment)
    testImplementation(kotlin("test-junit", libs.versions.kotlin.get()))
    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.compose.ui.test.manifest)
}

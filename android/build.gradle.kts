// Pin Gradle plugin dependencies to current stable releases.
// Refresh these pins when upgrading AGP or Kotlin. JAXB stays on the latest
// javax-compatible release line because AGP still loads javax.xml.bind classes.
buildscript {
    val toolingVersions = mapOf(
        "com.google.ai.edge.litert:litert-metadata" to "2.5.0",
        "com.google.auto.value:auto-value-annotations" to "1.11.1",
        "com.google.code.gson:gson" to "2.15.0",
        "com.google.crypto.tink:tink" to "1.24.0",
        "com.google.dagger:dagger" to "2.61",
        "com.google.errorprone:error_prone_annotations" to "2.54.0",
        "com.google.flatbuffers:flatbuffers-java" to "25.2.10",
        "com.google.guava:failureaccess" to "1.0.3",
        "com.google.guava:guava" to "33.8.0-jre",
        "com.google.j2objc:j2objc-annotations" to "3.1",
        "com.google.jimfs:jimfs" to "1.3.2",
        "com.google.protobuf:protobuf-java-util" to "4.37.1",
        "com.google.protobuf:protobuf-java" to "4.37.1",
        "com.squareup:javawriter" to "2.5.1",
        // The Android plugin still needs the javax JAXB API. Keep the latest compatible release lines.
        "com.sun.activation:jakarta.activation" to "1.2.2",
        "com.sun.istack:istack-commons-runtime" to "3.0.12",
        "com.sun.xml.fastinfoset:FastInfoset" to "1.2.18",
        "jakarta.activation:jakarta.activation-api" to "1.2.2",
        "jakarta.xml.bind:jakarta.xml.bind-api" to "2.3.3",
        "org.glassfish.jaxb:jaxb-runtime" to "2.3.9",
        "org.glassfish.jaxb:txw2" to "2.3.9",
        "org.jvnet.staxex:stax-ex" to "1.8.3",
        "commons-codec:commons-codec" to "1.23.0",
        "commons-io:commons-io" to "2.22.0",
        "commons-logging:commons-logging" to "1.4.0",
        "net.java.dev.jna:jna-platform" to "5.19.1",
        "net.java.dev.jna:jna" to "5.19.1",
        "net.sf.jopt-simple:jopt-simple" to "5.0.4",
        "org.apache.commons:commons-compress" to "1.28.0",
        "org.apache.commons:commons-lang3" to "3.22.0",
        "org.apache.httpcomponents:httpmime" to "4.5.14",
        "org.bitbucket.b_c:jose4j" to "0.9.7",
        "org.bouncycastle:bcpkix-jdk18on" to "1.87",
        "org.bouncycastle:bcprov-jdk18on" to "1.87",
        "org.bouncycastle:bcutil-jdk18on" to "1.87",
        "org.checkerframework:checker-qual" to "4.5.0",
        "org.jdom:jdom2" to "2.0.6.1",
        "org.jetbrains.kotlin:kotlin-reflect" to "2.5.0",
        "org.jetbrains.kotlin:kotlin-stdlib-jdk7" to "2.5.0",
        "org.jetbrains.kotlin:kotlin-stdlib-jdk8" to "2.5.0",
        "org.jetbrains.kotlin:kotlin-stdlib" to "2.5.0",
        "org.jetbrains.kotlinx:kotlinx-coroutines-bom" to "1.11.0",
        "org.jetbrains.kotlinx:kotlinx-coroutines-core-jvm" to "1.11.0",
        "org.jetbrains.kotlinx:kotlinx-coroutines-core" to "1.11.0",
        "org.jetbrains:annotations" to "26.1.0",
        "org.ow2.asm:asm-analysis" to "9.11.1",
        "org.ow2.asm:asm-commons" to "9.11.1",
        "org.ow2.asm:asm-tree" to "9.11.1",
        "org.ow2.asm:asm-util" to "9.11.1",
        "org.ow2.asm:asm" to "9.11.1",
        "org.slf4j:slf4j-api" to "2.0.20",
        "org.tensorflow:tensorflow-lite-metadata" to "0.5.0",
    )
    configurations.classpath {
        resolutionStrategy.eachDependency {
            toolingVersions["${requested.group}:${requested.name}"]?.let { useVersion(it) }
        }
    }
}

// Root build file: plugins declared once here, applied in the modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Optional: move every build directory off the repo (the repo sits on a slow 9p mount in WSL).
// wsl-build.sh passes -Phspeq.buildRoot; without it, builds land in <module>/build as usual.
providers.gradleProperty("hspeq.buildRoot").orNull?.let { layout.buildDirectory.set(file("$it/root")) }

import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(libs.kotlinx.coroutines.swing)
    // An embedded Chromium for the player: YouTube needs a browser engine, and this one is real.
    implementation(libs.compose.webview.desktop)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.ktor.client.content.negotiation)
    implementation(libs.ktor.serialization.kotlinx.json)
}

// kcef asks for JOGL 2.5.0, which is not on Maven Central (the JogAmp repository that has it is not
// reachable from the build). 2.6.0 is on Central and is the same API — the embedded browser's GL
// bridge is the only thing that uses it.
configurations.all {
    resolutionStrategy {
        force(
            "org.jogamp.gluegen:gluegen-rt:2.6.0",
            "org.jogamp.jogl:jogl-all:2.6.0",
        )
    }
}

compose.desktop {
    application {
        mainClass = "com.pebblify.desktop.MainKt"
        nativeDistributions {
            // The three the release builds: a disk image, a Windows installer and a Debian package.
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "PebbleTube"
            packageVersion = "1.0.0"
            description = "PebbleTube for Windows and Linux"
            vendor = "MockUpToAlive"
        }
    }
}

// Entwicklungswerkzeug: rendert die Spieloberfläche (Kern + UI, ohne Android) als PNG
// in Tablet-Auflösung, um Layout und Grafik ohne Gerät prüfen zu können.
plugins {
    kotlin("jvm") version "2.1.0"
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0"
    id("org.jetbrains.kotlin.plugin.serialization") version "2.1.0"
    id("org.jetbrains.compose") version "1.7.3"
}
val app = "../../app/src/main/java/de/deepcontainer"
sourceSets { main { kotlin.srcDirs("$app/core", "$app/ui", "src/main/kotlin") } }
composeCompiler {
    featureFlags.add(org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag.StrongSkipping.disabled())
}
dependencies {
    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}
kotlin { jvmToolchain(17) }
tasks.register<JavaExec>("render") {
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("RenderKt")
    args(rootDir.resolve("../../docs/screenshots").absolutePath)
}

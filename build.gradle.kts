plugins {
    id("java")
    id("org.jetbrains.intellij.platform") version "2.20.1"
}

group = providers.gradleProperty("pluginGroup").get()
version = providers.gradleProperty("pluginVersion").get()

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25) // IntelliJ 2026.3 (263) is compiled for Java 25
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdea(providers.gradleProperty("platformVersion"))
    }
}

intellijPlatform {
    pluginConfiguration {
        version = providers.gradleProperty("pluginVersion")
        ideaVersion {
            sinceBuild = providers.gradleProperty("pluginSinceBuild")
            untilBuild = provider { null }
        }
    }
    pluginVerification {
        ides {
            recommended()
        }
    }
    publishing {
        token = providers.environmentVariable("JETBRAINS_MARKETPLACE_TOKEN")
    }
}

// Ensure plugin.xml and icon are included in the JAR
tasks.named<Jar>("jar") {
    from("src/main/resources/META-INF") {
        include("plugin.xml", "pluginIcon.svg")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

// The checks in src/test are plain main() programs, not JUnit tests: they need only the plugin classes.
val checkClasspath = files(sourceSets.main.get().output, sourceSets.test.get().output)

fun registerCheck(name: String, mainClass: String, description: String) =
    tasks.register<JavaExec>(name) {
        group = "verification"
        this.description = description
        classpath = checkClasspath
        this.mainClass = "seunggabi.windowtabs.$mainClass"
        javaLauncher = javaToolchains.launcherFor(java.toolchain)
    }

val labelTest = registerCheck("labelTest", "LabelTest", "Label parser check")
val overflowTest = registerCheck("overflowTest", "OverflowTest", "Tab limit and popup rows check")
val textsTest = registerCheck("textsTest", "TextsTest", "English and Chinese texts check")
registerCheck("syncCheck", "SyncCheck", "Opens real windows and checks that they stay stacked")
registerCheck("dragCheck", "DragCheck", "Opens real windows and moves the mouse to drag one")
registerCheck("stackDemo", "StackDemo", "Two plain windows stacked by the plugin's sync code, to try by hand").configure {
    group = "application"
}

tasks.test {
    dependsOn(labelTest, overflowTest, textsTest)
    failOnNoDiscoveredTests = false
}

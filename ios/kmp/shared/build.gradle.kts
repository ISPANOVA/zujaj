plugins {
    kotlin("multiplatform")
    kotlin("plugin.compose")
    kotlin("plugin.serialization")
    id("org.jetbrains.compose")
}

// ../sync.py copies the Android sources here with small, listed edits
val sync by tasks.registering(Exec::class) {
    workingDir = rootDir.parentFile
    commandLine("python3", "sync.py")
}

kotlin {
    applyDefaultHierarchyTemplate()
    iosArm64(); iosSimulatorArm64()
    jvm("desktop") // only for checking the pictures and screens on a computer

    compilerOptions {
        optIn.addAll("androidx.compose.material3.ExperimentalMaterial3Api", "androidx.compose.foundation.ExperimentalFoundationApi", "androidx.compose.foundation.layout.ExperimentalLayoutApi",
            "kotlinx.cinterop.ExperimentalForeignApi", "kotlinx.cinterop.BetaInteropApi", "kotlin.time.ExperimentalTime", "androidx.compose.ui.ExperimentalComposeUiApi", "kotlin.experimental.ExperimentalNativeApi")
        freeCompilerArgs.addAll("-nowarn")
    }
    // the same folders for both platforms; android.* is ours everywhere, java.* only where there is no JVM
    val common = listOf("src/compat", "build/gen/kotlin", "src/overrides")
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime); implementation(compose.foundation); implementation(compose.material3); implementation(compose.animation)
            implementation(compose.ui); implementation("org.jetbrains.compose.material:material-icons-extended:1.7.3")
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("com.batoulapps.adhan:adhan2:0.0.6")
            implementation("org.jetbrains.compose.ui:ui-backhandler:1.9.3")
            implementation("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.9.6")
        }
        iosMain { common.forEach { kotlin.srcDir(it) }; kotlin.srcDir("src/compatIos"); kotlin.srcDir("src/iosApp") }
        val desktopMain by getting {
            common.forEach { kotlin.srcDir(it) }; kotlin.srcDir("src/compatJvm")
            dependencies { implementation(compose.desktop.currentOs); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.10.2") }
        }
    }
}
tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>>().configureEach { dependsOn(sync) }

tasks.register<JavaExec>("draw") {
    val c = kotlin.jvm("desktop").compilations.getByName("main")
    dependsOn(c.compileTaskProvider)
    maxHeapSize = "1400m"
    classpath = files(c.output.allOutputs, c.runtimeDependencyFiles); mainClass.set((findProperty("main") ?: "check.CheckKt").toString())
    args = (findProperty("a") ?: "/tmp/sheets").toString().split(" ")
}

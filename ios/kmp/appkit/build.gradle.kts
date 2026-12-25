plugins { kotlin("multiplatform") }
kotlin {
    applyDefaultHierarchyTemplate()
    compilerOptions { optIn.addAll("kotlinx.cinterop.ExperimentalForeignApi", "kotlinx.cinterop.BetaInteropApi"); freeCompilerArgs.add("-nowarn") }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { t ->
        t.binaries.framework { baseName = "ZujajCore"; isStatic = true; binaryOption("bundleId", "com.smrh.zujaj.appkit") }
    }
    sourceSets { iosMain.dependencies { implementation(project(":shared")); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2") } }
}

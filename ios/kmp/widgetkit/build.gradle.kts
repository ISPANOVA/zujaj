plugins { kotlin("multiplatform") }
kotlin {
    applyDefaultHierarchyTemplate()
    compilerOptions { optIn.addAll("kotlinx.cinterop.ExperimentalForeignApi", "kotlinx.cinterop.BetaInteropApi", "kotlin.native.runtime.NativeRuntimeApi"); freeCompilerArgs.add("-nowarn") }
    listOf(iosArm64(), iosSimulatorArm64()).forEach { t ->
        t.binaries.framework { baseName = "ZujajDraw"; isStatic = true; binaryOption("bundleId", "com.smrh.zujaj.widgetkit"); binaryOption("pagedAllocator", "false"); binaryOption("latin1Strings", "true") }
    }
    sourceSets { iosMain.dependencies { implementation(project(":shared")); implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2") } }
}

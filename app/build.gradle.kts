import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 仪器化测试使用与模拟器一致的单一 ABI；普通构建保留 ARM 分包。
val instrumentedTestAbi = providers.gradleProperty("instrumentedTestAbi").orNull
require(instrumentedTestAbi == null || instrumentedTestAbi == "x86_64") {
    "instrumentedTestAbi must be x86_64 when specified"
}
val hardwareTest = providers.gradleProperty("usbHardwareTest").orNull == "true"
require(!hardwareTest || instrumentedTestAbi == null) { "USB hardware tests require ARM" }
val nativeAbis = if (instrumentedTestAbi != null) listOf("x86_64")
    else listOf("arm64-v8a", "armeabi-v7a")

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

android {
    namespace = "com.aoooa.adb"
    compileSdk = 35

    // The in-app language picker must work offline, independently of the system locale.
    bundle {
        language { enableSplit = false }
    }

    defaultConfig {
        applicationId = "com.aoooa.adb"
        minSdk = 24
        targetSdk = 35
        // 可通过 VERSION_CODE 环境变量覆盖版本号
        versionCode = (System.getenv("VERSION_CODE")?.toIntOrNull()) ?: 310
        versionName = "2.10.3"

        // 仪器化测试运行器（androidTest 源集）
        testInstrumentationRunner = if (hardwareTest) "com.aoooa.adb.UsbReportRunner"
            else "androidx.test.runner.AndroidJUnitRunner"

        // 原生构建与打包使用同一组 ABI。
        ndk {
            abiFilters.clear()
            abiFilters.addAll(nativeAbis)
        }

        externalNativeBuild {
            cmake {
                arguments("-DANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON")
                cppFlags("")
                abiFilters(*nativeAbis.toTypedArray())
            }
        }
    }

    // 配置 ABI 分包，同时生成全架构通用包 (universal)
    splits {
        abi {
            isEnable = instrumentedTestAbi == null && !hardwareTest
            reset()
            include(*nativeAbis.toTypedArray())
            isUniversalApk = instrumentedTestAbi == null
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_PATH")
            if (!keystorePath.isNullOrBlank()) {
                val kFile = file(keystorePath)
                if (kFile.exists() && kFile.length() > 500) {
                    storeFile = kFile
                    storePassword = System.getenv("KEYSTORE_PASSWORD")
                    keyAlias = System.getenv("KEY_ALIAS")
                    keyPassword = System.getenv("KEY_PASSWORD")

                    // 仅启用 APK Signature Scheme v2 与 v3
                    enableV1Signing = false
                    enableV2Signing = true
                    enableV3Signing = true
                    enableV4Signing = false
                }
            }
        }
    }

    if (hardwareTest) {
        sourceSets.getByName("debug") {
            manifest.srcFile("src/hardware/AndroidManifest.xml")
            java.srcDir("src/hardware/java")
        }
    }

    buildTypes {
        debug {
            isDebuggable = true
            if (hardwareTest) applicationIdSuffix = ".hardwaretest"
            enableUnitTestCoverage = providers.gradleProperty("unitTestCoverage").orNull == "true"
            enableAndroidTestCoverage = hardwareTest || providers.gradleProperty("androidTestCoverage").orNull == "true"
            if (!hardwareTest && signingConfigs.getByName("release").storeFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }


    buildFeatures {
        aidl = true
        compose = true
        buildConfig = true
    }

    testOptions {
        // JVM 单元测试中未实现（stub）的 android.jar 方法返回默认值而非抛异常
        unitTests.isReturnDefaultValues = true
    }

    // 静态检查：error 级别阻断构建，warning 仅报告
    lint {
        abortOnError = true
        warningsAsErrors = false
        checkDependencies = false
    }
}

// Release/Debug 产物命名：依据 ABI 分包或全包命名
// 分包命名：aoooa-adb-<versionName>-<abi>.apk
// 全包命名：aoooa-adb-<versionName>-universal.apk
android.applicationVariants.configureEach {
    val ver = versionName ?: android.defaultConfig.versionName ?: "0"
    val variantSuffix = if (buildType.name == "debug") "-debug" else ""
    outputs.configureEach {
        val output = this as? com.android.build.gradle.internal.api.BaseVariantOutputImpl
        val abiFilter = output?.getFilter(com.android.build.OutputFile.ABI)
        val abiName = if (!abiFilter.isNullOrBlank()) abiFilter else "universal"
        output?.outputFileName = "aoooa-adb-${ver}${variantSuffix}-${abiName}.apk"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // Jetpack Compose
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.conscrypt:conscrypt-android:2.10.0")

    // QR Code generation (Android 11+ wireless debugging QR pairing)
    implementation("com.google.zxing:core:3.5.4")

    // Shizuku API
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // Unit & Dynamic Testing
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")

    // 仪器化测试（androidTest 源集，需模拟器或真机执行）
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "cn.pln.paycompare"
    compileSdk = 35

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    defaultConfig {
        applicationId = "cn.pln.paycompare"
        minSdk = 23
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }
    flavorDimensions += "abi"
    productFlavors {
        create("arm64") {
            dimension = "abi"
            ndk { abiFilters.add("arm64-v8a") }
        }
        create("arm32") {
            dimension = "abi"
            ndk { abiFilters.add("armeabi-v7a") }
        }
        create("universal") {
            dimension = "abi"
            ndk {
                abiFilters.addAll(setOf("arm64-v8a", "armeabi-v7a", "x86", "x86_64"))
            }
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

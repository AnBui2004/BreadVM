plugins {
    id("com.android.library")
}

android {
    namespace = "com.anbui.elephant.sevenzz"
    compileSdk {
        version = release(37)
    }

    resourcePrefix = "elephant_"

    buildFeatures {
        buildConfig = true
    }

    defaultConfig {
        minSdk = 21

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildToolsVersion = "37.0.0"

    packagingOptions {
        jniLibs {
            useLegacyPackaging = true
        }
    }
}

dependencies {
    implementation(project(":anbui-elephant"))
    implementation(project(":anbui-elephant-proot"))
}
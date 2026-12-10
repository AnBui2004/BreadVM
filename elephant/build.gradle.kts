plugins {
    id("com.android.library")
}

android {
    namespace = "com.anbui.elephant"
    compileSdk {
        version = release(37)
    }

    resourcePrefix = "elephant_"

    buildFeatures {
        aidl = true
        buildConfig = true
        viewBinding = true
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
    ndkVersion = "30.0.16248370"

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.documentfile)
    implementation(libs.androidx.preference)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.window)
    implementation(libs.androidx.window.java)

    implementation(libs.material)

    implementation(libs.gson)

    implementation(libs.retrofit)

    implementation(libs.glide)

    implementation(libs.commons.compress)
}
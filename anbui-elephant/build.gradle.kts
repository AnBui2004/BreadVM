plugins {
    id("com.android.library")
}

android {
    namespace = "com.anbui.elephant"
    compileSdk {
        version = release(37)
    }

    buildFeatures {
        buildConfig = true
        aidl = true
    }

    defaultConfig {
        minSdk = 21

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

}

dependencies {
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.preference)

    implementation(libs.gson)

    implementation(libs.retrofit)
}
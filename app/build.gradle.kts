// Android adaptation of the original design by Jesse C. Hale.
// https://github.com/JesseCHale/HaleHound-ASCII-Tree

plugins {
    id("com.android.application")
}

android {
    namespace = "com.dave.asciispruce"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.dave.asciispruce"
        minSdk = 29
        targetSdk = 36
        versionCode = 2
        versionName = "1.0.1"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

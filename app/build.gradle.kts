plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.am.arafat.browserhunter"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.am.arafat.browserhunter"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "2.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        debug { isMinifyEnabled = false }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions { jvmTarget = "11" }
    testOptions {
        unitTests.isIncludeAndroidResources = true
        // Robolectric runtime artifacts are fetched directly by Robolectric,
        // so its repository URL must include Aliyun's actual public repository path.
        unitTests.all {
            it.systemProperty("robolectric.dependency.repo.url", "https://maven.aliyun.com/repository/public")
            it.systemProperty("robolectric.dependency.repo.id", "public")
        }
    }
}
dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.webkit:webkit:1.14.0")
    implementation("androidx.work:work-runtime-ktx:2.12.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core:1.6.1")
    testImplementation("androidx.test.ext:junit:1.2.1")
    // WorkManagerTestInitHelper is used by Robolectric tests in src/test.
    testImplementation("androidx.work:work-testing:2.12.0")

    // Real Android device/emulator UI tests.
    androidTestImplementation("androidx.test:runner:1.6.1")
    androidTestImplementation("androidx.test:rules:1.6.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
    // UiDevice is used only to recover/dismiss system UI interruptions in instrumentation tests.
    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.myemoticon.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.myemoticon.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1"
    }

    // 매번 같은 서명으로 빌드해야 새 버전을 덮어 설치할 수 있음 (개인 설치용 디버그 키)
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes {
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    // 아이폰 웹앱과 같은 화면 파일(저장소 맨 위의 index.html 등)을 앱에 그대로 넣음
    sourceSets["main"].assets.srcDirs("build/webassets")
}

val copyWeb by tasks.registering(Copy::class) {
    from(rootProject.file("..")) {
        include("index.html", "manifest.webmanifest", "icon-*.png")
    }
    into(layout.buildDirectory.dir("webassets"))
}
tasks.named("preBuild") { dependsOn(copyWeb) }

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-ktx:1.9.3")
    implementation("androidx.webkit:webkit:1.12.1")
}

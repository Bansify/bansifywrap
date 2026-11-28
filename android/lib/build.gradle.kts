import org.gradle.api.publish.maven.MavenPublication

plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
    id("maven-publish")
}

android {
    namespace = "com.bansify.wrap"
    compileSdk = 35

    defaultConfig {
        minSdk = 24
        consumerProguardFiles("consumer-rules.pro")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    // LauncherActivity, TwaLauncher and the Custom Tab fallback live here.
    api("com.google.androidbrowserhelper:androidbrowserhelper:2.5.0")
    api("androidx.browser:browser:1.8.0")
    implementation("androidx.core:core-ktx:1.13.1")
    // LauncherActivity is an AppCompatActivity, so the splash theme must be AppCompat.
    implementation("androidx.appcompat:appcompat:1.7.0")
}

// JitPack publishes whatever tag was requested; the version string below is
// only a fallback so a local publishToMavenLocal also works.
afterEvaluate {
    publishing {
        publications {
            create<MavenPublication>("release") {
                from(components["release"])
                groupId = "com.github.Bansify"
                artifactId = "bansifywrap"
                version = System.getenv("VERSION_NAME") ?: "1.1.0"
            }
        }
    }
}

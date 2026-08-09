plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "io.github.pydroidpremium.hook"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.pydroidpremium.hook"
        minSdk = 36
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    packaging {
        resources {
            merges += "META-INF/xposed/*"
            excludes += "META-INF/**"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}

dependencies {
    compileOnly(libs.libxposedApi)
    implementation(libs.ezhookCore)
    implementation(libs.ezhookXposed102)
}

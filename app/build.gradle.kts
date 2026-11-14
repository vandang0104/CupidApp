plugins {
    alias(libs.plugins.android.application)
    // Đọc app/google-services.json để kết nối Firebase
    alias(libs.plugins.google.services)
}

android {
    namespace = "com.example.cupid"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.cupid"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)
    implementation(libs.recyclerview)
    // Firebase Cloud Messaging: nhận thông báo đẩy. BoM giữ các thư viện Firebase cùng một bộ phiên bản
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
    //Thư viên Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")

    // Chat realtime. Android đã có sẵn org.json nên bỏ bản đi kèm để khỏi trùng lớp.
    implementation("io.socket:socket.io-client:2.1.2") {
        exclude(group = "org.json", module = "json")
    }
    //Tải ảnh từ URL
    implementation("com.github.bumptech.glide:glide:4.16.0")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.11.0")
}
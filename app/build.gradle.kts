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
        // 26: thư viện gọi video ZEGOCLOUD UIKit (từ 3.8.2) yêu cầu Android 8.0 trở lên.
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Khóa ký bản release nằm ngoài repo: đường dẫn và mật khẩu đặt trong ~/.gradle/gradle.properties.
    // Máy không có các khóa này vẫn build được, chỉ là APK release chưa ký.
    val releaseStoreFile = providers.gradleProperty("CUPID_RELEASE_STORE_FILE").orNull
    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = file(releaseStoreFile)
                storePassword = providers.gradleProperty("CUPID_RELEASE_STORE_PASSWORD").get()
                keyAlias = providers.gradleProperty("CUPID_RELEASE_KEY_ALIAS").get()
                keyPassword = providers.gradleProperty("CUPID_RELEASE_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
            if (releaseStoreFile != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            // Thư viện native của ZEGO rất nặng: bỏ x86 32-bit (giữ x86_64 cho máy ảo).
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a", "x86_64")
            }
        }
    }
    // Nén thư viện native trong APK cho file nhẹ hơn (khi cài máy sẽ giải nén ra).
    packaging {
        jniLibs {
            useLegacyPackaging = true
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
    // Gọi video: giao diện gọi dựng sẵn của ZEGOCLOUD, vào phòng bằng token do backend cấp.
    // Chỉ dùng phần phòng gọi; báo cuộc gọi đi qua REST + Socket.IO của backend, không dùng ZIM/Call Invitation.
    implementation("com.github.ZEGOCLOUD:zego_uikit_prebuilt_call_android:3.9.11")
    // Thư viện trên khai báo phụ thuộc kiểu "từ bản X trở lên"; ghim cứng để lần build nào cũng ra cùng một bộ.
    constraints {
        implementation("com.github.ZEGOCLOUD:zego_uikit_android") { version { strictly("3.6.5") } }
        implementation("com.github.ZEGOCLOUD:zego_uikit_signaling_plugin_android") { version { strictly("3.0.2") } }
        implementation("com.github.ZEGOCLOUD:zego_uikit_plugin_adapter_android") { version { strictly("3.0.6") } }
        implementation("im.zego:express-video") { version { strictly("3.21.0") } }
    }
    testImplementation("com.squareup.okhttp3:mockwebserver:4.11.0")
}
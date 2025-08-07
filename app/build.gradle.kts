plugins {
    id("com.android.application")
    id("kotlin-android")
    id("kotlin-kapt")
    id("kotlinx-serialization")
    id("kotlin-parcelize")
}

android {
    compileSdk = 32
    buildToolsVersion = "30.0.3"

    signingConfigs {
        create("default") {
            keyAlias = "shipping"
            keyPassword = "2gWjLdk(M%DR]'qV"
            storeFile = file("../keystore.jks")
            storePassword = "msqvQPW%32ASZbGa"
        }
    }

    defaultConfig {
        applicationId = "ru.relabs.shippingagent"
        minSdk = 21
        targetSdk = 32
        versionCode = 106
        versionName = "1.1 ($versionCode)"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("default")
        }
        getByName("debug") {
            signingConfig = signingConfigs.getByName("default")
        }
    }

    flavorDimensions.add("version")
    productFlavors {
        create("development") {
            dimension = "version"
            applicationIdSuffix = ".dev"
            buildConfigField("String", "BASE_URL", "\"http://warp.courdm.ru:8084\"")
        }
        create("developmentV2") {
            dimension = "version"
//            applicationIdSuffix = ".dev"
            buildConfigField("String", "BASE_URL", "\"http://warp.courdm.ru:8085\"")
        }
        create("production") {
            dimension = "version"
            buildConfigField("String", "BASE_URL", "\"https://courrmobileapi.courdm.ru\"")
        }
        create("productionV2") {
            dimension = "version"
            buildConfigField("String", "BASE_URL", "\"https://courrmobnew.courdm.ru\"")
        }
    }

    compileOptions {
        targetCompatibility = JavaVersion.VERSION_1_8
        sourceCompatibility = JavaVersion.VERSION_1_8
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    val koinVersion = "3.0.2"
    val roomVersion = "2.4.3"

    testImplementation("junit:junit:4.12")
    androidTestImplementation("androidx.test.ext:junit:1.1.2")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.3.0")





    // DI
    implementation("io.insert-koin:koin-android:$koinVersion")
    implementation("io.insert-koin:koin-android-ext:$koinVersion")
//    implementation("io.insert-koin:koin-android-viewmodel:$koinVersion")

    // Navigation
    implementation("com.github.terrakok:cicerone:6.6")

    // Android parts
    implementation("androidx.core:core-ktx:1.7.0")
    implementation("androidx.appcompat:appcompat:1.3.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.4.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.4.0")
    implementation("com.google.android.material:material:1.8.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.1")
    implementation("androidx.recyclerview:recyclerview:1.2.1")

    // Kotlin parts
    api(kotlin("stdlib", org.jetbrains.kotlin.config.KotlinCompilerVersion.VERSION))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.5.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.5.1")

    // Database
    implementation("androidx.room:room-runtime:$roomVersion")
    kapt("androidx.room:room-compiler:$roomVersion")
    implementation("androidx.room:room-ktx:$roomVersion")
    implementation("androidx.datastore:datastore-preferences:1.0.0")

    // Custom Views
    implementation("com.github.razir.progressbutton:progressbutton:2.1.0")

    // Logging and monitoring
    implementation("com.jakewharton.timber:timber:4.7.1")

    // Date and time
    implementation("com.jakewharton.threetenabp:threetenabp:1.3.1")

    // List adapters
    implementation("com.hannesdorfmann:adapterdelegates4-kotlin-dsl:4.3.0")
    implementation("com.hannesdorfmann:adapterdelegates4-kotlin-dsl-layoutcontainer:4.3.0")

    // Networking
    // implementation("com.squareup.moshi:moshi-kotlin:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:1.2.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.2.1")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:0.8.0")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.0")

    // Firebase
    // Import the Firebase BoM
    implementation(platform("com.google.firebase:firebase-bom:26.1.0"))
    implementation("com.google.firebase:firebase-analytics-ktx")
    implementation("com.google.firebase:firebase-crashlytics-ktx")
    implementation("com.google.firebase:firebase-perf-ktx")
    implementation("com.google.firebase:firebase-messaging-ktx")

    // Maps
    implementation("com.google.android.gms:play-services-maps:17.0.1")
    implementation ("com.google.android.gms:play-services-location:21.0.1")
    // Permissions
    implementation("com.github.florent37:RuntimePermission:1.1.2")

    // Image viewer
    implementation("com.github.stfalcon-studio:StfalconImageViewer:1.0.1")
    implementation("io.coil-kt:coil:2.2.2")

    // Image Picker
    implementation("com.github.Drjacky:ImagePicker:2.3.20")
    implementation ("com.github.dhaval2404:imagepicker:2.1")

}

apply {
    plugin("com.google.gms.google-services")
    plugin("com.google.firebase.crashlytics")
    plugin("com.google.firebase.firebase-perf")
}

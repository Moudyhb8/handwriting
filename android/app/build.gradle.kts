import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

val ocrEnabled = providers.gradleProperty("HW_OCR").orNull == "true"
val authEnabled = providers.gradleProperty("HW_AUTH").orNull == "true"
val authUrl = if (authEnabled) providers.gradleProperty("SUPABASE_URL").orNull.orEmpty().trimEnd('/') else ""
val publicKey = if (authEnabled) providers.gradleProperty("SUPABASE_ANON_KEY").orNull.orEmpty() else ""
require(authUrl.isEmpty() || authUrl.matches(Regex("https://[a-zA-Z0-9.-]+(:[0-9]{1,5})?"))) {
    "SUPABASE_URL must be an HTTPS origin"
}
val anonJwt = publicKey.matches(Regex("[A-Za-z0-9_-]+[.][A-Za-z0-9_-]+[.][A-Za-z0-9_-]+")) && runCatching {
    val claims = String(Base64.getUrlDecoder().decode(publicKey.split('.')[1]))
    (groovy.json.JsonSlurper().parseText(claims) as Map<*, *>)["role"] == "anon"
}.getOrDefault(false)
require(publicKey.isEmpty() || publicKey.matches(Regex("sb_publishable_[a-zA-Z0-9_-]+")) || anonJwt) {
    "Only a public Supabase publishable or anon key can be packaged"
}

android {
    namespace = "com.handscript.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.handscript.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "SUPABASE_URL", "\"$authUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$publicKey\"")
        buildConfigField("String", "REVENUECAT_API_KEY", "\"${project.findProperty("REVENUECAT_API_KEY") ?: ""}\"")
        buildConfigField("boolean", "USE_MOCK_AI", "true")

        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
    }

    sourceSets["main"].java.srcDir(if (ocrEnabled) "src/ocr/java" else "src/noOcr/java")
    if (ocrEnabled) sourceSets["androidTest"].java.srcDir("src/ocrTest/java")
    if (authEnabled) sourceSets["release"].manifest.srcFile("src/network/AndroidManifest.xml")

    buildTypes {
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("boolean", "USE_MOCK_AI", "true")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("boolean", "USE_MOCK_AI", "true")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets["androidTest"].assets.srcDir("schemas/com.handscript.app.data.local.HandScriptDatabase")

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    if (ocrEnabled) implementation("com.google.mlkit:text-recognition:16.0.1")
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.navigation:navigation-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.foundation:foundation")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    implementation("com.google.dagger:hilt-android:2.55")
    ksp("com.google.dagger:hilt-compiler:2.55")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("androidx.datastore:datastore-preferences:1.1.2")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")

    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")

    implementation("com.android.billingclient:billing-ktx:7.1.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.13.16")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("com.google.truth:truth:1.4.4")
    testImplementation("org.robolectric:robolectric:4.14.1")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.8.0-alpha04")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}

import com.android.build.api.variant.BuildConfigField
import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.dagger.hilt.android")
    id("com.google.devtools.ksp")
}

val lunaEnabled = providers.gradleProperty("HW_LUNA").orNull == "true"
val ocrEnabled = lunaEnabled || providers.gradleProperty("HW_OCR").orNull == "true"
// A build without an account service remains locked. Never enable a guest fallback.
val authEnabled = lunaEnabled || providers.gradleProperty("HW_AUTH").orNull != "false"
val googleSdk = authEnabled && providers.gradleProperty("HW_GOOGLE").orNull == "true"
val googleWebClientId = if (googleSdk) providers.gradleProperty("HW_GOOGLE_WEB_CLIENT_ID").orNull.orEmpty() else ""
require(googleWebClientId.isEmpty() || googleWebClientId.matches(
    Regex("[0-9]+-[a-zA-Z0-9_-]+[.]apps[.]googleusercontent[.]com")
)) { "Use the public Google OAuth web client ID" }
val authUrl = if (authEnabled) providers.gradleProperty("SUPABASE_URL").orNull.orEmpty().trimEnd('/') else ""
val publicKey = if (authEnabled) providers.gradleProperty("SUPABASE_PUBLISHABLE_KEY")
    .orElse(providers.gradleProperty("SUPABASE_ANON_KEY")).orNull.orEmpty() else ""
require(authUrl.isEmpty() == publicKey.isEmpty()) {
    "Set both SUPABASE_URL and a public Supabase key when configuring accounts"
}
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

// Opt in only for the locally signed update of the existing phone installation.
// Keep its outputs separate from both the lab and the unsigned store build.
val phoneVersion = providers.gradleProperty("HW_PHONE_UPDATE").orNull
val phoneUpdate = phoneVersion == "true" || phoneVersion == "18"
val phoneCode = if (phoneVersion == "18") 18 else 17
val storeId = "com.handscript.app"
if (phoneUpdate) {
    require(lunaEnabled && authEnabled && authUrl.matches(Regex("https://[a-z0-9-]+[.]supabase[.]co"))) {
        "The phone update needs the configured account service and HW_LUNA=true"
    }
    layout.buildDirectory.set(file("build/phone$phoneCode"))
}

android {
    namespace = "com.handscript.app"
    compileSdk = 36

    defaultConfig {
        applicationId = if (phoneUpdate) "$storeId.ui11" else storeId
        minSdk = 26
        targetSdk = 36
        versionCode = if (phoneUpdate) phoneCode else 6
        versionName = if (phoneUpdate) (if (phoneCode == 18) "1.0.4" else "1.0.3") else "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("boolean", "HW_AUTH", authEnabled.toString())
        buildConfigField("boolean","HW_LUNA",lunaEnabled.toString())
        buildConfigField("String", "SUPABASE_URL", "\"$authUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$publicKey\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
        buildConfigField("String", "REVENUECAT_API_KEY", "\"\"")
        buildConfigField("boolean", "USE_MOCK_AI", "false")

        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
    }

    sourceSets["debug"].java.srcDir("src/mock/java")
    sourceSets.maybeCreate("testRelease").java.srcDir("src/mock/java")
    sourceSets["main"].java.srcDir(if (ocrEnabled) "src/ocr/java" else "src/noOcr/java")
    sourceSets["main"].java.srcDir(if (googleSdk) "src/google/java" else "src/noGoogle/java")
    if (googleSdk) {
        sourceSets["main"].res.srcDir("src/google/res")
        sourceSets["main"].assets.srcDir("src/google/assets")
        sourceSets["test"].java.srcDir("src/googleTest/java")
    }
    if (ocrEnabled) sourceSets["androidTest"].java.srcDir("src/ocrTest/java")
    if (authEnabled) {
        sourceSets["release"].manifest.srcFile("src/network/AndroidManifest.xml")
        sourceSets["debug"].manifest.srcFile("src/network/AndroidManifest.xml")
    } else {
        // The bundled worksheet recognizer and solver need no network, even in a debug APK.
        sourceSets["debug"].manifest.srcFile("src/release/AndroidManifest.xml")
    }

    // Keep both sets of Android and Compose strings on the device when switching offline.
    bundle { language { enableSplit = false } }
    androidResources { localeFilters += listOf("de", "en") }

    buildTypes {
        debug {
            isDebuggable = true
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            buildConfigField("boolean", "USE_MOCK_AI", "true")
        }
        release {
            if (phoneUpdate) signingConfig = signingConfigs.getByName("debug")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("boolean", "USE_MOCK_AI", "false")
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

androidComponents {
    if (phoneUpdate) beforeVariants(selector().withBuildType("debug")) { it.enable = false }
    onVariants { variant ->
        // The account service knows the release redirects even for the older phone ID.
        // Debug and lab variants keep their own isolated redirect schemes.
        val scheme = variant.applicationId.map { id -> (if (phoneUpdate) storeId else id) + ".auth" }
        variant.manifestPlaceholders.put("authScheme", scheme)
        variant.buildConfigFields.put("AUTH_SCHEME", scheme.map { BuildConfigField("String", "\"$it\"", null) })
    }
}

dependencies {
    if (googleSdk) {
        implementation("androidx.credentials:credentials:1.6.0")
        implementation("androidx.credentials:credentials-play-services-auth:1.6.0")
        // 1.2.1 has Kotlin 2.4 metadata, beyond this project's Kotlin 2.1 compiler.
        implementation("com.google.android.libraries.identity.googleid:googleid:1.2.0")
    }
    if (ocrEnabled) implementation("com.google.mlkit:text-recognition:16.0.1")
    val composeBom = platform("androidx.compose:compose-bom:2025.02.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("com.tom-roush:pdfbox-android:2.0.27.0")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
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

    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("com.android.billingclient:billing:9.2.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("io.mockk:mockk:1.13.16")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("com.google.truth:truth:1.4.4")
    testImplementation("org.robolectric:robolectric:4.14.1")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.8.0-alpha04")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}

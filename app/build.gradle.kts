import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
}

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun buildConfigString(value: String): String =
    "\"${value.replace("\\", "\\\\").replace("\"", "\\\"")}\""

val geminiApiKey = localProperties.getProperty("GEMINI_API_KEY", "")
val geminiModel = localProperties.getProperty("GEMINI_MODEL", "gemini-3-flash-preview,gemini-flash-lite-latest,gemini-3.5-flash-lite")

val groqApiKey = localProperties.getProperty("GROQ_API_KEY", "")
val groqModel = localProperties.getProperty("GROQ_MODEL", "openai/gpt-oss-120b,openai/gpt-oss-20b")

android {
    namespace = "app.project.monetra"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "app.project.monetra"
        minSdk = 24
        targetSdk = 37
        versionCode = 3
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "GEMINI_API_KEY", buildConfigString(geminiApiKey))
        buildConfigField("String", "GEMINI_MODEL", buildConfigString(geminiModel))
        buildConfigField("String", "GROQ_API_KEY", buildConfigString(groqApiKey))
        buildConfigField("String", "GROQ_MODEL", buildConfigString(groqModel))
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    implementation("androidx.biometric:biometric:1.1.0")
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.gson)
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}
val vc = (project.findProperty("vc") as String?)?.toInt() ?: 1
val repo = (project.findProperty("ghRepo") as String?) ?: ""
android {
    namespace = "app.acqua"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.acqua"
        minSdk = 26
        targetSdk = 34
        versionCode = vc
        versionName = "1.0.$vc"
        buildConfigField("String", "GH_REPO", "\"$repo\"")
    }
    sourceSets.getByName("main").java.srcDir(rootProject.file("design-system/compose"))
    buildFeatures { compose = true; buildConfig = true }
    val ksPath = System.getenv("KS_FILE") ?: if (file("release.jks").isFile) "release.jks" else "acqua-fixed.jks"
    val ksPass = System.getenv("KS_PASS") ?: System.getenv("KEYSTORE_PASSWORD")
    val keyPass = System.getenv("KEY_PASS") ?: System.getenv("KEY_PASSWORD")
    val hasSigning = file(ksPath).isFile && !ksPass.isNullOrBlank() && !keyPass.isNullOrBlank()
    signingConfigs {
        if (hasSigning) create("rel") {
            storeFile = file(ksPath)
            storePassword = ksPass
            keyAlias = System.getenv("KEY_ALIAS") ?: "acqua"
            keyPassword = keyPass
        }
    }
    buildTypes { release {
        if (hasSigning) signingConfig = signingConfigs.getByName("rel")
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}
dependencies {
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.17.1")
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
}

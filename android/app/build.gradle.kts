import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins { alias(libs.plugins.android.application); alias(libs.plugins.kotlin.compose) }
// AGP 9 has built-in Kotlin support: the org.jetbrains.kotlin.android plugin must NOT be applied.
// The stable build uses the dedicated production key. Without it, Gradle emits
// an unsigned artifact for offline signing, never one signed with the debug key.
val releaseKeystore: String? = System.getenv("MATERIALMUSIC_TEST_KEYSTORE")

android {
    namespace = "com.tokimusic.app"
    compileSdk = 37 // Compose 1.12 / core-ktx 1.19 dependencies require compiling against API 37+
    defaultConfig {
        applicationId = "com.ichiyotsu.materialmusic.test"
        // TokiUI Android target is Android 16+ (minSdk 36), same as TokiStudio.
        minSdk = 36
        targetSdk = 36
        // Independent Android identity for the new Test signing lineage.
        versionCode = 2
        versionName = "Test.2"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // 本轮（0124）第 18 项：Google 登录用的 Web OAuth 客户端 ID，
        // 唯一配置点——gradle 属性 MATERIALMUSIC_GOOGLE_WEB_CLIENT_ID 或
        // 同名环境变量；未配置时为空串，「Toki 账号」页显示未配置态。
        val googleWebClientId: String =
            (project.findProperty("MATERIALMUSIC_GOOGLE_WEB_CLIENT_ID") as String?)
                ?: System.getenv("MATERIALMUSIC_GOOGLE_WEB_CLIENT_ID") ?: ""
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"$googleWebClientId\"")
    }
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = System.getenv("MATERIALMUSIC_TEST_STORE_PASSWORD")
                keyAlias = System.getenv("MATERIALMUSIC_TEST_KEY_ALIAS") ?: "materialmusic-test"
                keyPassword = System.getenv("MATERIALMUSIC_TEST_STORE_PASSWORD")
            }
        }
    }
    buildTypes { debug { applicationIdSuffix = ".preview"; versionNameSuffix = "-preview" }; release { isMinifyEnabled = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro"); signingConfig = signingConfigs.findByName("release") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildFeatures { compose = true; buildConfig = true }
    sourceSets.named("main") {
        // Official TokiUI parser + token JSON, snapshotted under android/tokiui
        // because this public repo cannot see the private TokiUI checkout in CI.
        kotlin.directories.add(rootProject.file("../shared/player/src/main/kotlin").absolutePath)
    }
}
kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.compose.ui); implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation); implementation(libs.androidx.compose.animation); implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.material.color.utilities)
    implementation(libs.haze); implementation(libs.haze.blur)
    implementation(libs.coil.compose); implementation(libs.okhttp); implementation(libs.zxing.core)
    // 0.1.20 第 7 项：SAF 目录遍历（DocumentFile）——显式声明，不靠传递依赖。
    implementation(libs.androidx.documentfile)
    // 本轮（0124）第 18 项：Credential Manager + Google ID 登录 +
    // Identity 授权（Drive appdata scope）。
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.play.services.auth)
    implementation(libs.media3.exoplayer); implementation(libs.media3.session)
    implementation(libs.media3.datasource.okhttp); implementation(libs.androidx.javascriptengine)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    testImplementation(libs.okhttp.mockwebserver)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

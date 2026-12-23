import java.util.Properties
import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}

// Файлы релиза остаются вне проекта. В debug идут только обычные TG_API_* из local.properties.
fun releaseProperties(name: String): Properties? = localProps.getProperty(name)
    ?.takeIf { it.isNotBlank() }
    ?.let { path -> Properties().apply { rootProject.file(path).inputStream().use { load(it) } } }

val telegramRelease = releaseProperties("RELEASE_TG_PROPERTIES")
val signingRelease = releaseProperties("RELEASE_SIGNING_PROPERTIES")
val slimChatDistribution = localProps.getProperty("SLIMCHAT_DISTRIBUTION").toBoolean()
val releaseTelegramId = (telegramRelease ?: localProps).getProperty("TG_API_ID")?.toIntOrNull() ?: 0
val releaseTelegramHash = (telegramRelease ?: localProps).getProperty("TG_API_HASH").orEmpty()
val telegramConfigured = releaseTelegramId > 0 && releaseTelegramHash.matches(Regex("[a-fA-F0-9]{32}"))

// Пока ключей Telegram нет, можно проверять манифест и подпись, а также собирать debug.
if (slimChatDistribution || signingRelease != null || telegramRelease != null) {
    val verifyReleaseKeys by tasks.registering {
        val hasTelegramKeys = telegramConfigured
        val hasSigningKey = !slimChatDistribution || signingRelease != null
        doLast {
            check(hasSigningKey) { "Не указана подпись для сборки Yougram" }
            check(hasTelegramKeys) { "Для релизной сборки нужны корректные TG_API_ID и TG_API_HASH" }
        }
    }
    tasks.matching { it.name == "generateReleaseBuildConfig" }.configureEach {
        dependsOn(verifyReleaseKeys)
    }
}

androidComponents {
    onVariants { variant ->
        // Правим байткод tdl-coroutines (см. buildSrc/TdJsonPatchFactory.kt и TdJsonFix.kt).
        variant.instrumentation.transformClassesWith(TdJsonPatchFactory::class.java, InstrumentationScope.ALL) { }
        variant.instrumentation.setAsmFramesComputationMode(FramesComputationMode.COPY_FRAMES)
    }
}

android {
    namespace = "app.yougram"
    compileSdk = 37

    defaultConfig {
        applicationId = "app.yougram"
        minSdk = 29
        targetSdk = 36

        // Версия без суффиксов: обновления сравниваются по versionCode (см. update.json в релизе).
        val appVersion = "1.6.0"
        versionCode = 50
        versionName = appVersion

        buildConfigField(
            "int",
            "TG_API_ID",
            localProps.getProperty("TG_API_ID") ?: "0"
        )

        buildConfigField(
            "String",
            "TG_API_HASH",
            "\"${localProps.getProperty("TG_API_HASH") ?: ""}\""
        )

        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        // Шаблон чата локальной ИИ-модели: gemma | chatml (должен совпадать с файлом модели).
        // Меняется в local.properties без правки кода; по умолчанию gemma.
        val aiTemplate = (localProps.getProperty("AI_MODEL_TEMPLATE") ?: "gemma").trim().lowercase()
        require(aiTemplate == "gemma" || aiTemplate == "chatml") {
            "AI_MODEL_TEMPLATE в local.properties: допустимо gemma или chatml, получено '$aiTemplate'"
        }
        buildConfigField("String", "AI_MODEL_TEMPLATE", "\"$aiTemplate\"")

        // Прямая ссылка на файл модели (.task) на нашем хостинге и его точный размер в байтах (проверка целостности).
        fun prop(name: String): String? = localProps.getProperty(name)
        buildConfigField("String", "AI_URL_QWEN", "\"${prop("AI_URL_QWEN") ?: prop("AI_MODEL_URL") ?: ""}\"")
        buildConfigField("long", "AI_SIZE_QWEN", "${prop("AI_SIZE_QWEN") ?: prop("AI_MODEL_SIZE") ?: "0"}L")
        buildConfigField("String", "AI_URL_GEMMA", "\"${prop("AI_URL_GEMMA") ?: ""}\"")
        buildConfigField("long", "AI_SIZE_GEMMA", "${prop("AI_SIZE_GEMMA") ?: "0"}L")
        buildConfigField("String", "AI_URL_DEEPSEEK", "\"${prop("AI_URL_DEEPSEEK") ?: ""}\"")
        buildConfigField("long", "AI_SIZE_DEEPSEEK", "${prop("AI_SIZE_DEEPSEEK") ?: "0"}L")

        buildConfigField(
            "String",
            "GOOGLE_FONTS_API_KEY",
            "\"${localProps.getProperty("GOOGLE_FONTS_API_KEY") ?: ""}\""
        )
    }

    signingConfigs {
        signingRelease?.let { props ->
            create("release") {
                val keystore = rootProject.file(props.getProperty("KS_FILE")).canonicalFile
                require(keystore.isFile) { "Не найден файл ключа, указанный в KS_FILE" }

                storeFile = keystore
                storePassword = props.getProperty("KS_PASS")
                keyAlias = props.getProperty("KS_ALIAS", "yougram")
                keyPassword = props.getProperty("KEY_PASS", storePassword)
            }
        }
    }

    buildTypes {
        debug {
            if (slimChatDistribution) applicationIdSuffix = ".debug"
        }
        release {
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            if (telegramRelease != null && telegramConfigured) {
                buildConfigField("int", "TG_API_ID", releaseTelegramId.toString())
                buildConfigField("String", "TG_API_HASH", "\"$releaseTelegramHash\"")
            }

            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(
            org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        )
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")

    // Нативный код (плагины, tgcalls/libyougram_voip) вынесен в модуль :cpp
    implementation(project(":plugin-host"))
    implementation(project(":voip"))
    implementation(project(":navbar"))
    implementation(project(":ota"))
    implementation("androidx.work:work-runtime-ktx:2.10.0")

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)

    // Compose BOM 2025.09.00 (Compose 1.9.x), версия задаётся в libs.versions.toml
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation("androidx.compose.ui:ui-text-google-fonts")

    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.common)
    // Плеер раздела «Музыка»: MP3, AAC/M4A, FLAC, OGG/OPUS, WAV, MKA и др.
    implementation(libs.androidx.media3.exoplayer)
    // Виджеты рабочего стола
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.zxing.core)

    implementation(libs.tdl.coroutines)
    implementation(kotlin("reflect")) // plugin/TdBridge.kt: вызов любых методов TDLib по имени

    implementation("com.airbnb.android:lottie-compose:6.6.7")

    implementation("androidx.graphics:graphics-shapes:1.1.0")

    // Локальная ИИ-модель (.task). Только для запуска на устройстве.
    implementation("com.google.mediapipe:tasks-genai:0.10.24")
}
// Видео-рендерер из Telegram (org.webrtc.TextureViewRenderer) тянет их UI-классы LiteMode и VoIPService.
// Видеозвонков в Yougram нет, поэтому файл не компилируем; сам исходник остаётся на месте и переживает повторное копирование.
tasks.withType<JavaCompile>().configureEach {
    exclude("org/webrtc/TextureViewRenderer.java")
}

# :ota — клиент OTA-обновлений Yougram

Gradle-модуль (`app.yougram.ota`) без UI и без зависимостей от остального приложения: сеть, проверка APK, установка и состояние обновления.
Источник обновлений — GitHub Releases (`julfy-0/Yougram`, теги `v1.4.4-r` / `v1.4.4-b1`), публикация — `tools/ota-publish.mjs`.

| Файл | Роль |
|---|---|
| `OtaConfig.kt` | настройки, которые передаёт приложение: репозиторий GitHub, версия, канал по умолчанию, перевод строк |
| `UpdateModels.kt` | `UpdateInfo`, `UpdateChannel`, `UpdateState` |
| `OtaClient.kt` | список релизов GitHub, `Update-<тег>.json`, скачивание APK с докачкой (Range), загрузка баннера |
| `ApkVerifier.kt` | размер, sha256, имя пакета, версия, подпись |
| `ApkInstaller.kt` | запуск системного установщика через FileProvider |
| `AppUpdater.kt` | публичный API: `state`, `channel`, `check()`, `download()`, `install()`, `postpone()`, `loadBanner()` |

## Подключение

```kotlin
// settings.gradle.kts
include(":ota")

// app/build.gradle.kts
implementation(project(":ota"))
```

```kotlin
val updater = AppUpdater(
    context = applicationContext,
    scope = processScope,
    config = OtaConfig(
        githubRepo = "julfy-0/Yougram",
        versionCode = BuildConfig.VERSION_CODE,
        versionName = BuildConfig.VERSION_NAME,
        isReleaseBuild = BuildConfig.RELEASE_TYPE == "release",
        translate = { tr(it) },
    ),
)
```

В приложении конфиг собирает `feature/update/OtaSetup.kt` (`yougramOtaConfig()`).

## Что остаётся на стороне приложения

- `REQUEST_INSTALL_PACKAGES` и `FileProvider` (`${applicationId}.files`, путь `cache-path`) в `AndroidManifest.xml`;
- UI: `UpdateScreen`, `UpdateAvailableDialog`, баннер.

## Как выпустить обновление

1. В `app/build.gradle.kts` поднять `appVersion` (`1.4.5-r` / бета `1.4.5-b1`) и `versionCode`, собрать release тем же ключом.
2. GitHub → Releases → *Draft a new release*: тег `v1.4.5-r` (бета — `v1.4.5-b1` и галка pre-release), приложить APK, в описание — список изменений → *Publish*.
3. Клиенты увидят релиз при входе в приложение, а пока жив процесс — в течение ~минуты (`UpdatePoller`, условные запросы по ETag); без процесса — через `UpdateCheckWorker` (раз в 15 минут). В обоих случаях приходит уведомление «Доступно обновление».

`Update-<тег>.json` и `tools/ota-publish.mjs` теперь необязательны: нужны только для rollout, баннера, ZIP-упаковки и точного `versionCode` до скачивания.

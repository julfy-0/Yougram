# Yougram

Современный клиент Telegram для Android на **Kotlin / Jetpack Compose (Material 3 Expressive)**, работающий поверх **TDLib** через библиотеку [`dev.g000sha256:tdl-coroutines:13.0.0`](https://github.com/g000sha256/tdl-coroutines).

- **Версия:** `1.6.0` (`versionCode = 50`)
- **SDK:** `minSdk = 29` (Android 10), `targetSdk = 36`, `compileSdk = 37`, ABI: `arm64-v8a` (для `:plugin-host` и `:voip` также `armeabi-v7a`)
- **Стек:** Kotlin `2.3.21`, AGP `9.1.1`, Compose BOM `2026.09.00`, Material 3 `1.5.0-beta01`, Media3 `1.8.0`, CameraX `1.4.1`, Glance `1.1.1`, MediaPipe GenAI `0.10.24`, Lottie `6.6.7`, ZXing `3.5.3`
- **Кодовая база:** **535** Kotlin-файлов (`483` в `:app`, `7` в `:navbar`, `9` в `:ota`, `34` теста в `:app`, `1` тест в `:ota`, `1` в `buildSrc`), **3** нативных файла C/C++ в `:plugin-host`, **10** Java-обёрток VoIP (`org.telegram.*`), **173** файла WebRTC (`org.webrtc.*`), **14** локализаций (`assets/i18n/`).

---

## Главное: сколько методов TDLib используется

Данные получены полным анализом **всех исходников проекта** и подтверждены **точным совпадением (0 расхождений)** со скомпилированным release-байткодом (`3 777` `.class`-файлов) против API `dev.g000sha256.tdl.TdlClient` (`tdl-coroutines:13.0.0`):

| Метрика TDLib (`TdlClient`) | Используется | Всего в `tdl-coroutines 13.0.0` | Доля |
|---|---:|---:|---:|
| **Прямо вызываемые suspend-методы** | **276** | 1 001 | **27.6%** |
| **Доп. методы только в `TdBridge` (для плагинов)** | **+5** | — | — |
| **Всего достижимых уникальных методов** | **281** | 1 001 | **28.1%** |
| **Потоки обновлений (`*Updates` Flow)** | **34** | 183 | **18.6%** |
| **Классов верхнего уровня, работающих с `TdlClient`** | **33** | — | — |

> В `plugin/TdBridge.kt` через `kotlin-reflect` (`call("td_call", ...)`) плагинам открыты **18** read-only методов: **13** из них уже входят в число 276 прямых вызовов, а **5** (`getChatMember`, `getEmojiCategories`, `getMarkdownText`, `getMessages`, `parseMarkdown`) доступны только через этот мост. Все остальные методы в `TdBridge` помечены как `BLOCKED`.
>
> **Патч байткода:** `buildSrc/src/main/kotlin/TdJsonPatchFactory.kt` + `core/telegram/TdJsonFix.kt` оборачивают `JsonClient.receive(double)` в `tdl-coroutines`, подставляя пустой объект `background` для `gift`, чтобы библиотека не падала на подарках без фона.

### Распределение 276 прямых методов по категориям

| Категория | Кол-во | Основные методы |
|---|---:|---|
| Чаты, списки, поиск и ссылки | 55 | `loadChats`, `getChats`, `getChat`, `searchMessages`, `searchPublicChat`, `getInternalLinkType`, `checkChatInviteLink`, `getChatMessageCalendar`, `createNewSecretChat`, `getWebPageInstantView` |
| Сообщения, реакции, эффекты и опросы | 34 | `sendMessage`, `sendMessageAlbum`, `editMessageText`, `editMessageLiveLocation`, `deleteMessages`, `forwardMessages`, `getMessageReadDate`, `getMessageViewers`, `addMessageReaction`, `addPendingPaidMessageReaction`, `getMessageEffect`, `translateMessageText`, `getInlineQueryResults`, `sendInlineQueryResultMessage` |
| Управление группами, каналами, бустами и статистикой | 31 | `setChatTitle`, `setChatPermissions`, `setChatDiscussionGroup`, `checkChatUsername`, `getChatEventLog`, `getChatStatistics`, `getMessageStatistics`, `getStoryStatistics`, `getStatisticalGraph`, `getChatBoostStatus`, `getChatBoosts`, `boostChat`, `launchPrepaidGiveaway`, `getGiveawayInfo` |
| Профиль, пользователи, статусы, приватность и подарки | 27 | `getMe`, `getUser`, `getUserFullInfo`, `setName`, `setUsername`, `setBio`, `setBirthdate`, `setEmojiStatus`, `setAccentColor`, `setProfileAccentColor`, `getUserPrivacySettingRules`, `getAvailableGifts`, `getReceivedGifts`, `sendGift` |
| Инициализация, сессия, сеть, прокси и опции | 25 | `setTdlibParameters`, `setDatabaseEncryptionKey`, `setNetworkType`, `setLogStream`, `addProxy`, `getProxies`, `getNetworkStatistics`, `resetNetworkStatistics`, `getStorageStatistics`, `optimizeStorage`, `getActiveSessions`, `getConnectedWebsites`, `logOut`, `close` |
| Звонки 1:1 и групповые голосовые/видеочаты | 25 | `createCall`, `acceptCall`, `discardCall`, `sendCallSignalingData`, `createVideoChat`, `joinVideoChat`, `getGroupCall`, `loadGroupCallParticipants`, `toggleGroupCallParticipantIsMuted`, `setGroupCallParticipantVolumeLevel`, `startGroupCallScreenSharing`, `getGroupCallStreams`, `getVideoChatRtmpUrl` |
| Авторизация и вход | 15 | `setAuthenticationPhoneNumber`, `checkAuthenticationCode`, `checkAuthenticationPassword`, `requestQrCodeAuthentication`, `confirmQrCodeAuthentication`, `registerUser`, `getPasswordState`, `setPassword`, `sendPhoneNumberCode`, `checkPhoneNumberCode` |
| Стикеры, эмодзи и GIF | 14 | `getInstalledStickerSets`, `getArchivedStickerSets`, `getTrendingStickerSets`, `getStickerSet`, `changeStickerSet`, `reorderInstalledStickerSets`, `getFavoriteStickers`, `getRecentStickers`, `getCustomEmojiStickers`, `getSavedAnimations` |
| Папки чатов | 11 | `getChatFolder`, `createChatFolder`, `editChatFolder`, `deleteChatFolder`, `reorderChatFolders`, `addChatToList`, `createChatFolderInviteLink`, `editChatFolderInviteLink`, `deleteChatFolderInviteLink` |
| Истории (Stories) | 10 | `loadActiveStories`, `getChatActiveStories`, `getStory`, `openStory`, `closeStory`, `canPostStory`, `postStory`, `deleteStory`, `getStoryInteractions`, `setStoryReaction` |
| Избранное (Saved Messages) и темы форума | 9 | `loadSavedMessagesTopics`, `getSavedMessagesTopicHistory`, `searchSavedMessages`, `getSavedMessagesTags`, `setSavedMessagesTagLabel`, `toggleSavedMessagesTopicIsPinned`, `getForumTopics`, `getForumTopic`, `getForumTopicHistory` |
| Telegram Passport | 8 | `getAllPassportElements`, `setPassportElement`, `deletePassportElement`, `getPassportAuthorizationForm`, `getPassportAuthorizationFormAvailableElements`, `sendPassportAuthorizationForm`, `sendEmailAddressVerificationCode`, `checkEmailAddressVerificationCode` |
| Файлы и обои | 6 | `getFile`, `downloadFile`, `cancelDownloadFile`, `getInstalledBackgrounds`, `setDefaultBackground`, `deleteDefaultBackground` |
| Mini Apps (Web Apps) | 6 | `getMainWebApp`, `openWebApp`, `closeWebApp`, `getWebAppLinkUrl`, `sendWebAppCustomRequest`, `sendWebAppData` |
| **Итого** | **276** | |

### Топ классов по числу вызываемых методов TDLib

| Класс | Методов | Потоков обновлений |
|---|---:|---:|
| `feature/chat/data/ChatRepository` | 129 | 20 |
| `feature/account/data/AccountRepository` | 40 | — |
| `feature/groupadmin/data/GroupAdminRepository` | 26 | — |
| `feature/stories/data/StoriesRepository` | 17 | 3 |
| `feature/chat/data/TelegramActions` | 15 | — |
| `feature/calls/data/GroupCallRepository` | 13 | 1 |
| `feature/calls/data/GroupCallEngine` | 13 | 1 |
| `feature/settings/general/PassportApi` | 12 | — |
| `core/telegram/TelegramClient` | 11 | 3 |
| `feature/auth/data/AuthRepository` | 9 | — |
| `plugin/PluginApi` | 9 | — |
| Остальные 22 класса | 1–5 каждый | 0–2 каждый |

> `core/telegram/AccentColorsStore` не вызывает suspend-методов напрямую, но подписан на 2 потока обновлений (`accentColorsUpdates`, `profileAccentColorsUpdates`).

<details>
<summary><b>Полный алфавитный список всех 276 прямых методов TDLib</b></summary>

`acceptCall`, `addChatToList`, `addFavoriteSticker`, `addMessageReaction`, `addPendingPaidMessageReaction`, `addProxy`, `allowBotToSendMessages`, `boostChat`, `canPostStory`, `canSendGift`, `cancelDownloadFile`, `changeStickerSet`, `checkAuthenticationCode`, `checkAuthenticationEmailCode`, `checkAuthenticationPassword`, `checkChatInviteLink`, `checkChatUsername`, `checkEmailAddressVerificationCode`, `checkLoginEmailAddressCode`, `checkPhoneNumberCode`, `clearImportedContacts`, `close`, `closeChat`, `closeSecretChat`, `closeStory`, `closeWebApp`, `commitPendingPaidMessageReactions`, `confirmQrCodeAuthentication`, `createCall`, `createChatFolder`, `createChatFolderInviteLink`, `createChatInviteLink`, `createNewBasicGroupChat`, `createNewSecretChat`, `createNewSupergroupChat`, `createPrivateChat`, `createVideoChat`, `deleteChat`, `deleteChatFolder`, `deleteChatFolderInviteLink`, `deleteChatHistory`, `deleteChatMessagesByDate`, `deleteDefaultBackground`, `deleteMessages`, `deletePassportElement`, `deleteProfilePhoto`, `deleteRevokedChatInviteLink`, `deleteSavedCredentials`, `deleteSavedOrderInfo`, `deleteStory`, `disableProxy`, `discardCall`, `disconnectAllWebsites`, `disconnectWebsite`, `downloadFile`, `editChatFolder`, `editChatFolderInviteLink`, `editMessageLiveLocation`, `editMessageSchedulingState`, `editMessageText`, `endGroupCall`, `endGroupCallScreenSharing`, `forwardMessages`, `getAccountTtl`, `getActiveSessions`, `getAllPassportElements`, `getArchivedStickerSets`, `getAuthorizationState`, `getAvailableChatBoostSlots`, `getAvailableGifts`, `getBasicGroup`, `getBasicGroupFullInfo`, `getBlockedMessageSenders`, `getCallbackQueryAnswer`, `getChat`, `getChatActiveStories`, `getChatBoostFeatures`, `getChatBoostStatus`, `getChatBoosts`, `getChatEventLog`, `getChatFolder`, `getChatFolderInviteLinks`, `getChatHistory`, `getChatInviteLinks`, `getChatJoinRequests`, `getChatMessageByDate`, `getChatMessageCalendar`, `getChatNotificationSettingsExceptions`, `getChatScheduledMessages`, `getChatStatistics`, `getChats`, `getChatsForChatFolderInviteLink`, `getConnectedWebsites`, `getContacts`, `getCreatedPublicChats`, `getCustomEmojiStickers`, `getDefaultEmojiStatuses`, `getDefaultMessageAutoDeleteTime`, `getFavoriteStickers`, `getFile`, `getForumTopic`, `getForumTopicHistory`, `getForumTopics`, `getGiveawayInfo`, `getGroupCall`, `getGroupCallStreamSegment`, `getGroupCallStreams`, `getGroupsInCommon`, `getInlineQueryResults`, `getInstalledBackgrounds`, `getInstalledStickerSets`, `getInternalLinkType`, `getLoginPasskeys`, `getMainWebApp`, `getMe`, `getMessage`, `getMessageAddedReactions`, `getMessageAvailableReactions`, `getMessageEffect`, `getMessageLink`, `getMessageLinkInfo`, `getMessageProperties`, `getMessageReadDate`, `getMessageStatistics`, `getMessageThread`, `getMessageThreadHistory`, `getMessageViewers`, `getNetworkStatistics`, `getOption`, `getPassportAuthorizationForm`, `getPassportAuthorizationFormAvailableElements`, `getPasswordState`, `getProxies`, `getReceivedGifts`, `getRecentStickers`, `getSavedAnimations`, `getSavedMessagesTags`, `getSavedMessagesTopicHistory`, `getSecretChat`, `getStatisticalGraph`, `getStickerSet`, `getStickers`, `getStorageStatistics`, `getStorageStatisticsFast`, `getStory`, `getStoryInteractions`, `getStoryStatistics`, `getSuitableDiscussionChats`, `getSuitablePersonalChats`, `getSupergroup`, `getSupergroupFullInfo`, `getSupportUser`, `getTextEntities`, `getTopChats`, `getTrendingStickerSets`, `getUser`, `getUserFullInfo`, `getUserPrivacySettingRules`, `getUserProfileAudios`, `getUserProfilePhotos`, `getVideoChatAvailableParticipants`, `getVideoChatRtmpUrl`, `getWebAppLinkUrl`, `getWebPageInstantView`, `joinChat`, `joinChatByInviteLink`, `joinVideoChat`, `launchPrepaidGiveaway`, `leaveChat`, `leaveGroupCall`, `loadActiveStories`, `loadChats`, `loadGroupCallParticipants`, `loadSavedMessagesTopics`, `logOut`, `openChat`, `openStory`, `openWebApp`, `optimizeStorage`, `parseTextEntities`, `pinChatMessage`, `postStory`, `processChatJoinRequest`, `readAllChatReactions`, `registerUser`, `removeFavoriteSticker`, `removeMessageReaction`, `removeNotificationGroup`, `removeProxy`, `removeRecentHashtag`, `removeRecentSticker`, `reorderChatFolders`, `reorderInstalledStickerSets`, `replacePrimaryChatInviteLink`, `replaceVideoChatRtmpUrl`, `requestQrCodeAuthentication`, `resendAuthenticationCode`, `resendMessages`, `resetNetworkStatistics`, `revokeChatInviteLink`, `searchCallMessages`, `searchChatMembers`, `searchChatMessages`, `searchChats`, `searchChatsOnServer`, `searchContacts`, `searchHashtags`, `searchMessages`, `searchPublicChat`, `searchPublicChats`, `searchSavedMessages`, `sendCallSignalingData`, `sendEmailAddressVerificationCode`, `sendGift`, `sendInlineQueryResultMessage`, `sendMessage`, `sendMessageAlbum`, `sendPassportAuthorizationForm`, `sendPhoneNumberCode`, `sendWebAppCustomRequest`, `sendWebAppData`, `setAccentColor`, `setAccountTtl`, `setAuthenticationEmailAddress`, `setAuthenticationPhoneNumber`, `setBio`, `setBirthdate`, `setChatAccentColor`, `setChatDescription`, `setChatDiscussionGroup`, `setChatMessageAutoDeleteTime`, `setChatNotificationSettings`, `setChatPermissions`, `setChatPhoto`, `setChatProfileAccentColor`, `setChatSlowModeDelay`, `setChatTitle`, `setDatabaseEncryptionKey`, `setDefaultBackground`, `setDefaultMessageAutoDeleteTime`, `setEmojiStatus`, `setGroupCallParticipantVolumeLevel`, `setLogStream`, `setLoginEmailAddress`, `setMessageSenderBlockList`, `setName`, `setNetworkType`, `setOption`, `setPassportElement`, `setPassword`, `setPersonalChat`, `setPollAnswer`, `setProfileAccentColor`, `setProfilePhoto`, `setSavedMessagesTagLabel`, `setStoryReaction`, `setSupergroupUsername`, `setTdlibParameters`, `setUserPrivacySettingRules`, `setUsername`, `setVideoChatDefaultParticipant`, `setVideoChatTitle`, `startGroupCallScreenSharing`, `startScheduledVideoChat`, `stopPoll`, `terminateAllOtherSessions`, `terminateSession`, `toggleChatIsPinned`, `toggleGroupCallIsMyVideoEnabled`, `toggleGroupCallParticipantIsHandRaised`, `toggleGroupCallParticipantIsMuted`, `toggleSavedMessagesTopicIsPinned`, `toggleVideoChatEnabledStartNotification`, `translateMessageText`, `unpinChatMessage`, `viewMessages`.

</details>

<details>
<summary><b>Все 34 потока обновлений (<code>*Updates</code>)</b></summary>

`accentColorsUpdates`, `activeEmojiReactionsUpdates`, `activeNotificationsUpdates`, `allUpdates`, `authorizationStateUpdates`, `availableMessageEffectsUpdates`, `callUpdates`, `chatActionUpdates`, `chatActiveStoriesUpdates`, `chatNotificationSettingsUpdates`, `chatPhotoUpdates`, `chatReadInboxUpdates`, `chatReadOutboxUpdates`, `chatUnreadReactionCountUpdates`, `connectionStateUpdates`, `defaultBackgroundUpdates`, `deleteMessagesUpdates`, `fileUpdates`, `groupCallParticipantUpdates`, `messageContentUpdates`, `messageInteractionInfoUpdates`, `messageIsPinnedUpdates`, `messageSendFailedUpdates`, `messageSendSucceededUpdates`, `newCallSignalingDataUpdates`, `newMessageUpdates`, `notificationGroupUpdates`, `optionUpdates`, `pollUpdates`, `profileAccentColorsUpdates`, `savedMessagesTopicUpdates`, `storyPostFailedUpdates`, `storyPostSucceededUpdates`, `userStatusUpdates`.

</details>

---

## Модули проекта

| Модуль | Назначение |
|---|---|
| `:app` | Основное Android-приложение: UI, DI (`AppContainer`), работа с TDLib, все функции и экраны (`app.yougram.*`), Java-обёртки VoIP (`org.telegram.*`) и WebRTC (`org.webrtc.*`). |
| `:navbar` | Отдельная Compose-библиотека нижней навигационной панели с эффектом жидкого стекла (`LiquidGlass`, `NavBarGlass`, `YougramNavBar`, `YougramNavBarScaffold`). |
| `:ota` | Автономный клиент OTA-обновлений из GitHub Releases (`julfy-0/Yougram`): докачка APK (Range), проверка SHA-256 / подписи / пакета, установка через `FileProvider` (подробнее — [`ota/README.md`](ota/README.md)). |
| `:plugin-host` | Нативный C/C++ хост плагинов (`yougram_plugin_host.cpp`, `yougram_plugin.h`) с C ABI (поддерживаемые версии API плагинов: `2.1`–`2.4+`, формат пакетов `.ygplugin`). |
| `:voip` | Нативная библиотека `tgvoip` / `webrtc` для аудио- и видеозвонков, а также групповых голосовых/видеочатов. |
| `buildSrc` | ASM-инструментация байткода `tdl-coroutines` (`TdJsonPatchFactory.kt`). |

---

## Основные возможности

- **Переписка и чаты:** личные, групповые, каналы, секретные чаты (`createNewSecretChat`, защита экрана), темы форумов, «Избранное» по темам и тегам, отложенные сообщения, реакции (включая платные ⭐), эффекты сообщений, опросы, комментарии к постам, перевод сообщений, хэштеги, inline-боты (`@pic`, `@gif`), поиск с календарём и удаление за дату, папки с порядком и invite-ссылками, история удалённых/изменённых сообщений (`SpyStore`), заметки к сообщениям, скрытые чаты, автоответы.
- **Медиа и редакторы:** альбомы, голосовые и видеокружки (CameraX), встроенные редакторы **фото** (поворот, отражение, рисование, текст, фильтры, цветокоррекция, кривые, наклейки, размытие, ластик), **видео** (обрезка, рамка, звук, экспорт через Media3 Transformer) и **GIF** (обрезка, скорость, реверс, размер), обои чатов и темы (`WallpaperSync`, локальные узоры и оригинальные фоны Yougram).
- **Геолокация и Instant View:** отправка точки и места, фоновая трансляция геопозиции (`LiveLocationService`), выбор точки на карте OpenStreetMap; встроенный нативный просмотрщик статей **Instant View** и внутренний браузер.
- **Звонки:** звонки 1:1 (`CallService`, `CallManager`, `TgCallsEngine`) и групповые голосовые/видеочаты (`GroupCallService`, `GroupCallEngine`, `GroupCallRepository`), поднятие руки, громкость и заглушение участников, приём/отправка видео, демонстрация экрана, RTMP-эфиры.
- **Истории (Stories):** просмотр, реакции, публикация, история, редактор.
- **Группы и каналы:** администрирование, журнал событий, заявки на вступление, invite-ссылки, группа обсуждения, бусты, предоплаченные розыгрыши (карточка в ленте, победители), графики статистики канала/сообщений/историй, кастомные цвета канала с уровнями бустов, список моих публичных каналов.
- **Профиль, оформление и Telegram-настройки:** мультиаккаунт, эмодзи-статусы (в т.ч. из подарков и наборов), цвета имени и профиля с эмодзи-фоном, подарки, Telegram Passport (включая запросы `tg://passport`), кастомные иконки приложения (`LauncherDefault`, `LauncherGemini`, `LauncherClassic`), шрифты (в т.ч. Google Fonts), пресеты тем, эффекты стекла и размытия, 14 языков интерфейса (`ar`, `de`, `en`, `es`, `fr`, `hi`, `it`, `ja`, `ko`, `pl`, `pt`, `tr`, `uk`, `zh`).
- **Локальный ИИ-ассистент (`feature/assistant`):** запуск on-device моделей `.task` через MediaPipe Tasks GenAI (шаблоны `gemma` / `chatml`, каталог Qwen / Gemma / DeepSeek).
- **Плагины (`plugin/`, `:plugin-host`):** нативные `.so`-плагины (`.ygplugin`) с манифестом, разрешениями (`chat.read`, `chat.send`, `chat.modify`, `network`, `hooks`, `ui`, `ipc`, `theme`, `profile`), хуками (`before_send`, `before_edit`), командами, UI-слотами (`register_ui`, см. [`docs/plugin_ui.md`](docs/plugin_ui.md)), собственными диалогами, генерацией картинок и ограниченным `td_call` (`TdBridge`).
- **Музыка, Mini Apps, виджеты и безопасность:** плеер «Музыка» (Media3 ExoPlayer, локальные треки, плейлисты, магазин треков), Web Apps (`MiniAppHost` / `MiniAppBridge`), 4 виджета Jetpack Glance (чаты, закреплённые, музыка, непрочитанные), блокировка приложения и биометрия, шифрование базы TDLib (`DatabaseKey`), режим «Лёгкая база», фоновые уведомления (`ConnectionService`).
- **Yougram Cloud (`core/cloud/YougramCloud.kt`):** фото-баннеры профиля (сжатие до 600 КБ, `PUT /banner`, кэш по `ETag`, флаг в bio) и облачная копия настроек оформления/поведения клиента (`PUT/GET /settings`, без аккаунтов, токенов, PIN, заметок, скрытых чатов, автоответов и базы TDLib). Запросы идут с заголовком `X-User-Id` по адресу `BASE_URL` в `YougramCloud.kt` (Cloudflare Worker + R2).
- **OTA-обновления (`:ota`, `feature/update`):** фоновая проверка (`UpdatePoller` и `UpdateCheckWorker` каждые 15 минут), стабильный и бета-каналы, баннеры обновлений, скрипты публикации в `tools/`.

---

## Сборка

1. Скопируйте `local.properties.example` в `local.properties`.
2. Укажите `sdk.dir` и ключи Telegram API (получить на [my.telegram.org](https://my.telegram.org) → *API development tools*):
   ```properties
   sdk.dir=/path/to/Android/Sdk
   TG_API_ID=123456
   TG_API_HASH=0123456789abcdef0123456789abcdef
   ```
3. Необязательные параметры в `local.properties`:
   - `GOOGLE_FONTS_API_KEY` — ключ для каталога Google Fonts;
   - `AI_MODEL_TEMPLATE` (`gemma` или `chatml`), `AI_URL_QWEN` / `AI_SIZE_QWEN`, `AI_URL_GEMMA` / `AI_SIZE_GEMMA`, `AI_URL_DEEPSEEK` / `AI_SIZE_DEEPSEEK` — ссылки и размеры локальных ИИ-моделей `.task`;
   - `RELEASE_TG_PROPERTIES`, `RELEASE_SIGNING_PROPERTIES`, `SLIMCHAT_DISTRIBUTION` — отдельные файлы ключей и подписи для релизных сборок.
4. Соберите проект:
   ```bash
   ./gradlew :app:assembleDebug
   ```

---

## Дополнительная документация

- [`docs/PORT_PROGRESS.md`](docs/PORT_PROGRESS.md) — журнал переноса функций Telegram → Yougram.
- [`docs/TELEGRAM_GAPS_1_6.md`](docs/TELEGRAM_GAPS_1_6.md) — чек-лист проверок и пробелов сборки 1.6.
- [`docs/plugin_ui.md`](docs/plugin_ui.md) — описание UI API плагинов (`register_ui`, `update_ui`, `unregister_ui`).
- [`ota/README.md`](ota/README.md) — подключение и выпуск обновлений модуля `:ota`.
- [`plugin-host/src/main/cpp/include/yougram_plugin.h`](plugin-host/src/main/cpp/include/yougram_plugin.h) — спецификация C ABI SDK плагинов.

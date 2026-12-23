# TDLib обращается к своим классам из нативного кода (JNI) — их нельзя переименовывать или удалять
-keep class org.drinkless.tdlib.** { *; }
-keep class dev.g000sha256.tdl.** { *; }

# tgcalls: C++ читает поля и вызывает методы по именам
-keep class org.telegram.messenger.voip.** { *; }
-keep class org.telegram.messenger.ApplicationLoader { *; }
-keep class org.webrtc.** { *; }
-dontwarn org.webrtc.**

-keepclassmembers class * {
    native <methods>;
}

# Нативные плагины: JNI вызывает onNativeNotify по имени
-keep class app.yougram.plugin.NativePluginManager { *; }
-keepclassmembers class app.yougram.plugin.NativePluginManager {
    void onNativeNotify(java.lang.String, byte[], byte[]);
    byte[] onNativeCall(java.lang.String, java.lang.String, byte[]);
}

# Вызывается из правленого байткода tdl-coroutines (buildSrc/TdJsonPatchFactory.kt)
-keep class app.yougram.core.telegram.TdJsonFix { *; }

# MediaPipe GenAI (локальная ИИ-модель): JNI и protobuf обращаются к классам по именам
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**
-keep class com.google.protobuf.** { *; }
-dontwarn com.google.protobuf.**
-dontwarn javax.lang.model.**
-dontwarn com.google.auto.value.**
-dontwarn autovalue.shaded.**

# Для читаемых стектрейсов в release
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Виджеты Glance: Glance находит виджеты на рабочем столе по классу GlanceAppWidget.
# Без этих правил R8 склеивает ChatsWidget/PinnedWidget/UnreadWidget/MusicWidget в один класс,
# и любой поставленный виджет превращается в виджет чатов.
-keep class * extends androidx.glance.appwidget.GlanceAppWidget { *; }
-keep class * extends androidx.glance.appwidget.GlanceAppWidgetReceiver { *; }
-keep class app.yougram.feature.widget.** { *; }

# TdBridge (kotlin-reflect по DTO tdl-coroutines)
-keep class kotlin.Metadata { *; }
-keepattributes Signature,RuntimeVisibleAnnotations,InnerClasses,EnclosingMethod

# Релиз не должен выводить в logcat данные аккаунтов, чатов, авторизации и плагинов.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int println(...);
}

# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Keep line numbers for crash stack traces while hiding source filenames.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room database implementations and entity/DAO metadata.
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**
-keepclassmembers class * {
    @androidx.room.Insert *;
    @androidx.room.Update *;
    @androidx.room.Delete *;
    @androidx.room.Query *;
}

# Keep Android entry points declared in AndroidManifest.xml.
-keep public class com.example.MainActivity
-keep public class com.example.poc.platform.QuietieNotificationListenerService
-keep public class com.example.poc.platform.QuietieCallScreeningService
-keep public class com.example.poc.platform.QuietieQuickSettingsTileService
-keep public class com.example.poc.platform.QuietieMiniWidgetProvider
-keep public class com.example.poc.platform.QuietieClassicWidgetProvider
-keep public class com.example.poc.platform.QuietieProfilesWidgetProvider
-keep public class com.example.poc.platform.QuietieBootAndScheduleReceiver

# Keep Kotlin coroutines metadata safely.
-dontwarn kotlinx.coroutines.**


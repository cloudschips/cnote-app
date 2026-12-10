# Keep Kotlin Serialization & WebView JavascriptInterface methods
-keepattributes *Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.cnote.app.data.model.** { *; }

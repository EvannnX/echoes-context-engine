# ProGuard rules for Echoes
# Keep OkHttp
-dontwarn okhttp3.**
-keep class okhttp3.** { *; }

# Keep Gson
-keep class com.google.gson.** { *; }
-keepattributes Signature

# Keep Echoes model classes (if added later)
-keep class com.echoes.glass.** { *; }

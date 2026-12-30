# Keep Gson models and OkHttp classes intact for reflection
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.truecamhd.myapp.data.** { *; }
-keep class com.truecamhd.myapp.updater.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

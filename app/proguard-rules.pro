# Keep enum values/valueOf used in JSON cache serialization & sound lookup
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keep enum com.example.model.** { *; }
-keep enum com.example.audio.** { *; }
-keep enum com.example.data.** { *; }

# Keep stack trace line numbers for crash diagnostics
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# OkHttp / Okio optional platform warnings
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Media3 / ExoPlayer
-keep class androidx.media3.decoder.** { *; }
-dontwarn androidx.media3.**

# Coil
-dontwarn coil.**

# Strip verbose debug/info Android logs in release builds for lower CPU/GC overhead
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}

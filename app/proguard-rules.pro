# Keep kotlinx.serialization classes, enums, and companions
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.kurovid.player.data.**$$serializer { *; }
-keepclassmembers class com.kurovid.player.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.kurovid.player.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers enum com.kurovid.player.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Media3 / ExoPlayer safety rules
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**

# Keep parcelable / reflection used by Coil video decoder
-dontwarn coil.**
-dontwarn com.google.common.**

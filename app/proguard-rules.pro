# Keep annotations, generic signatures, and enclosing methods for Retrofit, Moshi, and Room
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep DTOs and generated Moshi JsonAdapters
-keep class com.example.data.remote.** { *; }
-keep class * extends com.squareup.moshi.JsonAdapter {
    public <init>(com.squareup.moshi.Moshi);
}

# Keep Room entities, DAOs, and Database implementations
-keep class com.example.data.local.** { *; }
-keep class com.example.model.** { *; }

# Keep Media3 PlaybackService referenced in AndroidManifest.xml
-keep class com.example.player.PlaybackService { *; }

# Keep Kotlin Metadata when needed by libraries
-keep class kotlin.Metadata { *; }

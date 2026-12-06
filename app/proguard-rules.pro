-keepattributes *Annotation*
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class com.infinityfe.app.data.db.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

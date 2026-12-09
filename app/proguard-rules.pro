-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,SourceFile,LineNumberTable

# kotlinx.serialization runtime, generated $serializer classes, Companions, and @Serializable enums
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault
-dontwarn kotlinx.serialization.**
-keepclassmembers class * {
    @kotlinx.serialization.Serializable <fields>;
}
-keepclassmembers class kotlinx.serialization.json.** { *; }
-keep,includedescriptorclasses class com.infinityfe.app.**$$serializer { *; }
-keepclassmembers class com.infinityfe.app.** {
    *** Companion;
}
-keepclassmembers class com.infinityfe.app.**$Companion {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep @kotlinx.serialization.Serializable class com.infinityfe.app.** { *; }
-keepclassmembers @kotlinx.serialization.Serializable enum com.infinityfe.app.** {
    **[] values();
    ** valueOf(java.lang.String);
}

# Room database, entities, DAOs, and generated _Impl classes
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
-keepclassmembers class com.infinityfe.app.data.db.** { *; }

# WorkManager workers instantiated via reflection
-keep class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class * extends androidx.work.CoroutineWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
-keep class com.infinityfe.app.workers.** { *; }

# Coroutines & ServiceLoader handlers
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}

# DataStore Preferences & OkHttp / Coil
-keep class androidx.datastore.preferences.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn coil.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

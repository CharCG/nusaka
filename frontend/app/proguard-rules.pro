-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Retrofit API service
-keep interface com.nusaka.app.data.remote.ApiService { *; }

# Kotlinx Serialization models
-keep,includedescriptorclasses class com.nusaka.app.data.remote.dto.** { *; }
-keep,includedescriptorclasses class com.nusaka.app.data.local.** { *; }
-keepclassmembers class com.nusaka.app.data.remote.dto.**$Companion {
    kotlinx.serialization.KSerializer serializer();
}
-keepclassmembers class com.nusaka.app.data.local.**$Companion {
    kotlinx.serialization.KSerializer serializer();
}

# WorkManager worker instantiated via reflection
-keep class com.nusaka.app.worker.StreakReminderWorker { *; }

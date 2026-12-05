-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

-keep interface com.nusaka.app.feature.**.*Api { *; }

-keep,includedescriptorclasses @kotlinx.serialization.Serializable class com.nusaka.app.** { *; }
-keep class com.nusaka.app.**$$serializer { *; }
-keepclassmembers class com.nusaka.app.**$Companion {
    kotlinx.serialization.KSerializer serializer();
}

-keep class com.nusaka.app.worker.StreakReminderWorker { *; }

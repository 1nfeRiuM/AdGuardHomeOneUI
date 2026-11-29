-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-keep class com.infer.adguardhome.data.api.** { *; }
-keep class com.infer.adguardhome.data.local.** { *; }
-keep class com.infer.adguardhome.core.updater.** { *; }
-keepclassmembers class * {
    @kotlinx.serialization.SerialName <fields>;
}
-keep,includedescriptorclasses class com.infer.adguardhome.data.api.**$$serializer { *; }
-keep,includedescriptorclasses class com.infer.adguardhome.core.updater.**$$serializer { *; }
-keepclassmembers class com.infer.adguardhome.data.api.** {
    *** Companion;
}
-keepclassmembers class com.infer.adguardhome.core.updater.** {
    *** Companion;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

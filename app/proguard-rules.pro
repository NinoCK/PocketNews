# PocketNews R8 rules

# jsoup: optional re2j integration is not bundled
-dontwarn com.google.re2j.**
-dontwarn org.jspecify.annotations.**

# OkHttp platform probes
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

# Navigation type-safe routes are @Serializable objects/classes
-keepclassmembers @kotlinx.serialization.Serializable class com.pocketnews.app.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.pocketnews.app.**$$serializer { *; }
-keepnames @kotlinx.serialization.Serializable class com.pocketnews.app.**

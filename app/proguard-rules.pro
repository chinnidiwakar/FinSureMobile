# Kotlinx Serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.finsure.mobile.data.model.**$$serializer { *; }
-keepclassmembers class com.finsure.mobile.data.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.finsure.mobile.data.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.finsure.mobile.core.network.PersistentCookieJar$StoredCookie** { *; }
-keepclassmembers class com.finsure.mobile.core.network.PersistentCookieJar$StoredCookie {
    *** Companion;
}

# Retrofit
-dontwarn retrofit2.**
-keepattributes Signature, Exceptions
-keepclassmembers,allowshrinking,allowobfuscation interface * {
    @retrofit2.http.* <methods>;
}

# Google Tink (security-crypto) compile-only annotations
-dontwarn com.google.errorprone.annotations.**

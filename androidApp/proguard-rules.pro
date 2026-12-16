# YardHop R8 / ProGuard Release Rules

# Keep Kotlin Serialization & Data Models
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.ingram.yardhop.model.**$$serializer { *; }
-keepclassmembers class com.ingram.yardhop.model.** { *** Companion; }
-keepclasseswithmembers class com.ingram.yardhop.model.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.ingram.yardhop.ui.state.** { *; }

# Keep Firebase Firestore & Auth models
-keepattributes Signature
-keepattributes Exceptions
-keepclassmembers class * {
    @com.google.firebase.firestore.PropertyName *;
}

# Keep OSMDroid map internals
-keep class org.osmdroid.** { *; }
-dontwarn org.osmdroid.**
-dontwarn org.slf4j.**
-dontwarn org.apache.http.**

# Keep Google Mobile Ads (AdMob)
-keep public class com.google.android.gms.ads.** { public *; }
-keep public class com.google.ads.** { public *; }
-dontwarn com.google.android.gms.ads.**

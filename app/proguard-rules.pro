# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.

# Keep line numbers for Play Console crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, Exceptions

# Kotlinx serialization
-dontnote kotlinx.serialization.**
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep,includedescriptorclasses class com.mylaptopmarket.**$$serializer { *; }
-keepclassmembers class com.mylaptopmarket.** {
    *** Companion;
}
-keepclasseswithmembers class com.mylaptopmarket.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keepclassmembers @kotlinx.serialization.Serializable class com.mylaptopmarket.** {
    <fields>;
}

# Play Console scans the release DEX for enableEdgeToEdge. R8 full mode can
# inline and rename that helper, which then looks like missing edge-to-edge support.
-keep class androidx.activity.EdgeToEdge {
    public static void enable(...);
}

# Manifest and reflection entry points
-keep class com.mylaptopmarket.MainActivity { *; }
-keep class com.mylaptopmarket.AdminActivity { *; }
-keep class com.mylaptopmarket.VendorPushService { *; }
-keep class com.mylaptopmarket.util.VendorNotificationWorker { *; }
-keepclassmembers class com.mylaptopmarket.PhoneAuthInstaller$JsBridge {
    @android.webkit.JavascriptInterface <methods>;
}

# Firebase / Play services ship consumer rules; keep messaging entry points.
-keep class com.google.firebase.messaging.FirebaseMessagingService { *; }
-dontwarn com.google.firebase.**

# Networking and media libraries
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn io.ktor.**
-dontwarn androidx.compose.**
-dontwarn coil3.**
-dontwarn androidx.media3.**
-dontwarn com.pierfrancescosoffritti.**
-dontwarn com.facebook.**

# Facebook SDK uses reflection for login and app events.
-keep class com.facebook.** { *; }

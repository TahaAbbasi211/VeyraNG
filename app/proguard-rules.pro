# Keep annotations used by Compose, Koin and DataStore serializers.
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod, Exceptions

# Koin uses call-site metadata for constructor injection in a few advanced paths.
-keep class org.koin.** { *; }
-dontwarn org.koin.**

# Kotlin coroutines service loader metadata is optional on Android.
-dontwarn kotlinx.coroutines.**

# Compose keeps its own runtime metadata; do not strip composable names.
-keepclassmembers class ** {
    @androidx.compose.runtime.Composable <methods>;
}

# The app has no reflection-based models. Keep BuildConfig for the About screen.
-keep class com.veyra.vpn.BuildConfig { *; }

# AndroidLibXrayLite / gomobile bindings and their JNI entry points.
-keep class go.** { *; }
-keep class libv2ray.** { *; }
-dontwarn go.**
-dontwarn libv2ray.**

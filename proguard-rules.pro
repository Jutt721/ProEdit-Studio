# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve line numbers and source file names for release crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Firebase AI Logic & App Check Recaptcha
-keep class com.google.firebase.ai.** { *; }
-keep class com.google.firebase.appcheck.** { *; }
-keep class com.google.android.recaptcha.** { *; }

# Media3 Transformer / Effect / ExoPlayer reflection safety
-keep class androidx.media3.effect.** { *; }
-keep class androidx.media3.transformer.** { *; }
-keep class androidx.media3.exoplayer.** { *; }

# Ignore missing optional javax/desktop annotations referenced by third-party libraries
-dontwarn java.lang.management.**
-dontwarn javax.annotation.**

# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Preserve line numbers for readable crash reports in Play Console
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Preserve annotations and generic signatures for Firestore, Room & Coroutines
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep all explicitly annotated classes and members
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}

# Keep Firestore data models (reflection-based toObject/toObjects serialization)
-keep class com.example.data.model.** { *; }

# Keep Room database entities & DAOs
-keep class com.example.data.local.** { *; }

# Keep Firebase Auth / Firestore / Credential Manager internals safe under R8
-keepclassmembers class * extends com.google.firebase.firestore.DocumentSnapshot { *; }
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn java.lang.instrument.**
-dontwarn org.codehaus.mojo.animal_sniffer.**

# Preserve BuildConfig fields used by version update checks
-keep class com.example.BuildConfig { *; }

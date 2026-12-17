# Add project specific ProGuard rules here.

# 스택 트레이스 가독성 유지
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Room - Entity, DAO 보호
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-keep @androidx.room.Dao class *
-keepclassmembers @androidx.room.Entity class * { *; }

# Glide
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.GeneratedAppGlideModule
-keepclassmembers class * extends com.bumptech.glide.module.AppGlideModule { <init>(...); }

# AdMob / Google Play Services
-keep class com.google.android.gms.** { *; }

# ViewBinding 보호
-keep class * implements androidx.viewbinding.ViewBinding { *; }

# Firebase / Firestore
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.auth.** { *; }
-keepattributes Signature
-keepattributes *Annotation*


# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
#-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
#-renamesourcefileattribute SourceFile
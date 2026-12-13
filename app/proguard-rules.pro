# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in /root/Android/Sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# Add any project specific keep options here:

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Uncomment this to preserve the line number information for
# debugging stack traces.
-keepattributes SourceFile,LineNumberTable

# If you keep the line number information, uncomment this to
# hide the original source file name.
-renamesourcefileattribute SourceFile

## Platform calls Class.forName on types which do not exist on Android to determine platform.
#-dontnote retrofit2.Platform
## Platform used when running on Java 8 VMs. Will not be used at runtime.
-dontwarn retrofit2.Platform$Java8
## Retain generic type information for use by reflection by converters and adapters.
#-keepattributes Signature
## Retain declared checked exceptions for use by a Proxy instance.
#-keepattributes Exceptions

-dontwarn com.squareup.okhttp.**
-dontwarn okio.**

-dontwarn okhttp3.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**
# A resource is loaded with a relative path so the package of this class must be preserved.
-keepnames class okhttp3.internal.publicsuffix.PublicSuffixDatabase

-dontwarn sun.misc.**

-keepclassmembers class rx.internal.util.unsafe.*ArrayQueue*Field* {
   long producerIndex;
   long consumerIndex;
}

-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueProducerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode producerNode;
}

-keepclassmembers class rx.internal.util.unsafe.BaseLinkedQueueConsumerNodeRef {
    rx.internal.util.atomic.LinkedQueueNode consumerNode;
}

-dontnote rx.internal.util.PlatformDependent

# release must behave the same way as debug builds do: the app classes are kept as they are,
# so models, api and storage that are read by reflection work. unused library code is still removed
-dontobfuscate
-keepattributes Signature,InnerClasses,EnclosingMethod,Exceptions,*Annotation*
-keep class ru.dm1sh.xix.** { *; }

# gson creates models and resolves generic types by reflection
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.reflect.TypeToken

# retrofit reads generic return types of api methods
-keep class retrofit2.** { *; }
-keep,allowshrinking class io.reactivex.Flowable
-keep,allowshrinking class io.reactivex.Observable
-keep,allowshrinking class io.reactivex.Single
-keep,allowshrinking class io.reactivex.Maybe
-keep,allowshrinking class io.reactivex.Completable

# encrypted preferences: tink reads fields of its messages by reflection
-keepclassmembers class * extends com.google.crypto.tink.shaded.protobuf.GeneratedMessageLite {
    <fields>;
}
# compile time annotations tink does not bring along
-dontwarn com.google.errorprone.annotations.**

# glide creates generated module by its name
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule {
    <init>(...);
}
-keep class com.bumptech.glide.GeneratedAppGlideModuleImpl { *; }

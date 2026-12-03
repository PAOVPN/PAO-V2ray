# Keep Gson, Libv2ray & hev-socks5-tunnel JNI symbols intact for release builds
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.pao.v2raynet.data.** { *; }
-keep class com.pao.v2raynet.core.** { *; }
-keep class libv2ray.** { *; }
-keepclassmembers class libv2ray.** { *; }
-keep class hev.htproxy.** { *; }
-keepclassmembers class hev.htproxy.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}
-keep class com.jcraft.jsch.** { *; }
-dontwarn com.jcraft.jsch.**
-dontwarn org.ietf.jgss.**
-dontwarn okhttp3.**
-dontwarn okio.**

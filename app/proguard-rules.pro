# Keep Gson, JSch, Libv2ray & hev.htproxy JNI symbols intact for release builds
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.pao.v2raynet.data.** { *; }
-keep class com.pao.v2raynet.core.** { *; }
-keep class hev.htproxy.** { *; }
-keep class libv2ray.** { *; }
-keep class com.jcraft.jsch.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

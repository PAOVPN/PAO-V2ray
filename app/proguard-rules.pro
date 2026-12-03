# Keep Gson, JSch, Libv2ray & hev-socks5-tunnel JNI symbols intact for release builds
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.pao.v2raynet.data.** { *; }
-keep class com.pao.v2raynet.core.** { *; }
-keep class libv2ray.** { *; }
-keep class hev.htproxy.** { *; }
-keep class com.jcraft.jsch.** { *; }
-dontwarn okhttp3.**
-dontwarn okio.**

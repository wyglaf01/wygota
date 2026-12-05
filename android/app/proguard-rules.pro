# WygOTA R8 rules (Google Play build only).
# Keep line numbers so crash reports point at the right line; Play de-obfuscates names with the mapping file.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# FFmpeg decoder extension: its Java classes are called from native code (JNI), so keep them as they are.
-keep class io.github.anilbeesetti.nextlib.** { *; }
-keep class androidx.media3.decoder.ffmpeg.** { *; }
-keepclasseswithmembernames class * { native <methods>; }

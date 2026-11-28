# Keep sing-box library (gomobile bindings)
-keep class io.nekohasekai.** { *; }
-keep class libbox.** { *; }

# Keep serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** { *** Companion; }
-keepclasseswithmembers class kotlinx.serialization.json.** { kotlinx.serialization.KSerializer serializer(...); }
-keep,includedescriptorclasses class com.novanex.vpnpro.**$$serializer { *; }
-keepclassmembers class com.novanex.vpnpro.** { *** Companion; }
-keepclasseswithmembers class com.novanex.vpnpro.** { kotlinx.serialization.KSerializer serializer(...); }

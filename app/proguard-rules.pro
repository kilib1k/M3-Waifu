# Keep kotlinx.serialization generated serializers if R8 is enabled later.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.m3waifu.app.data.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# Keep kotlinx.serialization generated serializers
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.folkpatch.shlauncher.data.** {
    *** Companion;
}
-keepclasseswithmembers class com.folkpatch.shlauncher.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

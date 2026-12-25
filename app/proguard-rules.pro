# Keep kotlinx.serialization rules safe if minify is enabled later
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class com.studyroutine.app.data.** {
    kotlinx.serialization.KSerializer serializer(...);
}

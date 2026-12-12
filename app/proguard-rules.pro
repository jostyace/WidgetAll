# Keep serialization metadata for the action model.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers class com.jostyace.widgetall.core.** {
    *** Companion;
}
-keepclasseswithmembers class com.jostyace.widgetall.core.** {
    kotlinx.serialization.KSerializer serializer(...);
}

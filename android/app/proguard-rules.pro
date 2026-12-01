# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.herberthorst.bibelquiz.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

# ONNX Runtime ruft Java-Klassen aus nativem Code auf.
-keep class ai.onnxruntime.** { *; }

# kotlinx.serialization
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.**
-keepclassmembers @kotlinx.serialization.Serializable class com.herberthorst.bibelquiz.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}

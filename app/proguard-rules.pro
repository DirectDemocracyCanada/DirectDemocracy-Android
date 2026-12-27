# DirectDemocracy Android ProGuard Rules
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class ca.directdemocracycanada.android.core.model.**$$serializer { *; }
-keepclassmembers class ca.directdemocracycanada.android.core.model.** {
    *** Companion;
}

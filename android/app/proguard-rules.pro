# HandScript ProGuard / R8 rules
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}
-keep,includedescriptorclasses class com.handscript.app.**$$serializer { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**

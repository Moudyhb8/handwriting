# HandScript ProGuard / R8 rules
-keepattributes *Annotation*, InnerClasses, Signature, EnclosingMethod
-keepclassmembers class ** {
    @kotlinx.serialization.Serializable *;
}
-keep,includedescriptorclasses class com.handscript.app.**$$serializer { *; }
-dontwarn okhttp3.**
-dontwarn retrofit2.**
-dontwarn javax.annotation.**

# Android renders input images. PDFBox reads text and InkList and adjusts generated page boxes.
-dontwarn com.gemalto.jp2.JP2Decoder
# We never encode JPEG 2000. Saving only changes boxes on our own Android-generated pages.
-dontwarn com.gemalto.jp2.JP2Encoder

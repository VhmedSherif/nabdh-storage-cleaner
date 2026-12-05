# قواعد ProGuard / R8 لتطبيق نبض التخزين
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod
-keep class com.nabdh.storagecleaner.model.** { *; }
-dontwarn kotlin.**

-keepattributes Signature,InnerClasses,EnclosingMethod,*Annotation*

-keep class com.sinorus.tradelite.core.database.** { *; }
-keep class com.sinorus.tradelite.core.network.** { *; }
-keep class com.sinorus.tradelite.core.sync.** { *; }
-keep class com.sinorus.tradelite.core.translate.** { *; }

-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

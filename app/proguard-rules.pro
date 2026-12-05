# No obfuscation: crash-log stack traces must stay readable.
-dontobfuscate
-keep class com.tuxunsentry.android.** { *; }
-keepattributes *Annotation*, Signature, InnerClasses, EnclosingMethod
-dontwarn org.jetbrains.annotations.**

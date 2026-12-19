# LingoTranslate release rules.
-keepattributes *Annotation*, InnerClasses, Signature, Exceptions

# Room / Koin generated or reflection-free DSL classes.
-keep class app.lingotranslate.core.model.** { *; }
-keep class app.lingotranslate.core.local.** { *; }

# OkHttp optional platform integrations.
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn org.conscrypt.**
-dontwarn org.bouncycastle.**
-dontwarn org.openjsse.**

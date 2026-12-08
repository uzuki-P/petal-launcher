# Keep stack traces readable in crash reports.
-keepattributes *Annotation*, InnerClasses, EnclosingMethod, Signature, SourceFile, LineNumberTable
# Shrink and optimize first-party code, but keep original names so on-device
# crash reports stay readable without a mapping file.
-dontobfuscate

# Kotlinx Serialization: keep generated serializers and companion lookups for
# persisted launcher models (DataStore JSON) and backup DTOs (JSON / .slbk).
# First-party Compose and ViewModel code is left to R8 for shrinking and inlining.
-if @kotlinx.serialization.Serializable class **
-keepclassmembers class <1> {
    static <1>$Companion Companion;
}

-if @kotlinx.serialization.internal.NamedCompanion class *
-keepclassmembers class * {
    static <1> *;
}

-if @kotlinx.serialization.Serializable class ** {
    static **$* *;
}
-keepclassmembers class <2>$<3> {
    kotlinx.serialization.KSerializer serializer(...);
}

-if @kotlinx.serialization.Serializable class ** {
    public static ** INSTANCE;
}
-keepclassmembers class <1> {
    public static <1> INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}

-keepclassmembers @kotlinx.serialization.Serializable class dev.uzukip.launcher.** {
    *** Companion;
    *** INSTANCE;
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class dev.uzukip.launcher.**$$serializer { *; }

# Persisted models and backup payloads: keep names and members so serialized
# enum constants and descriptors stay stable across releases.
-keep @kotlinx.serialization.Serializable class dev.uzukip.launcher.model.** { *; }
-keep @kotlinx.serialization.Serializable class dev.uzukip.launcher.data.** { *; }
-keepclassmembers enum dev.uzukip.launcher.model.** { *; }

# Crash handler entry points and reflective platform lookups.
-keep class dev.uzukip.launcher.PetalApplication { <init>(); }
-keep class dev.uzukip.launcher.diagnostics.CrashReportActivity { <init>(); }

-dontwarn kotlinx.serialization.**

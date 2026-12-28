# Habitat V4 — R8 full-mode ProGuard rules

# Preserve kotlinx.serialization metadata & serializers for domain models
-keepattributes *Annotation*, InnerClasses, Signature
-keepclassmembers class com.habitat.companion.v4.core.domain.model.** {
    *** Companion;
}
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.model.** {
    kotlinx.serialization.KSerializer serializer(...);
}
-keep class com.habitat.companion.v4.core.domain.model.**$$serializer { *; }
-keepclassmembers class * extends kotlinx.serialization.internal.GeneratedSerializer {
    *;
}
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.model.** { *; }

# Keep serialized domain packages and Room entities
-keep class * extends androidx.room.RoomDatabase { <init>(); }
-keep @androidx.room.Entity class com.habitat.companion.v4.core.data.db.** { *; }

-keepclassmembers class com.habitat.companion.v4.core.domain.curbox.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.curbox.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.curbox.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.curbox.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.curbox.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep Curbox integration serializers, exported Activity/Service, and AIDL IPC stubs
-keepclassmembers class com.habitat.companion.v4.integration.curbox.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.integration.curbox.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.integration.curbox.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.integration.curbox.** { *; }
-keep class com.habitat.companion.v4.integration.curbox.CheckRequirementActivity { *; }
-keep class com.habitat.companion.v4.integration.curbox.HabitatCompanionService { *; }
-keep class neth.iecal.curbox.api.** { *; }

-keepclassmembers class com.habitat.companion.v4.core.domain.timebank.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.timebank.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.timebank.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.timebank.** { *; }

# Keep enum values used in DataStore / serialization
-keepclassmembers enum com.habitat.companion.v4.core.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.ai.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.ai.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.ai.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.ai.** { *; }

-keepclassmembers class com.habitat.companion.v4.core.domain.proof.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.proof.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.proof.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.proof.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.proof.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.wrapped.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.wrapped.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.wrapped.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.wrapped.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.wrapped.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.tasks.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.tasks.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.tasks.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.tasks.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.tasks.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.theme.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.theme.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.theme.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.theme.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.theme.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.focus.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.focus.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.focus.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.focus.** { *; }

-keepclassmembers class com.habitat.companion.v4.core.domain.chrome.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.chrome.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.chrome.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.chrome.** { *; }

-keepclassmembers class com.habitat.companion.v4.core.domain.onboarding.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.onboarding.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.onboarding.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.onboarding.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.onboarding.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.settings.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.settings.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.settings.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.settings.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.settings.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.friction.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.friction.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.friction.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.friction.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.friction.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.module.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.module.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.module.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.module.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.module.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.search.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.search.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.search.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.search.** { *; }

-keepclassmembers class com.habitat.companion.v4.core.domain.copy.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.copy.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.copy.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.copy.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.copy.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.calendar.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.calendar.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.calendar.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.calendar.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.calendar.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.icon.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.icon.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.icon.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.icon.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.icon.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

-keepclassmembers class com.habitat.companion.v4.core.domain.tags.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.tags.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.tags.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.tags.** { *; }
-keepclassmembers enum com.habitat.companion.v4.core.domain.tags.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve source file/line numbers for readable stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

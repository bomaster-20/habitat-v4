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

-keepclassmembers class com.habitat.companion.v4.core.domain.timebank.** { *** Companion; }
-keepclasseswithmembers class com.habitat.companion.v4.core.domain.timebank.** { kotlinx.serialization.KSerializer serializer(...); }
-keep class com.habitat.companion.v4.core.domain.timebank.**$$serializer { *; }
-keep @kotlinx.serialization.Serializable class com.habitat.companion.v4.core.domain.timebank.** { *; }

# Keep enum values used in DataStore / serialization
-keepclassmembers enum com.habitat.companion.v4.core.domain.model.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Preserve source file/line numbers for readable stack traces
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

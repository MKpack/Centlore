# =========================================================
# Centlore v1.0.0 Production R8 / ProGuard Rules
# =========================================================

# SQLCipher AES-256 Native & JNI Bridge
-keep class net.sqlcipher.** { *; }
-keep class net.zetetic.** { *; }
-dontwarn net.sqlcipher.**
-dontwarn net.zetetic.**

# Room Database & Entities / DAOs
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class com.centlore.data.local.db.** { *; }
-keep class com.centlore.domain.model.** { *; }
-keep class com.centlore.app.core.model.** { *; }

# AndroidX Biometric & Security Crypto
-keep class androidx.biometric.** { *; }
-keep class androidx.security.crypto.** { *; }

# Keep enum values() / valueOf() used by Room & Preferences persistence
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Kotlin Coroutines & Metadata
-keepattributes Signature, InnerClasses, EnclosingMethod, RuntimeVisibleAnnotations
-dontwarn kotlinx.coroutines.**

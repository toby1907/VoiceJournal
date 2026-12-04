# ProGuard / R8 rules for Jorie (VoiceJournal) Google Play release builds

# Preserve line numbers and file names for Play Console crash deobfuscation
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Keep Room database, entities, DAOs, and TypeConverters
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Keep domain models & JSON-serialized note block types intact under R8
-keep class com.example.voicejournal.Data.model.** { *; }
-keep class com.example.voicejournal.Data.export.** { *; }
-keep class com.example.voicejournal.bible.data.** { *; }
-keep class com.example.voicejournal.bible.domain.** { *; }
-keep class com.example.voicejournal.ui.main.AddVoiceNote.components.Tag { *; }
-keep class androidx.core.content.FileProvider { *; }

# Keep Kotlin Metadata & Coroutines internals needed by Hilt / Compose / Room
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Strip verbose debug logs in release builds
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
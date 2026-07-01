# ============================================================================
# Smart Wallet Pro — ProGuard / R8 rules (release)
# minifyEnabled true + shrinkResources true rely on these keeps so that the
# reflection-heavy libraries (Room, Hilt, Retrofit/Gson, Firebase) keep working.
# ============================================================================

# --- General attributes needed for generics, annotations, line numbers ---
-keepattributes Signature, *Annotation*, InnerClasses, EnclosingMethod
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

# ============================================================================
# Room
# ============================================================================
-keep class * extends androidx.room.RoomDatabase { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-dontwarn androidx.room.paging.**
# Keep entity field names (column mapping) and projection POJOs.
-keepclassmembers class com.smartwallet.data.local.entity.** { *; }
-keepclassmembers class com.smartwallet.data.model.** { *; }

# ============================================================================
# Hilt / Dagger
# ============================================================================
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep class * extends dagger.hilt.android.internal.managers.ViewComponentManager$FragmentContextWrapper
-dontwarn dagger.hilt.**
# Hilt-generated components and modules.
-keep class **_HiltModules* { *; }
-keep class **_Factory { *; }
-keep class **_MembersInjector { *; }
-keep @dagger.hilt.android.lifecycle.HiltViewModel class * { *; }

# ============================================================================
# Retrofit / OkHttp / Gson
# ============================================================================
-keepattributes Exceptions
-keep,allowobfuscation,allowshrinking interface retrofit2.Call
-keep,allowobfuscation,allowshrinking class retrofit2.Response
-keep,allowobfuscation,allowshrinking class kotlin.coroutines.Continuation
-dontwarn retrofit2.**
-dontwarn okhttp3.**
-dontwarn okio.**
# Keep the API interface method signatures (annotations drive request building).
-keep interface com.smartwallet.data.remote.SmartWalletApi { *; }
# DTOs are (de)serialized by Gson via reflection — keep their fields.
-keep class com.smartwallet.data.remote.Dtos { *; }
-keep class com.smartwallet.data.remote.Dtos$** { *; }
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# ============================================================================
# Firebase (Auth, Messaging, Crashlytics, Analytics)
# ============================================================================
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
# Crashlytics: keep line numbers / source file for readable stack traces.
-keep class com.google.firebase.crashlytics.** { *; }

# ============================================================================
# ML Kit (text recognition) + CameraX
# ============================================================================
-dontwarn com.google.mlkit.**
-keep class com.google.mlkit.** { *; }
-dontwarn androidx.camera.**

# ============================================================================
# Apache POI + iText (Excel/PDF export) — reflection + optional deps
# ============================================================================
-dontwarn org.apache.poi.**
-dontwarn org.apache.xmlbeans.**
-dontwarn com.itextpdf.**
-keep class com.itextpdf.** { *; }
-dontwarn javax.xml.**
-dontwarn java.awt.**

# ============================================================================
# MPAndroidChart
# ============================================================================
-keep class com.github.mikephil.charting.** { *; }
-dontwarn com.github.mikephil.charting.**

# ============================================================================
# App-specific: keep the pure-logic ML classes' public API (used reflectively
# by nothing, but referenced by tests and worth keeping legible in traces).
# ============================================================================
-keep class com.smartwallet.ml.** { public *; }

# Parcelable / Serializable conventions.
-keepclassmembers class * implements android.os.Parcelable {
    public static final ** CREATOR;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# Enum valueOf/values reflection.
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

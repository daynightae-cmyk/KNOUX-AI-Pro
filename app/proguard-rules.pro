# KNOUX AI - ProGuard/R8 Rules
# Generated for Compose + Room + KSP + Navigation + Biometric + MediaStore

# ------------------------------------------------------------
# Keep Kotlin metadata and inline classes
# ------------------------------------------------------------
-keep class kotlin.Metadata { *; }
-keepattributes InnerClasses,EnclosingMethod,Signature,RuntimeVisibleAnnotations,RuntimeVisibleParameterAnnotations

# ------------------------------------------------------------
# Jetpack Compose - keep composable functions and remember
# ------------------------------------------------------------
-keep @interface androidx.compose.runtime.Composable
-keep @interface androidx.compose.runtime.Immutable
-keep @interface androidx.compose.runtime.Stable
-keep @interface androidx.compose.runtime.StableMarker

# Compose compiler generated classes
-keep class androidx.compose.runtime.** { *; }
-keep class androidx.compose.ui.** { *; }
-keep class androidx.compose.material.** { *; }
-keep class androidx.compose.material3.** { *; }
-keep class androidx.compose.foundation.** { *; }
-keep class androidx.compose.animation.** { *; }

# Remember/derived state
-keep class androidx.compose.runtime.saveable.** { *; }
-keep class androidx.compose.runtime.snapshots.** { *; }

# ------------------------------------------------------------
# Room Database - keep entities, DAOs, and generated impls
# ------------------------------------------------------------
-keep class com.knoux.ai.database.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * implements androidx.room.Dao { *; }

# Room generated implementations (DAO_Impl, Database_Impl)
-keep class * implements androidx.room.RoomDatabase$Callback { *; }
-keep class * implements androidx.sqlite.db.SupportSQLiteDatabase { *; }
-keep class * implements androidx.sqlite.db.SupportSQLiteOpenHelper { *; }

# Keep entity classes with no-arg constructors
-keepclassmembers class com.knoux.ai.database.** {
    <init>(...);
    <fields>;
    <methods>;
}

# Type converters
-keep class com.knoux.ai.database.converters.** { *; }

# ------------------------------------------------------------
# KSP / Kotlin Symbol Processing - keep generated code
# ------------------------------------------------------------
-keep class com.google.devtools.ksp.** { *; }

# ------------------------------------------------------------
# Navigation Compose - keep navigation graphs and destinations
# ------------------------------------------------------------
-keep class androidx.navigation.** { *; }
-keep class androidx.navigation.compose.** { *; }
-keep class androidx.navigation.dynamicfeatures.** { *; }

# ------------------------------------------------------------
# Biometric / Credentials - keep platform callbacks
# ------------------------------------------------------------
-keep class androidx.biometric.** { *; }
-keep class androidx.credentials.** { *; }
-keep class com.google.android.libraries.identity.googleid.** { *; }

# ------------------------------------------------------------
# MediaStore / DocumentsProvider - keep URI handling
# ------------------------------------------------------------
-keep class android.provider.MediaStore { *; }
-keep class android.provider.DocumentsContract { *; }
-keep class androidx.activity.result.contract.ActivityResultContracts$StartIntentSenderForResult { *; }

# ------------------------------------------------------------
# Coroutines - keep suspend functions and continuations
# ------------------------------------------------------------
-keep class kotlinx.coroutines.** { *; }
-keep class kotlinx.coroutines.flow.** { *; }
-keep class kotlinx.coroutines.channels.** { *; }
-keep class kotlinx.coroutines.selects.** { *; }
-keepattributes EnclosingMethod

# ------------------------------------------------------------
# Serialization / JSON - keep data classes
# ------------------------------------------------------------
-keep class org.json.** { *; }
-keep class com.knoux.ai.ui.v2.** { *; }
-keep class com.knoux.ai.auth.** { *; }
-keep class com.knoux.ai.google.** { *; }
-keep class com.knoux.ai.database.** { *; }

# Keep data class constructors and copy/equals/hashCode
-keepclassmembers class * {
    <init>(...);
    *** copy(...);
    *** component*(...);
    boolean equals(...);
    int hashCode();
    java.lang.String toString();
}

# ------------------------------------------------------------
# ViewModel / Lifecycle - keep factory and saved state
# ------------------------------------------------------------
-keep class androidx.lifecycle.** { *; }
-keep class androidx.lifecycle.viewmodel.** { *; }
-keep class androidx.lifecycle.savedstate.** { *; }
-keep interface androidx.lifecycle.ViewModelProvider$Factory { *; }

# ------------------------------------------------------------
# Hilt / Koin not used - but keep generic DI patterns
# ------------------------------------------------------------
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }

# ------------------------------------------------------------
# OkHttp / MockWebServer (test only - strip in release)
# ------------------------------------------------------------
-keep class okhttp3.** { *; }
-keep class okio.** { *; }
-keep class com.squareup.okhttp3.** { *; }

# ------------------------------------------------------------
# Google Play Services / Identity
# ------------------------------------------------------------
-keep class com.google.android.gms.** { *; }
-keep class com.google.android.libraries.identity.** { *; }

# ------------------------------------------------------------
# Keep Parcelable implementations
# ------------------------------------------------------------
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# ------------------------------------------------------------
# Keep Enum values
# ------------------------------------------------------------
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# ------------------------------------------------------------
# Resource shrinking handled by R8 via shrinkResources
# ------------------------------------------------------------
# Optimize - remove unused code but keep entry points
# ------------------------------------------------------------
-optimizationpasses 5
-allowaccessmodification
-dontskipnonpubliclibraryclassmembers
-mergeinterfacesaggressively

# ------------------------------------------------------------
# Specific keep rules for KNOUX services
# ------------------------------------------------------------

# Service specs and specs registry
-keep class com.knoux.ai.ui.v2.ServiceSpecs { *; }
-keep class com.knoux.ai.ui.v2.KnouxServiceSpec { *; }

# DeviceReality - all reading functions
-keep class com.knoux.ai.ui.v2.DeviceReality { *; }
-keep class com.knoux.ai.ui.v2.DeviceFacts { *; }
-keep class com.knoux.ai.ui.v2.BatteryFacts { *; }
-keep class com.knoux.ai.ui.v2.StorageFacts { *; }
-keep class com.knoux.ai.ui.v2.MediaFacts { *; }
-keep class com.knoux.ai.ui.v2.AppPermissionGroup { *; }
-keep class com.knoux.ai.ui.v2.InstalledAppFacts { *; }

# ViewModels
-keep class com.knoux.ai.ui.v2.DeepScanViewModel { *; }
-keep class com.knoux.ai.ui.v2.StorageAnalyzerViewModel { *; }
-keep class com.knoux.ai.ui.v2.CleaningWorkflowViewModel { *; }
-keep class com.knoux.ai.ui.v2.DuplicateWorkspaceViewModel { *; }
-keep class com.knoux.ai.ui.v2.ResidueSharedViewModel { *; }
-keep class com.knoux.ai.ui.v2.SectionServiceViewModel { *; }

# Database
-keep class com.knoux.ai.database.KnouxRepository { *; }
-keep class com.knoux.ai.database.AppDatabase { *; }
-keep class com.knoux.ai.database.OperationRequestEntity { *; }
-keep class com.knoux.ai.database.OperationItemOutcomeEntity { *; }
-keep class com.knoux.ai.database.ObservedItemEntity { *; }
-keep class com.knoux.ai.database.ScanSessionEntity { *; }

# ------------------------------------------------------------
# R8 full mode compatibility
# ------------------------------------------------------------
-keep class kotlin.** { *; }
-dontwarn kotlin.**
-dontwarn kotlinx.**
-dontwarn androidx.**
-dontwarn com.google.**
-dontwarn okhttp3.**
-dontwarn okio.**
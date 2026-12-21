# Add project specific ProGuard rules here.
# Keep Room database, entities, DAOs, and generated implementations
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao interface * { *; }
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# Keep app data models and Activity entry point
-keep class com.example.MainActivity { *; }
-keep class com.example.data.** { *; }

# Keep Coroutines internal reflection safely
-dontwarn kotlinx.coroutines.**
-dontwarn org.jetbrains.annotations.**
-dontwarn androidx.compose.ui.tooling.**

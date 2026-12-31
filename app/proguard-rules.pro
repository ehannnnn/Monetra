# Room Database
-keep class app.project.monetra.data.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-dontwarn androidx.room.**

# Gson Serialization
-keepattributes *Annotation*
-keepclassmembers class * {
    @com.google.gson.annotations.SerializedName <fields>;
}
-keep class com.google.gson.Gson { *; }

# Navigation & UI
-keep public class * extends androidx.fragment.app.Fragment
-keep public class * extends android.app.Activity

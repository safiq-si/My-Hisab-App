# Preserve Room database implementation and entities under R8 shrinking
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Preserve Kotlin metadata for coroutines/Room reflection if needed
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Add project specific ProGuard rules here.
# By default, the flags in this file are appended to flags specified
# in C:\Users\arefin\AppData\Local\Android\Sdk/tools/proguard/proguard-android.txt
# You can edit the include path and order by changing the proguardFiles
# directive in build.gradle.

# Room Keep Rules
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# Data Models Keep Rules
-keep class com.example.mybazar.data.** { *; }

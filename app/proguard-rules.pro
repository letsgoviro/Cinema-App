# Add project specific ProGuard rules here.
# Retrofit
-keepattributes Signature
-keepattributes *Annotation*
-keep class com.example.cinemaapp.models.** { *; }
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }

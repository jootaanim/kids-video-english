# Keep AdMob SDK classes referenced by manifest
-keep class com.google.android.gms.ads.** { *; }
-dontwarn com.google.android.gms.ads.**

# Keep model/data classes used with JSON reflection-free code
-keep class com.jootaanim.kidsvideoenglish.data.** { *; }
-keep class com.jootaanim.kidsvideoenglish.ai.** { *; }

# Keep R8 memory use low on small build machines (shrink/obfuscate only, no optimization passes)
-dontoptimize

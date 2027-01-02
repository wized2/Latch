# Latch itself needs no keep rules: manifest components are kept by the build, and rules are read with org.json.
-keep class rikka.shizuku.** { *; }
-dontwarn rikka.shizuku.**
-dontwarn kotlinx.**

# TAPAK v2.0 — file ini dirujuk app/build.gradle tapi sebelumnya TIDAK ADA
# (build release gagal). Aturan minimal: jaga model Gson + OSMDroid.
-keep class com.tapak.tracker.ActivityModel { *; }
-keep class com.tapak.tracker.ActivityModel$RoutePoint { *; }
-keep class org.osmdroid.** { *; }
-keepattributes Signature

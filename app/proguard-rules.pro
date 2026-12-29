# MediaPipe / TensorFlow Lite
-keep class com.google.mediapipe.** { *; }
-dontwarn com.google.mediapipe.**
-dontwarn org.tensorflow.**
-dontwarn com.google.android.datatransport.**

# Mantém classes de modelo de acordo com a licença
-keepattributes *Annotation*, InnerClasses

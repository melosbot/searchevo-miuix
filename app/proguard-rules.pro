# Keep Kotlin metadata and enums for serialization & reflection
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
-dontnote kotlinx.serialization.AnnotationsKt

# Keep all app data models, enums, and serializers intact
-keep class com.searchevo.miuix.data.** { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep ViewModels for reflection instantiation
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Keep MIUIX Blur / Glass / Material shader & runtime internals (allow unused icons to shrink)
-keep class top.yukonga.miuix.kmp.blur.** { *; }
-keep class top.yukonga.miuix.kmp.glass.** { *; }
-keep class top.yukonga.miuix.kmp.material.** { *; }
-keep class top.yukonga.miuix.kmp.theme.** { *; }
-dontwarn top.yukonga.miuix.kmp.**

# Keep ZXing, CameraX, CopyEVO PaddleOCR / ONNX Runtime / OpenCV
-keep class com.google.zxing.** { *; }
-keep class androidx.camera.** { *; }
-keep class com.paddle.ocr.** { *; }
-keep class com.searchevo.miuix.ocr.PaddleOcrProcessService { *; }
-keep class ai.onnxruntime.** { *; }
-keep class org.opencv.** { *; }
-dontwarn ai.onnxruntime.**
-dontwarn org.opencv.**

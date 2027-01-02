# Keep Kotlin metadata and enums for serialization & reflection
-keepattributes *Annotation*, InnerClasses, Signature, RuntimeVisibleAnnotations
-dontnote kotlinx.serialization.AnnotationsKt

# Keep serializable data models, enums, and Shizuku AIDL/UserService (allow business classes to shrink & optimize)
-keep @kotlinx.serialization.Serializable class com.searchevo.miuix.data.** { *; }
-keepclassmembers class com.searchevo.miuix.data.** {
    *** Companion;
    *** serializer(...);
}
-keep class com.searchevo.miuix.data.IShizukuShellService** { *; }
-keep class com.searchevo.miuix.data.ShizukuShellUserService { *; }
-keep class org.lsposed.hiddenapibypass.** { *; }
-dontwarn org.lsposed.hiddenapibypass.**
-keepclassmembers enum com.searchevo.miuix.data.* {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep ViewModels for reflection instantiation
-keep class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}

# Keep MIUIX Blur / Glass / Material shader & runtime internals
-keep class top.yukonga.miuix.kmp.blur.** { *; }
-keep class top.yukonga.miuix.kmp.glass.** { *; }
-keep class top.yukonga.miuix.kmp.material.** { *; }
-keep class top.yukonga.miuix.kmp.theme.** { *; }
-dontwarn top.yukonga.miuix.kmp.**

# Keep PaddleOCR SDK, ONNX Runtime, and OpenCV native/core bindings (allow unused OpenCV/ZXing modules to shrink)
-keep class com.paddle.ocr.** { *; }
-keep class ai.onnxruntime.** { *; }
-keep class org.opencv.core.** { *; }
-keep class org.opencv.imgproc.** { *; }
-keep class org.opencv.android.** { *; }
-keepclasseswithmembers class org.opencv.** {
    native <methods>;
}
-dontwarn ai.onnxruntime.**
-dontwarn org.opencv.**

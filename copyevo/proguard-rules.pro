-keep class ai.onnxruntime.** { *; }
-keepclasseswithmembers class org.opencv.** {
    native <methods>;
}
-keep class com.paddle.ocr.** { *; }
-keep class com.jwg.copyevo.screenContent.screenshot.CaptureScreenService { *; }

-keep class top.yukonga.miuix.kmp.blur.** { *; }
-keep class top.yukonga.miuix.kmp.material.** { *; }
-keep class top.yukonga.miuix.kmp.theme.** { *; }
-dontwarn top.yukonga.miuix.kmp.**
-dontwarn ai.onnxruntime.**
-dontwarn org.opencv.**

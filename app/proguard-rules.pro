# Keep line numbers, annotations, signatures, exceptions, parameter names, and inner classes
# for transparent, Play Protect-friendly release builds and clean crash diagnostics.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-keepparameternames

# Preserve readable class and member names within Sound Box India's own package while allowing
# R8 to shrink unused code and resources cleanly (no deceptive renaming or repackaging).
-keepnames class com.soundbox.india.** { *; }

# Core Android entry points (Application, Activity, Services, BroadcastReceivers)
-keep public class com.soundbox.india.SoundboxApp { *; }
-keep public class com.soundbox.india.MainActivity { *; }
-keep public class com.soundbox.india.PaymentPopupActivity { *; }
-keep public class com.soundbox.india.detection.PaymentNotificationListener { *; }
-keep public class com.soundbox.india.detection.PaymentMonitorService { *; }
-keep public class com.soundbox.india.detection.BootReceiver { *; }

# ViewModel & AndroidViewModel constructors (prevent R8 from stripping reflection-invoked constructors)
-keep class com.soundbox.india.ui.AppViewModel {
    public <init>(android.app.Application);
    *;
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
    public <init>(androidx.lifecycle.SavedStateHandle);
}

# DI Container, Detection, Parsing & Domain pipelines
-keep class com.soundbox.india.di.** { *; }
-keep class com.soundbox.india.detection.** { *; }
-keep class com.soundbox.india.parsing.** { *; }
-keep class com.soundbox.india.domain.** { *; }

# Android Keystore & AES-256-GCM cryptography
-keep class com.soundbox.india.core.security.** { *; }
-keep class android.security.keystore.** { *; }
-keep class javax.crypto.** { *; }
-keep class java.security.** { *; }
-dontwarn javax.crypto.**
-dontwarn android.security.keystore.**

# Domain & Core Models (Room, DataStore, JSON backups, Update checker)
-keep class com.soundbox.india.core.model.** { *; }
-keep class com.soundbox.india.core.common.** { *; }
-keep class com.soundbox.india.update.** { *; }
-keep class com.soundbox.india.data.** { *; }

# Room entities, DAOs, generated _Impl classes, and encrypted TypeConverters
-keep class com.soundbox.india.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.RoomDatabase_Impl { *; }
-dontwarn androidx.room.paging.**

# DataStore Preferences & Protobuf runtime
-keep class androidx.datastore.** { *; }
-dontwarn androidx.datastore.**

# BiometricPrompt / FragmentActivity / System Screen Lock
-keep class androidx.biometric.** { *; }
-keep class androidx.fragment.app.** { *; }
-dontwarn androidx.biometric.**

# TextToSpeech, AudioManager & LoudnessEnhancer
-keep class com.soundbox.india.tts.** { *; }
-keep class android.speech.tts.** { *; }
-keep class android.media.audiofx.LoudnessEnhancer { *; }

# QR Code (ZXing) & PDF Report generation
-keep class com.google.zxing.** { *; }
-keep class android.graphics.pdf.PdfDocument { *; }
-dontwarn com.google.zxing.**

# JSON parsing
-keep class org.json.** { *; }

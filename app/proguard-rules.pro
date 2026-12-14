# Keep line numbers, annotations, signatures, and inner classes for clean release diagnostics.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# Core Android entry points (Application, Activity, Services, BroadcastReceivers)
-keep public class dev.soundbox.local.SoundboxApp { *; }
-keep public class dev.soundbox.local.MainActivity { *; }
-keep public class dev.soundbox.local.PaymentPopupActivity { *; }
-keep public class dev.soundbox.local.detection.PaymentNotificationListener { *; }
-keep public class dev.soundbox.local.detection.PaymentMonitorService { *; }
-keep public class dev.soundbox.local.detection.BootReceiver { *; }

# ViewModel & AndroidViewModel constructors (prevent R8 from stripping reflection-invoked constructors)
-keep class dev.soundbox.local.ui.AppViewModel {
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
-keep class dev.soundbox.local.di.** { *; }
-keep class dev.soundbox.local.detection.** { *; }
-keep class dev.soundbox.local.parsing.** { *; }
-keep class dev.soundbox.local.domain.** { *; }

# Android Keystore & AES-256-GCM cryptography
-keep class dev.soundbox.local.core.security.** { *; }
-keep class android.security.keystore.** { *; }
-keep class javax.crypto.** { *; }
-keep class java.security.** { *; }
-dontwarn javax.crypto.**
-dontwarn android.security.keystore.**

# Domain & Core Models (Room, DataStore, JSON backups, Update checker)
-keep class dev.soundbox.local.core.model.** { *; }
-keep class dev.soundbox.local.core.common.** { *; }
-keep class dev.soundbox.local.update.** { *; }
-keep class dev.soundbox.local.data.** { *; }

# Room entities, DAOs, generated _Impl classes, and encrypted TypeConverters
-keep class dev.soundbox.local.data.db.** { *; }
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
-keep class dev.soundbox.local.tts.** { *; }
-keep class android.speech.tts.** { *; }
-keep class android.media.audiofx.LoudnessEnhancer { *; }

# QR Code (ZXing) & PDF Report generation
-keep class com.google.zxing.** { *; }
-keep class android.graphics.pdf.PdfDocument { *; }
-dontwarn com.google.zxing.**

# JSON parsing
-keep class org.json.** { *; }

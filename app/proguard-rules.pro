# Standard, clean R8 rules for Sound Box India (com.soundbox.india).
# Keeps readable package names and stack trace metadata without aggressive scrambling.
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions
-keepparameternames
-keepnames class com.soundbox.india.** { *; }

# Android entry points (Application, Activities, Services, BroadcastReceivers)
-keep public class com.soundbox.india.SoundboxApp { *; }
-keep public class com.soundbox.india.MainActivity { *; }
-keep public class com.soundbox.india.PaymentPopupActivity { *; }
-keep public class com.soundbox.india.detection.PaymentNotificationListener { *; }
-keep public class com.soundbox.india.detection.PaymentMonitorService { *; }
-keep public class com.soundbox.india.detection.BootReceiver { *; }

# ViewModel & AndroidViewModel constructors
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
    public <init>(androidx.lifecycle.SavedStateHandle);
}

# Room database & generated _Impl classes
-keep class com.soundbox.india.data.db.** { *; }
-keep class * extends androidx.room.RoomDatabase { *; }
-keep class * extends androidx.room.RoomDatabase_Impl { *; }
-dontwarn androidx.room.paging.**

# Persisted enums (Enum.valueOf)
-keep enum com.soundbox.india.core.model.ThemeMode { *; }
-keep enum com.soundbox.india.core.model.TransactionSource { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Android Keystore, Biometric, DataStore, TTS, PDF & QR (ZXing)
-dontwarn javax.crypto.**
-dontwarn android.security.keystore.**
-dontwarn androidx.datastore.**
-dontwarn androidx.biometric.**
-dontwarn com.google.zxing.**
-keepclassmembers class androidx.biometric.** { *; }
-keep class com.google.zxing.EncodeHintType { *; }
-keep class com.google.zxing.BarcodeFormat { *; }
-keep class com.google.zxing.qrcode.decoder.ErrorCorrectionLevel { *; }

# ==============================================================================
# Sound Box India (com.soundbox.india) — Aggressive R8 Obfuscation & Stability
# ==============================================================================

# 1. Aggressive scrambling, package flattening, and metadata stripping
-repackageclasses 'o'
-allowaccessmodification
-overloadaggressively
-renamesourcefileattribute SourceFile
-optimizationpasses 5

# Keep only runtime-essential attributes (strip LocalVariableTable / parameter names / filenames)
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod,Exceptions

# 2. Strip all Android Log & AppLog diagnostic calls from release bytecode
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
    public static int w(...);
    public static int e(...);
    public static int wtf(...);
    public static java.lang.String getStackTraceString(...);
}

-assumenosideeffects class com.soundbox.india.core.common.AppLog {
    public static void warn(...);
}

# 3. Manifest-declared Android entry points (keep exact component names & constructors only;
#    internal fields and helper methods remain eligible for R8 optimization/obfuscation)
-keep public class com.soundbox.india.SoundboxApp {
    public <init>();
}
-keep public class com.soundbox.india.MainActivity {
    public <init>();
}
-keep public class com.soundbox.india.PaymentPopupActivity {
    public <init>();
}
-keep public class com.soundbox.india.detection.PaymentNotificationListener {
    public <init>();
}
-keep public class com.soundbox.india.detection.PaymentMonitorService {
    public <init>();
}
-keep public class com.soundbox.india.detection.BootReceiver {
    public <init>();
}

# 4. Persisted enums read via Enum.valueOf(String) in Room / DataStore
-keep enum com.soundbox.india.core.model.ThemeMode { *; }
-keep enum com.soundbox.india.core.model.TransactionSource { *; }
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# 5. Room database reflective implementation lookup (Class.forName("<db>_Impl"))
-keep class com.soundbox.india.data.db.SoundboxDatabase { *; }
-keep class com.soundbox.india.data.db.SoundboxDatabase_Impl {
    public <init>();
}
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class * extends androidx.room.RoomDatabase_Impl {
    public <init>();
}
-dontwarn androidx.room.paging.**

# 6. ViewModel & AndroidViewModel standard constructors
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>();
    public <init>(androidx.lifecycle.SavedStateHandle);
}

# 7. Platform & library runtime targets (Android Keystore, BiometricPrompt, TTS, PDF, ZXing, DataStore)
-dontwarn javax.crypto.**
-dontwarn android.security.keystore.**
-dontwarn androidx.datastore.**
-dontwarn androidx.biometric.**
-dontwarn com.google.zxing.**
-keepclassmembers class androidx.biometric.** { *; }
-keep class com.google.zxing.EncodeHintType { *; }
-keep class com.google.zxing.BarcodeFormat { *; }
-keep class com.google.zxing.qrcode.decoder.ErrorCorrectionLevel { *; }

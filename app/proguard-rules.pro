# Kboard Release R8 / ProGuard Rules

# Preserve Android entry points referenced by AndroidManifest.xml and method.xml
-keep public class com.example.MainActivity { *; }
-keep public class com.example.ime.MyanmarInputMethodService { *; }

# Keep Compose ViewModel constructors instantiated via reflection
-keepclassmembers class * extends androidx.lifecycle.ViewModel {
    public <init>(...);
}
-keepclassmembers class * extends androidx.lifecycle.AndroidViewModel {
    public <init>(android.app.Application);
}

# Preserve readable line numbers for Play Console crash reports
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

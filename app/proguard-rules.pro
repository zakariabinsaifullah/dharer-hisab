# Project-specific R8 rules.
# Most AndroidX, Hilt and kotlinx.serialization rules ship inside their libraries.

# Strip verbose logging from release builds so names and amounts never reach Logcat.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

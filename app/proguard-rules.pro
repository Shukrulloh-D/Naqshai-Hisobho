# The app uses no reflection-based serialization; default optimize rules are enough.
# Strip debug logging from release builds.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
}

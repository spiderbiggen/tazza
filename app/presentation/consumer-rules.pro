# ML Kit, which has the barcode scanner, makes its registrars by reflection. The rule in its own
# libraries keeps only the classes, and R8 then removes their constructors: the app crashes when a
# scan starts.
-keepclassmembers class * implements com.google.firebase.components.ComponentRegistrar {
    public <init>();
}

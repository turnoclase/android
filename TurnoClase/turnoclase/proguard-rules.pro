# Reglas ProGuard/R8 específicas del módulo.
#
# La base común es proguard-android-optimize.txt (referenciada en build.gradle) y las
# consumer rules que las propias librerías (Firebase, Play Services, Compose, Kotlin...)
# llevan empaquetadas en sus AARs, que cubren sus usos internos por reflexión.
#
# Añadir aquí solo reglas -keep estrictamente necesarias (a nivel de clase o miembro,
# nunca de paquete completo) y probadas contra el build release: los -keep amplios
# bloquean la ofuscación y el shrinking que mide Google Play.

# Algunas librerías leen anotaciones y firmas de tipos en tiempo de ejecución.
-keepattributes *Annotation*
-keepattributes Signature

# Eliminar las llamadas de depuración a android.util.Log en release.
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** w(...);
    public static *** v(...);
    public static *** i(...);
}

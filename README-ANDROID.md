# CUERVOS TV Android — prototipo 0.1
Rama de desarrollo independiente. La rama main conserva las páginas legales.
Aplicación nativa Java, Android 6+, paisaje, cámara y micrófono, RTMPS configurable (sin guardar credenciales), resolución 480p/720p/1080p, reloj y marcador con 3 temas. El marcador se compone en el video con un filtro OpenGL de RootEncoder. El icono vectorial es provisional. No incluye inicio de sesión de Meta, escudos personalizados ni transmisión en segundo plano. No inicia transmisiones sin confirmación explícita. Utiliza únicamente destinos y cuentas autorizados y respeta los permisos de las personas grabadas.
## Compilar
JDK 17, Android SDK 36, Gradle 8.11.1. Abrir en Android Studio o ejecutar `gradle :app:assembleDebug`. El APK aparecerá en app/build/outputs/apk/debug. Dependencia RootEncoder 2.6.7 (Apache 2.0): https://github.com/pedroSG94/RootEncoder
## Validación pendiente
Compilar; comprobar permisos, cámara, sonido, reloj, marcador incrustado, pausa al salir de la app y transmisión de prueba autorizada. No usar como versión de producción hasta validar. El registro de Google Play requiere firma de publicación y revisión de privacidad y requisitos de la plataforma.

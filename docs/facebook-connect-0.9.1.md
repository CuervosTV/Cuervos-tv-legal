# Facebook Connect — 0.9.1, preparación de interfaz

La pantalla es accesible desde Directo y cámara, o al iniciar sin destino configurado. No incorpora SDK de Meta, login real, tokens, recuperación de páginas ni creación/finalización automática de directos. El botón de inicio de sesión permanece deshabilitado y explica el requisito de integración oficial. La conexión RTMPS anterior se conserva. No se simulan páginas ni sesiones.

Siguiente etapa, bajo gestión del responsable adulto autorizado: revisar documentación vigente de Meta, registrar la aplicación y la identidad de Android, obtener los permisos y revisiones necesarios, respetar elegibilidad y reglas de edad, diseñar manejo seguro de credenciales y revocación, validar páginas autorizadas y consentimiento explícito, y probar creación y cierre de directos en un entorno autorizado. No incluir secretos de aplicación en APK o repositorio. No habilitar login sin completar requisitos. Actualizar avisos de privacidad antes de conectar cuentas.

QA: abrir pantalla desde menú y desde iniciar sin clave; comprobar login deshabilitado, ausencia de páginas ficticias y contraseñas; verificar que RTMPS manual anterior sigue accesible y que no se modifica el diseño ni se emite automáticamente. Compilación y prueba física pendientes.

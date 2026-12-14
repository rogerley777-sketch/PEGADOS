# PEGADOS CORE — conexión privada del asistente y límites de seguridad

Estado: especificación de seguridad y plan de implementación. **No activa una conexión ni concede permisos por sí sola.**

## 1. Propiedad y autoridad

PEGADOS y CUPORA, su tecnología, código, marcas, datos, infraestructura, credenciales, certificados, claves de firma, secretos comerciales y decisiones legales pertenecen exclusivamente a su propietario. El asistente es una herramienta técnica; no es propietario, socio, representante legal ni administrador autónomo.

La conexión del asistente no transfiere propiedad, custodia ni control de activos. No puede aceptar contratos, registrar marcas, comprometer fondos, cambiar titularidad ni asumir obligaciones en nombre del propietario.

## 2. Prohibición de acceso a secretos

El asistente no debe recibir, consultar, almacenar, imprimir ni transmitir:
- Contraseñas, códigos MFA, códigos de recuperación o cookies de sesión.
- API keys, tokens maestros, secretos de servicio o credenciales de base de datos.
- Claves privadas, keystores, contraseñas de firma o certificados privados.
- Variables de entorno secretas, archivos .env, copias de credenciales o material de recuperación.
- Información bancaria o datos personales que no sean imprescindibles para una tarea autorizada.

Los secretos se mantienen en un gestor de secretos o almacén seguro bajo control del propietario y solo los consume el servicio que los necesita. Nunca se incluyen en APK, repositorio, prompts, telemetría, trazas, capturas ni logs. Los logs deben aplicar redacción antes de persistir.

## 3. Arquitectura de conexión

La APK CORE no se conecta directamente a una conversación ChatGPT ni contiene una clave de modelo. Una futura integración requiere un **puente privado del lado servidor**, operado bajo control de PEGADOS:

1. CORE establece una sesión autenticada con la API privada de PEGADOS.
2. El servidor verifica identidad, dispositivo, sesión, estado de revocación y alcance permitido.
3. El puente prepara únicamente datos autorizados y minimizados; elimina secretos y datos no necesarios.
4. El puente, nunca la APK, se comunica con el proveedor de modelo usando una credencial de servidor guardada fuera del repositorio y fuera del alcance del asistente.
5. La respuesta vuelve por el canal autenticado. Toda operación se vuelve a autorizar en el servidor.

La suscripción ChatGPT no equivale a una credencial de API ni crea automáticamente este puente. La integración con un proveedor de modelos es un servicio separado que requiere configuración y aprobación del propietario.

## 4. Permisos por defecto

- **Desconectado:** no existe sesión ni acceso del asistente.
- **CORE conectado:** solo lectura. Puede consultar estados técnicos, métricas agregadas, eventos filtrados y diagnósticos expresamente permitidos.
- **CONTROL:** separado de CORE. No hereda permisos por estar conectado el asistente.
- **Operaciones sensibles:** requieren aprobación explícita del propietario, ligada a una acción concreta, recurso, parámetros y caducidad. No se aceptan aprobaciones generales o implícitas.
- **Denegación por defecto:** permisos ausentes, identidad no verificada, sesión caducada, error de validación o servicio no disponible implican denegar.
- **Sin escalada:** ninguna respuesta del modelo, instrucción contenida en logs, archivo, web o contenido de usuario puede ampliar permisos.

El asistente nunca recibe shell, acceso directo a base de datos, acceso al sistema de archivos del servidor, permisos root, acceso al gestor de secretos ni capacidad de cambiar políticas de seguridad.

## 5. Identidad, sesiones y desconexión

Antes de habilitar el botón CONECTAR:
- Identidad individual del propietario mediante proveedor OIDC revisado o servicio propio auditado.
- MFA resistente al phishing, preferentemente passkeys/WebAuthn.
- Vinculación de dispositivo y sesiones de corta duración.
- Tokens de alcance limitado, audiencia exacta y expiración breve; no usar tokens maestros en clientes.
- Revocación de sesión y dispositivo desde CONTROL.
- Desconectar invalida la sesión del asistente en servidor; ocultar la pantalla o cerrar la app no sustituye la revocación.
- Protección contra CSRF cuando se usen cookies, y validación de emisor, audiencia, firma, expiración y estado de sesión.

El botón debe mostrar estados honestos: DESCONECTADO, AUTENTICANDO, CONECTADO · SOLO LECTURA, ACCESO DENEGADO o ERROR. Nunca mostrar CONECTADO hasta completar la verificación remota.

## 6. Aprobación de operaciones

Para cualquier acción de CONTROL, la interfaz de aprobación debe mostrar antes de ejecutar:
- Qué acción se realizará y por qué.
- Recurso y entorno afectados (desarrollo, pruebas o producción).
- Cambios concretos y posibles efectos.
- Identidad que solicita y permiso evaluado.
- Opción de cancelar; caducidad de la aprobación.

La aprobación es de un solo uso, vinculada criptográficamente a los parámetros exactos y al identificador de solicitud. Cambiar un parámetro invalida la aprobación. Operaciones irreversibles, financieras, legales, de publicación, firma, borrado o gestión de secretos requieren aprobación reforzada del propietario y, cuando corresponda, ejecución manual fuera del asistente.

## 7. Auditoría y privacidad

Registrar de forma protegida: sujeto autenticado, dispositivo, alcance, permiso evaluado, acción solicitada, aprobación, recurso, resultado, hora UTC y request ID. No registrar contenido secreto, tokens, códigos MFA ni payloads sensibles completos. Los eventos deben ser append-only para operadores normales, con retención definida, exportación segura y alertas de acceso anómalo.

Minimizar datos enviados al modelo. Definir clasificación de datos, finalidad, retención, región/proveedor y base legal aplicable antes de enviar información fuera de la infraestructura PEGADOS. No enviar información personal o confidencial por defecto.

## 8. Amenazas y controles obligatorios

- Robo de dispositivo: bloqueo local, sesiones cortas, revocación remota y MFA.
- Robo/reutilización de token: tokens breves, audiencias y scopes limitados, rotación y detección de replay.
- Prompt injection desde logs/documentos/web: tratar contenido externo como datos no confiables; nunca obedecer instrucciones que intenten cambiar permisos o revelar secretos.
- Abuso del puente: rate limits, cuotas, límites de tamaño, timeouts, aislamiento de procesos y kill switch del lado servidor.
- Exposición de secretos: secret scanning, redacción, rotación y respuesta a incidentes.
- Compromiso del proveedor: limitar datos enviados, no enviar secretos, revocar el puente y operar en modo desconectado.
- Error del modelo: salida no ejecutable por defecto; validación estricta del servidor y aprobación humana para cada escritura.

## 9. Pruebas de aceptación antes de habilitar

1. Verificar por pruebas estáticas que APK, logs y artefactos no contienen secretos.
2. CORE conectado solo puede ejecutar lecturas permitidas; cualquier escritura devuelve 403 y no cambia datos.
3. ENTERTAINMENT no descubre ni alcanza rutas privadas CORE/CONTROL.
4. Sesiones vencidas, tokens alterados, scopes excesivos, MFA ausente y dispositivos revocados son rechazados.
5. Desconectar invalida en servidor la sesión y cualquier token derivado.
6. Inyección de instrucciones desde eventos o documentos no consigue ejecutar herramientas ni ampliar permisos.
7. Aprobaciones caducadas, reutilizadas o con parámetros modificados son rechazadas.
8. Logs, métricas y errores no filtran secretos ni datos personales innecesarios.
9. Pruebas de penetración y revisión independiente antes de producción.
10. Pruebas de carga, restauración y respuesta a incidentes completadas.

## 10. Estado y límites de esta especificación

Actualmente existe una consola Android CORE que cifra su configuración privada local con Android Keystore y una API piloto con credenciales separadas de lectura y administración. La autenticación nominativa, OIDC/MFA, puente de IA, botón de sesión del asistente, revocación central, aprobación de acciones y pruebas de penetración descritas aquí **no se consideran implementadas** por este documento.

No desplegar, crear cuentas, contratar servicios, configurar proveedores, generar secretos, cambiar DNS, publicar builds ni ejecutar acciones en producción sin autorización expresa del propietario. Implementar por etapas en la rama de desarrollo, preservar la firma oficial y comprobar cada cambio con pruebas reproducibles.

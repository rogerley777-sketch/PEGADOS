# PEGADOS CONTROL — identidad individual de operadores

Estado: diseño de seguridad; no habilita todavía acceso de operadores ni cambia la autenticación actual.

## Objetivo

CONTROL es una superficie privada e independiente. Cada acción administrativa debe poder atribuirse a una identidad autenticada individual, con permisos explícitos y evidencia de auditoría. CORE conserva acceso de solo lectura. La aplicación pública ENTERTAINMENT no contiene rutas, credenciales ni pantallas de CONTROL.

## Estado actual comprobado

- La API piloto utiliza dos secretos distintos: uno de lectura para CORE y otro administrativo compartido para CONTROL.
- La credencial compartida identifica el servicio CONTROL, no a una persona.
- No existe todavía autenticación nominativa, sesiones de operadores, roles individuales ni revocación por operador.
- No se debe mostrar el campo `actor_type=control-admin-credential` como identidad humana.
- La API SQLite actual es piloto de un solo host; no constituye una arquitectura de identidad distribuida.

## Decisión de seguridad

No resolver identidad aceptando `operator`, `user_id`, correo, nombre o rol en el JSON, query string o encabezados arbitrarios del cliente. Esos valores no prueban quién envió la solicitud.

Antes de producción, integrar un proveedor de identidad compatible con OIDC (o un servicio de identidad propio revisado y mantenido por PEGADOS) con:
- MFA obligatorio para operadores administrativos; preferir passkeys/WebAuthn cuando el proveedor lo permita.
- Identificador estable e inmutable del sujeto autenticado (`sub`) emitido por el proveedor.
- Validación de emisor, audiencia, firma, expiración y estado de sesión en el servidor.
- Sesiones cortas, rotación y revocación; cookies `HttpOnly`, `Secure`, `SameSite` y protección CSRF si se usa sesión web.
- Autorización por roles y permisos del lado servidor, denegación por defecto y privilegio mínimo.
- Separación entre lectura CORE y acciones de CONTROL; ninguna sesión de CORE puede ejecutar escrituras.
- Registro de actor autenticado, permiso evaluado, acción, recurso, resultado, hora y correlación de solicitud.
- Reautenticación/confirmación para acciones de alto impacto y revocación inmediata de operadores.
- Secretos y claves fuera del repositorio, APK, logs y almacenamiento público.

## Roles iniciales propuestos

| Rol | Permiso |
|---|---|
| `founder_owner` | Administración total de CONTROL; alta/baja de operadores y asignación de roles. |
| `security_admin` | Gestión de seguridad y revocación, sin transferir propiedad. |
| `operator_readonly` | Consulta de estado e historial; sin escrituras. |
| `operator_support` | Acciones operativas expresamente permitidas, sin gestionar identidades ni seguridad. |

La cuenta propietaria debe estar protegida con MFA resistente al phishing y un procedimiento de recuperación fuera de banda. No crear cuentas iniciales ni asignar roles por defecto hasta que el propietario apruebe el proveedor y el procedimiento de bootstrap.

## Modelo de auditoría

Una acción aceptada debe registrar como mínimo:
- `actor_subject`: sujeto autenticado verificado, nunca texto suministrado libremente por el cliente.
- `actor_role` y `permission`: rol/permiso efectivo evaluado en el servidor.
- `action`, `resource`, `previous_state`, `new_state`, `result`.
- `request_id` y fecha UTC.
- `auth_method` y contexto MFA, sin almacenar tokens, códigos MFA ni secretos.

Los registros deben ser de solo anexado para operadores ordinarios, con retención y exportación a almacenamiento protegido. Las correcciones se registran como eventos nuevos; no se reescribe la historia silenciosamente.

## Secuencia de implementación y aceptación

1. Elegir proveedor de identidad y definir dominio privado, callback HTTPS y propietario inicial. No desplegar todavía.
2. Crear adaptador de validación OIDC y pruebas negativas: token vencido, firma incorrecta, emisor/audiencia erróneos, sesión revocada y ausencia de MFA.
3. Incorporar tabla de operadores/roles con migración aditiva, permisos denegados por defecto y pruebas de aislamiento.
4. Sustituir la atribución de credencial compartida por el sujeto verificado en auditoría. Mantener compatibilidad solo durante una migración controlada y con fecha de retiro.
5. Añadir sesiones, CSRF, revocación, recuperación y confirmación de acciones sensibles.
6. Revisar amenazas, ejecutar pruebas de integración y seguridad y verificar que CORE no puede escribir y ENTERTAINMENT no puede descubrir CONTROL.

## Puertas de aceptación

- Ningún endpoint acepta identidad o rol autodeclarado.
- Operadores distintos producen sujetos de auditoría distintos y verificables.
- Un operador sin permiso recibe 403 y no modifica estado ni genera un evento de éxito.
- CORE permanece estrictamente de solo lectura.
- Revocar un operador invalida sus sesiones.
- La recuperación del propietario está probada y no depende de una sesión activa.
- Las pruebas, migraciones, backups y restauración pasan antes de cualquier despliegue.

## Límites

Este documento es un diseño, no una afirmación de que OIDC, MFA, CONTROL web, sesiones o roles estén implementados. No crear usuarios, secretos, dominios, infraestructura ni desplegar servicios sin autorización expresa del propietario.

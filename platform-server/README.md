# PEGADOS Platform Server

Primer servicio ejecutable del backend propio de PEGADOS. Java 17, con APIs del JDK y sin SDK ni SaaS en tiempo de ejecución.

## API v1
- `GET /v1/system/health`: estado real del proceso.
- `GET /v1/system/manifest`: manifiesto de componentes.

## Persistencia propia inicial
`PegadosLocalStore` proporciona snapshots locales con reemplazo atómico, lectura, escritura, eliminación y recuperación tras reinicio.

## Identidad y sesiones propias — primitivas iniciales
- Hash de contraseñas PBKDF2-HMAC-SHA256 con salt aleatorio.
- Tokens HMAC-SHA256 con roles y caducidad limitada.
- Registro de sesiones con identificador aleatorio, validación, revocación y persistencia de revocaciones.
- Rechazo de tokens manipulados y sesiones revocadas.

Verificación:
```bash
gradle :platform-server:verifyLocalStore
gradle :platform-server:verifyIdentity
gradle :platform-server:verifySessions
```

## Límites de seguridad
Estas primitivas no constituyen aún un sistema de cuentas listo para producción. Faltan almacenamiento cifrado de usuarios y revocaciones, rotación y custodia de claves, protección contra fuerza bruta, auditoría, TLS, recuperación y pruebas independientes. La clave de firma se inyecta al componente y no se guarda en el repositorio. No exponer autenticación a usuarios hasta completar esos controles.

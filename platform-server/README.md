# PEGADOS Platform Server

Primer servicio ejecutable del backend propio de PEGADOS. Java 17, con APIs del JDK y sin SDK ni SaaS en tiempo de ejecución.

## API v1
- `GET /v1/system/health`: estado real del proceso.
- `GET /v1/system/manifest`: manifiesto de componentes.

## Persistencia propia inicial
`PegadosLocalStore` proporciona snapshots locales con reemplazo atómico, lectura, escritura, eliminación y recuperación tras reinicio.

## Identidad propia — primitivas iniciales
`PegadosIdentity` incorpora:
- Hash de contraseñas PBKDF2-HMAC-SHA256 con salt aleatorio y 310.000 iteraciones.
- Verificación en tiempo constante del hash.
- Tokens de acceso HMAC-SHA256 con vencimiento máximo de una hora y roles.
- Rechazo de tokens alterados, vencidos o firmados con otra clave.

Verificación local:
```bash
gradle :platform-server:verifyLocalStore
gradle :platform-server:verifyIdentity
```

## Límites de seguridad
Estas son primitivas criptográficas, no un sistema de cuentas listo para producción. Aún faltan almacenamiento seguro de usuarios, rotación y custodia de claves, revocación de sesiones, protección contra fuerza bruta, auditoría, TLS y pruebas independientes de seguridad. No exponer autenticación a usuarios ni declarar CORE conectado hasta completar esos controles.

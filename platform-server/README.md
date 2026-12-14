# PEGADOS Platform Server

Primer servicio ejecutable del backend propio de PEGADOS. Java 17, con APIs del JDK y sin SDK ni SaaS en tiempo de ejecución.

## API v1
- `GET /v1/system/health`: estado real del proceso.
- `GET /v1/system/manifest`: manifiesto de componentes.

## Persistencia e identidad propias
- `PegadosLocalStore`: snapshots locales con reemplazo atómico y recuperación tras reinicio.
- `PegadosIdentity`: PBKDF2-HMAC-SHA256 para contraseñas y tokens HMAC-SHA256 con roles y vencimiento.
- `PegadosSessionRegistry`: sesiones aleatorias, validación y revocación persistente.
- `PegadosEncryptedVault`: bóveda local AES-256-GCM con nonce aleatorio, autenticación de integridad y clave inyectada externamente.

## Verificación
```bash
gradle :platform-server:verifyLocalStore
gradle :platform-server:verifyIdentity
gradle :platform-server:verifySessions
gradle :platform-server:verifyEncryptedVault
```

## Límites de seguridad
La bóveda es un componente local de un solo proceso, no una base de datos distribuida. La clave debe proceder de custodia segura del entorno y no de un archivo del repositorio. Aún faltan gestor de claves con rotación y recuperación, almacenamiento cifrado de cuentas y revocaciones, auditoría operativa, TLS y pruebas independientes. No declarar la plataforma lista para producción hasta cerrar esas brechas.

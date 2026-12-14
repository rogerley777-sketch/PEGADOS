# PEGADOS Platform Server

Backend propio inicial de PEGADOS. Java 17 y APIs del JDK, sin SDK ni SaaS en tiempo de ejecución.

## Componentes implementados
- API v1 de estado y manifiesto.
- Persistencia local con snapshots y reemplazo atómico.
- Hash de contraseñas PBKDF2-HMAC-SHA256.
- Tokens HMAC-SHA256 con roles y vencimiento.
- Registro de sesiones y revocación persistente.
- Bóveda local AES-256-GCM con autenticación de integridad.
- `PegadosKeyRing`: carga de claves versionadas desde variables de entorno, selección de clave activa y conservación de claves anteriores para descifrado durante rotación.

## Configuración del key ring
El proceso debe recibir `PEGADOS_KEYS_B64` como lista separada por comas de pares `id:base64`, cada clave de 32 bytes, y `PEGADOS_ACTIVE_KEY_ID` con el ID activo. Los secretos se configuran en el entorno de despliegue, nunca en Git. No introducir valores reales en commits, issues ni registros.

## Verificación
```bash
gradle :platform-server:verifyLocalStore
gradle :platform-server:verifyIdentity
gradle :platform-server:verifySessions
gradle :platform-server:verifyEncryptedVault
gradle :platform-server:verifyKeyRing
```

## Límites actuales
El key ring es una base para rotación, no un servicio de custodia hardware ni una rotación automática en producción. La bóveda todavía usa una clave inyectada directamente y aún debe integrar el identificador de clave en su formato para descifrar datos antiguos durante rotaciones. Faltan además cifrado de cuentas y revocaciones, TLS, auditoría operativa y pruebas de seguridad independientes.

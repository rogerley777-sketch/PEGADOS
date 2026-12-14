# PEGADOS Platform Server

Primer servicio ejecutable del backend propio de PEGADOS. Java 17, usando APIs incluidas en el JDK, sin SDK ni servicio SaaS en tiempo de ejecución.

## Ejecutar localmente
```bash
gradle :platform-server:run
```
Puerto por defecto: 8080. Puede cambiarse con `PEGADOS_PORT`.

## API v1
- `GET /v1/system/health`: estado real del proceso.
- `GET /v1/system/manifest`: manifiesto de componentes y estado de implementación.

## Persistencia propia inicial
`PegadosLocalStore` implementa almacenamiento local interno mediante snapshots, escritura temporal y reemplazo atómico. Incluye lectura, escritura, eliminación y recuperación tras reinicio. No expone todavía operaciones de escritura por HTTP.

Verificación sin bibliotecas externas:
```bash
gradle :platform-server:verifyLocalStore
```

## Límites explícitos
Este módulo aún no es una base de datos distribuida ni tiene autenticación de usuarios, cifrado en reposo, replicación, migraciones, TLS o despliegue de producción. No exponer endpoints de escritura hasta completar identidad, autorización, auditoría, límites de uso y controles de recuperación. La persistencia local es el primer bloque de ingeniería, no la base de datos final de toda la plataforma.

# PEGADOS Platform Server

Primer servicio ejecutable del backend propio de PEGADOS. Java 17, usando únicamente APIs incluidas en el JDK; no requiere SaaS, SDK externo ni base de datos externa.

## Ejecutar localmente
```bash
gradle :platform-server:run
```

Puerto por defecto: 8080. Puede cambiarse con `PEGADOS_PORT`.

## Rutas v1
- `GET /v1/system/health`: estado real del proceso, uptime y solicitudes atendidas.
- `GET /v1/system/manifest`: manifiesto de componentes y estado de implementación.

## Límites explícitos
Este primer servicio no tiene todavía base de datos, autenticación de usuarios, persistencia, TLS terminación ni despliegue. El endpoint de salud solo confirma que este proceso está vivo; no afirma que la plataforma completa esté sana. No exponerlo directamente a Internet hasta añadir TLS, autenticación, rate limiting, auditoría y despliegue endurecido.

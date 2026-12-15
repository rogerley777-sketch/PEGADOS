# PEGADOS SERVER — despliegue propio (Docker)

Este paquete prepara una ejecución controlada del proceso HTTP. **No despliega nada por sí solo** y no convierte el servidor en producción listo.

## Requisitos del host
- Linux x86_64 o ARM64 compatible con Docker Engine y Docker Compose v2.
- Dominio propio y proxy inverso TLS administrado por el propietario.
- Firewall: el puerto 8080 queda enlazado únicamente a 127.0.0.1; no lo publiques directamente en Internet.
- Un secreto de supervisión único, aleatorio y de al menos 32 caracteres.

## Preparación
1. Copia `.env.example` a `.env` en este directorio del servidor.
2. Sustituye el marcador por un secreto aleatorio generado y custodiado por el propietario. No lo subas al repositorio ni lo compartas en chats.
3. Protege el archivo: `chmod 600 .env`.
4. Desde este directorio ejecuta `docker compose build` y después `docker compose up -d`.
5. Configura el proxy inverso HTTPS para enviar únicamente a `http://127.0.0.1:8080`. Conserva la validación TLS del lado público y no expongas el puerto 8080.
6. Comprueba `docker compose ps` y `docker compose logs --tail=100 pegados-server`. El endpoint público de salud solo demuestra que el proceso responde; no demuestra que DB, identidad, copias o integraciones estén listas.

## Límites actuales — leer antes de desplegar
- La API de supervisión usa un único bearer token compartido. **No es identidad individual del propietario, MFA ni un sistema de roles**. No conectes CONTROL ni habilites operaciones de escritura.
- El historial HTTP ahora se registra en un diario local append-only dentro del volumen persistente Docker (`/var/lib/pegados/audit/events.log`), con límite de 16 MiB, encadenamiento SHA-256 y lectura acotada a los últimos 50 registros autenticados. Cada registro incluye el hash del anterior y su propio hash; las alteraciones detectables hacen fallar la lectura y la siguiente escritura. Esto detecta modificaciones internas, pero no impide que un administrador del host reescriba todo el archivo ni detecta por sí solo la eliminación del sufijo más reciente: para eso hace falta anclar checkpoints fuera del host. Al alcanzar el límite, los nuevos registros no se agregan; el operador debe archivar mediante una copia controlada antes de reanudar. Son eventos técnicos del servidor, no alertas de negocio ni trazas de clientes.
- El adaptador de base de datos de negocio sigue sin configurarse. El diario es local al host; no ofrece replicación, inmutabilidad frente a un administrador del host ni retención/backup automatizados. Inclúyelo en una política de copias cifradas antes de producción.
- Las métricas actuales son del proceso JVM, no de infraestructura, dispositivos, CDN ni servicios externos.
- El contenedor es no-root, filesystem read-only y sin capacidades Linux. El volumen nombrado `pegados-data` persiste únicamente el diario técnico de auditoría. El almacén local de estado y la base de datos de negocio no están conectados a rutas HTTP ni a módulos de producto.
- TLS termina en el proxy inverso; la red entre proxy y proceso se mantiene local al host. Protege el host y el socket local.
- No se han ejecutado pruebas de despliegue en un servidor real ni pruebas de carga, recuperación o alta disponibilidad.

## Operación segura
- Guarda el secreto en el gestor de secretos del host cuando esté disponible; evita dejarlo en historial de shell.
- Rota el secreto si se expone. No reutilices claves de firma Android.
- Antes de producción: sustituir el bearer compartido por identidad OIDC/passkeys y sesiones revocables; conectar autorización de propietario y auditoría con actor real; implementar DB y backups probados; aplicar límites de tasa y observabilidad; probar restauración y carga.
- No uses esta guía como autorización para desplegar, cambiar DNS, abrir firewall o publicar servicios. Requiere aprobación expresa del propietario.

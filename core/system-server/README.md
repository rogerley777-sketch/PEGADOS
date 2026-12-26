# PEGADOS CORE — sistema central propio

Este módulo pertenece al sistema PEGADOS CORE. No depende de GitHub Actions, Supabase, Firebase ni de un proveedor de telemetría. El repositorio puede utilizarse como herramienta de desarrollo, pero no forma parte del funcionamiento en producción.

## Componentes integrados

- CORE Android: consola privada de supervisión.
- CORE API: servicio central privado definido en `server.py`.
- Persistencia: SQLite local en el servidor, sin servicio de base de datos externo.
- Registro: siete dominios tecnológicos. CORE ejecuta comprobaciones locales reales de almacenamiento, integridad SQLite, separación de credenciales y registro de eventos. Los dominios sin adaptador propio permanecen `pending`; la comprobación parcial del host se marca `degraded`.
- Autenticación: CORE usa un secreto de solo lectura; CONTROL usa otro secreto administrativo distinto. Ambos se configuran únicamente en el servidor. No incrustar el token dentro del APK.
- CONTROL: futura interfaz administrativa privada que consumirá esta misma API; no es una aplicación pública separada.

## Requisitos

- Python 3.10 o posterior.
- Un servidor o equipo bajo control operativo de PEGADOS.
- Dos secretos aleatorios distintos de al menos 40 caracteres: uno de solo lectura para CORE y otro de administración para CONTROL.
- Para acceso remoto, dominio y TLS terminados en un proxy HTTPS propio.

## Ejecución local de prueba

```sh
export PEGADOS_CORE_READ_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(48))')"
export PEGADOS_CONTROL_ADMIN_TOKEN="$(python3 -c 'import secrets; print(secrets.token_urlsafe(48))')"
export PEGADOS_CORE_BIND="127.0.0.1"
export PEGADOS_CORE_PORT="8787"
python3 server.py
```

Comprobación local de salud:

```sh
curl http://127.0.0.1:8787/health
```

Consulta autenticada:

```sh
curl -H "Authorization: Bearer $PEGADOS_CORE_READ_TOKEN" http://127.0.0.1:8787/v1/core/overview
```

## Seguridad y despliegue

- El servicio escucha en `127.0.0.1` por defecto; no exponer el puerto directamente a Internet.
- Para acceso remoto, publicar únicamente mediante HTTPS/TLS en infraestructura administrada por PEGADOS.
- Guardar el secreto en un archivo de entorno con permisos restrictivos; nunca en Git, el APK, capturas o logs.
- Mantener el archivo SQLite y sus respaldos en almacenamiento persistente con acceso limitado.
- La ruta `/health` no revela información operativa. El resumen y las actualizaciones requieren autenticación.
- Las fuentes de cada dominio deben conectarse y probarse individualmente antes de marcar su estado como online.

## API

- `GET /health`: salud básica del proceso.
- `GET /v1/core/overview`: estado de los siete dominios y comprobaciones locales del servidor; requiere Bearer token.
- `GET /v1/core/events?limit=50`: historial autenticado de eventos, máximo 100 registros; requiere Bearer token.
- `POST /v1/core/domains/{01..07}/status`: registra una comprobación autenticada con `status`, `source` y `detail`.

Estados permitidos: `pending`, `online`, `degraded`, `offline`.

## Instalación en infraestructura controlada por PEGADOS

Ejemplo para un servidor Linux administrado por PEGADOS:

```sh
sudo useradd --system --home /opt/pegados --shell /usr/sbin/nologin pegados
sudo install -d -o pegados -g pegados -m 0750 /opt/pegados/core-system/server/data
sudo install -d -o root -g pegados -m 0750 /etc/pegados
sudo install -o pegados -g pegados -m 0750 core/system-server/server.py /opt/pegados/core-system/server/server.py
sudo install -o root -g root -m 0644 core/system-server/pegados-core.service /etc/systemd/system/pegados-core.service
sudo sh -c 'printf "PEGADOS_CORE_READ_TOKEN=%s\\nPEGADOS_CONTROL_ADMIN_TOKEN=%s\\nPEGADOS_CORE_BIND=127.0.0.1\\nPEGADOS_CORE_PORT=8787\\nPEGADOS_CORE_DB=/opt/pegados/core-system/server/data/core.db\\n" "$(openssl rand -hex 32)" "$(openssl rand -hex 32)" > /etc/pegados/core.env'
sudo chown root:pegados /etc/pegados/core.env
sudo chmod 0640 /etc/pegados/core.env
sudo systemctl daemon-reload
sudo systemctl enable --now pegados-core
sudo systemctl status pegados-core
```

Este procedimiento crea una identidad de servicio restringida, una base SQLite persistente y un secreto aleatorio que no se guarda en el repositorio. El puerto queda enlazado a localhost. La app CORE utiliza PEGADOS_CORE_READ_TOKEN y CONTROL debe utilizar PEGADOS_CONTROL_ADMIN_TOKEN. Para que un teléfono acceda de forma remota, falta configurar un dominio y un proxy HTTPS/TLS en infraestructura controlada por PEGADOS; no se debe abrir el puerto 8787 directamente a Internet.

## Estado actual

El código del servidor queda incorporado al sistema fuente de PEGADOS CORE. Todavía requiere desplegarse en un servidor bajo control de PEGADOS, configurar el secreto, TLS y almacenamiento persistente. Los chequeos locales de CORE ya están implementados; los adaptadores específicos de arquitectura completa, motor/clientes y despliegues siguen pendientes. Hasta entonces, la consola debe mostrar telemetría pendiente, no disponibilidad ficticia.

## Protección de concurrencia del proceso

- El servidor limita los hilos de atención por proceso mediante `PEGADOS_CORE_MAX_CONCURRENT_REQUESTS`.
- Valor predeterminado: `64`; rango permitido: `1` a `512`. Si el valor está fuera del rango, el proceso no inicia.
- Cuando todos los espacios están ocupados, las nuevas conexiones reciben `503 Service Unavailable` y `Retry-After: 1`; no se crean hilos ilimitados.
- Esta cifra es un límite local por instancia, no una estimación de usuarios concurrentes de PEGADOS. La capacidad internacional exige múltiples instancias detrás de balanceador, base de datos de producción, colas, caché, CDN y pruebas de carga y recuperación.

Configurar el límite en el entorno del servicio, por ejemplo:

```sh
PEGADOS_CORE_MAX_CONCURRENT_REQUESTS=64
```

## Pruebas automatizadas

Desde este directorio:

```sh
python3 -m compileall -q .
python3 -m unittest -v test_server test_backup test_restore
```

GitHub Actions ejecuta estas comprobaciones al cambiar el servidor o sus pruebas en la rama de desarrollo.


### Concurrencia y persistencia del piloto SQLite

El piloto configura WAL, sincronización `FULL`, espera de bloqueo de 10 segundos e índice para el historial de eventos. WAL mejora la coexistencia local de lectores y escritores, pero **no convierte SQLite en una base de datos distribuida**: mantener el archivo en disco local persistente de un solo host; no compartirlo entre réplicas ni colocarlo en un filesystem de red. Para escalar APIs horizontalmente, migrar los datos transaccionales a PostgreSQL administrado por PEGADOS y probar migraciones, pool de conexiones, backups y restauración antes de producción.



## Copias de seguridad y restauración verificada

Crear una copia consistente y validada de la base SQLite del piloto:

```sh
python3 backup.py
```

La copia se escribe primero en un archivo temporal del mismo directorio, se valida con `PRAGMA integrity_check`, recibe permisos `0600` y solo entonces se publica mediante reemplazo atómico. La retención conserva las copias más recientes según `PEGADOS_CORE_BACKUP_KEEP` (por defecto, 14).

Para restaurar, especifica de forma explícita el archivo de respaldo y la ruta de destino. El script valida el origen, crea y vuelve a validar una copia temporal, y reemplaza el destino de forma atómica. El archivo de respaldo original no se modifica:

```sh
PEGADOS_CORE_RESTORE_SOURCE=/ruta/al/backup.sqlite3 \\\
PEGADOS_CORE_RESTORE_DEST=/ruta/de/recuperacion/core.db \\\
python3 restore.py
```

**Precaución:** la restauración reemplaza el archivo indicado en `PEGADOS_CORE_RESTORE_DEST`. Ejecutarla solo con una ruta de destino deliberada, después de detener el servicio que pudiera estar usando esa base. No apunta automáticamente a la base activa ni realiza una restauración en producción por sí sola.

Las pruebas automatizadas verifican integridad, conservación del respaldo, permisos restrictivos, rechazo de archivos corruptos y que un fallo no altere la base de destino.


### Validación estricta de operaciones CONTROL

El endpoint administrativo de actualización de dominios acepta únicamente un objeto JSON. El campo status debe ser uno de los estados permitidos; source debe ser texto no vacío de hasta 80 caracteres; detail debe ser texto de hasta 500 caracteres. Se rechazan tipos JSON inesperados y valores que excedan los límites; no se convierten objetos o listas en texto ni se truncan silenciosamente. También se rechazan campos adicionales y claves JSON duplicadas para evitar interpretaciones ambiguas. La API devuelve un error de validación sin escribir el evento ni modificar el dominio.


### Trazabilidad de cambios administrativos

Cada actualización aceptada por CONTROL registra el estado anterior y el nuevo, el tipo de credencial que autorizó la operación (`control-admin-credential`), el origen y el detalle. La consulta autenticada del historial expone estos campos para auditoría. En esta etapa el servicio identifica la credencial administrativa compartida, no a una persona concreta; la atribución individual requiere incorporar autenticación de operadores y sesiones nominativas antes de producción. La migración de columnas es aditiva y conserva el historial existente.


### Protección de reintentos en CONTROL

Las escrituras administrativas admiten el encabezado opcional `Idempotency-Key` (16–128 caracteres: letras, números, punto, guion bajo, dos puntos o guion). Si un cliente reintenta la misma operación con la misma clave y el mismo contenido, la API devuelve la respuesta original sin duplicar el evento. Reutilizar la clave con contenido distinto devuelve HTTP 409. La comprobación y la escritura se serializan en una transacción SQLite `BEGIN IMMEDIATE`. Los clientes deben generar una clave nueva por operación lógica; la función es protección de reintentos del piloto SQLite, no un mecanismo distribuido entre bases independientes. El registro conserva como máximo 10.000 claves y elimina las más antiguas al superar ese límite; por tanto, la garantía de reintento solo cubre claves que sigan retenidas. No reutilizar claves para operaciones nuevas.


### Métodos HTTP permitidos

La API privada solo acepta los métodos documentados: GET para lectura y POST para las operaciones CONTROL autorizadas. HEAD, PUT, PATCH, DELETE y OPTIONS se rechazan con HTTP 405, encabezado `Allow: GET, POST` y sin ejecutar cambios. No se habilita CORS por defecto.


## VPS installer and scheduled backups

The guarded installer `install-on-vps.sh` is intended for a PEGADOS-owned Ubuntu VPS only. It requires an already-installed Caddy service, a DNS name that resolves to the VPS, and root access. It does not purchase infrastructure or register a domain. It creates the restricted `pegados` service account, keeps the API bound to localhost, creates two independent server-side credentials only when the environment file does not already exist, configures the HTTPS reverse proxy, and enables the API service.

The installer also enables a systemd timer for a verified SQLite backup every night at 02:15 UTC with up to 15 minutes of randomized delay. Backups are stored under `/opt/pegados/core-system/server/backups`, validated with SQLite integrity_check, protected with mode 0600, and retained according to `PEGADOS_CORE_BACKUP_KEEP` (default 14). Check timer status with:

```sh
systemctl list-timers pegados-core-backup.timer
systemctl status pegados-core-backup.service
```

The read-only credential can be retrieved only on the server by an authorized root operator, for example with `sudo grep '^PEGADOS_CORE_READ_TOKEN=' /etc/pegados/core.env`. Do not paste it into chat, commit it, or include it in screenshots. Never use the CONTROL administrative token in the Android CORE client.

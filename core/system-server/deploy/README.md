# PEGADOS CORE — despliegue propio

Este paquete ejecuta PEGADOS CORE en un servidor Linux administrado por PEGADOS. No requiere GitHub Actions, Supabase, Firebase ni una plataforma PaaS para funcionar en producción.

## Requisitos del servidor

- Linux x86_64 o ARM64.
- Docker Engine y Docker Compose plugin.
- OpenSSL y curl.
- Un servidor/VPS bajo contrato y control operativo de PEGADOS.
- Un dominio propio y TLS gestionado por PEGADOS para acceso remoto desde el teléfono.

## Instalación

Desde esta carpeta:

\`\`\`sh
sudo bash install.sh
\`\`\`

El instalador crea dos secretos aleatorios diferentes en \`.env\`, con permisos privados. No muestra ni sube esos secretos. También prepara almacenamiento persistente y levanta el servicio.

Comprobar estado:

\`\`\`sh
docker compose -f compose.yaml ps
curl http://127.0.0.1:8787/health
\`\`\`

El puerto se publica solamente en localhost. No abras el puerto 8787 directamente a Internet. Configura un proxy HTTPS/TLS propio hacia \`127.0.0.1:8787\`.

## Conectar la aplicación CORE

1. Obtén la URL HTTPS del servidor PEGADOS.
2. Lee el valor de \`PEGADOS_CORE_READ_TOKEN\` de \`.env\` por un canal privado y seguro.
3. En PEGADOS CORE Android, introduce esa URL y ese token en el panel de conexión privada.
4. Guarda y consulta. La aplicación cifra la configuración localmente con Android Keystore.
5. No copies el token administrativo de CONTROL a la aplicación CORE.

## Seguridad y separación de roles

- CORE: lectura de telemetría con \`PEGADOS_CORE_READ_TOKEN\`.
- CONTROL: acciones administrativas con \`PEGADOS_CONTROL_ADMIN_TOKEN\`.
- El servidor rechaza escrituras autenticadas con el token de solo lectura.
- La base de datos persiste en \`data/core.db\`.
- Los secretos y los datos quedan excluidos de Git mediante \`.gitignore\`.
- El contenedor corre como usuario sin privilegios, filesystem raíz de solo lectura, sin capabilities y con puerto enlazado a localhost.

## Respaldo

Ejecuta periódicamente en el servidor:

\`\`\`sh
docker compose -f compose.yaml exec -T pegados-core python /app/backup.py
\`\`\`

El respaldo usa SQLite Backup API para crear una copia consistente y conserva las 14 copias más recientes en el volumen persistente. Programa este comando a diario con cron o un temporizador systemd del servidor. Guarda además una copia cifrada fuera del servidor para recuperación ante pérdida física. Ejemplo de cron diario a las 03:00 (ajusta la ruta real de instalación):\n\n```cron\n0 3 * * * cd /ruta/pegados/core/system-server/deploy && docker compose -f compose.yaml exec -T pegados-core python /app/backup.py\n```

## Estado real

El código y el paquete de despliegue están preparados. El servidor no está activo hasta ejecutar el instalador en una máquina contratada y administrada por PEGADOS, configurar el dominio/TLS y conectar las fuentes de cada dominio.

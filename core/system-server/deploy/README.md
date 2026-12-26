# PEGADOS CORE — despliegue propio

Este paquete prepara la instalación de PEGADOS CORE en Linux. El servidor no está activo hasta que exista una máquina contratada/propia y se ejecute el despliegue.

## Requisitos
- Linux x86_64 o ARM64 actualizado.
- Docker Engine y Docker Compose plugin, OpenSSL y curl.
- VPS/servidor bajo control operativo de PEGADOS.
- Para acceso remoto: dominio apuntando al servidor y puertos TCP 80/443 disponibles.

## Preparación sin contratar todavía
Se puede revisar el código, ejecutar pruebas locales y conservar esta configuración en Git. No crear secretos reales ni poner datos de producción en el repositorio. El archivo `.env.example` es solo una plantilla.

## Instalación local o en VPS
```sh
cp .env.example .env
chmod 600 .env
# Edita .env y coloca dos secretos distintos generados con:
openssl rand -hex 48
bash preflight.sh
sudo bash install.sh
```
El instalador existente crea secretos automáticamente si no hay `.env`; si se usa plantilla, sustituir ambos valores de ejemplo antes de instalar.

## Acceso remoto HTTPS
1. Crear un registro DNS A (y AAAA solo si IPv6 está configurado) para `PEGADOS_DOMAIN`, apuntando a la IP pública.
2. Abrir TCP 80 y 443 en el firewall del proveedor y del sistema; UDP 443 es opcional para HTTP/3.
3. Editar `PEGADOS_DOMAIN` en `.env` con el nombre real.
4. Arrancar el proxy HTTPS: `docker compose -f compose.yaml -f compose.proxy.yaml up -d --build`.
5. Verificar certificado y acceso HTTPS. Caddy obtiene y renueva certificados automáticamente.
6. No exponer el puerto 8787 directamente a Internet. El proxy reenvía tráfico al servicio privado.

## Conectar CORE Android
1. Usa la URL HTTPS del servidor y el valor de `PEGADOS_CORE_READ_TOKEN` por un canal privado.
2. Introduce URL y token en la consola privada CORE Android.
3. No uses el token administrativo de CONTROL en CORE.

## Respaldo y restauración
```sh
docker compose -f compose.yaml exec -T pegados-core python /app/backup.py
```
Conservar respaldos fuera del servidor, cifrados y con acceso restringido. Hacer pruebas de restauración; un backup que nunca se restaura no está validado.

## Migración al servidor físico
Seguir `MIGRATION-TO-OWN-SERVER.md`. Cambiar DNS solo después de restaurar y probar el destino. CORE, CONTROL y los servicios de entretenimiento requieren validaciones independientes.

## Estado real
El código y las instrucciones están preparados en el repositorio. No hay servidor contratado/desplegado, dominio configurado, DNS ni TLS productivo hasta completar esos pasos. Los dominios sin adaptadores siguen pendientes; no se debe mostrar disponibilidad ficticia.

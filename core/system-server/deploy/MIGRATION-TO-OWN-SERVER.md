# Migración del VPS temporal al servidor físico PEGADOS

## Objetivo
Trasladar servicios y datos a un equipo comprado por PEGADOS, minimizando interrupción y evitando trasladar secretos de forma insegura. No cambiar DNS hasta validar el destino.

## Antes de migrar
- Preparar servidor Linux actualizado, firewall, Docker/Compose, dominio y TLS.
- Asegurar IP pública estable o solución de conectividad aprobada.
- Confirmar almacenamiento persistente, UPS, monitoreo y copia externa.
- Definir ventana de mantenimiento y comunicarla a los administradores.
- Tener copia externa cifrada y comprobar que puede restaurarse.

## Procedimiento
1. Reducir cambios administrativos y pausar escrituras durante la ventana.
2. Ejecutar backup SQLite en el host antiguo: `docker compose exec -T pegados-core python /app/backup.py`.
3. Copiar la copia seleccionada por un canal SSH seguro al nuevo host. No copiar el archivo `.env` a repositorios ni chats.
4. Instalar la misma versión de PEGADOS CORE y restaurar la base en el volumen persistente del nuevo host; mantener permisos restrictivos.
5. Crear secretos nuevos y distintos para CORE y CONTROL. Actualizar las configuraciones privadas de los clientes por canal seguro.
6. Ejecutar pruebas de salud, autenticación, separación de roles, lectura, escrituras autorizadas, historial y restauración.
7. Probar acceso HTTPS con un nombre temporal o resolución local antes de mover DNS.
8. Cambiar DNS al nuevo servidor cuando las pruebas pasen; vigilar logs, latencia y errores.
9. Mantener el VPS antiguo apagado para escrituras y retenido durante el periodo de reversión acordado.
10. Si falla la validación, revertir DNS al VPS anterior y reanudarlo siguiendo el plan de continuidad.

## No migrar todavía
Los servicios de entretenimiento, autenticación de usuarios, catálogo y streaming/CDN no se consideran migrados por trasladar únicamente CORE. Cada servicio necesita su propio backup, configuración, prueba de restauración y validación.

## Aceptación
- Datos restaurados e integridad SQLite correcta.
- CORE Android conecta por HTTPS con token nuevo de solo lectura.
- CONTROL conserva credencial administrativa separada.
- Ningún secreto aparece en Git, logs o artefactos públicos.
- Backup nuevo y restauración de prueba aprobados.
- DNS, certificados y monitorización verificados.

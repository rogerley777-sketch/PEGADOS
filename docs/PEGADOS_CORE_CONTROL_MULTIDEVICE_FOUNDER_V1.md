# PEGADOS SYSTEM CORE CONTROL — acceso privado multidispositivo

## Decisión
El producto tecnológico completo es PEGADOS SYSTEM CORE. Su aplicación privada de ingeniería y operaciones es PEGADOS SYSTEM CORE CONTROL. No es el panel de la app de entretenimiento.

## Dispositivos
- Android: módulo nativo existente `systemcorecontrol`, package `com.pegados.systemcorecontrol`.
- Computadora: la misma interfaz web instalable como PWA desde Edge/Chrome en Windows; no requiere crear un segundo sistema ni duplicar lógica.
- La sesión y permisos deberán validarse en el servidor y no confiarse a la instalación local.

## Exclusividad del fundador
El acceso debe quedar denegado por defecto a cualquier identidad distinta de la identidad del fundador configurada de forma segura en backend. No habrá auto-registro ni cuentas de usuarios comunes en CORE CONTROL. El propietario podrá autorizar y revocar sus propios dispositivos. Exigir MFA/passkey y sesiones revocables.

## Límites
- La interfaz actual es un prototipo visual desconectado.
- No se habilita acceso real hasta implementar autenticación, allowlist de fundador, autorización de servidor, MFA, auditoría y gestión de sesiones.
- No introducir claves maestras, keystores, tokens de servicio ni secretos en APK, PWA, JavaScript o repositorio.
- Cada operación requiere orden específica del fundador; producción exige confirmación particular.
- La aplicación de control no debe ser necesaria para que los servicios de PEGADOS SYSTEM CORE continúen funcionando.

## Instalación en computadora
Publicar la PWA desde un origen HTTPS autorizado. En Edge o Chrome, abrir el sitio y usar “Instalar aplicación”. La PWA es un cliente de control; los servicios del CORE se ejecutan en infraestructura de servidor.

## Estado de esta entrega
Se añade manifiesto, icono y service worker de red directa a la base web Android existente para habilitar la instalación web en escritorio cuando se publique por HTTPS. No se afirma que la autenticación privada esté implementada ni que el APK esté firmado.

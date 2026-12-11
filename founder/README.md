# PEGADOS FOUNDER — centro de control independiente

Esta carpeta es una aplicación web separada de la app Android PEGADOS. No agrega accesos ni pantallas administrativas a la aplicación de usuarios.

## Funciones conectadas en esta primera etapa
- Inicio de sesión con Supabase Auth existente (sin registro público desde el centro).
- Comprobación del rol `founder` en `pegados_admins`.
- Resumen de usuarios registrados, productoras, propuestas y elementos guardados.
- Directorio de usuarios con búsqueda por nombre o identificador.
- Lectura global de perfiles y elementos guardados, protegida por RLS para el rol fundador.
- Revisión de productoras.
- Revisión y publicación de propuestas.

Pagos/ingresos, reproducción y notificaciones siguen pendientes porque el repositorio actual no contiene sus contratos de datos/API ni endpoints seguros para administrarlos.

## Seguridad obligatoria antes de producción
La base PEGADOS ya tiene RLS activo en estas tablas. La migración `20261211144637_founder_only_pegados_admin_access` ajustó `private.is_pegados_admin()` para autorizar únicamente `role = 'founder'` y creó un índice único parcial para permitir un solo fundador. Se verificó que la función autoriza la identidad fundadora existente y rechaza una identidad desconocida. Se añadieron políticas de lectura global y actualización de perfiles solo para el rol fundador. Antes de producción, todavía se debe probar el flujo completo con una cuenta real no fundadora y revisar la política de cada tabla. El chequeo de Supabase también reporta desactivada la protección contra contraseñas filtradas; debe activarse en la configuración de Auth. La comprobación del navegador no sustituye la autorización del servidor.

No incluir claves service-role, contraseñas, tokens ni archivos de firma en el frontend.

## Despliegue independiente
Publicar el contenido de esta carpeta como un sitio estático separado (por ejemplo, un proyecto independiente en Netlify o Vercel) y asignarle un subdominio privado. La configuración de dominios y URLs permitidas de Supabase debe completarse al definir el dominio final.

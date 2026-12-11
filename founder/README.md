# PEGADOS FOUNDER — centro de control independiente

Esta carpeta es una aplicación web separada de la app Android PEGADOS. No agrega accesos ni pantallas administrativas a la aplicación de usuarios.

## Funciones conectadas en esta primera etapa
- Inicio de sesión con Supabase Auth existente (sin registro público desde el centro).
- Comprobación del rol `founder` en `pegados_admins`.
- Resumen de productoras y propuestas de contenido.
- Revisión de productoras.
- Revisión y publicación de propuestas.

Usuarios, pagos/ingresos, reproducción y notificaciones aparecen como módulos pendientes porque el repositorio actual no contiene sus contratos de datos/API.

## Seguridad obligatoria antes de producción
La comprobación del rol en el navegador solo controla la navegación. Supabase debe imponer autorización real mediante RLS/policies en `pegados_admins`, `producer_profiles` y `producer_title_submissions`, con privilegios de escritura exclusivos del fundador. Verificar también que exista un único fundador autorizado y que ningún usuario pueda asignarse ese rol. No declarar este centro listo para producción hasta auditar esas políticas y probarlas con una cuenta no fundadora.

No incluir claves service-role, contraseñas, tokens ni archivos de firma en el frontend.

## Despliegue independiente
Publicar el contenido de esta carpeta como un sitio estático separado (por ejemplo, un proyecto independiente en Netlify o Vercel) y asignarle un subdominio privado. La configuración de dominios y URLs permitidas de Supabase debe completarse al definir el dominio final.

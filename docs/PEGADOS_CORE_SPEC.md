# PEGADOS CORE — Centro de supervisión tecnológica

**Aplicación:** PEGADOS CORE  
**Paquete Android:** `com.pegados.core`  
**Rama de trabajo:** `pegados-master-control-center`  
**Estado:** primera aplicación Android independiente; panel inicial sin conexión a telemetría.

## Responsabilidad
PEGADOS CORE supervisa la tecnología global que sostiene PEGADOS. No es la app de entretenimiento, no es PEGADOS CONTROL y no es el laboratorio ENTRENAMIENTO.

## Dominios bajo supervisión
1. Arquitectura, servicios y contratos internos.
2. APIs, integraciones y dependencias.
3. Infraestructura, redes, disponibilidad, almacenamiento y respaldos.
4. Datos y bases de datos: conexión, integridad y migraciones.
5. Seguridad e identidad: autenticación, permisos, sesiones, auditoría y secretos.
6. Reproductor, clientes Android/web/TV e integraciones.
7. Versiones, compilaciones, despliegues y reversión.
8. Observabilidad: métricas, logs, alertas e incidentes tecnológicos.

## Separación de responsabilidades
- **PEGADOS ENTRETENIMIENTO:** experiencia principal de los usuarios.
- **PEGADOS CONTROL:** supervisa el estado y los incidentes de la aplicación de entretenimiento.
- **PEGADOS CORE:** supervisa la salud tecnológica global.
- **PEGADOS ENTRENAMIENTO:** ejecuta pruebas técnicas y funcionales en entornos autorizados.

## Reglas de seguridad
- Primera versión en modo de solo lectura y sin endpoints configurados.
- No mostrar estado operativo si no existe telemetría real.
- Integraciones futuras mediante APIs autenticadas, con permisos mínimos y secretos solo en backend.
- No ejecutar cambios, despliegues ni operaciones destructivas desde el panel inicial.
- Registrar evidencia, hora, fuente y versión para cada indicador una vez conectada la telemetría.

## Estado de esta entrega
La app inicial presenta los dominios y marca cada uno como **SIN CONEXIÓN / NO VERIFICADO**. No se afirma que supervise servidores, APIs o bases de datos en vivo. Para ello falta configurar y probar los endpoints de solo lectura y el servicio de telemetría.

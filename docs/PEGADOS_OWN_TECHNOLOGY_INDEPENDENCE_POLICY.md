# PEGADOS — Política de tecnología propia e independencia

## Mandato del propietario
La meta de PEGADOS es desarrollar y controlar toda su tecnología. La única dependencia de plataforma aceptada por diseño es el sistema operativo móvil sobre el que se ejecuta el cliente: **Android o iOS**. Fuera de esa capa, los productos, servicios, lógica, datos, APIs, seguridad, administración y operación deben ser tecnología propia de PEGADOS.

Esto es un objetivo arquitectónico obligatorio para el desarrollo. No se declarará alcanzado hasta que exista implementación y evidencia técnica.

## Componentes propios obligatorios
- **PEGADOS ENTRETENIMIENTO:** aplicación principal, experiencia, catálogo, cuentas, flujos y reproducción.
- **PEGADOS CORE:** núcleo tecnológico, arquitectura, servicios, APIs, identidad técnica, datos, seguridad, observabilidad, versiones y gobierno.
- **PEGADOS CONTROL:** supervisión y operación de la aplicación ENTRETENIMIENTO.
- **PEGADOS ENTRENAMIENTO:** pruebas automáticas y validación integral de la tecnología PEGADOS.
- **Servicios propios:** backend, lógica de negocio, APIs, gestión de identidad, almacenamiento, base de datos, mensajería, analítica, paneles, reproductor, sistema de configuración, registros, alertas, despliegues y respaldos.

## Regla de dependencias
No incorporar como dependencia estructural un SaaS, backend administrado, base de datos externa, autenticación externa, analítica externa, reproductor de terceros, plataforma de administración, proveedor de APIs de negocio o sistema de otra empresa para realizar funciones centrales de PEGADOS.

Cuando una capacidad pueda desarrollarse y operarse dentro de PEGADOS, se construirá como componente propio y se mantendrá bajo control del proyecto.

Las dependencias inevitables del entorno —Android/iOS, hardware, conectividad de red e infraestructura física— se documentan como límites del entorno, no como tecnología central de PEGADOS. La distribución en tiendas puede ser un canal opcional; no debe convertirse en el dueño de las cuentas, los datos ni la lógica de PEGADOS.

## Reglas de arquitectura
1. Diseñar APIs, protocolos y contratos internos propios, versionados y documentados.
2. Mantener modelos de dominio, reglas de negocio, permisos, identidad y flujos críticos en código controlado por PEGADOS.
3. Diseñar el backend para ejecutarse en infraestructura controlada por PEGADOS, con automatización reproducible y portabilidad.
4. Mantener datos en una base de datos operada y administrada por PEGADOS; incluir exportación, respaldo, restauración y migraciones probadas.
5. Desarrollar el motor de reproducción y la experiencia de clientes como componentes PEGADOS; respetar formatos, códecs y licencias aplicables.
6. Implementar autenticación, autorización, sesiones, auditoría y gestión de secretos bajo diseño y control de PEGADOS.
7. Construir telemetría, registros, métricas, alertas y paneles propios.
8. Mantener inventario de cada dependencia de compilación y ejecución, su licencia, procedencia, versión, propósito y alternativa.
9. No copiar código, marcas, interfaces protegidas, secretos ni sistemas propietarios de terceros.
10. Cualquier biblioteca de código abierto requiere revisión de licencia, seguridad, mantenimiento y atribución. Su uso no convierte la lógica central en un servicio externo; debe quedar inventariada y sustituible.

## Propiedad y protección
- Repositorios y permisos bajo control del propietario.
- Revisión de cambios, protección de ramas y trazabilidad de versiones.
- Secretos fuera del código; claves de firma privadas custodiadas por el propietario.
- APK de lanzamiento reproducibles, firmados con claves persistentes y verificados antes de distribución.
- Auditoría de dependencias, análisis de vulnerabilidades, pruebas de seguridad y recuperación.
- La firma de aplicaciones protege la continuidad de identidad del paquete, pero no sustituye la protección legal de propiedad intelectual ni la seguridad del backend.

## Criterio de aceptación
Un componente solo se considera tecnología PEGADOS lista cuando hay código propio bajo control del proyecto, arquitectura y contratos documentados, inventario de dependencias, pruebas automatizadas, controles de seguridad, observabilidad, respaldos y evidencia de compilación/despliegue.

Una interfaz desconectada, un prototipo, una compilación debug o un documento de diseño no constituyen por sí solos tecnología completa ni una entrega oficial.

## Secuencia de construcción
1. Inventariar los módulos actuales y todas sus dependencias reales.
2. Identificar y retirar dependencias externas estructurales, una por una, sin romper la versión oficial.
3. Definir contratos y arquitectura propia del CORE.
4. Construir los servicios backend y la capa de datos propios.
5. Conectar ENTRETENIMIENTO a esos servicios mediante APIs PEGADOS.
6. Conectar CONTROL a telemetría y operaciones autenticadas de solo lectura inicialmente.
7. Construir ENTRENAMIENTO para validar servicios, clientes, seguridad, compatibilidad y recuperación.
8. Activar firma persistente del propietario y publicar releases solo después de pasar validaciones.

## Estado actual
Este documento establece el mandato de independencia. No significa que todos los servicios propios ya estén implementados. La rama de trabajo debe registrar el estado real de cada componente y no marcar como propio, conectado, protegido o terminado lo que aún no tenga evidencia.

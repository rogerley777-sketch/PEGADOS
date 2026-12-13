# PEGADOS MASTER CONTROL — Aplicación independiente

**Nombre de trabajo:** PEGADOS MASTER CONTROL  
**Paquete Android previsto:** com.pegados.mastercontrol  
**Estado:** especificación fundacional. No es todavía una aplicación compilada ni conectada a producción.

## Propósito
Aplicación privada e independiente para supervisar y administrar el ecosistema tecnológico completo de PEGADOS: CORE, clientes móviles y TV, reproductor, infraestructura, seguridad, inteligencia artificial, despliegues, versiones, incidentes y auditoría.

No se incrusta en PEGADOS móvil, PEGADOS TV ni en el centro de fundador existente. Es un producto separado, con acceso y ciclo de publicación propios.

## Separación de centros
- **PEGADOS MASTER CONTROL:** gobierno técnico del ecosistema, infraestructura, seguridad, versiones, despliegues, salud y configuración global.
- **PEGADOS FOUNDER:** operaciones de la plataforma de entretenimiento (usuarios, productoras y contenido) según sus permisos actuales.
- Ambos centros se mantienen separados; se comunican mediante APIs internas autenticadas y permisos explícitos. Ningún cliente público recibe credenciales administrativas.

## Módulos del centro de control
1. **Vista global:** estado de sistemas, disponibilidad, errores, versiones y alertas.
2. **CORE:** servicios, APIs, contratos, configuración y migraciones.
3. **APPS & DEVICES:** versiones de Android, iOS, web y TV, compatibilidad y estado de pruebas.
4. **PLAYER:** versiones, errores de reproducción, formatos y telemetría minimizada.
5. **CLOUD & INFRA:** capacidad, almacenamiento, red, respaldos, regiones, costes y portabilidad.
6. **SECURITY:** MFA, roles, sesiones, claves, hallazgos, alertas e incidentes.
7. **AI LAB:** modelos, versiones, evaluaciones, datasets autorizados y políticas de datos.
8. **RELEASE CENTER:** aprobaciones, artefactos firmados, hashes, historial y reversión.
9. **AUDIT LOG:** quién hizo qué, cuándo, desde dónde y resultado, sin registrar secretos.
10. **RECOVERY:** estado de respaldos, simulacros y procedimientos de recuperación.

## Reglas de seguridad
- MFA obligatorio para toda cuenta privilegiada.
- Acceso por roles: fundador, seguridad, infraestructura, release manager, auditor y solo lectura.
- Operaciones críticas con reautenticación y doble aprobación cuando corresponda.
- El control de autorización se ejecuta en servidor, nunca solo en la interfaz.
- Credenciales de producción y claves de firma residen fuera del APK, web y repositorio.
- Acceso de emergencia limitado, con expiración, justificación y auditoría.
- Separación de entornos desarrollo, pruebas y producción.
- Alertas y registro de actividad con protección contra alteración.
- Acciones destructivas requieren confirmación, respaldo válido y plan de reversión.

## Arquitectura de la aplicación
- Cliente Android privado e independiente para administración móvil.
- Panel web administrativo con diseño adaptable para operaciones de escritorio.
- Backend administrativo propio con API versionada, autorización en servidor y auditoría.
- Agentes/servicios de telemetría de solo lectura inicialmente.
- Comandos de escritura habilitados por fases, con aprobaciones y rollback.
- Interfaz no debe conectarse directamente a bases de datos con privilegios elevados.

## Fases de implementación
### Fase 1 — Base segura
- Crear módulo Android y panel web separados.
- Login privado con MFA y roles.
- Dashboard de solo lectura con estado simulado hasta tener fuentes reales.
- Registro de auditoría y sesiones.
- Sin botones que aparenten ejecutar acciones no conectadas.

### Fase 2 — Observabilidad real
- Conectar métricas y estados de los sistemas reales.
- Inventario de servicios, versiones y dependencias.
- Alertas y panel de incidentes.

### Fase 3 — Operaciones controladas
- Publicación de versiones, rotación de secretos y configuración.
- Aprobaciones, firmas, trazabilidad y reversión.
- Pruebas de restauración y continuidad.

### Fase 4 — Control integral
- Administrar CORE, clientes, PLAYER, CLOUD y AI mediante APIs internas documentadas.
- Automatización con permisos mínimos y límites de seguridad.
- Operación multirregional según crecimiento.

## Condiciones de lanzamiento
No se conecta a producción ni se distribuye hasta completar: backend autenticado, MFA, autorización en servidor, pruebas de aislamiento de roles, auditoría, gestión de secretos, revisión de seguridad, pruebas en dispositivo y plan de recuperación.

## Principio
PEGADOS MASTER CONTROL será el centro de mando del propietario, no una puerta trasera. Su poder estará limitado, documentado, auditado y protegido.

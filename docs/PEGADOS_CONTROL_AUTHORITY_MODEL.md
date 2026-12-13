# PEGADOS — Modelo de autoridad, permisos y operador asistido

**Estado:** política de diseño; no concede accesos reales ni crea credenciales.

## Objetivo del propietario
El titular conserva la autoridad máxima sobre PEGADOS. Debe poder ver, autorizar, limitar, revocar y auditar todos los accesos humanos, automatizados y de asistentes. Ningún asistente, agente, empleado o servicio adquiere propiedad ni autoridad irrevocable.

## Principio de control absoluto del propietario
- Cuenta raíz del propietario protegida con MFA resistente a phishing y métodos de recuperación fuera de línea.
- El propietario puede suspender sesiones, revocar tokens, deshabilitar integraciones y bloquear despliegues.
- Dos credenciales de recuperación bajo custodia separada; nunca almacenar secretos en el código ni compartirlos en chats.
- Registro de auditoría protegido contra alteración para cada acción privilegiada.
- Alertas al propietario ante cambios de permisos, claves, dominios, facturación, producción y publicación.

## Rol: PEGADOS ASSISTED OPERATOR
Rol previsto para un asistente conectado mediante integraciones autorizadas. No es propietario, no es administrador raíz y no tiene acceso permanente implícito.

### Permisos posibles
- **Lectura:** consultar estado, versiones, logs saneados, métricas, inventarios y diagnósticos.
- **Diagnóstico:** ejecutar comprobaciones no destructivas y preparar informes.
- **Cambios limitados:** editar configuración o código en ramas de desarrollo, crear propuestas y preparar despliegues de prueba.
- **Operaciones de producción:** solo mediante permisos temporales, específicos, auditados y con aprobación explícita del propietario.
- **Conectar/desconectar integraciones:** solicitar o ejecutar la conexión/revocación únicamente mediante mecanismos oficiales, con autorización del propietario y registro de la acción.

### Límites obligatorios
- No puede crear una puerta trasera ni ocultar actividad.
- No puede leer, exportar ni revelar contraseñas, claves privadas, tokens de sesión o secretos.
- No puede desactivar MFA, auditoría, copias de seguridad ni controles de seguridad.
- No puede borrar datos, cambiar titularidad, transferir dominios, rotar claves maestras o publicar versiones oficiales sin aprobación específica.
- No puede concederse permisos a sí mismo ni elevar su rol.
- No conserva acceso después de expirar el permiso temporal o de que el propietario lo revoque.
- Toda acción debe identificar actor, recurso, propósito, alcance, hora, resultado y referencia de aprobación.

## Matriz de operaciones
| Operación | Acceso asistido predeterminado | Aprobación del propietario |
|---|---|---|
| Ver salud y métricas | Lectura | No, si está autorizado |
| Diagnóstico no destructivo | Permitido | No, si está autorizado |
| Cambios en rama de desarrollo | Proponer/ejecutar en alcance | Según política del repositorio |
| Conectar integración | No por defecto | Sí |
| Desconectar integración | No por defecto | Sí, salvo revocación de emergencia del propietario |
| Desplegar a pruebas | Preparar/ejecutar si está autorizado | Según política |
| Desplegar a producción | Preparar | Sí, confirmación explícita |
| Borrar o migrar datos | No | Aprobación explícita y plan de recuperación |
| Cambiar permisos raíz o claves maestras | No | Acción directa del propietario, con MFA |
| Desactivar controles de seguridad | Prohibido | No se permite como operación ordinaria |

## Acceso temporal y desconexión
- Cada sesión privilegiada tiene alcance y expiración.
- Botón de emergencia del propietario: revocar sesiones y credenciales de integraciones.
- La desconexión del asistente no debe detener los servicios públicos ni bloquear el acceso del propietario.
- Mantener un procedimiento de recuperación independiente del asistente.

## Futuro asistente propio de PEGADOS
PEGADOS podrá desarrollar un asistente propio. Debe usar herramientas con permisos mínimos, sandbox para tareas de riesgo, políticas verificables, trazabilidad, evaluación de seguridad y aprobación humana para acciones críticas. No debe heredar automáticamente las credenciales del propietario ni el acceso de otros asistentes.

## Requisito de implementación
Este documento no implementa permisos. Antes de habilitar cualquier integración se requiere: identidad de servicio, backend de autorización, MFA del propietario, tokens limitados y revocables, expiración, auditoría, pruebas de abuso y un mecanismo de apagado probado.

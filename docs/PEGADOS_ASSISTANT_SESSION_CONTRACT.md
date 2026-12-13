# PEGADOS — Contrato técnico de sesión del asistente privado

**Rama de trabajo:** `pegados-master-control-center`  
**Estado:** diseño técnico; pendiente de implementación y pruebas.  
**Regla:** no habilitar acceso real hasta completar todos los controles de seguridad.

## 1. Estados de conexión
La interfaz no debe inferir conexión por la presencia de una cuenta o token guardado. El backend es la fuente de verdad.

| Estado | Significado | Acceso |
|---|---|---|
| DISCONNECTED | No existe sesión activa | Ninguno |
| REQUESTED | El asistente solicitó un alcance | Ninguno hasta aprobación |
| AWAITING_OWNER_APPROVAL | El propietario debe revisar la solicitud | Ninguno |
| CONNECTED | Sesión aprobada y vigente | Solo capacidades aprobadas |
| EXPIRED | La sesión superó su vencimiento | Ninguno |
| REVOKED | El propietario desconectó o revocó | Ninguno |
| DENIED | El propietario rechazó la solicitud | Ninguno |

## 2. Flujo de conexión
1. La aplicación muestra DESCONECTADO.
2. El propietario pulsa **Conectar asistente**.
3. El backend crea una solicitud de sesión sin conceder acceso.
4. Se presenta el nombre del asistente, recursos, acciones, duración y riesgos solicitados.
5. El propietario se reautentica con MFA para aprobar.
6. El backend emite una sesión temporal de alcance limitado.
7. La interfaz muestra CONECTADO, permisos, hora de expiración y botón **Desconectar ahora**.
8. Cada llamada valida en servidor la sesión, el permiso específico, el recurso y la expiración.

## 3. Flujo de desconexión
1. El propietario pulsa **Desconectar ahora**.
2. El backend marca la sesión como REVOKED y revoca sus tokens/capacidades.
3. Las llamadas posteriores fallan por autorización, incluso si un cliente conserva una copia antigua del token.
4. La interfaz confirma el estado solo después de recibir confirmación del backend.
5. Se registra el evento de revocación sin incluir secretos.

Debe existir una ruta de emergencia independiente del asistente para revocar todas sus sesiones.

## 4. Contrato de datos propuesto
Los siguientes son campos lógicos, no credenciales ni valores reales:

### assistant_sessions
- id
- assistant_identity_id
- owner_user_id
- status
- requested_scopes
- approved_scopes
- created_at
- approved_at
- expires_at
- revoked_at
- approval_event_id

### permission_requests
- id
- session_id
- resource
- action
- purpose
- risk_level
- requested_duration
- status
- owner_decision_at
- decision_reason

### audit_events
- id
- actor_type
- actor_id
- session_id
- resource
- action
- purpose
- approval_event_id
- occurred_at
- result
- sanitized_metadata

No almacenar secretos, tokens completos, contraseñas ni contenido sensible en estos registros.

## 5. Permisos granulares
Ejemplos de scopes:
- `status:read`
- `diagnostics:read`
- `logs:sanitized_read`
- `development:branch_write`
- `tests:run`
- `staging:deploy`
- `production:deploy:request`

No crear un scope comodín como `admin:all`. Los cambios de producción deben requerir una aprobación separada y vinculada a la acción exacta.

## 6. Separación de secretos
- La bóveda de secretos no es un recurso accesible por scopes del asistente.
- Los servicios ejecutan operaciones mediante referencias internas a secretos, sin devolver sus valores.
- El backend nunca devuelve secretos al cliente web o móvil.
- Los logs deben redactar tokens, cookies, claves y datos personales.
- El repositorio contiene solo nombres de variables y configuración no sensible; nunca valores secretos.

## 7. Criterios de aceptación antes de producción
- [ ] Estado inicial siempre DESCONECTADO.
- [ ] No existe acceso antes de aprobación explícita del propietario.
- [ ] MFA exigido para aprobar y para acciones críticas.
- [ ] Scopes aplicados en backend, no solo ocultando botones.
- [ ] Expiración automática y revocación inmediata probadas.
- [ ] Rechazo de permisos no concedidos probado.
- [ ] Pruebas de aislamiento de secretos y redacción de logs.
- [ ] Auditoría verificable de solicitudes, aprobaciones y acciones.
- [ ] Desconexión de emergencia funciona aunque el asistente esté fuera de línea.
- [ ] Servicios públicos siguen operando al desconectar al asistente.
- [ ] Revisión de seguridad independiente antes de producción.

## 8. Limitación de integración
El botón es la interfaz de consentimiento, no una conexión mágica con ChatGPT. Para que funcione se necesita una integración soportada entre ChatGPT y un backend PEGADOS, además de configurar y autorizar el conector en la cuenta del propietario. Hasta que eso exista y se pruebe, la interfaz debe indicar **Diseño pendiente de conexión**, no CONECTADO.

# PEGADOS — API de órdenes del propietario

**Estado:** contrato de implementación; no desplegado y no conectado a ChatGPT.  
**Autoridad:** el propietario es la única identidad autorizadora.  
**Regla:** una solicitud de sesión nunca concede permiso para ejecutar operaciones.

## 1. Componentes

- **SYSTEM CORE CONTROL APK:** cliente privado del propietario. Presenta solicitudes y recoge decisiones; no contiene secretos maestros.
- **Control Plane API:** servicio propio de PEGADOS que autentica al propietario, valida órdenes de un solo uso, aplica políticas y registra auditoría.
- **Policy Engine:** valida identidad, sesión, recurso, acción, parámetros, riesgo, caducidad y consumo previo de la orden.
- **Secret Vault:** almacén separado, inaccesible para el asistente y para las respuestas HTTP. Los servicios autorizados solo pueden usar referencias internas a secretos.
- **Audit Store:** registro append-only de solicitudes, decisiones y resultados, sin valores secretos.

## 2. Máquina de estados

### Sesión
`DISCONNECTED -> REQUESTED -> AWAITING_OWNER_APPROVAL -> CONNECTED -> EXPIRED | REVOKED`

`DENIED` termina una solicitud rechazada. La sesión CONNECTED solo representa un canal disponible; no autoriza lecturas ni escrituras.

### Orden individual
`PROPOSED -> AWAITING_OWNER_APPROVAL -> APPROVED -> CONSUMED`

También puede terminar en `DENIED`, `EXPIRED`, `CANCELLED` o `FAILED`. Una orden aprobada solo puede consumirse una vez.

## 3. Flujo obligatorio

1. El asistente propone exactamente una operación, con recurso y parámetros completos.
2. El servidor crea una propuesta inerte y devuelve un identificador; no ejecuta nada.
3. El APK presenta al propietario la acción, recurso, finalidad, parámetros, impacto, riesgo y duración.
4. El propietario se reautentica y aprueba o rechaza esa propuesta concreta.
5. El servidor vincula la aprobación a un hash canónico de los parámetros exactos, propietario, sesión, recurso y acción.
6. El ejecutor consume la orden atómicamente. La misma orden no puede ejecutarse dos veces.
7. Se devuelve el resultado saneado y se escribe el evento de auditoría.
8. Cualquier paso siguiente requiere otra propuesta y otra aprobación.

Si los parámetros cambian después de la aprobación, la orden es inválida. No hay aprobación en lote, permisos comodín, tareas autónomas ni ejecución en segundo plano.

## 4. Endpoints previstos

Todos requieren TLS. Las rutas son un contrato, no endpoints activos.

| Método | Ruta | Función |
|---|---|---|
| POST | `/v1/owner/sessions/requests` | Solicitar apertura de sesión, sin conceder operaciones |
| POST | `/v1/owner/sessions/{id}/approve` | El propietario aprueba abrir el canal |
| POST | `/v1/owner/sessions/{id}/revoke` | Revocación inmediata por el propietario |
| POST | `/v1/assistant/action-proposals` | Presentar una sola acción para revisión |
| GET | `/v1/owner/action-proposals/{id}` | Mostrar al propietario los detalles exactos |
| POST | `/v1/owner/action-proposals/{id}/decision` | Aprobar o rechazar esa acción |
| POST | `/v1/executor/action-orders/{id}/consume` | Consumir una orden aprobada una sola vez |
| GET | `/v1/owner/audit-events` | Consultar auditoría saneada |
| POST | `/v1/owner/emergency-revoke-all` | Revocar todas las sesiones del asistente |

La API debe autenticar de forma independiente al propietario y al asistente. Ninguna llamada del asistente puede invocar endpoints de decisión del propietario.

## 5. Datos mínimos

### assistant_sessions
- `id` UUID
- `owner_id` identificador interno del propietario
- `assistant_client_id` identidad fija y permitida de ChatGPT
- `status` estado de sesión
- `created_at`, `expires_at`, `revoked_at`

### action_proposals
- `id` UUID
- `session_id`, `owner_id`
- `resource_type`, `resource_id`
- `action`
- `canonical_parameters_hash`
- `purpose`, `risk_level`
- `status`
- `created_at`, `expires_at`

### owner_action_orders
- `id` UUID
- `proposal_id`, `owner_id`, `session_id`
- `canonical_parameters_hash`
- `approved_at`, `expires_at`, `consumed_at`
- `decision_event_id`

### audit_events
- `id` UUID
- `actor_type`, `actor_id`
- `session_id`, `proposal_id`, `order_id`
- `resource_type`, `resource_id`, `action`
- `occurred_at`, `result`, `sanitized_metadata`

Los registros de auditoría no guardan contraseñas, tokens completos, cookies, códigos MFA, claves privadas ni contenido secreto.

## 6. Reglas no negociables del servidor

- Rechazar por defecto si falta identidad, orden, sesión vigente o parámetro.
- La aprobación debe ser una acción del propietario autenticado, nunca del asistente.
- Vincular la aprobación al hash canónico y exacto de parámetros.
- Consumir la orden con operación atómica/transacción y restricción de uso único.
- Verificar expiración y revocación en cada ejecución, no solo al iniciar sesión.
- Denegar órdenes reutilizadas, alteradas, caducadas o pertenecientes a otra sesión/propietario.
- No aceptar `admin:all`, aprobaciones generales ni ejecución de scripts multiacción.
- Separar credenciales del propietario, del APK, del asistente y de los servicios.
- La bóveda no ofrece endpoint de lectura al asistente ni a la aplicación.
- La desconexión revoca en servidor y no depende del dispositivo del asistente.
- Mantener servicios PEGADOS operativos cuando ChatGPT está desconectado.
- Registrar cada decisión y ejecución; el asistente no puede editar ni borrar auditoría.

## 7. Seguridad y pruebas requeridas

Antes de habilitar el servicio real deben existir pruebas automatizadas que demuestren:
- ninguna ejecución sin aprobación explícita del propietario;
- el asistente no puede aprobar su propia propuesta;
- cada aprobación autoriza exactamente una acción y un hash de parámetros;
- una segunda ejecución de la misma orden es rechazada;
- un parámetro alterado invalida la aprobación;
- una orden caducada o revocada es rechazada;
- la revocación bloquea solicitudes ya emitidas;
- no hay lectura de bóveda ni exposición de secretos en logs/respuestas;
- la auditoría es append-only para identidades del asistente;
- fallos de autenticación, autorización o base de datos cierran la operación (fail closed).

## 8. No afirmar hasta demostrar

Este documento no implementa ni despliega el Control Plane API, no crea credenciales, no establece una conexión de ChatGPT, no configura un proveedor de identidad y no produce un APK firmado. La interfaz debe permanecer en **PROTOTIPO · SIN CONEXIÓN REAL** hasta que el backend y sus pruebas estén implementados y verificados.

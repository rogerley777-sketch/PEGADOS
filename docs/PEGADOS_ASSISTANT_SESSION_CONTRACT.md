# PEGADOS — Contrato técnico de sesión del asistente privado

**Rama de trabajo:** `pegados-master-control-center`  
**Estado:** diseño técnico; pendiente de implementación y pruebas.  
**Regla:** no habilitar acceso real hasta completar todos los controles de seguridad.

## 0. Autoridad absoluta del propietario y orden por operación
- El propietario es la única autoridad que puede ordenar, aprobar, limitar y revocar operaciones del asistente.
- **Cada operación requiere una orden expresa, individual y previa del propietario.** Estar conectado no constituye una orden.
- Una aprobación de sesión o de alcance no autoriza por sí sola a ejecutar acciones. Cada acción debe mostrar previamente: recurso exacto, operación, finalidad, cambios previstos, impacto/riesgo y resultado esperado.
- El asistente presenta un plan y espera. El backend no ejecuta hasta recibir la confirmación del propietario para esa operación concreta.
- En una secuencia de varios pasos, cada paso se presenta y se aprueba por separado. La aprobación del paso 1 no autoriza el paso 2.
- No se permiten permisos permanentes, aprobaciones generales, automatismos, cadenas de acciones ni ejecución en segundo plano en nombre del propietario.
- Las lecturas también requieren orden expresa: consultar estado, archivos, registros o datos no se presume autorizado por estar conectado.
- Si una acción cambia de alcance, contenido, destino o riesgo, la aprobación anterior queda invalidada y se solicita una nueva.
- Ante una orden ambigua, falta de permiso o fallo de verificación, el comportamiento obligatorio es **DETENERSE Y PREGUNTAR**. Nunca completar la intención por inferencia.

## 1. Estados de conexión
La interfaz no debe inferir conexión por la presencia de una cuenta o token guardado. El backend es la fuente de verdad.

| Estado | Significado | Acceso |
|---|---|---|
| DISCONNECTED | No existe sesión activa | Ninguno |
| REQUESTED | El asistente solicitó una sesión | Ninguno |
| AWAITING_OWNER_APPROVAL | El propietario debe revisar la solicitud | Ninguno |
| CONNECTED | Canal de sesión disponible | Ninguna operación sin orden individual |
| EXPIRED | La sesión superó su vencimiento | Ninguno |
| REVOKED | El propietario desconectó o revocó | Ninguno |
| DENIED | El propietario rechazó la solicitud | Ninguno |

## 2. Flujo de conexión
1. La aplicación muestra DESCONECTADO.
2. El propietario inicia manualmente la solicitud de conexión.
3. El backend registra una solicitud sin conceder acceso operativo.
4. Se presenta la identidad del asistente y los límites de la sesión.
5. El propietario se reautentica con MFA y aprueba únicamente la apertura del canal.
6. El backend emite una sesión temporal que no permite operaciones por sí sola.
7. La interfaz muestra el estado real confirmado por el backend, vencimiento y botón **Desconectar ahora**.
8. Para cada acción, el asistente presenta una solicitud individual; el backend verifica la orden específica del propietario antes de ejecutarla.

## 3. Flujo de autorización de cada acción
1. El asistente describe una única acción y sus parámetros exactos.
2. El propietario revisa el recurso, cambios, finalidad, riesgo y efecto esperado.
3. El propietario aprueba o rechaza esa acción concreta mediante autenticación reforzada cuando corresponda.
4. El backend valida sesión vigente, identidad del propietario, nonce/identificador de aprobación, recurso, parámetros, expiración y ausencia de revocación.
5. El servicio ejecuta únicamente la acción aprobada; no puede ampliar parámetros ni encadenar otra acción.
6. El resultado se devuelve sin secretos y se registra en auditoría.
7. Para el siguiente paso se requiere una nueva solicitud y una nueva orden.

## 4. Flujo de desconexión
1. El propietario pulsa **Desconectar ahora**.
2. El backend marca la sesión como REVOKED y revoca sus capacidades.
3. Las llamadas posteriores fallan por autorización, incluso si un cliente conserva una copia antigua del token.
4. La interfaz confirma el estado solo después de recibir confirmación del backend.
5. Se registra el evento de revocación sin incluir secretos.

Debe existir una ruta de emergencia independiente del asistente para revocar todas sus sesiones.

## 5. Contrato de datos propuesto
Los siguientes son campos lógicos, no credenciales ni valores reales.

### assistant_sessions
- id
- assistant_identity_id
- owner_user_id
- status
- created_at
- expires_at
- revoked_at

### owner_action_orders
- id
- owner_user_id
- session_id
- exact_resource
- exact_action
- exact_parameters_hash
- purpose
- risk_level
- approved_at
- expires_at
- consumed_at
- result

Cada orden debe ser de un solo uso y estar ligada a una acción y parámetros inmutables.

### audit_events
- id
- actor_type
- actor_id
- session_id
- owner_order_id
- resource
- action
- occurred_at
- result
- sanitized_metadata

No almacenar secretos, tokens completos, contraseñas ni contenido sensible en estos registros.

## 6. Límites técnicos
- No crear un scope comodín como `admin:all`.
- Una sesión conectada no equivale a un permiso de lectura o escritura.
- No ejecutar acciones compuestas o scripts que realicen varios cambios con una sola aprobación.
- Las operaciones de producción, borrado, migración, cambios de permisos, credenciales o titularidad requieren una orden específica, confirmación reforzada y revisión del impacto.
- No ejecutar órdenes caducadas, reutilizadas, alteradas o revocadas.
- Los servicios públicos deben seguir operando cuando el asistente se desconecte.

## 7. Separación de secretos
- La bóveda de secretos no es un recurso accesible por el asistente.
- Los servicios ejecutan operaciones mediante referencias internas a secretos, sin devolver sus valores.
- El backend nunca devuelve secretos al cliente web o móvil.
- Los logs deben redactar tokens, cookies, claves y datos personales.
- El repositorio contiene solo nombres de variables y configuración no sensible; nunca valores secretos.
- Los keystores de firma y sus contraseñas permanecen bajo custodia exclusiva del propietario.

## 8. Criterios de aceptación antes de producción
- [ ] Estado inicial siempre DESCONECTADO.
- [ ] No existe acceso antes de aprobación explícita del propietario.
- [ ] Cada lectura y cada escritura requieren una orden individual.
- [ ] La aprobación de una acción no autoriza pasos posteriores.
- [ ] Orden de un solo uso, vinculada a parámetros exactos y con expiración.
- [ ] MFA exigido para conexión y operaciones críticas.
- [ ] Scopes y órdenes aplicados en backend, no solo ocultando botones.
- [ ] Expiración automática y revocación inmediata probadas.
- [ ] Rechazo de permisos no concedidos y de órdenes reutilizadas probado.
- [ ] Pruebas de aislamiento de secretos y redacción de logs.
- [ ] Auditoría verificable de solicitudes, órdenes y acciones.
- [ ] Desconexión de emergencia funciona aunque el asistente esté fuera de línea.
- [ ] Revisión de seguridad independiente antes de producción.

## 9. Limitación de integración
El botón es una interfaz de consentimiento, no una conexión mágica con ChatGPT. Se necesita una integración compatible entre ChatGPT y una API privada PEGADOS, además del backend de autorización. Hasta que exista y se pruebe, la interfaz debe indicar **PROTOTIPO · SIN CONEXIÓN REAL** y nunca mostrar una sesión activa simulada.

## Principio final
**Conectarse no es tener permiso. Tener permiso no es tener una orden. Cada paso espera la orden expresa del propietario.**

# PEGADOS — arquitectura maestra de plataforma

**Documento rector de arquitectura.** Define el sistema objetivo y separa claramente lo construido, lo pendiente y lo que requiere infraestructura real. No declara operativos módulos que aún no estén desplegados.

## 1. Principios no negociables

- PEGADOS es un solo ecosistema integrado, no una colección de aplicaciones inconexas.
- Las superficies de producto son: **ENTERTAINMENT** (experiencia pública) y los planos privados **CORE** (supervisión técnica) y **CONTROL** (administración del fundador).
- CORE y CONTROL no aparecen en navegación, registro, enlaces ni búsquedas de la experiencia pública. Sus accesos, credenciales y rutas administrativas permanecen privados.
- El cliente público se distribuye oficialmente para Android e iOS. La lógica sensible y los datos autoritativos viven en servicios propios del sistema PEGADOS.
- Ningún estado se marca como operativo sin una comprobación real y trazable.
- Mantener identidad, recursos y versiones oficiales aprobadas. No reemplazar logos ni publicar builds no verificadas.
- GitHub es repositorio y automatización de desarrollo; no es infraestructura de producción ni dependencia en tiempo de ejecución.

## 2. Arquitectura lógica objetivo

```
                  USUARIOS
                     |
        PEGADOS ENTERTAINMENT (Android / iOS)
                     |
              API pública segura
                     |
       +-------------+----------------+
       |             |                |
   Identidad      Catálogo         Playback
   y sesiones     y metadatos      y entregas
       |             |                |
       +-------------+----------------+
                     |
             SERVICIOS PEGADOS
                     |
       +-------------+----------------+
       |             |                |
   Datos propios   Media/CDN       Integraciones
   y persistencia  y almacenamiento controladas
                     |
             OBSERVABILIDAD
                     |
          PEGADOS CORE (privado)
                     |
        PEGADOS CONTROL (privado)
        acciones administrativas auditadas
```

CORE y CONTROL son planos de confianza separados: CORE consulta y supervisa; CONTROL realiza operaciones administrativas autorizadas. No compartir tokens ni elevar permisos del cliente público.

## 3. Dominios que CORE debe supervisar

1. **Arquitectura y servicios:** inventario, contratos, dependencias y salud de APIs.
2. **Infraestructura y red:** hosts, recursos, conectividad, latencia y capacidad.
3. **Datos y persistencia:** base de datos, integridad, migraciones, réplicas y restauración.
4. **Seguridad e identidad:** autenticación, autorización, sesiones, secretos y auditoría.
5. **Motor y clientes:** catálogo, reproducción, compatibilidad Android/iOS y errores de cliente.
6. **Versiones y despliegues:** builds, firmas, releases, rollout y rollback.
7. **Observabilidad:** métricas, logs, trazas, alertas e incidentes.

Cada dominio tendrá adaptadores propios, pruebas, fuente de verdad, última comprobación y política de alertas. Mientras falte un adaptador, su estado debe ser `pending`, nunca simulado.

## 4. Subsistemas de producto

- **Identidad:** registro/inicio de sesión real, sesiones revocables, recuperación y protección contra abuso.
- **Catálogo:** títulos, temporadas, episodios, categorías, imágenes, disponibilidad y derechos.
- **Playback:** reproductor, progreso, reanudación, subtítulos, selección de calidad y telemetría de errores.
- **Distribución multimedia:** almacenamiento de origen privado, procesamiento/transcodificación y CDN. No servir vídeo pesado desde la API ni desde el VPS de control.
- **Experiencia cliente:** navegación, búsqueda, perfiles y controles de cuenta.
- **Administración:** altas/cambios de catálogo y operaciones de plataforma detrás de CONTROL, con permisos mínimos y auditoría.

Los contenidos audiovisuales solo se publicarán cuando PEGADOS tenga derechos/licencias o autorización válida de distribución.

## 5. Seguridad mínima de producción

- HTTPS/TLS en todos los accesos remotos; servicios internos no expuestos directamente.
- Secretos aleatorios separados por servicio y entorno; nunca en APK, repositorio, capturas ni logs.
- CORE con credencial de solo lectura. CONTROL con credencial administrativa independiente, rotación y auditoría.
- Autenticación de usuarios separada de las credenciales de servicio.
- Base de datos no pública, cifrado de discos/respaldos cuando esté disponible y restauraciones probadas.
- Firewall con mínimo de puertos, actualizaciones del sistema, usuario de servicio sin privilegios y límites de recursos.
- Rate limiting, validación de entradas, protección de sesiones y registro de eventos administrativos.
- Entornos separados: desarrollo, pruebas y producción. Ninguna prueba debe modificar datos reales.
- Firma de releases protegida fuera del repositorio; verificar certificado, hash y artefacto antes de distribuir.

## 6. Infraestructura y continuidad

Producción requiere infraestructura bajo control operativo de PEGADOS: cómputo para APIs, base de datos persistente, almacenamiento multimedia adecuado, CDN, dominio, DNS, TLS, monitoreo y copias de seguridad. Separar la carga de vídeo de los servicios de control.

Antes de contratar se debe dimensionar por usuarios concurrentes, bitrate, almacenamiento, tráfico de salida, región y objetivos de recuperación. Un VPS pequeño puede alojar el piloto de API/CORE, pero no debe asumirse como infraestructura suficiente para streaming a escala.

Definir y probar:
- RPO (pérdida máxima de datos aceptable) y RTO (tiempo objetivo de recuperación).
- Copias automáticas cifradas y fuera del host principal.
- Restauración periódica y verificación de integridad.
- Alertas de disco, memoria, CPU, errores, latencia y expiración de certificados.
- Procedimiento de rollback de API y aplicaciones.

## 7. Escalabilidad internacional y concurrencia (requisito rector)

PEGADOS se diseña desde el inicio para crecimiento internacional: miles de usuarios concurrentes como objetivo inicial de operación y capacidad de evolucionar hacia cientos de miles o millones de sesiones concurrentes mediante escalamiento horizontal. Esto es un objetivo de arquitectura, no una capacidad actualmente demostrada.

### Reglas de arquitectura para escalar
- **No depender de un único VPS:** los servidores de API deben poder replicarse detrás de un balanceador; los nodos deben ser reemplazables y no guardar estado de sesión local.
- **Separar planos de carga:** API de producto, identidad, catálogo, reproducción/entrega multimedia, tareas asíncronas, datos y plano privado CORE/CONTROL deben tener límites de recursos y permisos independientes.
- **No transportar vídeo por la API ni por CORE:** los medios se sirven desde almacenamiento de origen y CDN con distribución por regiones, formatos adaptativos y URLs/tokens de acceso de duración limitada.
- **Datos con estrategia explícita:** base de datos administrada por PEGADOS, pool de conexiones, índices, caché, réplicas de lectura y particionamiento cuando las métricas lo justifiquen. No usar SQLite como base de datos de producción para millones de usuarios.
- **Trabajo asíncrono:** colas para notificaciones, procesamiento multimedia, analítica y tareas que no requieran respuesta inmediata; reintentos idempotentes y cola de fallos.
- **Resiliencia:** timeouts, límites de concurrencia, circuit breakers, backpressure, rate limits por usuario/IP/cliente y protección contra abuso.
- **Distribución global:** CDN y puntos de presencia regionales; APIs desplegables en más de una región cuando haya demanda y diseño de consistencia/replicación definido.
- **Observabilidad obligatoria:** métricas RED (tasa, errores, duración), uso de recursos, saturación, trazas distribuidas, logs estructurados y alertas accionables.
- **CORE y CONTROL privados:** no deben competir con el tráfico público ni compartir credenciales, cuotas o rutas públicas de administración.

### Capacidad: medir, no prometer
Antes de declarar una cifra de concurrencia se debe definir el perfil de carga: sesiones activas, solicitudes por segundo por usuario, mezcla de lectura/escritura, bitrate medio y máximo, regiones, picos de inicio simultáneo, duración de sesiones y objetivos de latencia. La capacidad se valida con pruebas de carga y estrés, pruebas de larga duración, fallos parciales y medición de costos.

Puertas mínimas antes de cada aumento de escala:
1. Pruebas reproducibles de carga con datos representativos y límites documentados.
2. Sin pérdida ni corrupción de datos; autorización y aislamiento entre usuarios verificados.
3. Latencia p95/p99, tasa de error, throughput y saturación dentro de objetivos acordados.
4. Escalamiento horizontal probado y recuperación ante caída de un nodo.
5. Pruebas de CDN y entrega de vídeo separadas de la carga de API.
6. Costos por mil usuarios concurrentes y por hora de reproducción medidos antes de ampliar regiones.

**Estado actual:** el código disponible es una base inicial privada; no existe evidencia de pruebas de miles o millones de usuarios, clúster, balanceador, CDN global ni despliegue multirregional. El VPS piloto solo sirve para validar la primera etapa y nunca debe anunciarse como infraestructura capaz de soportar escala internacional.

## 8. Fases de ejecución y puertas de aceptación

### Fase A — Base verificable
Inventario del repositorio, contratos API, modelo de amenazas, configuración por entorno, pruebas automáticas y documentación de despliegue. No comprar infraestructura todavía.

### Fase B — Núcleo privado
Desplegar CORE API en host controlado, TLS, secretos, persistencia, backup y restauración. Validar acceso privado desde CORE Android y separar CONTROL. Aceptación: pruebas de autorización, recuperación y monitoreo aprobadas.

### Fase C — Servicios de producto
Implementar identidad, catálogo y APIs de entretenimiento con pruebas de integración y permisos. Aceptación: flujos reales probados sin datos ficticios presentados como reales.

### Fase D — Motor multimedia
Integrar origen autorizado, almacenamiento, procesamiento, CDN y reproductor; medir consumo y calidad. Aceptación: reproducción, continuidad, control de acceso y métricas verificadas.

### Fase E — CONTROL privado
Consola administrativa independiente, autenticación reforzada, roles, confirmaciones para acciones sensibles y auditoría. Nunca embebida en la app pública. El diseño de identidad nominativa y sus puertas de aceptación se especifican en [PEGADOS-CONTROL-OPERATOR-IDENTITY.md](PEGADOS-CONTROL-OPERATOR-IDENTITY.md); no se considera implementado hasta superar esas pruebas.

### Fase F — Android/iOS y lanzamiento
Pruebas en dispositivos reales, accesibilidad, rendimiento, seguridad, firma oficial, revisión de tiendas, rollout gradual y plan de reversión.

### Fase G — Operación y crecimiento
SLO/alertas, respuesta a incidentes, capacidad, costos y escalamiento basado en métricas reales.

## 9. Estado comprobado en el repositorio al redactar

**Implementado en código:** API inicial de CORE, almacenamiento SQLite local, separación de token de lectura y token administrativo, endpoints de salud/resumen/eventos/actualización de dominios, pruebas automatizadas, utilidad de backup y archivos de contenedor.

**No desplegado / no verificado en producción:** servidor contratado, dominio y DNS, TLS público, copias remotas, base de datos de producción, adaptadores completos de los siete dominios, CONTROL completo, identidad de usuarios, catálogo de producción, motor de reproducción/CDN, publicación iOS y operación a escala.

La consola solo debe mostrar como `online` los chequeos realmente ejecutados. El éxito de una compilación no equivale a un servicio desplegado ni a una plataforma lista para usuarios.

## 11. Conexión del asistente y límites de propiedad

La conexión opcional del asistente debe cumplir íntegramente [PEGADOS-CORE-ASSISTANT-SECURITY.md](PEGADOS-CORE-ASSISTANT-SECURITY.md). El asistente no recibe credenciales, secretos, claves de firma, acceso root ni control directo de infraestructura. CORE conserva solo lectura; CONTROL permanece separado y cada operación sensible exige aprobación explícita, de un solo uso y vinculada a parámetros exactos. El botón conectar/desconectar no se considera implementado hasta que exista autenticación real, sesión revocable en servidor, puente privado, pruebas negativas y auditoría. La documentación no activa el servicio ni autoriza despliegues.

## 10. Regla de cambios

Todo cambio debe identificar alcance, archivos afectados, migraciones, riesgos, pruebas, impacto en versiones y método de reversión. Proteger builds y recursos oficiales. No modificar producción ni contratar servicios sin aprobación expresa del propietario.

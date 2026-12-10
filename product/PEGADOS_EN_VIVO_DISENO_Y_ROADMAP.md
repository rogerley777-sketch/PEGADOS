# PEGADOS EN VIVO — Diseño de producto y hoja de ruta

**Versión:** 1.1  
**Fecha:** 10 de diciembre de 2026  
**Estado:** propuesta de producto; no implementado ni lanzado.

## 1. Visión global

PEGADOS se diseña desde el inicio como una plataforma internacional. Perú puede ser un mercado de lanzamiento, pero no define los límites de la marca, el catálogo ni la experiencia. La interfaz, la identidad y la arquitectura deben poder crecer a Latinoamérica y después a otros mercados sin rehacer el producto.

PEGADOS EN VIVO será una experiencia de programación curada para descubrir qué ver ahora, qué viene después y qué especiales están disponibles. Debe sentirse como entretenimiento premium y cercano, no como un panel técnico ni una televisión anticuada.

La comunicación de producto será sencilla y traducible. Evitar jerga técnica, nombres difíciles y referencias exclusivamente peruanas. La personalidad puede ser cálida y memorable, pero universal. La localización permitirá adaptar idioma, moneda, fechas, zona horaria, clasificación por edades, subtítulos, audio y disponibilidad por territorio.

No debe confundirse con una señal de televisión lineal ya operativa. La primera versión puede ofrecer programación editorial y reproducción bajo demanda autorizada; la transmisión FAST real se activa solo cuando existan derechos, infraestructura, inserción publicitaria y operación suficientes.

## 2. Experiencia principal

En Inicio habrá una experiencia visible de En Vivo con:
- Una selección destacada: “Ahora en PEGADOS”.
- Qué está disponible ahora y qué viene después.
- Especiales y maratones seleccionados por el equipo editorial.
- Acceso claro para reproducir o explorar el título.
- Horarios convertidos automáticamente a la hora local del usuario.
- Recordatorios dentro de la plataforma para eventos programados, si se implementa esa función.

La navegación debe ser familiar y simple. Los géneros y colecciones son formas de descubrir contenido, no una lista obligatoria de canales con nombres técnicos. La interfaz debe permitir que cada mercado vea selecciones relevantes sin fragmentar la marca global.

## 3. Programación y eventos

La propuesta de valor es ayudar a descubrir algo bueno sin tener que buscar durante mucho tiempo:
- Noche de estreno.
- Maratones de fin de semana.
- Festivales y selecciones por género.
- Especiales de cine de cada país o región.
- Doble función.
- Semanas temáticas de anime, terror, comedia, acción o cine familiar.
- Colecciones de clásicos, éxitos y novedades.

Los especiales pueden adaptarse por territorio e idioma, manteniendo una identidad PEGADOS coherente. En la primera fase, estos eventos pueden ser colecciones y horarios de inicio bajo demanda. No prometer chat, votaciones ni simultaneidad hasta diseñar moderación y tecnología.

## 4. Catálogo y disponibilidad internacional

El catálogo se organiza para una marca mundial, pero cada título solo aparece donde existan derechos vigentes. La plataforma debe admitir:
- Disponibilidad por país y región.
- Idiomas de audio y subtítulos por título.
- Títulos y descripciones localizados.
- Clasificaciones por edades y controles parentales según mercado.
- Diferentes ventanas y modalidades de licencia.
- Selecciones editoriales locales y globales.

No asumir que un contrato para un país concede derechos para otros. No mostrar títulos en territorios no autorizados. La expansión de países depende de acuerdos de derechos, materiales localizados, pagos, cumplimiento y capacidad de atención.

## 5. Guía de programación (EPG)

Cada elemento de programación necesita:
- channel_id o collection_id
- content_id (título licenciado y activo)
- starts_at y ends_at con zona horaria definida
- territory / reglas de disponibilidad
- playback_mode (VOD, FAST o evento)
- artwork_id autorizado
- status (draft, scheduled, live, completed, cancelled)
- license_window_start y license_window_end

Validaciones obligatorias:
- No programar contenido fuera de su ventana de derechos.
- No mostrar título en países no licenciados.
- No superponer bloques en una misma programación lineal.
- Comprobar subtítulos, audio, clasificación por edades y materiales.
- Si un título pierde derechos, retirarlo de la programación y reemplazarlo por otro autorizado.

## 6. Arquitectura por etapas

### Fase 1 — MVP de programación editorial
- Experiencia En Vivo integrada en Inicio.
- Colecciones temáticas fáciles de explorar.
- Sección Ahora / Después / Esta noche, con hora local.
- Reproductor VOD con contenido licenciado.
- Panel administrativo para crear y ordenar bloques.
- Filtros por país, idioma, edad y derechos.
- Métricas básicas de visitas, reproducciones y finalización.
- Estructura preparada para traducciones y nuevos territorios.

Esta fase no requiere afirmar que existe un canal FAST lineal. El usuario puede entrar a una selección y reproducir el programa destacado o elegir un título disponible.

### Fase 2 — FAST real
Solo después de contar con:
- Paquetes de derechos FAST por territorio y ventana.
- Playout/streaming lineal 24/7, codificación y CDN.
- EPG sincronizada y monitoreo de continuidad.
- Inserción publicitaria SSAI/CSAI, medición y conciliación.
- DRM cuando lo exijan los contratos, seguridad y soporte.
- Procedimientos de sustitución ante fallos y contenido vencido.

### Fase 3 — Experiencia comunitaria
Evaluar recordatorios, listas compartidas, votaciones para elegir especiales y funciones sociales moderadas. No incluir chat abierto en el MVP.

## 7. Panel administrativo

Roles:
- Editor de programación: crea colecciones y bloques.
- Gestor de catálogo: revisa fichas, idiomas y materiales.
- Legal/derechos: valida territorios, modalidades y ventanas.
- Administrador: publica, pausa y audita cambios.

Antes de publicar un bloque, validar derechos y disponibilidad técnica. Mantener registro de quién aprobó cada título y cuándo.

## 8. Datos mínimos sugeridos

Entidades:
- live_channels / editorial_collections: nombre, slug, descripción, arte, orden, territorio e idioma.
- program_slots: programación, contenido, inicio, fin, territorio, modo y estado.
- content_rights: contenido, país, modalidad, inicio/fin, exclusividad, titular y contrato de referencia.
- playback_assets: contenido, archivo, idioma, subtítulos y estado técnico.
- program_events: tipo, título, fecha, mercado/canal/colección y estado.
- localizations: idioma, país/mercado, campos traducidos y estado de revisión.

No guardar documentos contractuales ni secretos en tablas públicas. Aplicar RLS y separar permisos editoriales de permisos legales.

## 9. Monetización y pagos a titulares

- SVOD: mantener el fondo de contenidos y la fórmula de reparto ya definida en el modelo PEGADOS.
- AVOD/FAST: contabilidad separada por ingresos publicitarios realmente cobrados y atribuidos.
- No mezclar horas de VOD con impresiones FAST/AVOD en una misma liquidación.
- No prometer ingresos, mínimos, anticipos ni exclusividades.
- Cada derecho debe identificar modalidad y territorio antes de activar un título.

## 10. Indicadores de éxito

- Usuarios que abren En Vivo por mercado.
- Minutos vistos por selección, programa y territorio.
- Porcentaje que continúa al siguiente bloque.
- Retención semanal de usuarios de En Vivo.
- Finalización y abandono por programa.
- Ingresos publicitarios válidos por mercado (cuando exista AVOD/FAST).
- Costo de entrega por hora vista.
- Porcentaje de programación con derechos verificados (objetivo: 100%).
- Cobertura de idiomas y subtítulos en el catálogo activo.

## 11. Decisiones pendientes antes de construir

1. Confirmar la ubicación de En Vivo en la navegación y en Inicio.
2. Priorizar colecciones según el catálogo que se consiga, sin fijar canales artificialmente.
3. Definir mercados iniciales como estrategia comercial, sin limitar la arquitectura global.
4. Elegir proveedor de vídeo/CDN, DRM y sistema publicitario antes de FAST real.
5. Aprobar diseño visual y flujos antes de tocar el código de la aplicación.

## 12. Regla de lanzamiento

PEGADOS EN VIVO no se anuncia como canal 24/7 hasta que exista reproducción lineal real, derechos FAST suficientes, guía de programación operativa, inserción publicitaria y monitoreo. Antes de eso se presenta honestamente como programación temática y eventos dentro de PEGADOS.

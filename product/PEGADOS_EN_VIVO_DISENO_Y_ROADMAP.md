# PEGADOS EN VIVO — Diseño de producto y hoja de ruta

**Versión:** 1.0  
**Fecha:** 10 de diciembre de 2026  
**Estado:** propuesta de producto; no implementado ni lanzado.

## 1. Visión

PEGADOS EN VIVO será la zona de programación continua de PEGADOS: una experiencia que permite entrar y encontrar algo interesante sin tener que elegir primero una película. Su identidad será una parrilla de canales temáticos con programación curada, horarios, especiales y eventos.

No debe confundirse con una señal de televisión lineal ya operativa. La primera versión puede ofrecer una experiencia de canal mediante programación editorial y reproducción bajo demanda autorizada; la transmisión lineal FAST real se activa solo cuando existan derechos, infraestructura, inserción publicitaria y operación suficientes.

## 2. Experiencia principal

En la portada habrá una sección visible EN VIVO con:
- Canal destacado: “Ahora en PEGADOS”.
- Guía de programación: ahora, después y próximos programas.
- Canales por interés.
- Cuenta regresiva para estrenos y especiales.
- Acceso directo a “Ver desde el inicio” cuando la licencia y el reproductor lo permitan.
- Recordatorios dentro de la plataforma para eventos programados, si se implementa esa función.

### Canales editoriales propuestos
1. PEGADOS Acción — acción, aventura y artes marciales.
2. PEGADOS Cine — películas populares de distintos años.
3. PEGADOS Terror — terror, suspenso y misterio.
4. PEGADOS Comedia — comedia y entretenimiento ligero.
5. PEGADOS Latino — cine y series de América Latina.
6. PEGADOS Anime — anime y animación japonesa.
7. PEGADOS Kids — infantil y familiar, con controles parentales.
8. PEGADOS Documentales — naturaleza, historia, ciencia y sociedad.
9. PEGADOS Series — maratones y temporadas.
10. PEGADOS Retro — clásicos y nostalgia.

Los nombres son de trabajo; validar marca, catálogo y derechos antes de publicarlos. Ningún canal se activa hasta tener suficientes títulos licenciados para sostener su programación.

## 3. La función que le da vida: programación y eventos

- Noche de estreno: horario anunciado, ficha de la película y recordatorio.
- Maratón de fin de semana: bloques temáticos de títulos licenciados.
- Festival PEGADOS: selección temporal por país, género o director, con permisos aplicables.
- Especial por país: cine peruano, mexicano, argentino, brasileño, colombiano y otros.
- Doble función: dos películas con tema común.
- Semana de anime / terror / comedia: programación editorial temporal.

En la primera fase, estos eventos pueden ser colecciones y horarios de inicio bajo demanda. No prometer chat, votaciones ni simultaneidad hasta diseñar moderación y tecnología.

## 4. Guía de programación (EPG)

Cada elemento de programación necesita:
- channel_id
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
- No superponer bloques en un mismo canal.
- Comprobar subtítulos, audio, clasificación por edades y materiales.
- Si un título pierde derechos, retirarlo de la parrilla y reemplazarlo por otro autorizado.

## 5. Arquitectura por etapas

### Fase 1 — MVP de programación editorial (primera prioridad)
- Página En Vivo.
- Canales como colecciones temáticas.
- Parrilla Ahora / Después / Esta noche.
- Reproductor VOD con contenido licenciado.
- Panel administrativo para crear y ordenar bloques.
- Filtros por país, idioma, edad y derechos.
- Métricas básicas de visitas, reproducciones y finalización.

Esta fase no requiere afirmar que existe un canal FAST lineal. El usuario puede entrar a un canal y reproducir el programa destacado o seleccionar un título de la programación.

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

## 6. Panel administrativo

Roles:
- Editor de programación: crea canales y bloques.
- Gestor de catálogo: revisa fichas, idiomas y materiales.
- Legal/derechos: valida territorios, modalidades y ventanas.
- Administrador: publica, pausa y audita cambios.

Antes de publicar un bloque, validar derechos y disponibilidad técnica. Mantener registro de quién aprobó cada título y cuándo.

## 7. Datos mínimos sugeridos

Entidades:
- live_channels: nombre, slug, descripción, arte, orden, estado.
- program_slots: canal, contenido, inicio, fin, territorio, modo, estado.
- content_rights: contenido, país, modalidad, inicio/fin, exclusividad, titular y contrato de referencia.
- playback_assets: contenido, archivo, idioma, subtítulos, estado técnico.
- program_events: tipo, título, fecha, canal/colección, estado.
- editorial_collections: nombre, territorio, género, periodo y elementos.

No guardar documentos contractuales ni secretos en tablas públicas. Aplicar RLS y separar permisos editoriales de permisos legales.

## 8. Monetización y pagos a titulares

- SVOD: mantener el fondo de contenidos y la fórmula de reparto ya definida en el modelo PEGADOS.
- AVOD/FAST: contabilidad separada por ingresos publicitarios realmente cobrados y atribuidos.
- No mezclar horas de VOD con impresiones FAST/AVOD en una misma liquidación.
- No prometer ingresos, mínimos, anticipos ni exclusividades.
- Cada derecho debe identificar modalidad y territorio antes de activar un canal.

## 9. Indicadores de éxito

- Usuarios que abren En Vivo.
- Minutos vistos por canal y territorio.
- Porcentaje que continúa al siguiente bloque.
- Retención semanal de usuarios de En Vivo.
- Finalización y abandono por programa.
- Ingresos publicitarios válidos por canal (cuando exista AVOD/FAST).
- Costo de entrega por hora vista.
- Porcentaje de programación con derechos verificados (objetivo: 100%).

## 10. Decisiones pendientes antes de construir

1. Confirmar si la primera versión debe aparecer en la app como pestaña principal o sección destacada de Inicio.
2. Confirmar los canales prioritarios según el catálogo que se consiga.
3. Definir países iniciales y controles de geodisponibilidad.
4. Elegir proveedor de vídeo/CDN, DRM y sistema publicitario antes de FAST real.
5. Aprobar diseño visual y flujos antes de tocar el código de la aplicación.

## 11. Regla de lanzamiento

PEGADOS EN VIVO no se anuncia como canal 24/7 hasta que exista reproducción lineal real, derechos FAST suficientes, guía de programación operativa, inserción publicitaria y monitoreo. Antes de eso se presenta honestamente como programación temática y eventos dentro de PEGADOS.

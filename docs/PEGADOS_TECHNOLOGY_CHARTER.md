# PEGADOS TECHNOLOGIES — Carta tecnológica

**Estado:** documento fundacional; no representa funciones ya implementadas.

## Misión
Diseñar, desarrollar, controlar y mantener tecnología cuya propiedad intelectual pertenezca a PEGADOS y a su titular legítimo. PEGADOS será una empresa tecnológica con un ecosistema de entretenimiento, no una simple interfaz sobre una plataforma ajena.

## Principios no negociables
1. **Propiedad verificable:** código original, documentación, diseños, marcas, dominios y derechos de explotación deben quedar bajo titularidad de PEGADOS o mediante cesiones/licencias escritas válidas.
2. **Control de arquitectura:** los servicios externos no serán el producto ni el núcleo irremplazable. Toda dependencia externa tendrá inventario, finalidad, coste, riesgo y plan de sustitución.
3. **Construcción progresiva:** desarrollar componentes propios por etapas; no fingir que una infraestructura alquilada o una librería de terceros es tecnología creada por PEGADOS.
4. **Seguridad desde el diseño:** privacidad, mínimo privilegio, cifrado, auditoría, recuperación y pruebas desde el primer día.
5. **Compatibilidad global:** idiomas, accesibilidad, zonas horarias, monedas, redes lentas y distintos tamaños de pantalla.
6. **Evolución sin romper:** ciclos de temporada con pruebas, versiones, migraciones, compatibilidad y reversión.
7. **Derechos de contenido:** solo publicar y distribuir contenido con derechos y autorizaciones documentadas.

## Arquitectura objetivo
- **PEGADOS CORE:** identidad interna, catálogo, permisos, configuración, APIs y eventos del ecosistema.
- **PEGADOS PLAYER:** reproducción propia, interfaz, telemetría respetuosa con privacidad y controles de calidad; integración solo con formatos/protocolos autorizados.
- **PEGADOS CLIENTS:** experiencias independientes para Android móvil, Google TV/Android TV, iOS y web. Cada cliente se valida por separado.
- **PEGADOS CLOUD:** servicios, almacenamiento y distribución operados bajo control administrativo y con portabilidad. La meta de largo plazo es operar infraestructura propia; cualquier etapa intermedia debe ser documentada y migrable.
- **PEGADOS AI:** búsqueda y recomendación con modelos evaluados, gobernanza de datos y opción de ejecutar modelos propios cuando la capacidad lo permita.
- **PEGADOS SECURITY:** identidad, claves, políticas, detección, respuesta a incidentes y auditoría transversal.
- **PEGADOS CONTROL:** consola privada de operaciones y fundador, separada de las aplicaciones públicas, con controles de acceso reforzados.

## Hoja de ruta por etapas
### Etapa 0 — Fundamentos y propiedad
- Inventariar repositorios, autores, licencias, dependencias, dominios, cuentas, certificados y activos.
- Definir titularidad de código y acuerdos con colaboradores.
- Crear entornos separados: desarrollo, pruebas y producción.
- Establecer política de cambios, copias y recuperación.

### Etapa 1 — Núcleo propio
- Especificar contratos de API y modelo de datos versionado.
- Construir servicios de identidad, catálogo, permisos y auditoría con pruebas.
- Mantener exportación de datos y portabilidad.
- Evitar acoplar la aplicación a un proveedor concreto.

### Etapa 2 — Experiencias y reproducción
- Crear el reproductor y la experiencia de TV con navegación por control remoto.
- Probar dispositivos reales, redes lentas, subtítulos, accesibilidad y recuperación de reproducción.
- No activar reproducción comercial hasta contar con derechos y fuentes autorizadas.

### Etapa 3 — Operación global
- Despliegue por regiones según demanda y legislación.
- Localización, monedas, impuestos, privacidad y soporte por territorio.
- Continuidad operativa, monitoreo y respuesta 24/7 cuando la escala lo justifique.

### Etapa 4 — Investigación y evolución
- Laboratorio PEGADOS para IA, códecs, compresión, accesibilidad y nuevas interfaces.
- Evaluación trimestral y planificación de temporada.
- Adoptar una tecnología solo con análisis de seguridad, licencia, coste, rendimiento y salida.

## Gobierno de temporadas
Cada temporada debe publicar: versión, cambios, riesgos, compatibilidad, pruebas, migraciones, plan de reversión y fecha de fin de soporte. Una actualización no se libera si compromete datos, seguridad o compatibilidad crítica.

## Definición de “propio”
Un componente se considera propio cuando PEGADOS controla su diseño, repositorio, mantenimiento, decisiones de versión y derechos legales de explotación. El uso de estándares abiertos o bibliotecas con licencia compatible puede ser necesario; se declara y audita, nunca se presenta como código original de PEGADOS.

## Criterio de éxito
PEGADOS puede cambiar de proveedor o alojar componentes en infraestructura propia sin reconstruir el producto desde cero, perder datos ni ceder el control de sus activos esenciales.

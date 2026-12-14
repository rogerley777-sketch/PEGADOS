# PEGADOS — arquitectura oficial de una plataforma central y dos clientes

**Arquitectura corregida por decisión expresa del fundador.**
Esta definición sustituye cualquier documento anterior que proponga aplicaciones adicionales para administrar el núcleo.

## Principio central

PEGADOS tendrá una sola plataforma tecnológica central: **PEGADOS SYSTEM CORE**. Toda la tecnología vive, se gobierna y se observa desde ese núcleo. No se crearán aplicaciones duplicadas de CORE, paneles paralelos del fundador ni centros de mando adicionales.

Alrededor del núcleo existirán únicamente dos aplicaciones conectadas:

1. **PEGADOS SYSTEM CORE** — plataforma principal.
2. **PEGADOS CONTROL** — cliente de supervisión operativa de PEGADOS.
3. **PEGADOS ENTRENAMIENTO+** — cliente de pruebas y validación de toda la tecnología.

CONTROL y ENTRENAMIENTO+ consumen APIs autenticadas de SYSTEM CORE. No contienen copias independientes de la lógica central ni administran infraestructura por fuera del núcleo.

## 1. PEGADOS SYSTEM CORE — la plataforma completa

SYSTEM CORE no es solamente un panel. Es la aplicación principal y el sistema tecnológico completo de PEGADOS, con sus servicios de backend y sus componentes de cliente.

Incluye y gobierna:
- Arquitectura, módulos, contratos y APIs.
- Motor de plataforma y servicios internos.
- Identidad, autenticación, sesiones, roles y permisos.
- Datos, persistencia, migraciones, auditoría y recuperación.
- Infraestructura, redes, almacenamiento y continuidad.
- Reproductor y tecnología multimedia.
- Clientes y compatibilidad de dispositivos.
- Seguridad, secretos, llaves y respuesta a incidentes.
- Versiones, compilación, firma, despliegues y reversión.
- Observabilidad: métricas, registros, trazas, alertas y diagnóstico.
- Integración con CONTROL y ENTRENAMIENTO+.
- Evolución tecnológica, investigación y laboratorio de IA.

La consola de supervisión del fundador forma parte de SYSTEM CORE. No se publicará como una cuarta aplicación separada. El acceso del fundador se valida en backend, con autenticación fuerte, permisos y auditoría.

## 2. PEGADOS CONTROL — cliente conectado

CONTROL se conecta a SYSTEM CORE mediante APIs autenticadas para consultar y supervisar la operación de la aplicación de entretenimiento PEGADOS: disponibilidad, módulos, versiones, errores e incidentes. Las acciones administrativas autorizadas se ejecutan en CORE, no mediante lógica privilegiada duplicada en CONTROL.

## 3. PEGADOS ENTRENAMIENTO+ — cliente conectado

ENTRENAMIENTO+ se conecta a SYSTEM CORE para probar toda la tecnología: servicios, APIs, infraestructura, seguridad, datos, reproductor, clientes, integraciones y versiones.

Debe ejecutar pruebas funcionales, integración, regresión, compatibilidad y rendimiento; detectar, documentar y clasificar fallos; validar cambios antes de producción; y conservar evidencias e historial.

Resultados: aprobado, aprobado con observaciones, fallido o no probado. Las pruebas destructivas y de carga se limitan a entornos aislados y requieren autorización.

## Conexión y autoridad

- SYSTEM CORE es la fuente única de verdad y autoridad tecnológica.
- CONTROL y ENTRENAMIENTO+ usan identidades de servicio separadas, credenciales de alcance mínimo y APIs versionadas.
- Ninguna aplicación cliente puede saltarse los permisos del backend.
- El fundador puede usar el asistente de IA conectado a fuentes autorizadas de CORE para analizar registros, explicar alertas, detectar patrones y proponer correcciones. Las acciones de cambio requieren autorización explícita y auditoría.
- Sin conexión y autenticación verificadas, la interfaz debe mostrar «no verificado»; nunca inventar telemetría.

## Regla de producto

**No crear más aplicaciones para dividir SYSTEM CORE.** Las capacidades nuevas se incorporan como módulos dentro de la plataforma central. Solo SYSTEM CORE, CONTROL y ENTRENAMIENTO+ son las aplicaciones del ecosistema tecnológico.

## Estado real

Esta arquitectura define el destino oficial, no declara terminadas las integraciones. Cada servicio, API, prueba, autenticación y conexión se marca como pendiente hasta implementarse y verificarse. Las ramas oficiales y APK firmadas existentes se preservan.

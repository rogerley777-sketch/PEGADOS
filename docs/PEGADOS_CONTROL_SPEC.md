# PEGADOS CONTROL — Supervisión de la aplicación de entretenimiento

**Nombre:** PEGADOS CONTROL  
**Estado:** especificación funcional; las funciones deben conectarse y probarse antes de declararse operativas.

## Única responsabilidad
PEGADOS CONTROL se encarga de la aplicación PEGADOS para ver que no esté fallando. Su función es supervisar el estado y funcionamiento de la plataforma de entretenimiento y sus experiencias públicas. No administra ni gobierna la tecnología global.

## Qué supervisa
- Disponibilidad de PEGADOS y sus pantallas principales.
- Inicio de sesión y registro de errores de acceso.
- Catálogo, búsqueda, fichas y listas del usuario.
- Reproducción: errores, carga, interrupciones y compatibilidad, cuando el reproductor esté integrado.
- Estado de las versiones publicadas de la app y compatibilidad de dispositivos.
- Errores reportados por usuarios, fallos y rendimiento.
- Estado de funciones conectadas y avisos cuando un módulo esté pendiente o degradado.
- Historial de incidentes de la aplicación y seguimiento de su resolución.

## Qué NO controla
- No administra PEGADOS SYSTEM CORE.
- No gestiona servidores globales, redes, bases de datos centrales ni claves maestras.
- No controla el laboratorio de IA ni la hoja de ruta tecnológica general.
- No gobierna la seguridad de toda la infraestructura.
- No sustituye a SYSTEM CORE CONTROL.

## Funciones previstas
1. **Estado de la app:** operativo, degradado, fuera de servicio o sin datos.
2. **Salud por módulo:** acceso, catálogo, búsqueda, cuenta, lista y reproducción.
3. **Errores y diagnóstico:** versión, dispositivo, hora, código de error y pasos para reproducir, minimizando datos personales.
4. **Versiones:** qué versión de PEGADOS está publicada y qué errores conocidos tiene.
5. **Incidentes:** abrir, asignar, seguir y cerrar problemas de la aplicación.
6. **Alertas:** avisar de fallos confirmados y cambios de estado.
7. **Pruebas:** ejecutar comprobaciones seguras y no destructivas de los flujos principales.

## Seguridad y privacidad
- Acceso privado por roles y MFA.
- Solo recibe la telemetría necesaria para diagnosticar la aplicación.
- No muestra contraseñas, tokens, contenido privado ni datos personales innecesarios.
- Toda acción administrativa queda registrada.
- No puede ejecutar cambios en SYSTEM CORE.
- Las operaciones de diagnóstico comienzan como solo lectura.

## Criterio de éxito
El responsable abre PEGADOS CONTROL y puede saber si la aplicación PEGADOS está funcionando, qué módulo falla, desde cuándo, a qué versiones o dispositivos afecta y cuál es el estado de su solución.

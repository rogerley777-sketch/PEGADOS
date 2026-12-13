# PEGADOS — arquitectura de las tres aplicaciones

**Aclaración de producto confirmada por el fundador el 13-12-2026.**
Esta arquitectura pertenece exclusivamente al repositorio PEGADOS.

PEGADOS se organiza en tres aplicaciones independientes y coordinadas:

## 1. PEGADOS SYSTEM CORE
Es el núcleo y la tecnología completa de PEGADOS: arquitectura, servicios, APIs, identidad, datos, infraestructura, reproductor, clientes, seguridad, versiones y evolución tecnológica. Es la base tecnológica sobre la que funcionan los demás componentes.

## 2. PEGADOS CONTROL
Es la aplicación independiente de control y supervisión de PEGADOS. Permite al responsable consultar el estado operativo de la aplicación PEGADOS, sus módulos, versiones, errores e incidentes, y dar seguimiento a su funcionamiento. No sustituye ni absorbe SYSTEM CORE.

## 3. PEGADOS ENTRENAMIENTO
Es la aplicación independiente encargada de verificar y poner a prueba **toda la tecnología de PEGADOS**, no solamente la interfaz de entretenimiento. Debe evaluar SYSTEM CORE, servicios, APIs, infraestructura, seguridad, datos, reproductor, clientes, integraciones, versiones y los flujos supervisados por PEGADOS CONTROL.

### Responsabilidades de PEGADOS ENTRENAMIENTO
- Ejecutar pruebas funcionales, de integración, regresión, compatibilidad y rendimiento.
- Verificar que los servicios y módulos del SYSTEM CORE funcionen correctamente.
- Comprobar los flujos de PEGADOS en dispositivos y versiones compatibles.
- Detectar, documentar y clasificar fallos, riesgos y degradaciones.
- Validar cambios y actualizaciones antes de que se aprueben para producción.
- Ejecutar pruebas de recuperación y continuidad cuando estén habilitadas.
- Mantener resultados reproducibles, evidencias, historial y reportes de calidad.
- Emitir resultados claros: aprobado, aprobado con observaciones, fallido o no probado.

### Separación obligatoria
- SYSTEM CORE construye, mantiene y evoluciona la tecnología.
- PEGADOS CONTROL supervisa el estado y la operación de PEGADOS.
- PEGADOS ENTRENAMIENTO verifica y prueba la tecnología completa de PEGADOS.

Son tres aplicaciones separadas, con interfaces y responsabilidades propias. Pueden intercambiar resultados mediante APIs y permisos controlados, pero no se fusionan en una sola aplicación.

### Seguridad y límites
Las pruebas destructivas, cambios de datos, pruebas de carga que puedan afectar producción y despliegues requieren un entorno aislado y autorización expresa. ENTRENAMIENTO debe preferir desarrollo/staging y pruebas no destructivas. Ninguna aplicación puede mostrar como verificado algo que no haya ejecutado realmente.

### Estado de implementación
Este documento fija la arquitectura funcional. No afirma que las tres aplicaciones estén ya terminadas, conectadas entre sí ni desplegadas. Cada integración y capacidad se marcará como pendiente hasta que exista implementación y prueba verificable.

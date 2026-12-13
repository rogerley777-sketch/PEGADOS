# PEGADOS ENTRENAMIENTO — primera entrega técnica

## Objetivo
Aplicación Android independiente dedicada a verificar toda la tecnología PEGADOS: SYSTEM CORE, servicios, APIs, infraestructura, seguridad, datos, reproductor, clientes, integraciones y versiones.

## Primera entrega
- Módulo Android independiente: `:training`.
- Identificador: `com.pegados.training`.
- Nombre visible: PEGADOS ENTRENAMIENTO.
- Pantalla inicial con seis dominios de verificación.
- Estado honesto: laboratorio inicial, sin conexión a producción.
- Los resultados se muestran como NO EJECUTADO hasta que haya un ejecutor real y evidencia.
- No hay llamadas de red, escrituras, pruebas destructivas ni acceso a secretos.

## Próximas capas
1. Catálogo versionado de casos de prueba y criterios de aceptación.
2. Ejecutor de pruebas en entorno aislado (CI/staging), con resultados firmados y evidencias.
3. Conectores de solo lectura para observabilidad y estado de SYSTEM CORE.
4. Pruebas funcionales y de regresión de PEGADOS CONTROL y la app PEGADOS.
5. Informes de cobertura, fallos, severidad y tendencias.
6. Aprobación humana antes de cualquier prueba con riesgo o promoción a producción.

## Reglas
- No marcar una prueba como aprobada si no se ejecutó.
- No ejecutar carga, borrado, migraciones o recuperación destructiva en producción.
- No guardar credenciales en la aplicación.
- Cada resultado debe incluir versión, entorno, fecha, evidencia y estado.

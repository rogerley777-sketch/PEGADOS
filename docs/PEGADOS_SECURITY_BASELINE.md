# PEGADOS SECURITY — Línea base de seguridad

**Estado:** política y requisitos iniciales. No certifica que todos los controles estén implementados.

## Objetivo
Proteger usuarios, contenido, propiedad intelectual, operaciones y continuidad de PEGADOS. La seguridad es requisito de lanzamiento, no una mejora opcional.

## Controles obligatorios
### Identidad y acceso
- MFA obligatorio para fundador, administradores, repositorios, infraestructura y cuentas de publicación.
- Roles separados y mínimo privilegio; prohibido compartir cuentas.
- Acceso de emergencia controlado, con doble aprobación cuando sea viable y registro inmutable.
- Sesiones revocables; límites de intentos y detección de inicio de sesión anómalo.
- Nunca confiar únicamente en una comprobación de rol hecha en el cliente: autorizar también en el servidor.

### Secretos y criptografía
- No guardar contraseñas, tokens, claves privadas, keystores ni secretos en Git, APK, frontend, logs o capturas.
- Guardar secretos en un gestor dedicado; rotar ante exposición o sospecha.
- TLS para tráfico; cifrado en reposo para datos sensibles y copias.
- Claves separadas por entorno y finalidad; acceso auditado y recuperación probada.
- Firmar paquetes y actualizaciones; verificar firma e integridad antes de distribuir.

### Aplicaciones y APIs
- Validación de entradas en servidor, consultas parametrizadas y límites de solicitudes.
- Protección contra abuso, automatización maliciosa y enumeración de cuentas.
- CORS, redirecciones OAuth y enlaces profundos con lista permitida estricta.
- No exponer endpoints administrativos en clientes públicos.
- Revisar dependencias, licencias y vulnerabilidades antes de cada liberación.

### Datos y privacidad
- Recoger solo datos necesarios y definir finalidad y retención.
- Separar datos de desarrollo, pruebas y producción; usar datos ficticios en pruebas.
- Aplicar controles por fila/objeto en servidor y pruebas negativas entre usuarios.
- Registrar accesos administrativos y cambios sensibles sin almacenar secretos ni datos excesivos.
- Definir procesos de exportación, corrección y eliminación según la legislación aplicable.

### Infraestructura y continuidad
- Separar desarrollo, staging y producción.
- Copias cifradas, aisladas y con pruebas periódicas de restauración.
- Monitoreo de disponibilidad, errores, actividad administrativa y señales de intrusión.
- Plan escrito de respuesta a incidentes, comunicación y recuperación.
- Actualizaciones de seguridad con ventanas y procedimiento de reversión.

## Puertas de seguridad antes de publicar
1. Revisión de cambios y dependencias.
2. Análisis estático y detección de secretos.
3. Pruebas de autenticación, autorización y aislamiento de datos.
4. Verificación de firma del artefacto y trazabilidad del commit.
5. Pruebas funcionales y de regresión en dispositivos objetivo.
6. Copia de seguridad y reversión disponibles.
7. Aprobación documentada del responsable.

## Respuesta a incidentes
1. Contener el acceso o componente afectado.
2. Preservar evidencias y registros.
3. Revocar sesiones, credenciales o claves comprometidas.
4. Evaluar alcance sobre usuarios, datos y contenido.
5. Recuperar desde una versión limpia y copias verificadas.
6. Comunicar según obligaciones legales y contractuales.
7. Documentar causa raíz y medidas preventivas.

## Reglas para el repositorio
- Mantener secretos fuera del control de versiones.
- Proteger ramas de producción y exigir revisión.
- Usar permisos mínimos para CI.
- Fijar versiones de acciones y dependencias críticas.
- Conservar artefactos firmados, hashes, logs de build y relación commit-release.

## Alcance y honestidad
Este documento define el estándar objetivo. Cada control debe marcarse como **pendiente**, **implementado** o **verificado**, con evidencia. No afirmar que PEGADOS está protegido, auditado o certificado hasta completar pruebas independientes y registrar resultados.

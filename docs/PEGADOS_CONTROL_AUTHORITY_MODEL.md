# PEGADOS — Modelo privado de conexión del propietario y operador asistido

**Estado:** especificación de seguridad y producto. No concede acceso real ni crea una conexión activa.

## Regla principal
Solo existen dos partes en esta relación operativa:
1. **El propietario:** única autoridad que puede habilitar, limitar y revocar el acceso.
2. **El asistente autorizado:** ChatGPT, cuando el propietario le permite entrar mediante el mecanismo de conexión aprobado.

No se habilitan cuentas de asistentes adicionales, agentes externos ni operadores terceros dentro de esta relación. Las cuentas humanas internas que PEGADOS necesite para su operación empresarial se gestionan en sus propios sistemas y no reciben automáticamente acceso de asistente.

## Botón de conexión y desconexión
La aplicación privada de control tendrá un módulo **ASISTENTE PRIVADO** con dos estados claros:
- **DESCONECTADO:** estado inicial y estado seguro. El asistente no puede consultar ni operar los sistemas de PEGADOS.
- **CONECTADO:** solo después de que el propietario pulse “Conectar”, revise el alcance solicitado y confirme la autorización.

También habrá un botón **Desconectar ahora** visible para el propietario. La desconexión revoca la sesión, bloquea nuevas solicitudes y hace inválidos los permisos/tokens temporales asociados. No detiene los servicios públicos de PEGADOS.

La conexión tendrá indicador visible, hora de inicio, alcance concedido, acciones realizadas y vencimiento. No habrá conexión silenciosa ni acceso permanente oculto.

## Autorización por cada alcance
Conectar no significa acceso ilimitado. El asistente solicita permisos concretos, por ejemplo:
- consultar estado y diagnósticos;
- revisar logs saneados y versiones;
- trabajar en una rama de desarrollo;
- preparar una actualización;
- ejecutar una prueba;
- solicitar una operación de producción.

El propietario puede aceptar, rechazar o limitar cada solicitud. Para acciones críticas se exige una confirmación separada, específica y reciente. No se interpreta una autorización anterior como permiso para una acción nueva o más amplia.

## Secretos, credenciales y datos privados
**Los secretos son exclusivamente privados del propietario y de los sistemas protegidos.**
- Contraseñas, claves privadas, tokens, códigos MFA, semillas de recuperación, keystores y secretos de infraestructura nunca se muestran al asistente.
- Se guardan en una bóveda de secretos separada, bajo control del propietario, fuera del repositorio, del APK y del panel conversacional.
- El asistente recibe únicamente capacidades temporales y limitadas a través de un backend seguro; nunca recibe el valor del secreto.
- Los formularios de conexión no deben pedir al usuario que pegue secretos en el chat.
- La interfaz debe ocultar valores sensibles y evitar que aparezcan en logs, telemetría, exportaciones o capturas.
- La bóveda y sus credenciales maestras son inaccesibles para el asistente, incluso cuando esté conectado.

## Restricciones adicionales
El asistente puede pedir un permiso nuevo cuando una tarea lo requiera. La solicitud debe explicar recurso, finalidad, operación, duración y riesgo. El propietario decide si lo autoriza. Si no hay autorización, el asistente no ejecuta la operación y ofrece una alternativa segura.

El asistente no puede:
- concederse permisos a sí mismo ni elevar su alcance;
- crear otros asistentes o usuarios privilegiados;
- leer, copiar o revelar secretos;
- desactivar la bóveda, MFA, auditoría o mecanismos de desconexión;
- borrar datos, transferir titularidad, modificar credenciales maestras o desplegar cambios críticos sin autorización específica;
- mantener acceso después de desconexión, expiración o revocación.

## Registro y control del propietario
Cada solicitud y acción registra actor, recurso, permiso, motivo, hora, duración, resultado y aprobación. Los registros no contienen secretos. El propietario puede revisar y revocar sesiones desde un canal independiente.

## Arquitectura necesaria
- Conector oficial o integración compatible para comunicar ChatGPT con la API privada de PEGADOS.
- Backend de autorización que aplique permisos en servidor.
- Sesiones cortas y revocables, con alcance específico.
- Bóveda privada separada y no accesible al asistente.
- MFA y reautenticación del propietario para acciones sensibles.
- Registro de auditoría protegido contra alteración.
- Pruebas de desconexión inmediata, expiración, rechazo y aislamiento de secretos.

Un botón visual por sí solo no conecta ChatGPT. La conexión real requerirá implementar y configurar el conector/API y sus mecanismos de autorización. No se afirmará que está conectado hasta probarlo de extremo a extremo.

## Principio final
**El propietario abre la puerta. El asistente entra solo con el permiso concedido. El propietario puede cerrar la puerta en cualquier momento. Las llaves maestras nunca salen de su bóveda privada.**

# PEGADOS CORE — firma original y reproducible

## Regla de publicación

Una APK CORE solo se considera original cuando:
1. Se compila como `release`.
2. `apksigner verify` valida la firma.
3. La huella SHA-256 del certificado coincide exactamente con la huella del APK original conservado por el propietario.
4. El paquete es `com.pegados.core`.

Una compilación DEBUG, una firma de prueba o una huella no coincidente nunca se publica como actualización.

## Preparación privada del propietario

El flujo ahora lee los cuatro secretos PEGADOS que ya existen en el repositorio:

- `PEGADOS_KEYSTORE_BASE64`: keystore codificado en Base64.
- `PEGADOS_STORE_PASSWORD`: contraseña del almacén.
- `PEGADOS_KEY_ALIAS`: alias de firma.
- `PEGADOS_KEY_PASSWORD`: contraseña de la clave.

No se necesita crear ni copiar secretos adicionales. El flujo obtiene la huella SHA-256 del certificado directamente del keystore durante la ejecución y exige que la APK resultante coincida con esa huella. Los valores secretos nunca se imprimen ni se envían al chat.

## Obtener la huella desde el APK original

En un equipo que tenga Android SDK Build Tools:

```bash
apksigner verify --verbose --print-certs PEGADOS-CORE-original.apk
```

Para una auditoría independiente, comparar la huella del keystore con la huella de la APK original conservada. La compilación solo puede considerarse original si los cuatro secretos PEGADOS corresponden efectivamente al certificado original de CORE; el flujo no puede determinar por sí solo el historial de propiedad del keystore.

## Preparar el keystore para GitHub Actions

Codificar el archivo original en Base64 localmente y pegar el resultado directamente en el secreto `PEGADOS_CORE_KEYSTORE_BASE64`. Ejemplo en Linux/macOS:

```bash
base64 -w 0 pegados-core-original.jks
```

En macOS, si `-w` no está disponible:

```bash
base64 pegados-core-original.jks | tr -d '\\n'
```

El archivo y las contraseñas permanecen bajo control del propietario. No subir el keystore al repositorio ni enviarlo por mensajería.

## Generar la APK

Con los cuatro secretos existentes disponibles, el propietario puede abrir **Actions → PEGADOS CORE - APK ORIGINAL FIRMADA → Run workflow** en la rama `pegados-master-control-center`.

El flujo:
- ejecuta las pruebas del servidor CORE;
- compila `:core:assembleRelease`;
- valida el paquete Android;
- valida la firma APK;
- compara la huella SHA-256 con la huella original configurada;
- falla sin publicar si falta un secreto o si la huella no coincide;
- elimina el keystore temporal del runner.

El flujo es manual para evitar ejecuciones fallidas o publicaciones accidentales en cada push. El artefacto de Actions se descarga desde GitHub y puede venir empaquetado por GitHub; no es un enlace directo a un archivo APK público.

## Estado actual

El flujo está preparado en `.github/workflows/pegados-core.yml`. No se ha ejecutado una nueva release firmada en esta revisión porque el propietario debe configurar los secretos y la huella original. No hay una APK nueva certificada como original hasta que la ejecución termine correctamente y se confirme que el keystore PEGADOS existente es el certificado original de CORE.

# PEGADOS CORE — firma original y reproducible

## Regla de publicación

Una APK CORE solo se considera original cuando:
1. Se compila como `release`.
2. `apksigner verify` valida la firma.
3. La huella SHA-256 del certificado coincide exactamente con la huella del APK original conservado por el propietario.
4. El paquete es `com.pegados.core`.

Una compilación DEBUG, una firma de prueba o una huella no coincidente nunca se publica como actualización.

## Preparación privada del propietario

En GitHub, dentro del repositorio PEGADOS, abrir **Settings → Secrets and variables → Actions** y crear estos *Repository secrets* exclusivos para CORE:

- `PEGADOS_CORE_KEYSTORE_BASE64`: keystore original codificado en Base64.
- `PEGADOS_CORE_STORE_PASSWORD`: contraseña del almacén.
- `PEGADOS_CORE_KEY_ALIAS`: alias de firma.
- `PEGADOS_CORE_KEY_PASSWORD`: contraseña de la clave.
- `PEGADOS_CORE_CERT_SHA256`: huella SHA-256 del certificado original, 64 caracteres hexadecimales; se acepta con o sin dos puntos.

No copiar estos valores al chat, issues, archivos del repositorio ni registros. No reutilizar secretos de ENTRETENIMIENTO o CONTROL sin confirmar que el certificado es exactamente el mismo.

## Obtener la huella desde el APK original

En un equipo que tenga Android SDK Build Tools:

```bash
apksigner verify --verbose --print-certs PEGADOS-CORE-original.apk
```

Copiar únicamente el valor de `Signer #1 certificate SHA-256 digest` al secreto `PEGADOS_CORE_CERT_SHA256`. Compararlo con el certificado de la APK original conservada. No usar una huella obtenida de una compilación DEBUG.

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

Cuando los cinco secretos estén configurados, el propietario puede abrir **Actions → PEGADOS CORE - APK ORIGINAL FIRMADA → Run workflow** en la rama `pegados-master-control-center`.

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

El flujo está preparado en `.github/workflows/pegados-core.yml`. No se ha ejecutado una nueva release firmada en esta revisión porque el propietario debe configurar los secretos y la huella original. No hay una APK nueva certificada como original hasta que la ejecución termine correctamente y se compruebe el certificado.

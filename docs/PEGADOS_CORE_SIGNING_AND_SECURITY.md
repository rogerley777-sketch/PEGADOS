# Firma permanente de PEGADOS CORE

## Principio
La clave de firma pertenece al propietario de PEGADOS. No se guarda en Git, en el APK, en mensajes ni en archivos públicos. Perder la clave impide actualizar instalaciones existentes con la misma identidad Android.

## Crear la clave en un equipo controlado por el propietario
Con JDK instalado, generar un keystore privado fuera del repositorio:

```bash
keytool -genkeypair -v -keystore pegados-core-release.jks -alias pegados-core -keyalg RSA -keysize 4096 -validity 10000
```

Guardar el archivo y las contraseñas en dos respaldos cifrados separados. No regenerar la clave para futuras versiones de CORE.

## Registrar secretos en GitHub
En el repositorio PEGADOS, abrir Settings → Secrets and variables → Actions → New repository secret. Crear estos cuatro secretos:

- `PEGADOS_CORE_KEYSTORE_BASE64`: contenido Base64 del keystore. En Linux/macOS: `base64 -w 0 pegados-core-release.jks` (en macOS, usar `base64 pegados-core-release.jks | tr -d '\\n'`).
- `PEGADOS_CORE_STORE_PASSWORD`: contraseña del keystore.
- `PEGADOS_CORE_KEY_ALIAS`: `pegados-core` (o el alias elegido al crearla).
- `PEGADOS_CORE_KEY_PASSWORD`: contraseña de la clave.

No enviar valores al chat, no incluirlos en commits y no compartirlos con terceros.

## Publicar
Después de registrar los secretos, ejecutar Actions → “PEGADOS CORE - release firmada con clave del propietario” → Run workflow. El flujo compila release, verifica la firma con apksigner y comprueba el package id `com.pegados.core`. Solo si todo pasa publica `PEGADOS-CORE-OFICIAL-FIRMADO`.

## Seguridad y continuidad
- Mantener la clave maestra fuera de GitHub y del repositorio.
- Restringir quién puede editar workflows y acceder a Actions.
- No cambiar el keystore entre versiones.
- La primera instalación firmada debe reemplazar la instalación debug anterior; Android no permite actualizar una app con otra firma.
- La firma identifica el paquete; no demuestra por sí sola propiedad intelectual ni protege el backend. Proteger también repositorio, APIs, datos y servicios.

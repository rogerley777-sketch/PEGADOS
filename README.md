# PEGADOS

Aplicación Android de entretenimiento PEGADOS.

## Estado
- Prototipo Android con interfaz local en WebView.
- Categorías: Películas, Series, Anime, Documentales e Infantil.
- Acceso visual por Google y correo. La autenticación real aún requiere OAuth y backend.
- Catálogo de demostración; no incluye derechos de distribución ni contenido comercial.

## Estructura prevista
```
app/src/main/
  AndroidManifest.xml
  java/
  res/
  assets/
    index.html
    app.js
    styles.css
    assets/pegados-entry.webp
```

## Compilación
Requiere JDK 17, Android SDK y Android Gradle Plugin compatible. Compilar con `assembleDebug`.

## Seguridad
No subir claves de firma, contraseñas, tokens ni archivos de configuración local. Las claves release deben mantenerse fuera del repositorio.

## Diseño
Mantener el logo PEGADOS aprobado. La interfaz debe tener identidad premium internacional propia; no copiar marcas ni interfaces existentes.

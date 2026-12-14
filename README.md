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


## PEGADOS CORE — arquitectura del sistema propio

PEGADOS CORE es el centro privado de supervisión tecnológica. Su ejecución en producción no depende de GitHub Actions ni de un proveedor PaaS.

- **CORE Android:** consola privada de lectura, conectada por HTTPS al servidor PEGADOS.
- **PEGADOS SERVER:** API privada, comprobaciones locales, registro de eventos y persistencia SQLite.
- **CONTROL:** plano administrativo privado, separado de la lectura de CORE y autenticado con credencial distinta.
- **Motor y clientes:** módulos de entretenimiento y aplicaciones que se integrarán bajo el mismo sistema.
- **Datos y continuidad:** almacenamiento persistente y utilidad de respaldos locales.

Los siete dominios se mantienen en un solo mapa: arquitectura y servicios; infraestructura y red; datos y persistencia; seguridad e identidad; motor y clientes; versiones y despliegues; observabilidad.

Los estados no se simulan. CORE verifica almacenamiento, integridad de SQLite, separación de credenciales y registro de eventos en el servidor propio. Los módulos aún no instrumentados permanecen pendientes.

### Estructura de CORE

```
core/
  src/main/                 # Aplicación Android privada
  system-server/
    server.py               # API privada propia
    backup.py               # Respaldo consistente SQLite
    test_server.py          # Pruebas de API y separación de roles
    deploy/                 # Contenedor y despliegue en servidor PEGADOS
```

GitHub se conserva como repositorio de código y herramienta temporal de compilación. No es una dependencia de ejecución de PEGADOS.

## Documento rector

La arquitectura objetivo, límites entre módulos, requisitos de seguridad, fases de ejecución y estado real de implementación están definidos en [docs/PEGADOS-PLATFORM-ARCHITECTURE.md](docs/PEGADOS-PLATFORM-ARCHITECTURE.md). Ese documento distingue expresamente código implementado de infraestructura y funciones todavía pendientes; una compilación correcta no significa que producción esté desplegada.

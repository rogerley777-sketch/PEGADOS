# PEGADOS — Política de tecnología propia e independencia

## Decisión de producto
PEGADOS se construye como una plataforma tecnológica propia, con identidad, arquitectura, lógica de negocio, interfaces, servicios y propiedad intelectual controlados por PEGADOS. No se copiarán productos, marcas, interfaces ni sistemas de otras empresas. No se presentará una integración externa como si fuera tecnología desarrollada por PEGADOS.

## Principio de independencia
La meta es que la experiencia, las reglas de negocio y el funcionamiento central de PEGADOS dependan de componentes diseñados y mantenidos por PEGADOS:
- PEGADOS ENTRETENIMIENTO: producto principal y experiencia de usuario.
- PEGADOS CORE: arquitectura y plano tecnológico central, servicios propios, contratos internos, identidad técnica, observabilidad y gobierno de versiones.
- PEGADOS CONTROL: supervisión operativa de ENTRETENIMIENTO.
- PEGADOS ENTRENAMIENTO: verificación técnica y funcional de los componentes PEGADOS.

## Dependencias externas: transparencia obligatoria
No se afirmará que PEGADOS controla físicamente tecnologías que no posee. Sistemas operativos móviles, hardware, redes de Internet, tiendas de aplicaciones, certificados, proveedores de conectividad, infraestructura alquilada y pasarelas de pago pueden seguir siendo dependencias externas. Si se usan, deben:
1. quedar identificadas en un inventario de dependencias;
2. estar detrás de interfaces/adaptadores propios cuando sea viable;
3. tener permisos mínimos, contratos claros y controles de seguridad;
4. permitir sustitución cuando sea técnica y legalmente viable;
5. no ser presentadas como propiedad o desarrollo de PEGADOS.

## Arquitectura requerida
- Definir APIs y contratos internos versionados y documentados por PEGADOS.
- Mantener lógica de negocio, modelos de datos, permisos y flujos críticos bajo control del proyecto.
- Separar adaptadores de proveedores de los dominios centrales.
- Evitar acoplamiento innecesario a SDKs propietarios.
- Diseñar exportación, respaldo y recuperación de datos para reducir dependencia de un proveedor.
- Registrar cada componente con: propietario, función, repositorio, versión, datos tratados, dependencia externa, riesgo y plan de sustitución.
- No incorporar código de terceros sin revisar licencia, seguridad, mantenimiento y atribución.
- No copiar código, marcas, interfaces protegidas ni secretos de terceros.

## Protección y propiedad
- Repositorios privados cuando corresponda, control de acceso y revisión de cambios.
- Secretos fuera del código fuente; claves de firma custodiadas por el propietario.
- Versiones release reproducibles, firmadas con claves persistentes y verificadas antes de distribuir.
- Auditoría de dependencias y licencias, análisis de vulnerabilidades y registro de procedencia del código.
- Copias de seguridad y recuperación probadas.
- La firma del APK protege la continuidad de identidad del paquete, pero no sustituye la protección legal de propiedad intelectual ni la seguridad del backend.

## Criterio de aceptación
Un módulo solo se declara propio, protegido y listo cuando existe evidencia de autoría/procedencia, licencia compatible, pruebas, controles de acceso, documentación, versión reproducible y verificación de seguridad. Un panel visual sin servicios conectados no cuenta como plataforma tecnológica terminada.

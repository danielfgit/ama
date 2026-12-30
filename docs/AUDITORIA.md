# AMA — Resumen de seguridad

Fecha: 31-12-2026. Versión revisada: 3.5.2 (`ama.version`), commit `7e06b8c`.
Este documento reúne en una tabla lo que un auditor necesita saber. El detalle está en los documentos que enlaza.

| Tema | Situación | Detalle |
|---|---|---|
| Permisos que se piden al usuario | Ninguno | |
| Permisos declarados en Android | `VIBRATE`, que Android concede sin preguntar. AndroidX añade un permiso propio de la app, sin acceso a nada de fuera | [Manifiesto](../androidApp/src/main/AndroidManifest.xml) |
| Componentes exportados en Android | La actividad de inicio. Además, un receptor de AndroidX que exige el permiso `DUMP`, que las apps normales no tienen | |
| Red | Ninguna. La app no declara `INTERNET` y el código no abre conexiones | |
| Servicios externos de la app | Ninguno: sin analítica, sin anuncios y sin informes de fallos remotos | |
| Cuentas y datos personales | Sin cuentas. El jugador solo puede escribir un nombre o apodo, de hasta 10 letras y números | [Reglas, mejora 25](GUIA.md) |
| Ficheros recibidos | Tipo propio, tamaño máximo de 1 MB y comprobación de las reglas al leerlos | [Diagrama](https://danielfgit.github.io/ama/arquitectura/#/view/abrir/) |
| Datos que salen del dispositivo | Lo que el jugador envía a mano: una partida, un resultado o el registro | |
| Copia de seguridad de Android | Activada (`allowBackup`). Android puede copiar partidas, ajustes, estadísticas y registro. El autor la mantiene para recuperar las partidas en un móvil nuevo | |
| Registro de errores | Local, sin nombres, sin rutas y sin el texto de las partidas | [Reglas, mejora 25](GUIA.md) |
| Contenido personal del autor | No está en Git ni en los instaladores públicos. En el APK de los padres va sin cifrar y se puede extraer; por eso no se publica | [personal-ejemplo/](../personal-ejemplo/LEEME.md) |
| Dependencias | Versiones directas fijadas. Sin verificación de sumas ni bloqueo de las transitivas. Dependabot y CodeQL avisan de fallos | [Actualizaciones de seguridad](TECNOLOGIA.md#actualizaciones-de-seguridad) |
| GitHub | Repositorio público. Solo la firma del APK de demostración usa secrets. `main` y `develop` no tienen protección | [Workflows](WORKFLOWS.md) |
| Instaladores públicos | De demostración, con sumas SHA-256. El MSI no tiene firma y el DMG no se ha probado. El APK de la Release 3.5.2 no está firmado; el de la vista previa, sí | [Descargar](../README.md#descargar) |
| Avisar de una vulnerabilidad | En privado, desde GitHub | [SECURITY.md](../SECURITY.md) |
| Licencia | `AGPL-3.0-or-later`. Fuentes tipográficas con SIL Open Font License 1.1 | [LICENSE](../LICENSE), [licencias/](licencias/) |

# Cómo contribuir a AMA

Gracias por tu interés. AMA es un proyecto personal y pequeño: un regalo del autor para sus padres.
Se aceptan contribuciones, pero el autor decide qué entra en el juego.

## Antes de empezar
- Busca un issue con la etiqueta [`help wanted`](https://github.com/danielfgit/ama/issues?q=is%3Aissue+is%3Aopen+label%3A%22help+wanted%22). Son las tareas abiertas a cualquiera.
- Escribe un comentario en el issue para decir que lo quieres hacer. Así nadie repite el trabajo.
- Si tu idea no tiene issue, abre uno y espera la respuesta antes de programar. Un error pequeño se puede corregir directamente.
- Si encuentras un fallo, indica la versión, el sistema y los pasos para repetirlo. No incluyas datos personales en las capturas.

## Qué no entra
- Anuncios, analíticas, conexión a internet o permisos nuevos de Android.
- Cambios de reglas del juego, de versiones fijadas o de la estructura de módulos sin un issue aprobado.
- Dependencias nuevas sin acuerdo previo. No se usan inyección de dependencias ni bases de datos.

## Preparar el entorno
Necesitas JDK 25 y el SDK de Android. El [README](README.md#instalación-y-ejecución) explica la configuración y los comandos.
Usa siempre `./gradlew`. No necesitas la carpeta `personal/`: la compilación usa el contenido de ejemplo.

## Hacer el cambio
1. Haz un *fork* y crea una rama desde `develop`. Si el issue indica otra rama, usa esa.
2. Lee la regla que afecta a tu cambio en [docs/GUIA.md](docs/GUIA.md). **La guía manda sobre el código.**
3. Si cambia una regla, cambia primero el documento y después el código.
4. En `core`, escribe primero el test. Cada regla tiene un test que la cita. `core` es Kotlin puro, sin interfaz ni plataforma.
5. Si cambia la interfaz, sigue [docs/DISENO.md](docs/DISENO.md). El contraste y los tamaños son obligatorios: los jugadores son personas mayores.
6. Si creas, mueves o borras una clase, cambia también [docs/diagramas/ama.c4](docs/diagramas/ama.c4). Si no puedes ejecutar `./gradlew diagramas`, dilo en el pull request.
7. Ejecuta `./gradlew test`. Debe terminar sin fallos.

La estructura del código está en [docs/ARQUITECTURA.md](docs/ARQUITECTURA.md).

## Abrir el pull request
- El destino es `develop`, nunca `main`. Si el issue indica otra rama, usa esa.
- Un pull request contiene un solo cambio. Enlaza el issue.
- Explica qué cambia y cómo lo has probado. Copia el resultado de `./gradlew test`: los workflows no se ejecutan en los pull requests.
- Si cambia la interfaz, añade capturas de antes y después, en modo claro y oscuro.
- Di también lo que no has podido probar, por ejemplo en un móvil real.
- No cambies `ama.version` ni crees etiquetas. Las versiones las publica el autor.

## Idioma
- Documentos y textos del juego: español.
- Código, identificadores y mensajes de commit: inglés.
- Issues y pull requests: español o inglés.

## Datos personales y claves
El repositorio es público. No subas nombres completos, correos, teléfonos, direcciones, fotos de personas, claves ni contraseñas.
No subas nunca `personal/`, `local.properties` ni ficheros de firma.

## Uso de IA
Puedes usar herramientas de IA. Las reglas para los agentes están en [AGENTS.md](AGENTS.md).
Tú respondes del resultado: revisa el código, entiéndelo y pruébalo antes de enviarlo.

## Licencia
El proyecto usa la licencia [AGPL-3.0-or-later](LICENSE). Al enviar una contribución, aceptas publicarla con esa misma licencia.
Las imágenes, sonidos, letras y modelos de otras personas necesitan una licencia compatible, por ejemplo CC0 u OFL. Añade su texto y su origen en `docs/licencias/`.

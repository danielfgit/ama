# Contenido de ejemplo del Rincón secreto

AMA lee el contenido personal de la carpeta `personal/` de la raíz del repositorio. Git la ignora: nunca se sube.
Si `personal/` no existe, Gradle usa esta carpeta, `personal-ejemplo/`, que sí está en Git.
Reglas del Rincón secreto, del puzle y de las fechas: `docs/GUIA.md` §10, mejoras 33 a 35, 37 y 38.

## Formato
```
personal/
  carta.txt        texto de la carta; una línea en blanco separa párrafos
  fotos/*.jpg|png  fotos de la carta y del puzle
  fechas.txt       una línea por fecha: "dd-mm Texto de la felicitación"; "#" = comentario
  cancion.wav      opcional; sustituye a la canción provisional del menú
  video.mp4        opcional; vídeo del Rincón secreto, solo en Android (H.264 y AAC)
  imagen.png       opcional; imagen del menú e icono de Android
```

- **Carta.** Texto UTF-8. Una línea en blanco separa dos párrafos. Un párrafo que solo dice `[foto: nombre.jpg]` pone esa foto ahí. Sin ninguno, las fotos se reparten entre los párrafos.
- **Fotos.** JPG o PNG. Recomendado: lado mayor de 1600 px como mucho, y la foto ya girada (la aplicación no lee la orientación EXIF). El puzle usa el cuadrado del centro de la foto. Nombres sin espacios.
- **Fechas.** `dd-mm`, un espacio y el texto. Una línea mal escrita no cuenta.
- **Canción.** WAV PCM de 16 bits, como `presentacion.wav`. Sin ella suena la canción provisional.

Después de cambiar la carpeta, compile otra vez la aplicación: el contenido va dentro del APK y del programa de escritorio.

## Ejemplo
Las fotos de esta carpeta son dibujos hechos en código, sin derechos de nadie: `tools/sample-photos/sample_photos.py`.

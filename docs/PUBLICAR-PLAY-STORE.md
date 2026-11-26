# Publicar AMA en Google Play

Plan paso a paso. Cada paso dice **qué**, **por qué** y **cómo**.
Fecha de redacción: 24-11-2026. Los requisitos de Google cambian: revisa los enlaces de la sección 13 antes de cada paso.

Este documento es un plan. No cambia código, versiones ni reglas del juego. Los cambios técnicos (por ejemplo `targetSdk` 36) los decide el autor y se hacen en pasos de versión aparte (`AGENTS.md`: no cambiar versiones fijadas sin preguntar).

---

## 0. Resumen y aviso previo

- **Coste:** 25 USD, una sola vez, por la cuenta de desarrollador.
- **No hace falta comprar ningún certificado.** La clave de firma se crea gratis con `keytool` (sección 5).
- **Tiempo realista:** de 3 a 5 semanas. La prueba cerrada obligatoria dura 14 días como mínimo (sección 9).
- **Pregunta previa: ¿hace falta Google Play?** Para dos personas basta el APK firmado de la fase 8, o la pista de prueba interna de Play. Aviso: desde 2026 Google exige verificar al desarrollador también para instalar APK fuera de Play. La exigencia empieza el 30-09-2026 en Brasil, Indonesia, Singapur y Tailandia, y llega al resto del mundo en 2027. Hay una cuenta gratuita de «distribución limitada» (hasta 20 dispositivos). Comprueba el estado actual en `developer.android.com/developer-verification`.
- **Documentos que quedarían desfasados** si decides publicar: `docs/TECNOLOGIA.md` líneas 79 («No hay Play Store») y 88 (APK firmado). Se cambian cuando el autor lo decida.

---

## 1. Decisiones antes de empezar

| Decisión | Motivo | Cómo |
|---|---|---|
| **Nombre del paquete** (`app.zor.ama`, en `androidApp/build.gradle.kts`) | En Play es permanente. No se puede cambiar tras la primera subida. | Confirma que te gusta. Play no exige ser dueño del dominio, pero es lo recomendado. |
| **Nombre público de la app** (máximo 30 caracteres) | Es lo que ve el público. Los nombres de la dedicatoria son nombres reales de personas. | Mira la sección 6b. Comprueba que el nombre no está ocupado ni usa marcas ajenas. |
| **Tipo de cuenta**: personal u organización | La organización exige número D-U-N-S (gratis, pero lento). La personal exige prueba cerrada de 12 testers × 14 días. | Recomendado: personal. |
| **Público objetivo**: todos los públicos, **incluidos menores de 13** | Decisión del autor. | La app entra en la **política de Familias** de Google (sección 3b). |
| **Modelo de negocio**: gratis ahora, ¿freemium después? | Una app publicada gratis nunca puede pasar a ser de pago. | Mira la sección 11 antes de publicar. |

---

## 2. Licencias

### 2.1 Licencia del código propio
- **Por qué:** sin licencia, nadie tiene permiso de uso salvo el autor. Hay que decidirlo de forma explícita.
- **Cómo:**
  - Si el código no se publica: «Todos los derechos reservados». Añade un `LICENSE` corto en la raíz.
  - Si se publica: MIT (simple) o Apache-2.0 (protege mejor frente a patentes).

### 2.2 Licencias de terceros
- **Por qué:** Kotlin, Compose, AndroidX y `kotlinx-serialization` usan Apache-2.0. Esa licencia exige distribuir su texto y sus avisos `NOTICE` con la app.
- **Cómo:**
  - Opción A (sin dependencias nuevas): una pantalla «Licencias» con los textos, dentro de «Acerca de» (sección 6b).
  - Opción B: un plugin como AboutLibraries. Es una dependencia nueva: pide aprobación al autor.
  - Revisa que `packaging.excludes` (`/META-INF/{AL2.0,LGPL2.1}`) en `androidApp/build.gradle.kts` no quite avisos necesarios.

### 2.3 Recursos propios
- **Por qué:** icono, imágenes de piezas, sonidos y fuentes necesitan permiso de distribución.
- **Cómo:** confirma que cada recurso es propio o que su licencia permite la distribución. Anota el origen.

---

## 3. Documentación y textos legales

1. **Política de privacidad.**
   - *Por qué:* Google la exige y debe estar enlazada en la ficha y dentro de la app.
   - *Cómo:* publica una página HTML (no PDF) en una URL pública estable. Alojamiento gratis: GitHub Pages o Google Sites. Contenido mínimo:
     - Qué guarda la app y dónde: partidas, ajustes, estadísticas, registro. Todo queda en el móvil.
     - La app no envía datos por internet.
     - «Enviar partida» y «Enviar registro» solo se activan por una acción del usuario, hacia el destino que él elige.
     - Trato de los menores de 13 años (sección 3b).
     - Correo de contacto y fecha de la última revisión.
2. **Correo de contacto público.** Obligatorio en la ficha. Recomendado: una dirección solo para la app.
3. **Declaración de comerciante** (Ley de Servicios Digitales, UE). *Por qué:* Play la pide a todos los desarrolladores. *Cómo:* sin ingresos, declara «no comerciante». Con ingresos, se publican nombre, dirección, teléfono y correo.
4. **Condiciones de uso propias.** Opcional. Play aplica las suyas por defecto.

---

## 3b. Política de Familias (público con menores de 13)

- **Por qué:** Play aplica reglas más estrictas a las apps cuyo público incluye niños. También aplican leyes de protección de menores (RGPD art. 8 en la UE, COPPA en EE. UU.).
- **Qué exige** (resumen; confirma en la ayuda «Familias» de Play Console):
  - No recoger datos personales de niños, salvo con base legal y declarándolo. Lo más simple: no recoger nada.
  - Todo SDK de terceros (anuncios, analítica, pagos) debe estar autocertificado para Familias.
  - Anuncios: solo redes certificadas para Familias, sin personalización, claramente separados del juego.
  - Compras: claras, sin presión ni engaños.
  - Contenido adecuado para niños. El ajedrez lo es.
  - Política de privacidad que trate a los menores de forma expresa.
- **Opcional:** el programa «Aprobado por profesores». No se solicita: lo decide Google.
- **Cómo encaja AMA hoy:** sin internet, sin SDK de terceros, sin anuncios. Los puntos delicados son el nombre del jugador y el envío del registro (sección 6b).

---

## 4. Cuenta de desarrollador

- **Por qué:** sin ella no se puede subir nada.
- **Cómo:**
  1. Elige una cuenta Google (recomendada: una dedicada a la app).
  2. Activa la verificación en dos pasos.
  3. Entra en `play.google.com/console` y crea la cuenta **personal**.
  4. Paga 25 USD.
  5. Verifica identidad (documento de identidad), teléfono y correo. Puede tardar días.
  6. Si Google lo pide, verifica el acceso a un dispositivo Android.

---

## 5. Firma: clave de subida y Play App Signing

- **Por qué:** Android solo actualiza una app si la nueva versión lleva la misma clave. En apps nuevas, Play App Signing es obligatorio. Google guarda la clave de la app. El autor firma con una **clave de subida**, que Google deja cambiar si se pierde. Una clave de APK manual perdida no tiene arreglo.
- **Cómo — crear la clave** (fuera del repositorio):

  ```bash
  keytool -genkeypair -v -keystore ~/claves/ama-upload.jks \
    -keyalg RSA -keysize 4096 -validity 10000 -alias ama-upload
  ```

  - Guarda dos copias cifradas en sitios distintos.
  - Guarda las contraseñas en un gestor de contraseñas.
- **Cómo — conectar con Gradle:**
  1. Crea `keystore.properties` en la raíz (ya está en `.gitignore`) con la ruta, el alias y las contraseñas.
  2. En `androidApp/build.gradle.kts`, lee ese fichero y define `signingConfigs.release`.
  3. Si el fichero no existe, el build sigue funcionando sin firma.
  4. Nunca escribas contraseñas en un fichero del repositorio (`AGENTS.md`).
- **Aviso:** el APK firmado para los padres (fase 8) y la versión de Play deben compartir la firma, o el móvil no actualizará de uno al otro. Recomendado: que los padres instalen desde Play (pista interna).

---

## 6. Preparar el build para Play

Cada punto es una decisión del autor. Después se hace en un paso de versión.

| Punto | Motivo | Cómo |
|---|---|---|
| **`targetSdk` 36** | Play lo exige a apps nuevas y actualizaciones desde el 31-08-2026. Hoy es 35. | Cambia la versión fijada en `gradle/libs.versions.toml`. Prueba en Android 16. `compileSdk` 37 ya lo permite. |
| **Formato AAB** | Play no acepta APK en apps nuevas. | `./gradlew :androidApp:bundleRelease`. |
| **Memoria de 16 KB** | Las librerías nativas (`.so`) deben ir alineadas. | Comprueba con `unzip -l` que el AAB no trae `lib/`, o que las librerías están alineadas. |
| **R8 / `isMinifyEnabled`** | Reduce el tamaño. Hoy está desactivado. | Si lo activas, revisa las reglas para `kotlinx-serialization` y sube el fichero de mapeo a Play. |
| **`allowBackup="true"`** | La copia de Google guarda datos de la app. | Decide si se queda. Si se queda, dilo en la política de privacidad. |
| **`intent-filter` VIEW/SEND con `application/json`** | Permite abrir partidas. | Están permitidos. No necesitan declaración. |

---

## 6b. Cambios recomendables en la app antes de publicar

Regla del repositorio: si un cambio toca las reglas del juego, se cambia **primero** `docs/GUIA.md`.

1. **Quitar los nombres propios.**
   - *Hecho en parte (2.1.9):* la dedicatoria sale de `ama.dedication` en `local.properties` y está vacía por defecto; la imagen de la app ya no lleva nombres.
   - *Dónde estaba:* `DEDICATION` (la dedicatoria) (`shared/.../MenuScreen.kt:29`), la descripción «Ajedrez Maestro y Aprendiz» (`MenuScreen.kt:57`), la imagen de la app (`App.kt:18`) y, probablemente, `app_name` y el icono.
   - *Por qué:* privacidad de los padres y un nombre neutro en la tienda.
   - *Cómo:* una **variante de tienda** (*flavor* `play` o bandera de build). Conserva la dedicatoria solo en el APK de los padres. Otra opción: quitarla en todas las versiones.
   - Los nombres de los comentarios del código («Desafío de Maica») no salen al usuario, pero conviene revisarlos.
2. **Nombre e icono nuevos para la tienda**, sin referencias a los nombres de los padres.
3. **Registro de errores.**
   - *Opciones:* (a) quitar «Enviar registro» y la pantalla avanzada en la variante de tienda; (b) dejar el registro local sin botón de envío; (c) mantenerlo y declararlo.
   - *Recomendado:* (a) o (b).
   - *Por qué:* con público infantil, recibir ficheros del niño cuenta como recogida de datos. Android vitals en Play Console ya da los fallos y los ANR sin código propio.
4. **Nombre del jugador.**
   - Hoy se guarda en `ajustes.json` y sale en el texto compartido y en «Desafío de …».
   - *Para niños:* hazlo opcional con un aviso («usa un apodo»), o quítalo en la variante de tienda.
   - Revisa si el JSON de la partida enviada lleva el nombre.
5. **Pantalla «Acerca de»:** versión, enlace a la política de privacidad (obligatorio dentro de la app), licencias de terceros, contacto.
6. **Accesibilidad:** `contentDescription` en piezas y botones; prueba con TalkBack y con letra grande (la fase 8b ya trabaja en esto).
7. **Idioma:** la app solo está en español. Opcional: añadir inglés. Si no, indica en la ficha que está en español, o publica solo en países de habla hispana.
8. **Ayuda para quien no conoce el juego.** Los padres tienen al autor; el público no.
9. **Código de depuración:** revisa que no llegue al público (atajos, semillas fijas, pantalla avanzada).
10. **Escritorio:** no afecta a Play. La variante de tienda solo toca Android.

---

## 7. Ficha de Play Store

- **Textos** (en español; otros idiomas opcionales):
  - Título: máximo 30 caracteres.
  - Descripción breve: máximo 80.
  - Descripción completa: máximo 4000.
- **Gráficos:**
  - Icono 512×512 px, PNG de 32 bits, máximo 1 MB.
  - Gráfico destacado 1024×500 px.
  - Mínimo 2 capturas de móvil (recomendadas 4–8). Capturas de tablet y vídeo: opcionales.
- **Categoría:** Juegos › Tablero o Puzle.
- **Cómo:** haz las capturas desde el emulador, como ya haces en `tmp/emu-*.png`. Sin nombres propios (sección 6b).

---

## 8. Contenido de la app (formularios obligatorios)

| Formulario | Respuesta prevista |
|---|---|
| Política de privacidad | URL de la sección 3 |
| Acceso a la app | Sin inicio de sesión: todo accesible |
| Anuncios | «No contiene anuncios» |
| Clasificación de contenido (IARC) | Sin violencia, sin chat, sin compras: PEGI 3 previsible |
| Público objetivo | Franjas que incluyen menores de 13: formulario de Familias (sección 3b) |
| Seguridad de los datos | «No recoge ni comparte datos». Confirma con la guía de Google que lo que el usuario envía con Compartir no cuenta como recogida. Mantén la coherencia con la política. |
| App de gobierno, finanzas, salud, noticias, VPN | No |

---

## 9. Pruebas y lanzamiento

1. **Prueba interna** (hasta 100 testers, disponible en minutos).
   - *Por qué:* comprueba que la subida y la instalación desde Play funcionan.
   - *Cómo:* sube el AAB firmado y añade correos de testers. Los padres pueden instalar desde aquí.
2. **Prueba cerrada** (obligatoria en cuentas personales creadas desde el 13-11-2023).
   - *Requisito:* mínimo 12 testers con alta continua durante 14 días.
   - *Cómo:* usa una lista de correos o un Grupo de Google. Pide uso real: Google puede rechazar la solicitud por poca actividad y obligar a repetir los 14 días.
3. **Solicitar acceso a producción.** Responde el cuestionario sobre la prueba.
4. **Producción.** Revisión de Google: de horas a 7 días. Opcional: lanzamiento por fases. Elige países (España o todos).

---

## 10. Después de publicar

- **Cada actualización:** sube `ama.version` (`gradle.properties`), ejecuta `bundleRelease` y publica en la pista. El `versionCode` sale de `ama.version` (2.1.7 → 20107) y nunca debe bajar.
- **Cada 31 de agosto:** sube el `targetSdk` al nivel que exija Play. Si no se cumple, la app deja de mostrarse a usuarios nuevos.
- **Avisos de Play Console:** responde a los avisos de políticas y mantén la cuenta activa.
- **Android vitals:** revisa fallos y ANR.

---

## 11. Avisos si la app deja de ser gratis y sin anuncios

### 11.1 Gratis → de pago
Una app publicada como gratis **nunca** puede pasar a ser de pago. Lo contrario sí. Decídelo antes de la primera publicación.

### 11.2 Requisitos comunes si hay cobro (app de pago o compras dentro de la app)
- Perfil de pagos (comerciante de Google), con datos bancarios y fiscales.
- Declaración de comerciante con dirección pública (sección 3).
- Comisión de Google: 15 % en el primer millón de USD al año.
- Google Play Billing es obligatorio para contenido digital.
- España: los ingresos tributan en el IRPF. Si la actividad es habitual, puede hacer falta alta en Hacienda (modelos 036/037) y alta de autónomo. Google retiene y paga el IVA de las ventas a consumidores de la UE. **Consulta a un asesor fiscal.**

### 11.3 Freemium (juegas gratis; pagas para desbloquear)
Opción preferida si algún día se cobra. La app sigue siendo «gratis» en Play, así que es compatible con publicarla gratis ahora.

- **Modelo:** una compra única «no consumible» («Desbloquear todo») con Google Play Billing. El juego básico sigue completo y gratis. Candidatos a extras, a decidir con el autor: niveles difíciles, reto del día, estadísticas, temas visuales, más partidas guardadas. No bloquees las reglas básicas de `docs/GUIA.md`.
- **Alternativa «actualizar»:** una segunda app «Pro» de pago con otro `applicationId`. Desaconsejada: dos fichas, y las partidas no pasan solas de una a otra.
- **Cómo, en técnica:**
  - Dependencia nueva `com.android.billingclient:billing` (versión mínima que exija Play). Requiere aprobación del autor.
  - La librería añade el permiso `com.android.vending.BILLING`.
  - Crea el producto en Play Console.
  - Comprueba la compra al arrancar y ofrece «Restaurar compras».
  - Sin servidor: verificación local. Es aceptable en un juego pequeño, pero se puede piratear.
- **Encaje en el código:** una interfaz en `commonMain` (como `GameFiles`) con implementación Android (Billing) y escritorio (todo desbloqueado). `core` no cambia: el generador no puede depender de si el usuario pagó (el juego es determinista por semilla).
- **Familias:** compras claras y sin presión. Play permite exigir autorización de los padres para comprar.
- **Seguridad de los datos:** declara el historial de compras si la app lo guarda o lo envía.

### 11.4 Anuncios (AdMob u otro)
- Marca «Contiene anuncios» (aparece en la ficha).
- Hace falta permiso de internet y un SDK de terceros. Revisa la regla de `AGENTS.md` sobre permisos.
- RGPD: consentimiento con una plataforma de gestión (CMP) certificada por Google.
- Actualiza la política de privacidad y Seguridad de los datos (identificador de publicidad).
- Cumple la política de anuncios de Play (nada de anuncios intrusivos).
- **Con público infantil (nuestro caso):** solo redes certificadas para Familias y sin anuncios personalizados. **Recomendación: no poner anuncios en esta app.**

### 11.5 Datos o internet en el futuro
Actualiza Seguridad de los datos y la política de privacidad **antes** de publicar el cambio.

---

## 12. Lista de comprobación final

- [ ] Cambios de la sección 6b decididos y hechos
- [ ] Decisión sobre freemium tomada (sección 11)
- [ ] Cuenta de desarrollador verificada
- [ ] Clave de subida creada, con dos copias
- [ ] `keystore.properties` fuera de git
- [ ] Política de privacidad publicada y enlazada en la app
- [ ] `LICENSE` y licencias de terceros incluidas
- [ ] `targetSdk` al nivel vigente
- [ ] AAB firmado y probado en la prueba interna
- [ ] Ficha completa (textos, icono, capturas)
- [ ] Formularios de contenido y de Familias completos
- [ ] 14 días de prueba cerrada con 12 testers
- [ ] Acceso a producción aprobado

---

## 13. Fuentes (consultadas el 24-11-2026)

- Requisito de `targetSdk`: https://developer.android.com/google/play/requirements/target-sdk
- Prueba cerrada para cuentas personales: https://support.google.com/googleplay/android-developer/answer/14151465
- Verificación de desarrolladores: https://developer.android.com/developer-verification
- Ayuda de Play Console: Play App Signing, Seguridad de los datos, política de privacidad y política de Familias.

Las cifras de blogs externos (por ejemplo, las comprobaciones de actividad de los testers) no están en las páginas oficiales. Confírmalas en Play Console.

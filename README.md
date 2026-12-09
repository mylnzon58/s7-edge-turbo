<p align="left">
  <img src="docs/icons/s7-edge-turbo.svg" width="56" height="56" alt="S7 Edge Turbo">
</p>

# S7 Edge Turbo & Pack de 45 Juegos

Herramientas ADB, optimizador nativo (`S7 Edge Turbo v3.0`) y catálogo de 45 juegos gratuitos y sin anuncios verificados exclusivamente para **Samsung Galaxy S7 Edge (`SM-G935F`, Exynos 8890, Android 8.0 / API 26, ARM64)**.

Catálogo interactivo en GitHub Pages: **https://mylnzon58.github.io/s7-edge-turbo/**

## Compatibilidad

| Requisito | Valor probado |
| :--- | :--- |
| Modelo | Samsung Galaxy S7 Edge (`SM-G935F` / `hero2lte`) |
| Sistema | Android 8.0 Oreo (API 26) sin root |
| Arquitectura | `arm64-v8a` / universal |
| Espacio recomendado | Al menos 3 GB libres en `/data` |

Todos los cambios son reversibles mediante `scripts/restore-s7edge.sh`. No borra fotos, cuentas, partidas ni controles parentales.

## 1. Preparar el S7 Edge en modo desarrollo (antes de conectar)

Android 8.0 no trae depuración inalámbrica nativa; la conexión inicial debe hacerse por **cable micro-USB de datos**.

1. En el S7 Edge ve a **Ajustes > Pantalla > Tiempo de espera** y súbelo a **2 o 5 minutos** para que no se bloquee durante el proceso.
2. Ve a **Ajustes > Acerca del teléfono > Información de software** y toca **7 veces** sobre **Número de compilación**.
3. Vuelve a **Ajustes > Opciones de desarrollador** y activa **Depuración USB**.
4. Conecta el cable USB a la PC. En la notificación de USB elige **Transferir archivos (MTP)**.
5. Si no aparece el cuadro *"¿Permitir depuración USB?"* en 3 segundos, abre la app **Teléfono**, marca `*#0808#`, selecciona **MTP + ADB** y pulsa **OK**.
6. Cuando salga el aviso con la huella RSA, marca **Permitir siempre desde esta computadora** y toca **Aceptar**.

## 2. Instalación recomendada con Antigravity

Una vez conectado el S7 Edge por Depuración USB, abre este repositorio en **Antigravity** y pega esta instrucción:

```text
Tengo un Galaxy S7 Edge (SM-G935F, Android 8.0) conectado por Depuración USB.
Ejecuta scripts/optimize-s7edge.sh para limpiar bloatware, instalar S7 Edge Turbo v3.0 con sus permisos ADB,
y luego ejecuta scripts/install-pack.sh para instalar el pack de 45 juegos verificados con segundo plano restringido.
```

### Ejecución manual por terminal

```bash
chmod +x scripts/*.sh
./scripts/optimize-s7edge.sh
./scripts/install-pack.sh
```

Para instalar solo una categoría:

```bash
./scripts/install-pack.sh "Educativos"
./scripts/install-pack.sh "Construcción"
./scripts/install-pack.sh "Modernos y 3D"
./scripts/install-pack.sh "Clásicos y Puzzles"
```

Para revertir ajustes y restaurar los paquetes del sistema:

```bash
./scripts/restore-s7edge.sh
```

## Qué incluye S7 Edge Turbo v3.0 (`docs/downloads/S7EdgeTurbo-v3.0.apk`)

App nativa de **33 KB** compilada para API 26, sin anuncios ni servicios residentes. Al otorgarle `WRITE_SECURE_SETTINGS` por ADB ejecuta acciones reales del sistema:

- **Quick Settings Tile (`S7 Turbo`):** acceso directo en la barra superior de Android para limpiar RAM, cachés y re-aplicar el perfil OS desde cualquier juego.
- **Juegos Booster:** detecta los juegos instalados con su ícono y limpia RAM/cachés antes de lanzar cada uno.
- **Motor OS nativo (21 flags):** Doze agresivo (`device_idle_constants`), tope de 16 procesos zombi (`activity_manager_constants`), ventana TCP `rwnd=60`, baja latencia Wi-Fi y desbloqueo de CPU Samsung (`restricted_device_performance=0,0`).
- **Diagnóstico real:** frecuencias de CPU Exynos (MHz), temperatura, ping (`1.1.1.1` / `8.8.8.8`) y prueba de descarga HTTP en Mbps.
- **Controles en vivo:** perfil OS (`Turbo Gaming` / `Equilibrado`), animaciones (`0x` / `0.25x` / `0.5x` / `1x`), apagado de pantalla (`1m` / `2m` / `5m`) y tema Claro / OLED puro (`#000000`).

Para compilar el APK desde cero (requiere JDK 17 y Android SDK build-tools):

```bash
./app/build.sh
```

## Apps actuales y juegos destacados (Google Play Store)

Se instalan directo desde Google Play Store oficial (compatibles con Android 8.0 y Family Link). Puedes abrirlos desde la página de GitHub Pages en el teléfono o desde PC con `./scripts/open-playstore-pack.sh`.

| Logo | App / Juego | Categoría | Descripción | Play Store |
| :---: | :--- | :--- | :--- | :---: |
| <img src="docs/icons/com.google.android.apps.youtube.music.png" width="32" height="32" alt="YouTube Music"> | **YouTube Music** | Apps actuales | Música, playlists y videos musicales oficiales. | [Abrir](https://play.google.com/store/apps/details?id=com.google.android.apps.youtube.music) |
| <img src="docs/icons/com.google.android.apps.youtube.kids.png" width="32" height="32" alt="YouTube Kids"> | **YouTube Kids** | Apps actuales | Videos infantiles filtrados y compatibles con control parental. | [Abrir](https://play.google.com/store/apps/details?id=com.google.android.apps.youtube.kids) |
| <img src="docs/icons/com.zhiliaoapp.musically.go.png" width="32" height="32" alt="TikTok Lite"> | **TikTok Lite** | Apps actuales | Versión liviana de TikTok: corre mucho más fluida en 4 GB de RAM y ocupa menos espacio. | [Abrir](https://play.google.com/store/apps/details?id=com.zhiliaoapp.musically.go) |
| <img src="docs/icons/com.spotify.music.png" width="32" height="32" alt="Spotify"> | **Spotify** | Apps actuales | Música y podcasts en streaming compatibles con Android 8.0. | [Abrir](https://play.google.com/store/apps/details?id=com.spotify.music) |
| <img src="docs/icons/com.noodlecake.altosodyssey.png" width="32" height="32" alt="Alto's Odyssey"> | **Alto's Odyssey** | Juegos destacados | Arte y paisajes desérticos a 60 FPS; luce increíble en la pantalla Super AMOLED. | [Abrir](https://play.google.com/store/apps/details?id=com.noodlecake.altosodyssey) |
| <img src="docs/icons/com.martinmagni.mekorama.png" width="32" height="32" alt="Mekorama"> | **Mekorama** | Juegos destacados | Puzzles 3D adorables con dioramas giratorios y editor de niveles (~10 MB). | [Abrir](https://play.google.com/store/apps/details?id=com.martinmagni.mekorama) |
| <img src="docs/icons/com.frogmind.badland.png" width="32" height="32" alt="Badland"> | **Badland** | Juegos destacados | Aventura de acción y física con arte 2D premiado, muy fluida en OLED. | [Abrir](https://play.google.com/store/apps/details?id=com.frogmind.badland) |
| <img src="docs/icons/com.yodo1.crossyroad.png" width="32" height="32" alt="Crossy Road"> | **Crossy Road** | Juegos destacados | Arcade voxel estilo bloques con cientos de personajes coleccionables. | [Abrir](https://play.google.com/store/apps/details?id=com.yodo1.crossyroad) |
| <img src="docs/icons/com.kiloo.subwaysurf.png" width="32" height="32" alt="Subway Surfers"> | **Subway Surfers** | Juegos destacados | Runner 3D colorido, rápido y súper fluido en el S7 Edge. | [Abrir](https://play.google.com/store/apps/details?id=com.kiloo.subwaysurf) |
| <img src="docs/icons/com.fingersoft.hcr2.png" width="32" height="32" alt="Hill Climb Racing 2"> | **Hill Climb Racing 2** | Juegos destacados | Carreras de física 2D con vehículos mejorables y pistas variadas. | [Abrir](https://play.google.com/store/apps/details?id=com.fingersoft.hcr2) |
| <img src="docs/icons/com.sega.sonicdash.png" width="32" height="32" alt="Sonic Dash"> | **Sonic Dash** | Juegos destacados | Runner 3D oficial de Sonic con alta fluidez en Mali-T880. | [Abrir](https://play.google.com/store/apps/details?id=com.sega.sonicdash) |
| <img src="docs/icons/com.zeptolab.ctr.ads.png" width="32" height="32" alt="Cut the Rope"> | **Cut the Rope** | Juegos destacados | Puzzles de física pulidos y accesibles para chicos de 6 a 7 años. | [Abrir](https://play.google.com/store/apps/details?id=com.zeptolab.ctr.ads) |
| <img src="docs/icons/com.ea.game.pvzfree_row.png" width="32" height="32" alt="Plants vs. Zombies"> | **Plants vs. Zombies** | Juegos destacados | Clásico de estrategia colorido y divertido. | [Abrir](https://play.google.com/store/apps/details?id=com.ea.game.pvzfree_row) |
| <img src="docs/icons/com.supercell.brawlstars.png" width="32" height="32" alt="Brawl Stars"> | **Brawl Stars** | Juegos destacados | Partidas rápidas 3v3 de Supercell (mismo estudio de Clash Royale). | [Abrir](https://play.google.com/store/apps/details?id=com.supercell.brawlstars) |
| <img src="docs/icons/org.khankids.android.png" width="32" height="32" alt="Khan Academy Kids"> | **Khan Academy Kids** | Educativos Play Store | Lectura, lógica y matemáticas con animaciones estilo película; gratis y sin anuncios. | [Abrir](https://play.google.com/store/apps/details?id=org.khankids.android) |
| <img src="docs/icons/com.duolingo.png" width="32" height="32" alt="Duolingo"> | **Duolingo** | Educativos Play Store | Práctica gamificada de idiomas, matemáticas y música. | [Abrir](https://play.google.com/store/apps/details?id=com.duolingo) |

## Pack de 45 juegos incluidos

Compilaciones oficiales de F-Droid y F-Droid Archive verificadas para `minSdk <= 26` y `arm64-v8a` (~1.15 GB en total). En **Luanti (Minetest)**, entra a *Contenido > Explorar contenido en línea* e instala **VoxeLibre** para el modo completo tipo Minecraft.

### Educativos (9)

| Logo | Juego | Descripción | Peso | Descarga |
| :---: | :--- | :--- | :---: | :---: |
| <img src="docs/icons/com.inspiredandroid.braincup.png" width="32" height="32" alt="Braincup"> | **Braincup** | Desafíos cortos de atención, memoria y agilidad numérica. | 11.4 MB | [APK](https://f-droid.org/repo/com.inspiredandroid.braincup_164.apk) |
| <img src="docs/icons/com.sidhant.findwords.png" width="32" height="32" alt="Find Words"> | **Find Words** | Sopa de letras sin anuncios para practicar vocabulario y lectura. | 7.7 MB | [APK](https://f-droid.org/repo/com.sidhant.findwords_22.apk) |
| <img src="docs/icons/net.gcompris.full.png" width="32" height="32" alt="GCompris"> | **GCompris** | Más de 150 actividades en español: lectura, sílabas, sumas, restas, reloj y lógica. | 66.0 MB | [APK](https://f-droid.org/archive/net.gcompris.full_40301.apk) |
| <img src="docs/icons/com.sidhant.learnmath.png" width="32" height="32" alt="Learn Math"> | **Learn Math** | Práctica rápida de sumas, restas y cálculo mental por niveles. | 8.0 MB | [APK](https://f-droid.org/repo/com.sidhant.learnmath_62.apk) |
| <img src="docs/icons/eu.quelltext.memory.png" width="32" height="32" alt="Learning Memory"> | **Learning Memory** | Juego de memoria visual con letras, números y pares. | 2.9 MB | [APK](https://f-droid.org/repo/eu.quelltext.memory_7.apk) |
| <img src="docs/icons/com.helddertierwelt.mentalmath.png" width="32" height="32" alt="Mental Math"> | **Mental Math** | Ejercicios de cálculo mental individual o en modo duelo para dos. | 5.5 MB | [APK](https://f-droid.org/repo/com.helddertierwelt.mentalmath_31.apk) |
| <img src="docs/icons/com.quaap.primary.png" width="32" height="32" alt="Primary"> | **Primary** | Práctica escolar básica de números, letras y memoria. | 2.1 MB | [APK](https://f-droid.org/repo/com.quaap.primary_33.apk) |
| <img src="docs/icons/org.afrikalan.tuxmath.png" width="32" height="32" alt="Tux Math"> | **Tux Math** | Arcade de cálculo mental: resuelve sumas y restas antes de que caigan los meteoros. | 19.8 MB | [APK](https://f-droid.org/repo/org.afrikalan.tuxmath_4.apk) |
| <img src="docs/icons/org.tuxpaint.png" width="32" height="32" alt="Tux Paint"> | **Tux Paint** | Estudio de dibujo infantil con pinceles, sellos y efectos de sonido. | 146.2 MB | [APK](https://f-droid.org/repo/org.tuxpaint_9350.apk) |

### Construcción (4)

| Logo | Juego | Descripción | Peso | Descarga |
| :---: | :--- | :--- | :---: | :---: |
| <img src="docs/icons/net.minetest.minetest.png" width="32" height="32" alt="Luanti (Minetest)"> | **Luanti (Minetest)** | Mundo abierto 3D de bloques tipo Minecraft. Instala VoxeLibre desde su menú interno. | 41.5 MB | [APK](https://f-droid.org/repo/net.minetest.minetest_5180001.apk) |
| <img src="docs/icons/io.anuke.mindustry.png" width="32" height="32" alt="Mindustry"> | **Mindustry** | Construcción de fábricas, recursos y defensa de base. | 74.6 MB | [APK](https://f-droid.org/repo/io.anuke.mindustry_1116.apk) |
| <img src="docs/icons/nodomain.playmaker.png" width="32" height="32" alt="Play Maker"> | **Play Maker** | Editor y juego de plataformas para diseñar niveles propios. | 42.7 MB | [APK](https://f-droid.org/repo/nodomain.playmaker_23.apk) |
| <img src="docs/icons/com.bithack.principia.png" width="32" height="32" alt="Principia"> | **Principia** | Sandbox de física para armar autos, robots, puentes y circuitos. | 28.7 MB | [APK](https://f-droid.org/repo/com.bithack.principia_46.apk) |

### Modernos y 3D (15)

| Logo | Juego | Descripción | Peso | Descarga |
| :---: | :--- | :--- | :---: | :---: |
| <img src="docs/icons/io.github.divverent.aaaaxy.png" width="32" height="32" alt="AAAAXY"> | **AAAAXY** | Plataformas no lineal con rompecabezas de espacios imposibles. | 46.0 MB | [APK](https://f-droid.org/repo/io.github.divverent.aaaaxy_108300344.apk) |
| <img src="docs/icons/com.github.m374lx.alexvsbus.png" width="32" height="32" alt="Alex vs Bus"> | **Alex vs Bus** | Carrera de plataformas 2D contrarreloj. | 2.0 MB | [APK](https://f-droid.org/repo/com.github.m374lx.alexvsbus_5.apk) |
| <img src="docs/icons/ch.logixisland.anuto.png" width="32" height="32" alt="Anuto TD"> | **Anuto TD** | Defensa de torres limpia y directa. | 6.0 MB | [APK](https://f-droid.org/repo/ch.logixisland.anuto_34.apk) |
| <img src="docs/icons/com.ranger.blastoff.png" width="32" height="32" alt="BlastOff"> | **BlastOff** | Runner espacial de estilo vectorial. | 56.1 MB | [APK](https://f-droid.org/repo/com.ranger.blastoff_100016.apk) |
| <img src="docs/icons/org.xolatgames.dima.defense.png" width="32" height="32" alt="Dima Defense"> | **Dima Defense** | Defensa de torres por oleadas. | 12.0 MB | [APK](https://f-droid.org/repo/org.xolatgames.dima.defense_20.apk) |
| <img src="docs/icons/com.sidhant.echotiles.png" width="32" height="32" alt="Echo Tiles"> | **Echo Tiles** | Juego rítmico estilo piano tiles sin anuncios. | 15.0 MB | [APK](https://f-droid.org/repo/com.sidhant.echotiles_22.apk) |
| <img src="docs/icons/com.yepgoryo.EggReturnsHome.png" width="32" height="32" alt="Egg Returns Home"> | **Egg Returns Home** | Plataformas 2D accesible y directo. | 82.9 MB | [APK](https://f-droid.org/repo/com.yepgoryo.EggReturnsHome_1.apk) |
| <img src="docs/icons/com.chenyifaer.fafarunner.png" width="32" height="32" alt="FaFa Runner"> | **FaFa Runner** | Runner continuo de reflejos con gráficos coloridos. | 34.6 MB | [APK](https://f-droid.org/repo/com.chenyifaer.fafarunner_397.apk) |
| <img src="docs/icons/com.gravityplay.png" width="32" height="32" alt="Gravity Force"> | **Gravity Force** | Experimentación con órbitas y asteroides en el espacio. | 6.6 MB | [APK](https://f-droid.org/repo/com.gravityplay_117.apk) |
| <img src="docs/icons/fdr.ioi.jslide2.png" width="32" height="32" alt="jSlide2"> | **jSlide2** | Plataformas 3D con tiempos y repeticiones. | 27.3 MB | [APK](https://f-droid.org/repo/fdr.ioi.jslide2_1001111.apk) |
| <img src="docs/icons/com.tss.android.png" width="32" height="32" alt="Particle Physics"> | **Particle Physics** | Simulador táctil de partículas y física gravitatoria. | 0.2 MB | [APK](https://f-droid.org/repo/com.tss.android_70.apk) |
| <img src="docs/icons/com.treig.peace_break.png" width="32" height="32" alt="Peace Break"> | **Peace Break** | Rompeladrillos moderno con aspectos desbloqueables. | 18.8 MB | [APK](https://f-droid.org/repo/com.treig.peace_break_12.apk) |
| <img src="docs/icons/com.game.plutonic.png" width="32" height="32" alt="Plutonic"> | **Plutonic** | Fusión de planetas con física estilo Suika. | 26.7 MB | [APK](https://f-droid.org/repo/com.game.plutonic_72.apk) |
| <img src="docs/icons/com.shatteredpixel.shatteredpixeldungeon.png" width="32" height="32" alt="Shattered Pixel Dungeon"> | **Shattered Pixel Dungeon** | Aventura RPG por turnos en mazmorras generadas al azar. | 29.1 MB | [APK](https://f-droid.org/repo/com.shatteredpixel.shatteredpixeldungeon_932.apk) |
| <img src="docs/icons/org.supertuxkart.stk.png" width="32" height="32" alt="SuperTuxKart"> | **SuperTuxKart** | Carreras 3D tipo kart con pistas, copas y objetos. | 157.7 MB | [APK](https://f-droid.org/repo/org.supertuxkart.stk_312.apk) |

### Clásicos y Puzzles (17)

| Logo | Juego | Descripción | Peso | Descarga |
| :---: | :--- | :--- | :---: | :---: |
| <img src="docs/icons/com.bagaturchess.png" width="32" height="32" alt="Bagatur Chess"> | **Bagatur Chess** | Ajedrez offline con 16 niveles de dificultad. | 10.4 MB | [APK](https://f-droid.org/repo/com.bagaturchess_138.apk) |
| <img src="docs/icons/me.lecaro.breakout.png" width="32" height="32" alt="Breakout 71"> | **Breakout 71** | Rompeladrillos clásico con mejoras progresivas. | 0.5 MB | [APK](https://f-droid.org/repo/me.lecaro.breakout_29856654.apk) |
| <img src="docs/icons/pt.tiago.bubblenight.png" width="32" height="32" alt="Bubble Night"> | **Bubble Night** | Disparar burbujas offline con 600 niveles. | 10.4 MB | [APK](https://f-droid.org/repo/pt.tiago.bubblenight_27.apk) |
| <img src="docs/icons/se.tube42.kidsmem.android.png" width="32" height="32" alt="Candy Memory"> | **Candy Memory** | Memoria rápida de pares ilustrados. | 3.7 MB | [APK](https://f-droid.org/repo/se.tube42.kidsmem.android_17.apk) |
| <img src="docs/icons/io.github.choganhq.chogan.png" width="32" height="32" alt="Chogan"> | **Chogan** | Colección offline: air hockey, pool, ajedrez, sudoku y solitario. | 6.6 MB | [APK](https://f-droid.org/repo/io.github.choganhq.chogan_70.apk) |
| <img src="docs/icons/org.secuso.privacyfriendlydame.png" width="32" height="32" alt="Damas"> | **Damas** | Damas clásicas contra CPU o dos jugadores. | 6.2 MB | [APK](https://f-droid.org/repo/org.secuso.privacyfriendlydame_101.apk) |
| <img src="docs/icons/com.quaap.dodatheexploda.png" width="32" height="32" alt="Doda The Exploda"> | **Doda The Exploda** | Búsqueda de objetos ocultos para chicos. | 2.5 MB | [APK](https://f-droid.org/repo/com.quaap.dodatheexploda_3.apk) |
| <img src="docs/icons/com.sidhant.flow.png" width="32" height="32" alt="Flow"> | **Flow** | Conectar puntos del mismo color sin cruzar líneas. | 7.5 MB | [APK](https://f-droid.org/repo/com.sidhant.flow_12.apk) |
| <img src="docs/icons/de.saschahlusiak.freebloks.png" width="32" height="32" alt="Freebloks"> | **Freebloks** | Estrategia de tablero con piezas geométricas tipo Blokus. | 5.5 MB | [APK](https://f-droid.org/repo/de.saschahlusiak.freebloks_187.apk) |
| <img src="docs/icons/io.gitlab.derjosef.jigsaw.png" width="32" height="32" alt="Jigsaw"> | **Jigsaw** | Rompecabezas clásicos por piezas. | 17.7 MB | [APK](https://f-droid.org/repo/io.gitlab.derjosef.jigsaw_10302.apk) |
| <img src="docs/icons/com.kingalex.kingpong.png" width="32" height="32" alt="King Pong"> | **King Pong** | Pong clásico con modo campaña. | 0.6 MB | [APK](https://f-droid.org/repo/com.kingalex.kingpong_8.apk) |
| <img src="docs/icons/org.pgnapps.pk2.png" width="32" height="32" alt="Pekka Kana 2"> | **Pekka Kana 2** | Plataformas clásico 2D con decenas de niveles. | 14.1 MB | [APK](https://f-droid.org/repo/org.pgnapps.pk2_1029.apk) |
| <img src="docs/icons/com.sidhant.pipes.png" width="32" height="32" alt="Pipes"> | **Pipes** | Rotar tuberías para completar el circuito de agua. | 8.1 MB | [APK](https://f-droid.org/repo/com.sidhant.pipes_22.apk) |
| <img src="docs/icons/com.agateau.tinywheels.android.png" width="32" height="32" alt="Pixel Wheels"> | **Pixel Wheels** | Carreras retro desde arriba estilo arcade. | 28.1 MB | [APK](https://f-droid.org/repo/com.agateau.tinywheels.android_33.apk) |
| <img src="docs/icons/red.drugi.snakes.png" width="32" height="32" alt="Snakes"> | **Snakes** | Clásico snake con oponentes controlados por CPU. | 46.3 MB | [APK](https://f-droid.org/repo/red.drugi.snakes_20.apk) |
| <img src="docs/icons/com.maze_squirrel.png" width="32" height="32" alt="Squirrel Maze 2D"> | **Squirrel Maze 2D** | Laberintos generados en cada partida. | 6.7 MB | [APK](https://f-droid.org/repo/com.maze_squirrel_124.apk) |
| <img src="docs/icons/com.dozingcatsoftware.bouncy.png" width="32" height="32" alt="Vector Pinball"> | **Vector Pinball** | Mesas de pinball clásico de respuesta fluida. | 3.1 MB | [APK](https://f-droid.org/repo/com.dozingcatsoftware.bouncy_43.apk) |

## Licencias y privacidad

- El código fuente de **S7 Edge Turbo** y los scripts de este repositorio se distribuyen bajo licencia [MIT](LICENSE).
- Este repositorio no aloja APKs de terceros ni datos personales; cada enlace apunta directamente a las descargas oficiales de F-Droid y conserva la licencia libre de sus respectivos autores.

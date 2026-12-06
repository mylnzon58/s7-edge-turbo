# S7 Edge Turbo & Pack de 45 Juegos

Herramientas ADB, optimizador nativo (`S7 Edge Turbo v2.0`) y catálogo de 45 juegos gratuitos y sin anuncios verificados exclusivamente para **Samsung Galaxy S7 Edge (`SM-G935F`, Exynos 8890, Android 8.0 / API 26, ARM64)**.

Catálogo web en GitHub Pages: **https://mylnzon58.github.io/s7-edge-turbo/**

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
Ejecuta scripts/optimize-s7edge.sh para limpiar bloatware, instalar S7 Edge Turbo v2.0 con sus permisos ADB,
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

## Qué incluye S7 Edge Turbo v2.0 (`docs/downloads/S7EdgeTurbo-v2.0.apk`)

App nativa de **29 KB** compilada para API 26, sin anuncios ni procesos en segundo plano. Al otorgarle `WRITE_SECURE_SETTINGS` por ADB ejecuta acciones reales desde el teléfono:

- Cierre de procesos en segundo plano (preserva sistema, teclado, llamadas, WhatsApp y Family Link).
- Limpieza de cachés en `/sdcard/Android/data/*/cache`, `code_cache`, `DCIM/.thumbnails` y solicitud de trim de caché al sistema.
- Re-aplicación de 16 flags nativos de baja latencia Wi-Fi y desbloqueo de recorte de CPU Samsung (`restricted_device_performance=0,0`).
- Prueba real de ping (`1.1.1.1` / `8.8.8.8`), descarga HTTP en Mbps y aviso si el Wi-Fi está en 2.4 GHz.
- Selector en vivo de velocidad de animaciones (`0x`, `0.25x`, `0.5x`, `1x`), tiempo de pantalla (`1m`, `2m`, `5m`) y tema Claro / OLED puro (`#000000`).

Para compilar el APK desde cero (requiere JDK 17 y Android SDK build-tools):

```bash
./app/build.sh
```

## Pack de 45 juegos incluidos

Todos provienen de compilaciones oficiales de F-Droid y F-Droid Archive verificadas para `minSdk <= 26` y `arm64-v8a` (~1.15 GB en total). Ninguno incluye rastreadores ni anuncios invasivos.

| Categoría | Cantidad | Ejemplos incluidos |
| :--- | :---: | :--- |
| Educativos (lectura, matemática, dibujo) | 9 | GCompris (150+ actividades en español), Tux Math, Learn Math, Find Words, Tux Paint |
| Construcción (tipo Minecraft y física) | 4 | Luanti (Minetest + VoxeLibre), Principia, Mindustry, Play Maker |
| Modernos y 3D | 15 | SuperTuxKart, jSlide2, FaFa Runner, Plutonic, Shattered Pixel Dungeon, Echo Tiles |
| Clásicos y Puzzles | 17 | Pixel Wheels, Pekka Kana 2, Vector Pinball, Breakout 71, Bubble Night, Bagatur Chess, Chogan |

El listado completo con versión, peso y enlace directo a cada APK está en [`docs/games.json`](docs/games.json) y en la página de GitHub Pages.

## Privacidad y alcance

Este repositorio no almacena respaldos de dispositivos, claves de firma ni datos de usuario. Las descargas de juegos apuntan directamente a los servidores oficiales de F-Droid.

# ZXLauncher

Launcher no oficial de Minecraft Java Edition, escrito desde cero en Java 8 (Swing), sin dependencias.
No contiene código de SKLauncher ni de Mojang. El juego se descarga desde los servidores oficiales de Mojang en la PC de cada usuario.

## Estructura de carpetas

```
zxlauncher/
├── build.sh / build.bat        compilan y generan dist/zxlauncher.jar
├── manifest.mf
├── resources/zx.properties     ← AQUÍ van el Client ID/Secret de Ely.by y la API key de CurseForge (se incluyen en el .jar)
├── lib/                        (opcional) flatlaf.jar para el tema oscuro moderno
└── src/zx/launcher/
    ├── Main.java
    ├── util/   Json, Http, Os
    ├── core/
    │   ├── Config / Settings            claves incluidas + ajustes del usuario
    │   ├── Account / AccountManager     cuentas offline y Ely.by
    │   ├── ElyAuth                      OAuth2 de Ely.by (navegador + localhost)
    │   ├── Instance / InstanceManager   instalaciones con RAM, Java y perfil propios
    │   ├── VersionManager, Installer    versiones, librerías, assets, natives
    │   ├── Loaders                      Fabric, Quilt (APIs oficiales), Forge y NeoForge (instalador oficial)
    │   ├── JavaManager                  descarga Java (Temurin) automáticamente
    │   ├── Optimizer                    RAM automática y flags de JVM
    │   ├── Mods                         Modrinth y CurseForge
    │   ├── Rules, GameLauncher, Launcher
    └── ui/     MainPanel, PlayPanel, InstancesPanel, ModsPanel, ConsolePanel, SettingsPanel, ...
```

Datos del usuario: `%APPDATA%\.zxlauncher` (Windows) o `~/.zxlauncher` (Linux). Cada instalación vive en `instances/<nombre>/` con su propia carpeta de mods, mundos y configuración.

## Compilar y ejecutar

Necesitas un JDK 8 o superior.

    ./build.sh            (Linux)       build.bat   (Windows)
    java -jar dist/zxlauncher.jar

## Ely.by sin registrar nada

En el menú de la cuenta (arriba a la izquierda) → «Iniciar sesión con Ely.by…» pide usuario y contraseña de Ely.by y funciona sin Client ID. Si tu cuenta tiene verificación en dos pasos, escribe la contraseña como `contraseña:código`.

## Login por navegador (opcional, quien compila el launcher)

Los usuarios finales no escriben ningún ID: tú lo dejas incluido en `resources/zx.properties` antes de compilar.

1. **Ely.by**: crea una aplicación OAuth2 en account.ely.by. Redirect URI: `http://localhost:29345/callback`. Pon `ely.clientId` y `ely.clientSecret`.
2. **CurseForge** (opcional): pide tu API key en console.curseforge.com y ponla en `curseforge.apiKey`. Modrinth no necesita clave.

Nota: en un programa de código abierto el secret queda dentro del .jar y se puede extraer; es lo normal en apps de escritorio, por eso Ely.by entrega tokens de permisos limitados.

## Interfaz (Material 3)

Barra lateral con píldoras, tarjetas redondeadas, chips de filtro y colores tonales. En Ajustes eliges tema (oscuro/claro) y color (verde, violeta, azul, turquesa, naranja, rosa); se aplica al reiniciar.

## Mods

Pestaña Mods: iconos de cada mod, filtros por fuente (Modrinth/CurseForge), cargador (Fabric, Forge, NeoForge, Quilt), versión y orden. Al instalar, las dependencias obligatorias se instalan solas. Si el cargador o la versión elegidos no coinciden con tu instalación, ofrece crear una nueva. Los iconos de Modrinth vienen en WebP (Java no lo lee), así que se piden convertidos a PNG a images.weserv.nl; si falla se muestra la inicial del mod.

## OptiFine

Instalaciones → OptiFine. No se puede descargar automáticamente (su licencia): el launcher abre su página oficial, tú eliges el .jar y con Forge se copia a mods; en Vanilla ejecuta su instalador oficial (solo pulsas «Install»).

## Foto de perfil

Es la cara de tu skin: Ely.by para cuentas Ely.by; en offline se busca primero el apodo en Ely.by y luego en Mojang. Si no hay skin, una letra de color.

## Qué hace el modo optimizado

- RAM automática según la memoria del equipo (editable por instalación).
- Java Temurin descargado solo, del número que pide cada versión (8, 17, 21, 25).
- Flags de JVM: perfil Equilibrado (G1 ajustado) o Ahorro (PC lenta, pocos hilos de GC).
- Opción de instalar Fabric + Sodium, Lithium, FerriteCore, ModernFix, ImmediatelyFast y Entity Culling desde Modrinth.

## Límites conocidos

- Forge y NeoForge se instalan ejecutando su instalador oficial en modo silencioso (la primera vez tarda unos minutos y necesita internet). NeoForge: desde 1.20.2 (para 1.20.1 usa Forge). Forge: pensado para 1.12.2 en adelante; versiones más antiguas sin probar.
- Java 21/25 no existe para 32 bits ni para Windows 7/8: ahí solo versiones hasta 1.16.5 (Java 8).
- CurseForge: algunos autores bloquean la descarga desde launchers; en ese caso se muestra el enlace web.
- Un solo inicio de sesión de Ely.by a la vez (puerto fijo 29345).
- No incluye instalador .exe/AppImage ni modpacks completos todavía.

## Legal

Elige la licencia de tu proyecto (por ejemplo MIT). Código original. Aviso «No afiliado con Mojang ni Microsoft»; no uses sus logos ni arte.

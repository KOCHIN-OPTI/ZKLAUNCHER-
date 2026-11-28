# ZXLauncher

Launcher no oficial de Minecraft Java Edition: cuentas Ely.by u offline, mods de Modrinth y CurseForge, Fabric, Quilt, Forge y NeoForge, Java automático y una interfaz estilo Material 3.

- **Sitio web:** https://kochin-opti.github.io/ZKLAUNCHER-/
- **Descargas:** https://github.com/KOCHIN-OPTI/ZKLAUNCHER-/releases

> Proyecto no oficial. No está afiliado con Mojang ni con Microsoft. Minecraft es una marca de Mojang Synergies AB.

## Contenido del repositorio

```
ZKLAUNCHER-/
├── README.md
├── docs/                      ← el sitio web (GitHub Pages)
│   ├── index.html
│   ├── assets/                   capturas
│   └── .nojekyll
├── launcher/                  ← el proyecto del launcher (Java)
│   ├── src/                      código fuente
│   ├── resources/zx.properties   claves (déjalo vacío en el repo)
│   ├── lib/                      (opcional) flatlaf.jar
│   ├── build.sh / build.bat
│   └── README.md
└── .github/workflows/release.yml  ← compila y publica zxlauncher.jar al subir una etiqueta

## Compilar en tu PC

Necesitas un JDK 8 o superior.

    cd launcher
    ./build.sh          # Linux       (en Windows: build.bat)
    java -jar dist/zxlauncher.jar

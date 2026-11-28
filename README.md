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
```

## Publicar el sitio (GitHub Pages)

1. Sube este contenido a la rama `main`.
2. En GitHub: **Settings → Pages → Build and deployment → Source: Deploy from a branch**.
3. Elige la rama `main` y la carpeta `/docs`, y pulsa **Save**.
4. En uno o dos minutos el sitio queda en `https://kochin-opti.github.io/ZKLAUNCHER-/`.

## Publicar una versión del launcher

**Con el flujo automático:**
1. En **Settings → Secrets and variables → Actions** crea (si los tienes) `ELY_CLIENT_ID`, `ELY_CLIENT_SECRET` y `CURSEFORGE_API_KEY`. Si no los creas, el launcher compila igual, pero sin login por navegador de Ely.by ni CurseForge.
2. Crea una etiqueta: `git tag v1.0 && git push origin v1.0`.
3. En unos minutos aparece el release con `zxlauncher.jar`, y el botón de descarga del sitio ya apunta a él.

**A mano:** en **Releases → Draft a new release** sube `zxlauncher.jar` con ese nombre exacto (el botón del sitio descarga `releases/latest/download/zxlauncher.jar`).

## Compilar en tu PC

Necesitas un JDK 8 o superior.

    cd launcher
    ./build.sh          # Linux       (en Windows: build.bat)
    java -jar dist/zxlauncher.jar

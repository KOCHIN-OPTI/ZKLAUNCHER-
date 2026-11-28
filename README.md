# 🚀 ZX Launcher

**ZX Launcher** es un lanzador personalizado para **Minecraft: Java Edition**, diseñado desde cero en **Java puro** con un enfoque en el rendimiento, la ligereza y una interfaz moderna inspirada en **Material Design 3**. 

Al no depender de pesados frameworks externos ni motores web (como Electron), ofrece un consumo mínimo de recursos y una ejecución rápida y autocontenida.

---

## ✨ Características Principales

* 🎨 **Interfaz Moderna (Material Design 3):** Construida íntegramente sobre Java Swing/AWT personalizado con tarjetas redondeadas, temas visuales, iconos limpios y barras de progreso fluidas.
* ⚡ **Cero Dependencias Externas:** Cliente HTTP y analizador JSON propios integrados en el núcleo, logrando un archivo ejecutable `.jar` sumamente liviano.
* 👤 **Gestión Avanzada de Cuentas:** 
  * Soporte para cuentas **Offline / No-Premium**.
  * Integración nativa con el sistema de autenticación y skins de **Ely.by**.
* 📦 **Gestor de Instancias y Versiones:** Aislamiento de perfiles, descarga automática de versiones de Minecraft y gestión de reglas dinámicas y librerías nativas.
* 🛠️ **Soporte para Mods y OptiFine:** Instalación y administración directa de **OptiFine** y cargadores de mods (*ModLoaders*) desde la interfaz.
* ☕ **Gestión y Optimización de Java:** Detección/gestión de entornos JVM (`JavaManager`) y optimización automática de argumentos de lanzamiento (`Optimizer`) para mejorar los FPS.
* 🖥️ **Consola en Vivo:** Registro de eventos y depuración del juego en tiempo real integrada en el launcher.

---

## 💻 Requisitos y Compatibilidad

| Característica | Detalle |
| :--- | :--- |
| **Sistemas Operativos** | Windows, Linux y macOS (Multiplataforma) |
| **Arquitecturas** | **x64 (64 bits)** recomendada. Compatible con **x86 (32 bits)** para versiones clásicas y **ARM64** mediante JVM nativa. |
| **Entorno de Ejecución** | Java Runtime Environment (JRE) / JDK 8, 17 o 21 (según la versión de Minecraft a ejecutar). |

---

## 🏗️ Estructura del Proyecto

El código fuente está organizado de manera modular en tres paquetes principales dentro de `src/zx/launcher/`:

```text
zxlauncher/
├── resources/
│   └── zx.properties         # Propiedades y configuración base
├── src/zx/launcher/
│   ├── Main.java             # Punto de entrada de la aplicación
│   ├── core/                 # Lógica principal (Cuentas, Ely.by, Instalador, Mods, Java, Optimizador)
│   ├── ui/                   # Componentes gráficos personalizados (Paneles, Botones, Temas M3)
│   └── util/                 # Utilidades nativas (Cliente HTTP, Parser JSON, Detector de OS)
├── build.bat                 # Script de compilación para Windows
├── build.sh                  # Script de compilación para Linux/macOS
└── manifest.mf               # Manifiesto de empaquetado JAR

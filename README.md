# Punch Core · v0.1

Código propio del menú nativo. No incluye Minecraft, OptiFine ni dependencias de terceros.
La aplicación usa adaptadores por versión: Legacy (LaunchWrapper/ASM original de Punch,
sin Forge) y Modern (Fabric Loader/Mixin). La tecla Shift derecho y los botones de
inicio/pausa abren la misma interfaz. Los cambios de mods se aplican al siguiente arranque.

## Estructura
- `src/punch/core`: interfaz, editor HUD, estadísticas, preferencias y comunicación local.
- `legacy/src`: adaptador y transformador exacto por versión (solo dentro del JVM del juego).
- `modern/src`: adaptador Fabric, pantalla y mixins.
- `tools`: preparación temporal, compilación y remapeo de **solo el código Punch**.
- `tests`: comprobación de bytecode Legacy con ASM.
- `../bundled/core-manifest.json`: matriz de perfiles y SHA-256 de cada módulo.

## Compilar
Requisitos: Python 3.10+, JDK 21 y conexión a repositorios de dependencias.
Desde la raíz del repositorio Punch-Core (crea bundled si falta):
```sh
mkdir -p bundled
python core/tools/prepare.py /tmp/punch-core-cache 1.8.9 1.12.2 1.16.5 1.20.1 1.21 1.21.1
python core/tools/build_legacy.py /tmp/punch-core-cache 1.8.9 1.12.2
python core/tools/build_modern.py /tmp/punch-core-cache 1.16.5 1.20.1 1.21 1.21.1
python core/tools/manifest.py
```
En Windows elige una carpeta de caché fuera del repositorio, por ejemplo C:/Temp/punch-core.
El compilador consulta las bibliotecas oficiales de Mojang y mappings de Yarn/Intermediary
de Fabric, y SRG del repositorio público mappings-extracted (revisión fijada).
No subas la caché, los clientes remapeados ni las bibliotecas a GitHub.
Los JAR finales solo contienen clases originales de Punch y metadata. Los hashes
permiten comprobar la instalación; una nueva compilación puede generar hashes distintos.
El build no prueba una ventana Minecraft real. Para validar manualmente, prueba
los dos modos de cuenta, botón inicial, pausa, Shift derecho, HUD, packs y salida
en cada versión; verifica OptiFine HD U M5 real con el perfil 1.8.9.

## Integración con el launcher

Copia los seis archivos punch-core-*.jar y core-manifest.json generados en bundled/ al directorio bundled/ del repositorio https://github.com/S4TURN0zZ/Punch-Client. Conserva los otros JAR de compatibilidad que ya contiene el launcher. Ejecuta las pruebas del launcher antes de confirmar los cambios. El flujo de Windows del repositorio privado Punch-Web compila una revisión concreta del launcher, con los módulos que contiene esa revisión.

## Punch Social
Official Punch mark in TAB and visible player nameplates, using version-specific hooks.
The bridge receives only short-lived UUID matches and a private friend list from the launcher.
There is no server-address tracking, name spoofing, alteration of visibility rules or token access.
Right Shift → Social displays the local account's friend status and a per-profile badge toggle.
The launcher/web manages invitations and privacy. Verified presence requires a linked Minecraft
account and an active Microsoft game session; offline identities cannot publish badges.
No client-brand packet is impersonated. Actual in-game visual tests remain required.

### Badge rendering correction (0.1)
The local player's own Punch logo is a local UI marker, even without a Punch account or
presence response. Other players' logos still require a valid, unexpired verified presence
match. The per-profile toggle disables both. Legacy hooks cover TAB and existing visible
player name labels, including the OptiFine self-label path; they do not force hidden names.

# Seguir la versión de iPhone desde una Mac

Rama de trabajo: `update-v3`. El dueño del proyecto no programa: responder en español sencillo.

## Estado (29 de diciembre de 2026)

- La app de iPhone ya tiene los modos nuevos, Expedición, Jardín, Año Nuevo y portugués.
- Compila en GitHub Actions (`.github/workflows/ios-ipa.yml`). Nadie la ha probado todavía en un iPhone ni en el simulador.
- Falta: probar cada pantalla nueva y arreglar lo que se vea mal.

## Preparar la Mac

1. Instalar Xcode desde la App Store y abrirlo una vez.
2. Instalar Homebrew, y con él `xcodegen` y Java 17.
3. Seguir los pasos de compilación de `.github/workflows/ios-ipa.yml` (XCFramework de `:shared`, `xcodegen`, `xcodebuild`).

## Reglas

- No publicar ni enviar nada a Apple sin que lo pida.
- No rediseñar el título PARDOS sin preguntar.
- Iconos vectoriales, sin emojis en el arte.
- Textos nuevos de iPhone: añadirlos en `iosApp/tools/translations_en.py` y `translations_pt.py`, y ejecutar `make_localizable.py`.
- En Kotlin compartido, no nombrar funciones que empiecen por `new`, `init`, `copy` o `alloc`: Swift no las encuentra.

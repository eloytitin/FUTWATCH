# FUTWATCH

App de goles de fútbol sala para Galaxy Watch (paquete `es.futsal.goles`). Desde la 1.3 tiene también app para el móvil.
Hasta la 1.6 se llamaba "Goles Futsal".

## Instalar (versión 1.8)

- **Web**: https://futwatch-b53a8.web.app
- **APK del reloj**: [FUTWATCH-reloj-v1.8.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-reloj-v1.8.apk)
- **Esfera del partido** (nuevo): [FUTWATCH-esfera-v1.8.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-esfera-v1.8.apk)
- **APK del móvil**: [FUTWATCH-movil-v1.7.1.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-movil-v1.7.1.apk)

Los pasos, en [INSTALAR.md](INSTALAR.md). Lo nuevo, en [notas/v1.8.md](notas/v1.8.md), [notas/v1.7.1.md](notas/v1.7.1.md) y [notas/v1.7.md](notas/v1.7.md).
El móvil no cambia en la 1.8.

- `codigo/`: código fuente de la última versión (desde la 1.3, proyecto Gradle con los módulos `wear` y `mobile`;
  desde la 1.6 también `comun`, lo que comparten los dos; desde la 1.8 `esfera`, la esfera del partido) y la web (`codigo/web`).
- `apk/`: los APK de cada versión, con la versión en el nombre.
- `capturas/`: capturas de pantalla de la app (en `capturas/v1.8`, los diseños de la esfera del partido).
- `notas/`: notas de cada versión.
- `INSTALAR.md`: cómo instalar los APK en el reloj y en el móvil.

Cada versión tiene su etiqueta y su página en **Releases**. La clave de firma (`keystore/`, `*.jks`) no se sube al repositorio.

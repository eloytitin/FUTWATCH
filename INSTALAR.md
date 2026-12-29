# Instalar FUTWATCH

Hay dos apps: la del **reloj** y la del **móvil**. Hacen falta las dos: los equipos se cargan desde el móvil y el
móvil sube los partidos a la web.

| Qué | Enlace directo |
|---|---|
| Reloj | [FUTWATCH-reloj-v1.9.9.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-reloj-v1.9.9.apk) |
| Esfera del partido (reloj, opcional) | [FUTWATCH-esfera-v1.9.1.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-esfera-v1.9.1.apk) |
| Móvil | [FUTWATCH-movil-v1.9.9.apk](https://github.com/eloytitin/futwatch/raw/main/apk/FUTWATCH-movil-v1.9.9.apk) |
| Web (no se instala) | https://futwatch-b53a8.web.app |

Las versiones anteriores están en la carpeta [`apk/`](apk/).

## Móvil
1. Abre en el móvil el enlace del APK del móvil y descárgalo.
2. Ábrelo. Si Android avisa de que no se pueden instalar apps de ese origen, permite instalar apps desde esa app
   (el navegador o "Mis archivos") e instálalo.

## Reloj (Galaxy Watch 8)

El reloj solo instala apps de fuera de la tienda por "depuración inalámbrica". Hay dos formas.

### Antes de nada (en el reloj, una sola vez)
1. Ajustes > Acerca del reloj > Información de software.
2. Toca **Versión de software** 7 veces seguidas hasta que salga el aviso.
3. Vuelve a Ajustes > **Opciones de desarrollador**: activa **Depuración ADB** y **Depuración inalámbrica** (acepta el aviso).
4. El reloj y el ordenador (o el móvil) deben estar en la **misma Wi-Fi**.

### Opción A: con un ordenador (gratis)
1. Instala las "Android SDK Platform-Tools" (trae el programa `adb`).
2. En el reloj: Depuración inalámbrica > **Vincular nuevo dispositivo**. Apunta IP, puerto y código.
3. En el ordenador:
   ```
   adb pair IP:PUERTO_DE_VINCULAR      (te pide el código)
   adb connect IP:PUERTO_DE_CONEXION   (el que sale en "Depuración inalámbrica", no el de vincular)
   adb install FUTWATCH-reloj-v1.9.9.apk
   adb install FUTWATCH-esfera-v1.9.1.apk     (la esfera del partido)
   ```

### Opción B: sin ordenador
Existen apps de pago como **Wear APK Install**, que montan un pequeño servidor en el reloj: abres su dirección en el navegador del móvil, subes el APK y lo instalas tocando en el reloj. No la he probado.

### Poner la esfera del partido
Con las dos instaladas: mantén pulsada la esfera actual, desliza hasta **FUTWATCH Partido** y tócala. Más detalles en
[notas/v1.8.md](notas/v1.8.md), [notas/v1.9.md](notas/v1.9.md), [notas/v1.9.1.md](notas/v1.9.1.md), [notas/v1.9.3.md](notas/v1.9.3.md), [notas/v1.9.4.md](notas/v1.9.4.md), [notas/v1.9.5.md](notas/v1.9.5.md), [notas/v1.9.6.md](notas/v1.9.6.md), [notas/v1.9.7.md](notas/v1.9.7.md), [notas/v1.9.8.md](notas/v1.9.8.md) y [notas/v1.9.9.md](notas/v1.9.9.md).

### Actualizaciones
Las nuevas versiones van firmadas con la misma clave (guardada en `keystore/`), así que se instalan encima sin perder los datos.

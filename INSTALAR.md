# Instalar Goles Futsal en el Galaxy Watch 8

El reloj solo instala apps de fuera de la tienda por "depuración inalámbrica". Hay dos formas.

## Antes de nada (en el reloj, una sola vez)
1. Ajustes > Acerca del reloj > Información de software.
2. Toca **Versión de software** 7 veces seguidas hasta que salga el aviso.
3. Vuelve a Ajustes > **Opciones de desarrollador**: activa **Depuración ADB** y **Depuración inalámbrica** (acepta el aviso).
4. El reloj y el ordenador (o el móvil) deben estar en la **misma Wi-Fi**.

## Opción A: con un ordenador (gratis)
1. Instala las "Android SDK Platform-Tools" (trae el programa `adb`).
2. En el reloj: Depuración inalámbrica > **Vincular nuevo dispositivo**. Apunta IP, puerto y código.
3. En el ordenador:
   ```
   adb pair IP:PUERTO_DE_VINCULAR      (te pide el código)
   adb connect IP:PUERTO_DE_CONEXION   (el que sale en "Depuración inalámbrica", no el de vincular)
   adb install GolesFutsal.apk
   ```

## Opción B: sin ordenador
Existen apps de pago como **Wear APK Install**, que montan un pequeño servidor en el reloj: abres su dirección en el navegador del móvil, subes el APK y lo instalas tocando en el reloj. No la he probado.

## Actualizaciones
Las nuevas versiones van firmadas con la misma clave (guardada en `keystore/`), así que se instalan encima sin perder los datos.

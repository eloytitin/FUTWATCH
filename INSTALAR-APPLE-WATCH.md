# FUTWATCH en Apple Watch (Ultra 2, watchOS 26.6)

Versión de Apple Watch de la app del reloj, escrita en SwiftUI a partir de la 1.9.1 de Wear OS, con la lista de nombres de la misma persona de la 1.9.5
("Fugi" sale como Danny, también al dictar). El código está en
[`codigo/applewatch`](codigo/applewatch). **No se ha probado en un Apple Watch de verdad**: solo compila (Xcode 26.6
en un Mac de GitHub Actions) y arranca en el simulador del Apple Watch Ultra 2.

<img src="capturas/applewatch/todas.png" width="100%" alt="FUTWATCH en el simulador del Apple Watch Ultra 2">

Capturas del simulador con datos de ejemplo.

## Lo que hay que saber antes

- **No hay APK equivalente que se pueda instalar desde Windows.** Una app de Apple Watch solo se instala firmada por
  Apple: o desde Xcode en un **Mac**, o desde **TestFlight / App Store** con una cuenta de desarrollador de pago.
  GitHub Actions la compila sin firmar (artefacto `FUTWATCH-applewatch-sin-firmar`), pero ese archivo **no se puede
  instalar** en el reloj tal cual.
- **watchOS no permite esferas de terceros.** Apple no deja instalar esferas propias como el Watch Face Format de
  Wear OS. Lo que sí deja son **complicaciones** (WidgetKit) en sus esferas y en el Smart Stack. Por eso la "Esfera del
  partido" se convierte en 6 complicaciones de FUTWATCH para poner en una esfera de Apple con muchos huecos (en el
  Ultra 2, por ejemplo **Modular Ultra**).
- **El Apple Watch solo funciona con iPhone.** La app del móvil Android y la web de FUTWATCH no se conectan con esta
  versión: los partidos se guardan en el propio reloj (Calendario del reloj).

## Qué hace

| Wear OS 1.9.1 | Apple Watch |
|---|---|
| Configurar partido (añadir, cambiar de equipo, borrar, vibración del portero, Iniciar partido) | Igual. Los nombres se escriben o dictan con el teclado del reloj, separados por comas |
| Marcador, tiempo, GOL Blanco / GOL Color, Autogol, asistencia, Finalizar (toca otra vez), Cronología y corregir gol | Igual |
| Dictar gol con el reconocedor de voz | Con el dictado del teclado de watchOS: toca el campo, dicta "Juan, asistencia de Pedro" y se interpreta igual que en Wear OS |
| Portero: 5' que empiezan con el partido y vibran sin parar hasta Reiniciar o Parar | Alarma programada del sistema (sesión de "alarma" de watchOS): a los 5' el reloj despierta la app y vibra en bucle; si no está delante, watchOS enseña su alerta de alarma. Respaldo: notificación local |
| — | **Doble toque** del Ultra 2 (juntar índice y pulgar) con la app abierta: reinicia el portero |
| 1.9.5: un solo nombre para cada jugador (Rober/Robert, Danny/Dani/Fugi…) | Igual, con la misma lista (`Names.aliases` en `codigo/applewatch/Comun/Modelo.swift`). Si se añade un nombre, hay que añadirlo también ahí |
| Calendario (reloj + móvil + web) | Solo los partidos finalizados en este reloj |
| Esfera del partido | Complicaciones: **Marcador**, **Tiempo de partido**, **Portero** (barra de 5'), **Gol Blanco**, **Gol Color** y **Dictar gol**. Al tocarlas se abre la app en esa pantalla |
| Tile | Las complicaciones también se pueden poner en el Smart Stack |
| Móvil Android y web | No (ver arriba) |

## Instalar con un Mac (cuenta de Apple gratuita)

1. En el Mac, instala **Xcode 26** (App Store) y [XcodeGen](https://github.com/yonaskolb/XcodeGen)
   (`brew install xcodegen`).
2. Descarga el repositorio y, en `codigo/applewatch`, ejecuta `xcodegen generate`. Abre `FUTWATCH.xcodeproj`.
3. Xcode > Settings > Accounts: añade tu Apple ID. En los dos targets (**FUTWATCH** y **Complicaciones**), pestaña
   Signing & Capabilities, elige tu equipo (Personal Team).
   - Si dice que el identificador `es.futsal.futwatch` no está disponible, cámbialo por otro tuyo (por ejemplo
     `es.tunombre.futwatch`) y pon el mismo con `.complicaciones` al final en el otro target.
   - Si la firma rechaza el **App Group** `group.es.futsal.futwatch`, quítalo de los dos targets: la app funciona
     igual, pero las complicaciones no verán el partido. No lo he podido comprobar con una cuenta gratuita.
4. Conecta el iPhone emparejado con el reloj al Mac. Activa el **Modo de desarrollador** en el iPhone y en el reloj
   cuando lo pida.
5. Arriba en Xcode elige el Apple Watch como destino y pulsa ▶.
6. En el reloj: mantén pulsada la esfera > Editar, y pon las complicaciones de FUTWATCH en los huecos.

Con la cuenta gratuita la app **caduca a los 7 días** y hay que volver a instalarla desde Xcode (límite de Apple para
el "Personal Team").

## Sin Mac: TestFlight (cuenta de desarrollador de pago)

Con el Apple Developer Program (de pago, anual) se puede firmar y subir a **TestFlight** desde GitHub Actions, sin Mac,
y luego instalar desde la app TestFlight del iPhone. Hace falta crear en App Store Connect la app, una clave de API y
los certificados, y guardarlos como secretos del repositorio. Este flujo **todavía no está hecho**.

## Compilación automática

`.github/workflows/applewatch.yml` (Mac `macos-26`, Xcode 26.6, SDK watchOS 26.5) en cada pull request que toca
`codigo/applewatch`: genera el proyecto, compila para el reloj y para el simulador, y saca capturas en el simulador
del Apple Watch Ultra 2 (artefacto `applewatch-capturas`).

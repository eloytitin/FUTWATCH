#!/usr/bin/env python3
"""Genera res/raw/watchface.xml de la esfera "FUTWATCH Partido" (Watch Face Format v2, pantalla virtual 480x480).

Diseño: "Pista de parqué (flat)" aprobado en diciembre de 2026 (capturas en capturas/v1.8).
Uso:  python3 generar_esfera.py   (escribe ../src/main/res/raw/watchface.xml)

Huecos (todos se pueden cambiar en Personalizar > Complicación):
  1 Portero (arriba)    -> FUTWATCH "Portero"    (RANGED_VALUE: segundos que faltan; máximo 301 = armado)
  2 Marcador            -> FUTWATCH "Marcador"   (SHORT_TEXT "2-1")
  3 Tiempo de partido   -> FUTWATCH "Tiempo de partido"
  4 Lateral derecho     -> Frecuencia cardiaca del sistema (HEART_RATE)
  5 Gol Blanco / 6 Gol Color -> FUTWATCH "Gol Blanco" / "Gol Color" (RANGED_VALUE: 0 normal, 1 armado)
"""
import math, os

PKG = "es.futsal.goles"
FONT = "SYNC_TO_DEVICE"
GREEN, YELLOW = "#FF69F0AE", "#FFFFCA28"
OK_GREEN = "#FF2FBF5B"       # botón armado (primer toque)
RED = "#FFB71C1C"
MATTE = "#FF1E1A17"
TRACK = "#FF5C4A3A"
WHITE, ORANGE, INK = "#FFF5F5F5", "#FFF57C00", "#FF111111"

V = "[COMPLICATION.RANGED_VALUE_VALUE]"
MAX = "[COMPLICATION.RANGED_VALUE_MAX]"


def text(x, y, w, h, expr=None, literal=None, size=20, color="#FFFFFFFF", weight="BOLD", align="CENTER"):
    if expr is not None:
        body = f'<Template>%s<Parameter expression="{expr}"/></Template>'
    else:
        body = literal
    return (f'<PartText x="{x}" y="{y}" width="{w}" height="{h}"><Text align="{align}" ellipsis="TRUE">'
            f'<Font family="{FONT}" size="{size}" weight="{weight}" color="{color}">{body}</Font></Text></PartText>')


def rrect(x, y, w, h, color, r=16, stroke=None):
    st = f'<Stroke color="{stroke[0]}" thickness="{stroke[1]}"/>' if stroke else ""
    return (f'<PartDraw x="{x}" y="{y}" width="{w}" height="{h}"><RoundRectangle x="0" y="0" width="{w}" height="{h}" '
            f'cornerRadiusX="{r}" cornerRadiusY="{r}"><Fill color="{color}"/>{st}</RoundRectangle></PartDraw>')


def condition(cases, default):
    """cases: [(nombre, expresión, contenido)]; se usa el primero que se cumpla."""
    exprs = "".join(f'<Expression name="{n}"><![CDATA[{e}]]></Expression>' for n, e, _ in cases)
    comps = "".join(f'<Compare expression="{n}">{c}</Compare>' for n, _, c in cases)
    return f'<Condition><Expressions>{exprs}</Expressions>{comps}<Default>{default}</Default></Condition>'


def slot(sid, name, x, y, w, h, types, bound, policy, complications, ambient_hide=False):
    var = '<Variant mode="AMBIENT" target="alpha" value="0"/>' if ambient_hide else ""
    return (f'<ComplicationSlot slotId="{sid}" displayName="{name}" x="{x}" y="{y}" width="{w}" height="{h}" '
            f'supportedTypes="{types}" isCustomizable="TRUE">{var}{policy}{bound}{complications}</ComplicationSlot>')


def policy(primary=None, ptype="EMPTY", system="EMPTY", stype="EMPTY"):
    p = f' primaryProvider="{PKG}/{PKG}.{primary}" primaryProviderType="{ptype}"' if primary else ""
    return f'<DefaultProviderPolicy defaultSystemProvider="{system}" defaultSystemProviderType="{stype}"{p}/>'


# ---------------------------------------------------------------- Portero (barra de 5 tramos de 1 minuto)
A0, A1, GAP = -55.0, 55.0, 2.5           # grados, 0 = las 12, en el sentido de las agujas
SEG = (A1 - A0) / 5
KMAX = 300                               # 5 minutos en segundos
CX, CY, R = 240, 240, 212                # centro de la pantalla (el hueco empieza en 0,0)


def keeper_bar():
    out = []
    for i in range(5):
        s, e = A0 + i * SEG + GAP / 2, A0 + (i + 1) * SEG - GAP / 2
        arc = f'centerX="{CX}" centerY="{CY}" width="{2*R}" height="{2*R}"'
        out.append(f'<PartDraw x="0" y="0" width="480" height="240"><Arc {arc} startAngle="{s:.2f}" endAngle="{e:.2f}">'
                   f'<Stroke color="{TRACK}" thickness="16"/></Arc></PartDraw>')
        # parte encendida: el tiempo ya jugado de ese minuto. La barra se va llenando de izquierda a derecha
        # (como en la muestra oficial de Google: inicio fijo y Transform sobre endAngle)
        frac = f"clamp(({KMAX} - ({V})) / 60 - {i}, 0, 1)"
        def fill(color):
            return (f'<PartDraw x="0" y="0" width="480" height="240"><Arc {arc} startAngle="{s:.2f}" endAngle="{e:.2f}">'
                    f'<Stroke color="{color}" thickness="16"/>'
                    f'<Transform target="endAngle" value="{s:.2f} + {e - s:.2f} * {frac}"/></Arc></PartDraw>')
        out.append(condition([("ultimo", f"({V}) < 60", fill(YELLOW))], fill(GREEN)))
    # números de los minutos que faltan (5 ... 0)
    for i, m in enumerate([5, 4, 3, 2, 1, 0]):
        a = math.radians(A0 + i * SEG)
        x, y = CX + 186 * math.sin(a), CY - 186 * math.cos(a)
        out.append(text(int(x - 12), int(y - 10), 24, 20, literal=str(m), size=13, color="#FFF0E2D2"))
    return "".join(out)


PILL = (176, 52, 128, 62)


def keeper_pill(armed_red_green=True, with_bar=True):
    x, y, w, h = PILL
    def body(bg, title_col, val_col):
        return (rrect(x, y, w, h, bg) +
                text(x, y + 6, w, 18, "[COMPLICATION.TITLE]", size=13, color=title_col) +
                text(x, y + 22, w, 38, "[COMPLICATION.TEXT]", size=30, color=val_col, weight="BLACK"))
    if not with_bar:   # SHORT_TEXT: sin barra ni colores de estado
        return body(MATTE, "#FFCFC6BD", GREEN)
    return condition([
        ("armado", f"{MAX} > 300", body(OK_GREEN, "#FFFFFFFF", "#FFFFFFFF")),
        ("cambio", f"{V} <= 0", body(RED, "#FFFFFFFF", "#FFFFFFFF")),
        ("ultimo", f"{V} < 60", body(MATTE, "#FFCFC6BD", YELLOW)),
    ], body(MATTE, "#FFCFC6BD", GREEN))


def keeper_slot():
    x, y, w, h = PILL
    comps = (f'<Complication type="RANGED_VALUE">{keeper_bar()}{keeper_pill()}</Complication>'
             f'<Complication type="SHORT_TEXT">{keeper_pill(with_bar=False)}</Complication>')
    return slot(1, "Portero", 0, 0, 480, 240, "RANGED_VALUE SHORT_TEXT EMPTY",
                f'<BoundingRoundBox x="{x}" y="{y}" width="{w}" height="{h}" cornerRadius="16"/>',
                policy("KeeperComplication", "RANGED_VALUE"), comps)


# ---------------------------------------------------------------- Marcador y tiempo (cajas mates)
def score_slot():
    w, h = 136, 78
    inner = (rrect(0, 0, w, h, MATTE) +
             text(8, 8, 62, 18, literal="BLANCO", size=14, align="END") +
             text(70, 8, 10, 18, literal="·", size=14, color="#FFCFC6BD") +
             text(80, 8, 56, 18, literal="COLOR", size=14, color="#FFFFA040", align="START") +
             text(0, 26, w, 48, "[COMPLICATION.TEXT]", size=38, weight="BLACK"))
    return slot(2, "Marcador", 92, 128, w, h, "SHORT_TEXT EMPTY",
                f'<BoundingRoundBox x="0" y="0" width="{w}" height="{h}" cornerRadius="16"/>',
                policy("ScoreComplication", "SHORT_TEXT"),
                f'<Complication type="SHORT_TEXT">{inner}</Complication>')


def time_slot():
    w, h = 136, 78
    inner = (rrect(0, 0, w, h, MATTE) +
             text(0, 8, w, 18, "[COMPLICATION.TITLE]", size=14, color="#FFCFC6BD") +
             text(0, 26, w, 48, "[COMPLICATION.TEXT]", size=36, weight="BLACK"))
    return slot(3, "Tiempo de partido", 252, 128, w, h, "SHORT_TEXT EMPTY",
                f'<BoundingRoundBox x="0" y="0" width="{w}" height="{h}" cornerRadius="16"/>',
                policy("TimeComplication", "SHORT_TEXT"),
                f'<Complication type="SHORT_TEXT">{inner}</Complication>')


# ---------------------------------------------------------------- Lateral (FC)
def side_slot():
    d = 78
    def circle():
        return (f'<PartDraw x="0" y="0" width="{d}" height="{d}"><Ellipse x="1.5" y="1.5" width="{d-3}" height="{d-3}">'
                f'<Fill color="{MATTE}"/><Stroke color="#FFE53935" thickness="3"/></Ellipse></PartDraw>')
    icon = (f'<PartImage x="{d/2-9:.0f}" y="10" width="18" height="18" tintColor="#FFFF8A80">'
            f'<Image resource="[COMPLICATION.MONOCHROMATIC_IMAGE]"/></PartImage>')
    value = text(0, 28, d, 36, "[COMPLICATION.TEXT]", size=26, weight="BLACK")
    comps = (f'<Complication type="SHORT_TEXT">{circle()}{icon}{value}</Complication>'
             f'<Complication type="RANGED_VALUE">{circle()}{icon}{value}</Complication>')
    return slot(4, "Lateral", 372, 214, d, d, "SHORT_TEXT RANGED_VALUE EMPTY",
                f'<BoundingOval x="0" y="0" width="{d}" height="{d}"/>',
                policy(system="HEART_RATE", stype="SHORT_TEXT"), comps)


# ---------------------------------------------------------------- Botones de gol
def goal_slot(sid, name, provider, x, bg):
    w, h = 136, 82
    def normal():
        return (rrect(0, 0, w, h, bg) +
                text(0, 10, w, 40, "[COMPLICATION.TEXT]", size=32, color=INK, weight="BLACK") +
                text(0, 50, w, 22, "[COMPLICATION.TITLE]", size=15, color=INK, weight="BLACK"))
    armed = (rrect(0, 0, w, h, OK_GREEN) +
             text(4, 12, w - 8, 20, "[COMPLICATION.TEXT]", size=14, color="#FFFFFFFF") +
             text(4, 34, w - 8, 40, "[COMPLICATION.TITLE]", size=17, color="#FFFFFFFF", weight="BLACK"))
    comps = (f'<Complication type="RANGED_VALUE">{condition([("armado", f"{V} >= 1", armed)], normal())}</Complication>'
             f'<Complication type="SHORT_TEXT">{normal()}</Complication>')
    return slot(sid, name, x, 316, w, h, "RANGED_VALUE SHORT_TEXT EMPTY",
                f'<BoundingRoundBox x="0" y="0" width="{w}" height="{h}" cornerRadius="16"/>',
                policy(provider, "RANGED_VALUE"), comps)


# ---------------------------------------------------------------- Hora
def clock():
    # 1.9.1: en pantalla siempre encendida se ve todo (fondo, portero y botones de gol). Solo se ocultan los
    # segundos, porque en ese modo el reloj redibuja la esfera una vez por minuto y se quedarían parados.
    hide = '<Variant mode="AMBIENT" target="alpha" value="0"/>'
    return (f'<DigitalClock x="52" y="212" width="250" height="92">'
            f'<TimeText format="hh:mm" hourFormat="SYNC_TO_DEVICE" align="END" x="0" y="0" width="250" height="92">'
            f'<Font family="{FONT}" size="78" weight="BLACK" color="#FFFFFFFF"/></TimeText></DigitalClock>'
            f'<DigitalClock x="304" y="252" width="48" height="44">{hide}'
            f'<TimeText format="ss" align="START" x="0" y="0" width="48" height="44">'
            f'<Font family="{FONT}" size="30" weight="BLACK" color="{OK_GREEN}"/></TimeText></DigitalClock>')


def watchface():
    bg = ('<PartDraw x="0" y="0" width="480" height="480"><Rectangle x="0" y="0" width="480" height="480">'
          '<Fill color="#FF000000"/></Rectangle></PartDraw>'
          '<PartImage x="0" y="0" width="480" height="480"><Image resource="fondo"/></PartImage>')
    scene = (f'<Group name="fondo" x="0" y="0" width="480" height="480">{bg}</Group>' +
             keeper_slot() + score_slot() + time_slot() + clock() + side_slot() +
             goal_slot(5, "Gol Blanco", "GoalWhiteComplication", 92, WHITE) +
             goal_slot(6, "Gol Color", "GoalColorComplication", 252, ORANGE))
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<!-- Generado por esfera/herramientas/generar_esfera.py: no editar a mano -->\n'
            '<WatchFace width="480" height="480" clipShape="CIRCLE">'
            '<Metadata key="CLOCK_TYPE" value="DIGITAL"/>'
            '<Metadata key="PREVIEW_TIME" value="10:08:30"/>'
            f'<Scene backgroundColor="#FF000000">{scene}</Scene></WatchFace>\n')


if __name__ == "__main__":
    here = os.path.dirname(os.path.abspath(__file__))
    out = os.path.join(here, "..", "src", "main", "res", "raw", "watchface.xml")
    with open(out, "w", encoding="utf-8") as f:
        f.write(watchface())
    print("escrito", os.path.normpath(out))

# Maquetas de las pantallas de FUTWATCH 1.8 (reloj y móvil), recreadas en HTML a partir del código:
# wear/Ui.java, MainActivity, TeamsActivity, PickActivity, ConfirmActivity, CorrectActivity,
# CalendarActivity y mobile/PhoneActivity + FieldView + Summary. 1 dp = 1 px CSS (se renderiza a x2).
import html, os, sys
# Carpeta con roboto-latin-400/700-normal.woff2 (p. ej. de "npm pack @fontsource/roboto": package/files)
ROBOTO = sys.argv[1] if len(sys.argv) > 1 else os.environ.get("ROBOTO", "/tmp/rob/package/files")
E = html.escape
WHITE_BG, WHITE_FG, COLOR_BG, COLOR_FG = "#F5F5F5", "#111111", "#F57C00", "#111111"
COLOR_TEXT, GREY, RED, GREEN, TEXT, DIM, ERR = "#FFA040", "#333333", "#C62828", "#2E7D32", "#FFFFFF", "#B0B0B0", "#EF5350"
B = ["Pablo", "Hugo", "Dani", "Marcos", "Toni"]
C = ["Lucas", "Mario", "Javi", "Nico", "Luis"]
GOALS = [(4, "B", "Pablo", "Hugo"), (11, "C", "Mario", "Javi"), (17, "B", "Toni", "Hugo")]

# ---------------- reloj (Ui.java) ----------------
def text(s, sp, color, bold=False, extra=""):
    sp = max(sp, 13)
    return f'<div class="t" style="font-size:{sp}px;color:{color};{"font-weight:700;" if bold else ""}{extra}">{E(s)}</div>'

def button(s, bg, fg, h, size=None, extra=""):
    h = max(h, 48)
    size = size or (18 if h >= 56 else 15)
    return (f'<div class="b" style="height:{h}px;border-radius:{h/2}px;background:{bg};color:{fg};'
            f'font-size:{size}px;{extra}"><span>{E(s)}</span></div>')

def section(s):
    return text(s.upper(), 13, DIM, True, "margin-top:14px;letter-spacing:.08em;")

def row(a, b):
    return f'<div class="r"><div class="c" style="margin-right:3px">{a}</div><div class="c" style="margin-left:3px">{b}</div></div>'

def scoreboard(b, c):
    return ('<div class="r" style="align-items:flex-start">'
            f'<div class="c">{text("BLANCO", 13, TEXT, True)}{text(str(b), 40, TEXT, True)}</div>'
            f'<div>{text(" ", 13, DIM)}{text("-", 34, DIM, True)}</div>'
            f'<div class="c">{text("COLOR", 13, COLOR_TEXT, True)}{text(str(c), 40, COLOR_TEXT, True)}</div></div>')

def grid(names, team):
    bg, fg = (WHITE_BG, WHITE_FG) if team == "B" else (COLOR_BG, COLOR_FG)
    out = ""
    for i in range(0, len(names), 2):
        a = button(names[i], bg, fg, 52, 15, "padding:0 4px")
        b = button(names[i + 1], bg, fg, 52, 15, "padding:0 4px") if i + 1 < len(names) else ""
        out += row(a, b)
    return out

def goal_text(s, a):
    return s + (f" (asist. {a})" if a else "")

def watch(body, scroll=None, bg="#000", raw=False):
    # scroll = (texto, y): desplaza la columna como el scroll del reloj para que ese texto quede a esa altura
    att = f' data-to="{E(scroll[0])}" data-y="{scroll[1]}"' if scroll else ""
    inner = body if raw else f'<div class="col"{att}>{body}</div>'
    return f'<div class="w" style="background:{bg}">{inner}</div>'

def match_body(keeper):
    s = scoreboard(2, 1) + text("min 18", 13, DIM)
    s += button("DICTAR GOL", GREEN, TEXT, 60)
    s += row(button("GOL", WHITE_BG, WHITE_FG, 60), button("GOL", COLOR_BG, COLOR_FG, 60))
    s += section("Portero")
    s += keeper
    s += section("Partido") + button("FINALIZAR PARTIDO", RED, TEXT, 52)
    s += section("Cronología") + text("Toca un gol para corregirlo", 13, DIM)
    b = c = 0
    for m, t, sc, a in GOALS:
        if t == "B": b += 1
        else: c += 1
        s += button(f"{m}' {goal_text(sc, a)} · {b}-{c}", "#222222", TEXT if t == "B" else COLOR_TEXT, 48, 13)
    return s

keeper_run = button("3:12\nToca para reiniciar 5'", GREY, TEXT, 60) + button("Parar portero", GREY, TEXT, 48)
keeper_ring = button("¡CAMBIO!\nToca para reiniciar 5'", RED, TEXT, 60) + button("Parar portero", GREY, TEXT, 48)

def teams_body():
    s = text("Configurar partido", 16, TEXT, True) + text("Blanco 5 · Color 5", 14, DIM)
    s += section("Cargar equipos") + text("Lo normal: llegan solos desde la app del móvil", 13, DIM)
    s += button("+ Jugadores Blanco", WHITE_BG, WHITE_FG, 48) + button("+ Jugadores Color", COLOR_BG, COLOR_FG, 48)
    s += section("Jugadores")
    s += text("Toca: cambiar de equipo (Blanco → Color → ninguno).\nMantén pulsado y toca otra vez: borrar.", 13, DIM)
    for p in B: s += button("⚪ " + p, WHITE_BG, WHITE_FG, 48)
    for p in C: s += button("🟠 " + p, COLOR_BG, COLOR_FG, 48)
    s += button("Quitar a todos del equipo", GREY, TEXT, 48)
    s += section("Ajustes") + button("Vibración del portero\nFUERTE (toca para cambiar)", GREY, TEXT, 56, 14)
    s += button("▶ INICIAR PARTIDO", GREEN, TEXT, 60)
    return s

def confirm():
    fg = COLOR_FG
    l = lambda s, sp, bold: f'<div style="font-size:{sp}px;color:{fg};{"font-weight:700;" if bold else ""}text-align:center;padding:0 24px;white-space:nowrap;line-height:1.17">{E(s)}</div>'
    return ('<div style="display:flex;flex-direction:column;justify-content:center;height:100%">'
            + l("⚽ GOL COLOR", 16, True) + l("Mario", 24, True) + l("asist. Javi", 15, False) + l("1 - 1", 34, True) + '</div>')

W = []   # (título, html)
W.append(("Inicio sin partido", watch(text("FUTWATCH", 18, TEXT, True) + text("Equipos listos: inicia el partido", 14, DIM)
                                      + button("Configurar partido", GREEN, TEXT, 56) + button("Calendario", GREY, TEXT, 52))))
W.append(("Configurar partido", watch(teams_body())))
W.append(("Configurar: ajustes e iniciar", watch(teams_body(), ("AJUSTES", 40))))
W.append(("Partido en marcha", watch(match_body(keeper_run))))
W.append(("Portero: ¡CAMBIO! (vibra hasta tocar)", watch(match_body(keeper_ring), ("PORTERO", 40))))
W.append(("Cronología de goles", watch(match_body(keeper_run), ("CRONOLOGÍA", 22))))
W.append(("Gol Blanco: elegir goleador", watch(text("GOL de:", 16, TEXT, True) + grid(B, "B")
                                       + button("Autogol", RED, TEXT, 48) + button("Dictar", GREY, TEXT, 48))))
W.append(("Gol Color: asistencia", watch(text("Asistencia de:", 16, TEXT, True) + grid([p for p in C if p != "Mario"], "C")
                                      + button("Sin asistencia", GREY, TEXT, 52))))
W.append(("Confirmación del gol", watch(confirm(), bg=COLOR_BG, raw=True)))
W.append(("Corregir un gol", watch(text("11' · Gol Color", 14, COLOR_TEXT, True) + text("Mario (asist. Javi)", 16, TEXT, True)
                                + button("Cambiar asistencia", GREY, TEXT, 52) + button("¿Borrar? Toca otra vez", RED, TEXT, 52))))
W.append(("Calendario (datos de prueba)", watch(text("Calendario", 16, TEXT, True) + section("diciembre 2026")
                           + button("Sáb 19 · 10:30\nBlanco 8 – 7 Color", GREEN, TEXT, 60, 14)
                           + button("Vie 18 · 21:00\nBlanco 4 – 8 Color", GREEN, TEXT, 60, 14)
                           + button("Lun 14 · 21:00\nBlanco 6 – 5 Color", GREEN, TEXT, 60, 14))))
W.append(("Esfera: tocar el tiempo (sin partido)", watch(text("Partido", 16, TEXT, True) + text("Blanco 5 · Color 5", 14, DIM)
                           + button("▶ INICIAR PARTIDO", GREEN, TEXT, 60) + button("Volver a la esfera", GREY, TEXT, 48))))
W.append(("Esfera: tocar el tiempo (en juego)", watch(scoreboard(2, 1) + text("min 18", 13, DIM)
                           + button("FINALIZAR PARTIDO", RED, TEXT, 56) + button("Volver a la esfera", GREY, TEXT, 48))))

JS = r'''<script>document.fonts.ready.then(()=>{for(const c of document.querySelectorAll('[data-to]')){const t=[...c.querySelectorAll('.t,.b')].find(e=>e.textContent.trim()===c.dataset.to);
c.style.transform=`translateY(${+c.dataset.y-t.offsetTop}px)`}document.body.dataset.ok=1})</script>'''
CSS_FONT = '''@font-face{font-family:Roboto;font-weight:400;src:url(file://__ROBOTO__/roboto-latin-400-normal.woff2)}
@font-face{font-family:Roboto;font-weight:700;src:url(file://__ROBOTO__/roboto-latin-700-normal.woff2)}
'''
CSS_W = """
@font-face{font-family:Roboto;font-weight:400;src:url(file://__ROBOTO__/roboto-latin-400-normal.woff2)}
@font-face{font-family:Roboto;font-weight:700;src:url(file://__ROBOTO__/roboto-latin-700-normal.woff2)}
.w,.ph{font-family:Roboto,"Noto Color Emoji",sans-serif}
.w{width:240px;height:240px;border-radius:50%;overflow:hidden;position:relative;box-shadow:0 0 0 7px #26262a,0 0 0 9px #444}
.col{display:flex;flex-direction:column;padding:33.6px 28.8px}
.t{text-align:center;margin-bottom:4px;line-height:1.17;white-space:pre-line}
.b{display:flex;align-items:center;justify-content:center;text-align:center;margin:4px 0;font-weight:700;padding:0 10px;
   line-height:1.17;white-space:pre-line;overflow:hidden;box-sizing:border-box}
.b span{overflow:hidden;text-overflow:ellipsis}
.r{display:flex;width:100%}.c{flex:1;min-width:0;display:flex;flex-direction:column}
"""

def page_watch():
    cells = "".join(f'<figure><div class="frame">{h}</div><figcaption>{E(t)}</figcaption></figure>' for t, h in W)
    return f"""<!DOCTYPE html><html><head><meta charset="utf-8"><style>
body{{margin:0;background:#101012;font-family:Inter,'Noto Color Emoji',sans-serif;color:#fff}}
h1{{font-size:22px;margin:0;padding:22px 28px 0}} p.n{{color:#9a9aa0;font-size:13px;margin:6px 28px 0}}
.g{{display:grid;grid-template-columns:repeat(5,290px);gap:26px 10px;padding:22px 20px 26px;justify-content:center}}
figure{{margin:0;display:flex;flex-direction:column;align-items:center}} .frame{{padding:12px}}
figcaption{{font-size:13px;color:#ccc;margin-top:8px;text-align:center}}
{CSS_W}</style></head><body><h1>FUTWATCH 1.9 · App del reloj</h1>
<p class="n">Maqueta recreada a partir del código (Ui.java y las pantallas del reloj). Datos de ejemplo.</p>
<div class="g">{cells}</div>{JS}</body></html>"""

# ---------------- móvil (PhoneActivity) ----------------
BG, CARD, OK, NOTE = "#121212", "#1E1E1E", "#81C784", "#FFD54F"
def ptext(s, sp, color, bold=False, extra=""):
    return f'<div class="pt" style="font-size:{sp}px;color:{color};{"font-weight:700;" if bold else ""}{extra}">{E(s)}</div>'
def pbutton(s, bg, extra="", size=18):
    return f'<div class="pb" style="background:{bg};font-size:{size}px;{extra}">{E(s)}</div>'
def tabs(hist):
    t = lambda s, on: f'<div class="tab" style="background:{GREEN if on else GREY};color:{TEXT if on else DIM}">{E(s)}</div>'
    return f'<div class="tabs">{t("⚽ Partido", not hist)}{t("📅 Historial", hist)}</div>'
def card(live, state):
    sc = ""
    if live:
        cell = lambda l, n, col: f'<div style="flex:1;text-align:center"><div style="font-size:14px;font-weight:700;letter-spacing:.08em;color:{col}">{l}</div><div style="font-size:44px;font-weight:700;color:{col};line-height:1.2">{n}</div></div>'
        sc = f'<div style="display:flex;align-items:center">{cell("BLANCO", 2, TEXT)}<div style="font-size:36px;color:{DIM}">–</div>{cell("COLOR", 1, COLOR_TEXT)}</div>'
    return f'<div class="card">{sc}{ptext(state, 15, DIM, extra="text-align:center")}</div>'
def box(lines, border):
    return f'<div class="box" style="border-color:{border}">{E(chr(10).join(lines))}</div>'

def field():
    pos = {5: [(6, 50), (19, 50), (30, 20), (30, 80), (40, 50)]}[5]
    w, h = 328, 328 * 0.55
    planks = "".join(f'<rect x="{i*18}" y="0" width="18" height="{h}" fill="{"#C89559" if i%2==0 else "#D2A066"}"/><rect x="{(i+1)*18-1}" y="0" width="1" height="{h}" fill="#B9844A"/>' for i in range(int(w/18)+1))
    m, aw, ah = 6, w*0.15, h*0.48
    lines = (f'<g fill="none" stroke="rgba(255,255,255,.9)" stroke-width="2"><rect x="{m}" y="{m}" width="{w-2*m}" height="{h-2*m}"/>'
             f'<line x1="{w/2}" y1="{m}" x2="{w/2}" y2="{h-m}"/><circle cx="{w/2}" cy="{h/2}" r="{h*0.14}"/>'
             f'<path d="M{m} {h/2-ah/2} A{aw} {ah/2} 0 0 1 {m} {h/2+ah/2}"/><path d="M{w-m} {h/2-ah/2} A{aw} {ah/2} 0 0 0 {w-m} {h/2+ah/2}"/></g>')
    pl = ""
    for names, fill, mir in ((B, "#F5F5F5", False), (C, "#F57C00", True)):
        for (x, y), n in zip(pos, names):
            cx = (100 - x if mir else x) / 100 * w; cy = y / 100 * h - 5
            pl += (f'<circle cx="{cx}" cy="{cy}" r="9" fill="{fill}" stroke="#121212" stroke-width="2"/>'
                   f'<text x="{cx}" y="{cy+9+12}" text-anchor="middle" font-size="11" font-weight="700" fill="#fff" style="paint-order:stroke" stroke="rgba(0,0,0,.55)" stroke-width="2">{E(n)}</text>')
    return f'<svg width="{w}" height="{h}" style="display:block;margin-top:8px"><defs><clipPath id="cp"><rect width="{w}" height="{h}" rx="10"/></clipPath></defs><g clip-path="url(#cp)">{planks}{lines}</g>{pl}</svg>'

DAYS = ["lunes", "martes", "miércoles", "jueves", "viernes", "sábado", "domingo"]

def summary(m):
    """Como mobile/Summary.java: m = {"date": (dia_semana 0-6, d, mes, año), "goals": [(min, t, s, a)]}."""
    g = m["goals"]
    b = sum(1 for x in g if x[1] == "B"); c = len(g) - b
    wd, d, mo, y = m["date"]
    out = [f"⚽ Blanco {b} - {c} Color", f"📅 {DAYS[wd]} {d}/{mo}/{y}", "", "Goles"]
    b = c = 0
    for mi, t, sc, a in g:
        if t == "B": b += 1
        else: c += 1
        out.append(f"{mi}' {'⚪' if t == 'B' else '🟠'} {goal_text(sc, a)} · {b}-{c}")
    for t, name in (("B", "⚪ Blanco"), ("C", "🟠 Color")):
        rows = {}
        for mi, tt, sc, a in g:
            if tt != t: continue
            rows.setdefault(sc, [0, 0])[0] += 1
            if a: rows.setdefault(a, [0, 0])[1] += 1
        if not rows: continue
        order = sorted(rows.items(), key=lambda kv: (-kv[1][0], -kv[1][1]))   # estable, como Stats.table
        out += ["", f"{name} (goles / asist.)"] + [f"{k}: {v[0]} / {v[1]}" for k, v in order]
    return "\n".join(out)

EXAMPLE = {"date": (6, 20, 12, 2026), "goals": GOALS}

# Partidos de prueba de Demo.java (los mismos que crea "Cargar partidos de prueba"), los más recientes
DEMO_LIST = [("Sábado 19 de diciembre de 2026", "10:30", 8, 7), ("Viernes 18 de diciembre de 2026", "21:00", 4, 8),
             ("Lunes 14 de diciembre de 2026", "21:00", 6, 5), ("Sábado 12 de diciembre de 2026", "10:30", 2, 3),
             ("Viernes 11 de diciembre de 2026", "21:00", 8, 5)]
DEMO_SAT12 = {"date": (5, 12, 12, 2026), "minutes": 57, "b": ["Mario", "Dani", "Lucas", "Adrián", "Marcos"],
              "c": ["Javi", "Hugo", "Pablo", "Luis", "Nico"],
              "goals": [(8, "C", "Javi", ""), (24, "C", "Hugo", ""), (32, "B", "Lucas", "Mario"),
                        (38, "C", "Luis", ""), (41, "B", "Adrián", "Dani")]}

def phone(body, hist=False):
    return f'<div class="ph"><div class="sb"><span>10:58</span></div>{tabs(hist)}<div class="pc">{body}</div></div>'

P = []
idle = card(False, "Sin partido en marcha\nPega los equipos y empieza el partido en el reloj.")
idle += ptext(" ", 6, BG) + ptext("⚽ Equipos del partido", 22, TEXT, True)
idle += ptext("📅 Alineación del sábado 19 de diciembre de 2026 (21:15)", 17, NOTE, True)
idle += ptext('Copia en WhatsApp el mensaje (o el trozo de chat) con los equipos y abre esta app: se envían solos al reloj. '
              'También puedes compartir el mensaje con "FUTWATCH" o pulsar el botón de pegar.', 14, DIM)
idle += pbutton("📋 Pegar de WhatsApp y enviar", GREEN)
idle += ptext("⚪ Blanco", 17, TEXT, True) + box(B, WHITE_BG) + ptext("5 jugadores", 13, DIM)
idle += ptext("🟠 Color", 17, COLOR_TEXT, True) + box(C, COLOR_BG) + ptext("5 jugadores", 13, DIM)
idle += pbutton("Reenviar al reloj (si los corriges a mano)", GREY)
P.append(("Partido: pegar equipos", phone(idle)))

live = card(True, "⏱ En juego desde las 10:40\nÚltimo gol: 17' Toni (asist. Hugo)")
live += ptext(" ", 6, BG) + ptext("Equipos del partido", 22, TEXT, True) + field()
live += ptext(" ", 10, BG) + ptext("📊 Resumen del partido", 22, TEXT, True) + ptext(summary(EXAMPLE), 16, TEXT)
live += pbutton("Enviar por WhatsApp", GREEN) + pbutton("Copiar resumen", GREY) + pbutton("🌐 Ver en la web", GREY)
P.append(("Partido en marcha", phone(live)))

hb = lambda s, bg: pbutton(s, bg, "height:64px;justify-content:flex-start;text-align:left;padding:0 18px", 15)
h = ptext("📅 Partidos jugados", 22, TEXT, True) + ptext("21 partidos. Toca uno para ver el detalle.", 14, DIM)
for day, hm, sb, sc in DEMO_LIST[:4]:
    is_open = day.startswith("Sábado 12")
    h += hb(f"{day}\n{hm}  ·  Blanco {sb} - {sc} Color", GREEN if is_open else CARD)
    if not is_open: continue
    m = DEMO_SAT12
    h += ptext(f"Duración: {m['minutes']} min", 14, DIM)
    h += ptext("⚪ Blanco: " + ", ".join(m["b"]) + "\n🟠 Color: " + ", ".join(m["c"]), 15, TEXT)
    h += ptext("Goles", 18, TEXT, True)
    b = c = 0
    for mi, t, sc2, a in m["goals"]:
        if t == "B": b += 1
        else: c += 1
        h += (f'<div class="grow"><div style="flex:1;font-size:15px;color:{TEXT if t=="B" else COLOR_TEXT}">{E(f"{mi}' {goal_text(sc2, a)} · {b}-{c}")}</div>'
              f'<div class="ed">Editar</div></div>')
    h += pbutton("+ Añadir gol", GREY)
    h += ptext(" ", 6, BG) + ptext(summary(m), 15, TEXT)
    h += pbutton("Enviar por WhatsApp", GREEN) + pbutton("Copiar resumen", GREY) + pbutton("Eliminar partido", RED)
    h += ptext("Se borra del móvil, del reloj y de la web.", 13, DIM)
P.append(("Historial con partidos de prueba", phone(h, True)))

d = hb(f"{DEMO_LIST[4][0]}\n{DEMO_LIST[4][1]}  ·  Blanco {DEMO_LIST[4][2]} - {DEMO_LIST[4][3]} Color", CARD)
d += ptext("…", 15, DIM, extra="text-align:center")
d += ptext(" ", 10, BG) + ptext("🌐 Historial en la web", 22, TEXT, True)
d += ptext("(estado de la cuenta de Firebase)", 14, DIM)
d += ptext(" ", 10, BG) + ptext("🧪 Datos de prueba", 22, TEXT, True)
d += ptext("Para enseñar la app: borra todos los partidos del móvil, del reloj y de la web y crea partidos "
           "inventados (lunes, viernes y sábados desde noviembre, hasta ayer). Lo borrado no se recupera.", 14, DIM)
d += pbutton("¿Borrar todo y cargar? Toca otra vez", RED)
P.append(("Historial (final): datos de prueba", phone(d, True)))

def page_phone():
    cells = "".join(f'<figure>{x}<figcaption>{E(t)}</figcaption></figure>' for t, x in P)
    return f"""<!DOCTYPE html><html><head><meta charset="utf-8"><style>
body{{margin:0;background:#e9e9ec;font-family:Inter,'Noto Color Emoji',sans-serif}}
h1{{font-size:22px;margin:0;padding:22px 28px 0;color:#111}} p.n{{color:#555;font-size:13px;margin:6px 28px 0}}
.g{{display:flex;gap:28px;padding:22px 28px 28px;align-items:flex-start;justify-content:center}}
figure{{margin:0;display:flex;flex-direction:column;align-items:center}} figcaption{{font-size:14px;color:#333;margin-top:10px}}
.ph{{font-family:Roboto,"Noto Color Emoji",sans-serif}} .ph{{width:360px;background:{BG};border-radius:34px;border:8px solid #1b1b1d;overflow:hidden;color:#fff}}
.sb{{height:26px;display:flex;align-items:center;padding:0 22px;font-size:12px;color:#ddd}}
.tabs{{display:flex;padding:8px 12px 0}} .tab{{flex:1;margin:0 4px;height:48px;border-radius:24px;display:flex;align-items:center;justify-content:center;font-size:16px;font-weight:700}}
.pc{{padding:16px;display:flex;flex-direction:column}}
.pt{{margin-top:6px;white-space:pre-line;line-height:1.25}}
.pb{{margin-top:14px;height:56px;border-radius:28px;display:flex;align-items:center;justify-content:center;text-align:center;font-weight:700;color:#fff;white-space:pre-line;line-height:1.25;box-sizing:border-box}}
.card{{background:{CARD};border-radius:16px;padding:12px 16px 14px}}
.box{{margin-top:6px;background:{CARD};border:2px solid;border-radius:10px;padding:10px;font-size:17px;white-space:pre-line;min-height:{5*22}px;line-height:22px}}
.grow{{margin-top:6px;background:{CARD};border-radius:12px;padding:4px 4px 4px 12px;display:flex;align-items:center}}
.ed{{height:44px;padding:0 16px;border-radius:20px;background:{GREY};display:flex;align-items:center;font-size:14px}}
{CSS_FONT}</style></head><body><h1>FUTWATCH 1.9 · App del móvil</h1>
<p class="n">Maqueta recreada a partir del código (PhoneActivity, FieldView y Summary). Datos de ejemplo.</p>
<div class="g">{cells}</div></body></html>"""

open("reloj.html", "w").write(page_watch().replace("__ROBOTO__", ROBOTO))
open("movil.html", "w").write(page_phone().replace("__ROBOTO__", ROBOTO))
# Imagen: abrir cada HTML en Chromium (Playwright) a escala 2 y capturar la página entera.

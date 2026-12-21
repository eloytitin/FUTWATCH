# Maqueta de la esfera "FUTWATCH Partido" (diseño final). Uso: python3 maqueta_esfera.py plantilla.html
import math
def pt(a,r):
    a=math.radians(a);return 240+r*math.cos(a),240+r*math.sin(a)
def arc(a0,a1,r,large=0):
    x0,y0=pt(a0,r);x1,y1=pt(a1,r);return f"M{x0:.1f},{y0:.1f} A{r},{r} 0 {large} 1 {x1:.1f},{y1:.1f}"
def bar(rem,col,A0=-145,A1=-35,r=212,w=16,labels=True,lr=186):
    seg=(A1-A0)/5;gap=2.5;out=''
    for i in range(5):
        s=A0+i*seg+gap/2;e=A0+(i+1)*seg-gap/2
        out+=f'<path d="{arc(s,e,r)}" stroke="#5c4a3a" stroke-width="{w}" fill="none"/>'
        f=max(0,min(1,(5-rem)-i))     # 1.9: la barra se llena con el tiempo jugado, de izquierda a derecha
        if f>0: out+=f'<path d="{arc(s,s+(e-s)*f,r)}" stroke="{col}" stroke-width="{w}" fill="none"/>'
    if labels:
        for i,m in enumerate([5,4,3,2,1,0]):
            x,y=pt(A0+i*seg,lr);out+=f'<text x="{x:.0f}" y="{y+5:.0f}" font-size="13" fill="#f0e2d2" text-anchor="middle" font-weight="bold">{m}</text>'
    return out
F="font-family:'DejaVu Sans',Roboto,Arial,sans-serif;font-weight:900;letter-spacing:-1px"
G="#2fbf5b"   # verde
MATTE="background:#1e1a17;border-radius:16px"
WOOD='''<pattern id="wood" width="480" height="24" patternUnits="userSpaceOnUse"><rect width="480" height="24" fill="#6e4628"/><rect width="480" height="11" fill="#7a5030"/><line x1="0" y1="23.5" x2="480" y2="23.5" stroke="#4e311b"/><line x1="130" y1="0" x2="130" y2="11" stroke="#4e311b"/><line x1="330" y1="11" x2="330" y2="24" stroke="#4e311b"/></pattern>'''
def court():
    return f'''<defs>{WOOD}</defs><rect width="480" height="480" fill="url(#wood)"/><rect width="240" height="480" fill="#fff" opacity=".08"/><rect x="240" width="240" height="480" fill="#f57c00" opacity=".18"/>
<line x1="240" y1="0" x2="240" y2="480" stroke="#fff" stroke-width="3" opacity=".5"/><circle cx="240" cy="240" r="70" fill="none" stroke="#fff" stroke-width="3" opacity=".5"/>'''
def gol(x,y,w,h,team,armed=False,r=16):
    if armed: return f'<div class="a c" style="left:{x}px;top:{y}px;width:{w}px;height:{h}px;background:{G};color:#fff;border-radius:{r}px"><div style="font-size:14px;font-weight:bold">¿GOL {team}?</div><div style="font-size:16px;text-align:center;{F};letter-spacing:0">TOCA<br>OTRA VEZ</div></div>'
    bg='#f5f5f5' if team=='BLANCO' else '#f57c00'
    return f'<div class="a c" style="left:{x}px;top:{y}px;width:{w}px;height:{h}px;background:{bg};color:#111;border-radius:{r}px"><div style="font-size:32px;{F}">GOL</div><div style="font-size:15px;{F};letter-spacing:0">{team}</div></div>'
def fc(x,y,bg='#1e1a17'):
    return f'<div class="a c" style="left:{x}px;top:{y}px;width:78px;height:78px;border-radius:50%;background:{bg};border:3px solid #e53935"><div style="font-size:13px;color:#ff8a80;font-weight:bold">♥ FC</div><div style="font-size:26px;{F}">148</div></div>'
def time(x,y,size=78,col='#fff'):
    return f'<div class="a" style="left:{x}px;top:{y}px;font-size:{size}px;{F};color:{col}">10:08<span style="font-size:{int(size*.38)}px;color:{G};letter-spacing:0">30</span></div>'

def pill(k):
    if k=='cambio': return f'<div class="a c" style="left:176px;top:52px;width:128px;height:62px;background:#b71c1c;border-radius:16px"><div style="font-size:13px;color:#fff;font-weight:bold">TOCA 2 VECES</div><div style="font-size:26px;{F};color:#fff">¡CAMBIO!</div></div>'
    v,c=('4:12','#69f0ae') if k=='run' else ('0:36','#ffca28')
    return f'<div class="a c" style="left:176px;top:52px;width:128px;height:62px;{MATTE}"><div style="font-size:13px;color:#cfc6bd;font-weight:bold">🧤 PORTERO</div><div style="font-size:30px;{F};color:{c}">{v}</div></div>'

def face1(armed=False, keeper='run'):
    return f'''<div class="w"><svg width="480" height="480">{court()}{bar({'run':4.2,'last':0.6,'cambio':0}[keeper],{'run':'#69f0ae','last':'#ffca28','cambio':'#ffca28'}[keeper])}</svg>
{pill(keeper)}
<div class="a c" style="left:92px;top:128px;width:136px;height:78px;{MATTE}"><div style="font-size:14px;font-weight:bold"><span style="color:#fff">BLANCO</span> · <span style="color:#ffa040">COLOR</span></div><div style="font-size:38px;{F}">2-1</div></div>
<div class="a c" style="left:252px;top:128px;width:136px;height:78px;{MATTE}"><div style="font-size:14px;color:#cfc6bd;font-weight:bold">⏱ PARTIDO</div><div style="font-size:36px;{F}">23:14</div></div>
{time(62,212)}{fc(372,214)}{gol(92,316,136,82,'BLANCO',armed)}{gol(252,316,136,82,'COLOR')}</div>'''


head=open(__import__('sys').argv[1]).read().split('<body>')[0] if len(__import__('sys').argv)>1 else ''
def col(f,t,items): return f'<div class="col">{f}<h2>{t}</h2><ul>'+''.join(f'<li>{i}</li>' for i in items)+'</ul></div>'
body='<body><h1>Esfera FUTWATCH Partido · 1.9</h1><p class="sub">Diseño final "Pista de parqué" en plano. Maqueta con datos de ejemplo, 480×480 (no es una captura del reloj).</p><div class="row" style="flex-wrap:wrap;width:1640px;row-gap:30px">'
body+=col(face1(),'Partido en marcha',['Arriba, el <b>portero</b>: la barra se va llenando con el tiempo jugado, en 5 tramos de 1 minuto.','Marcador y <b>tiempo de partido</b>. Tocar el tiempo abre <b>Iniciar / Finalizar partido</b>.','Hora con los segundos en verde y, a la derecha, la FC (se puede cambiar).'])
body+=col(face1(True,'last'),'Primer toque en GOL · último minuto',['GOL BLANCO y GOL COLOR piden <b>dos toques</b>: el primero lo pone en verde con "TOCA OTRA VEZ".','Tras elegir goleador y asistencia se <b>vuelve sola a la esfera</b>.','En el último minuto del portero la barra y la cuenta pasan a amarillo.'])
body+=col(face1(False,'cambio'),'¡CAMBIO! de portero',['A los 5 minutos el reloj vibra hasta que tocas el portero (dos veces) y empiezan otros 5.','La fuerza de la vibración se elige en Configurar partido.'])
body+='</div></body></html>'
open('esfera.html','w').write(head+body)

# vista previa del selector de esferas (esfera/src/main/res/drawable-nodpi/preview.png), 480x480
open('preview.html','w').write(head.replace('</style>','#f .w{box-shadow:none}body{padding:0;width:480px;background:#000}</style>')
                               + '<body><div id="f" style="width:480px;height:480px">' + face1() + '</div></body></html>')

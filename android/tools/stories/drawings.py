"""Eigene Vektor-Zeichnungen für die Rätsel-Geschichten.

Jede Geschichte hat zwei Bilder: "<id>_vorher" (falsche Fährte, spielt mit dem
Rätseltitel) und "<id>_nachher" (die eigentliche Szene). Alles ist hier selbst
gezeichnet; build_catalog.py rendert die SVGs zu PNG.
"""
import math

W, H = 480, 300
INK = "#2B2A33"
SAND = "#F3E3C3"
SKY = "#D6EBF5"
NIGHT = "#22304F"
WATER = "#4A90C2"
WATER_L = "#8EC3E6"
GREEN = "#7BB661"
GREEN_D = "#4E8A3E"
BROWN = "#9A6A3A"
BROWN_D = "#6B4523"
RED = "#D9534F"
ORANGE = "#F0A030"
YELLOW = "#F7D154"
SKIN = "#F2C29B"
SKIN2 = "#C68B5E"
GRAY = "#A7AFB9"
GRAY_D = "#6F7883"
WHITE = "#FFFFFF"
PURPLE = "#7E5BA6"
BLUE = "#3E6FB0"
CREAM = "#FFF7E6"
STONE = "#C9BBA3"

S = f'stroke="{INK}" stroke-width="4" stroke-linejoin="round" stroke-linecap="round"'
S2 = f'stroke="{INK}" stroke-width="2.5" stroke-linejoin="round" stroke-linecap="round"'


def svg(bg, *parts):
    body = "\n".join(parts)
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}">\n'
        f'<rect width="{W}" height="{H}" fill="{bg}"/>\n{body}\n</svg>\n'
    )


def g(transform, *parts):
    return f'<g transform="{transform}">' + "".join(parts) + "</g>"


def text(x, y, t, size=28, fill=INK, weight="bold", anchor="middle", family="Georgia, serif", rotate=0):
    tr = f' transform="rotate({rotate} {x} {y})"' if rotate else ""
    return (f'<text x="{x}" y="{y}" font-family="{family}" font-size="{size}" font-weight="{weight}" '
            f'fill="{fill}" text-anchor="{anchor}"{tr}>{t}</text>')


def ground(y=230, color=SAND, wave=False):
    if wave:
        return f'<path d="M0 {y} Q120 {y-14} 240 {y} T480 {y} V300 H0 Z" fill="{color}"/>'
    return f'<rect x="0" y="{y}" width="{W}" height="{H-y}" fill="{color}"/>'


def sun(x, y, r=26, color=YELLOW):
    rays = "".join(
        f'<line x1="{x + math.cos(a) * (r + 8):.1f}" y1="{y + math.sin(a) * (r + 8):.1f}" '
        f'x2="{x + math.cos(a) * (r + 18):.1f}" y2="{y + math.sin(a) * (r + 18):.1f}" stroke="{ORANGE}" stroke-width="4" stroke-linecap="round"/>'
        for a in [i * math.pi / 4 for i in range(8)]
    )
    return rays + f'<circle cx="{x}" cy="{y}" r="{r}" fill="{color}" stroke="{ORANGE}" stroke-width="3"/>'


def moon(x, y, r=22):
    return (f'<circle cx="{x}" cy="{y}" r="{r}" fill="#F6E7A6"/>'
            f'<circle cx="{x + r * 0.45}" cy="{y - r * 0.25}" r="{r * 0.85}" fill="{NIGHT}"/>')


def stars(points):
    return "".join(f'<circle cx="{x}" cy="{y}" r="2.2" fill="#F6E7A6"/>' for x, y in points)


def cloud(x, y, s=1.0, color=WHITE):
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M-40 10 Q-44 -12 -20 -12 Q-14 -32 8 -26 Q24 -38 36 -18 Q56 -16 50 6 Q50 14 40 14 H-34 Q-42 14 -40 10 Z" fill="{color}" {S2}/>')


def person(x, y, s=1.0, robe=BLUE, skin=SKIN, hair=BROWN_D, arms="down", beard=False, belt=None, head_cover=None, flip=False, eyes=True):
    """Stehende Figur, Füße bei (x, y), Höhe etwa 110*s."""
    parts = []
    # Arme hinter dem Körper zeichnen, damit die Schultern sauber bleiben.
    arm = {
        "down": "M-14 -76 L-24 -40 M14 -76 L24 -40",
        "up": "M-14 -76 L-30 -112 M14 -76 L30 -112",
        "left": "M-14 -76 L-46 -70 M14 -76 L24 -40",
        "right": "M-14 -76 L-24 -40 M14 -76 L46 -70",
        "front": "M-14 -76 L-30 -58 M14 -76 L30 -58",
        "pray": "M-14 -76 L-2 -64 M14 -76 L2 -64",
        "wide": "M-14 -76 L-44 -96 M14 -76 L44 -96",
    }[arms]
    parts.append(f'<path d="{arm}" fill="none" stroke="{INK}" stroke-width="9" stroke-linecap="round"/>')
    parts.append(f'<path d="{arm}" fill="none" stroke="{robe}" stroke-width="5" stroke-linecap="round"/>')
    parts.append(f'<path d="M-14 -80 Q0 -86 14 -80 L22 -2 Q0 4 -22 -2 Z" fill="{robe}" {S}/>')
    if belt:
        parts.append(f'<path d="M-17 -44 Q0 -40 17 -44" fill="none" stroke="{belt}" stroke-width="5"/>')
    parts.append(f'<circle cx="0" cy="-96" r="15" fill="{skin}" {S}/>')
    if hair:
        parts.append(f'<path d="M-15 -98 Q-14 -114 0 -113 Q14 -114 15 -98 Q8 -106 0 -105 Q-8 -106 -15 -98 Z" fill="{hair}" stroke="{INK}" stroke-width="2.5"/>')
    if head_cover:
        parts.append(f'<path d="M-18 -94 Q-18 -118 0 -118 Q18 -118 18 -94 L22 -76 L14 -80 Q12 -104 0 -104 Q-12 -104 -14 -80 L-22 -76 Z" fill="{head_cover}" {S2}/>')
    if beard:
        parts.append(f'<path d="M-12 -92 Q-12 -74 0 -72 Q12 -74 12 -92 Q6 -86 0 -86 Q-6 -86 -12 -92 Z" fill="{beard if isinstance(beard, str) else GRAY}" stroke="{INK}" stroke-width="2.5"/>')
    if eyes:
        parts.append(f'<circle cx="-5" cy="-98" r="1.8" fill="{INK}"/><circle cx="5" cy="-98" r="1.8" fill="{INK}"/>')
    sx = -s if flip else s
    return g(f"translate({x} {y}) scale({sx} {s})", *parts)


def palm(x, y, s=1.0):
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M-6 0 Q-2 -60 8 -110 L16 -108 Q8 -60 6 0 Z" fill="{BROWN}" {S2}/>',
             f'<path d="M12 -110 Q-30 -130 -60 -100 Q-30 -112 12 -104 Z" fill="{GREEN}" {S2}/>',
             f'<path d="M12 -110 Q50 -134 80 -100 Q46 -114 12 -104 Z" fill="{GREEN}" {S2}/>',
             f'<path d="M12 -110 Q-10 -150 -40 -146 Q-10 -134 10 -106 Z" fill="{GREEN_D}" {S2}/>',
             f'<path d="M12 -110 Q40 -156 66 -142 Q36 -136 14 -106 Z" fill="{GREEN_D}" {S2}/>')


def tree(x, y, s=1.0, crown=GREEN):
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M-10 0 L-8 -60 Q-30 -70 -34 -86 M8 -60 L10 0 M-8 -60 L8 -60" fill="none"/>',
             f'<path d="M-12 0 Q-8 -40 -8 -70 L8 -70 Q8 -40 12 0 Z" fill="{BROWN}" {S}/>',
             f'<path d="M-70 -80 Q-80 -130 -36 -140 Q-20 -180 20 -164 Q70 -170 70 -120 Q90 -86 50 -70 Q0 -56 -40 -66 Q-74 -62 -70 -80 Z" fill="{crown}" {S}/>')


def bush(x, y, s=1.0, color=GREEN_D):
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M-50 0 Q-62 -30 -36 -38 Q-34 -64 -6 -60 Q12 -78 32 -58 Q60 -60 54 -30 Q70 -10 50 0 Z" fill="{color}" {S}/>')


def waves(y, color=WATER, light=WATER_L, height=None):
    h = height if height is not None else H - y
    path = f"M0 {y} " + " ".join(f"Q{x + 20} {y - 12} {x + 40} {y} T{x + 80} {y}" for x in range(0, W, 80)) + f" V{y + h} H0 Z"
    crest = "".join(f'<path d="M{x + 10} {y + 22} q12 -8 24 0" fill="none" stroke="{light}" stroke-width="4" stroke-linecap="round"/>' for x in range(20, W, 90))
    return f'<path d="{path}" fill="{color}" {S2}/>' + crest


def fish(x, y, s=1.0, color=ORANGE, flip=False):
    sx = -s if flip else s
    return g(f"translate({x} {y}) scale({sx} {s})",
             f'<path d="M-30 0 Q0 -22 26 0 Q0 22 -30 0 Z" fill="{color}" {S2}/>',
             f'<path d="M24 0 L42 -14 L40 14 Z" fill="{color}" {S2}/>',
             f'<circle cx="-16" cy="-3" r="3" fill="{INK}"/>')


def jar(x, y, s=1.0, color="#B5653B", fill_top=None):
    top = f'<ellipse cx="0" cy="-64" rx="15" ry="5" fill="{fill_top}"/>' if fill_top else ""
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M-14 -64 Q-16 -54 -26 -44 Q-36 -20 -20 0 H20 Q36 -20 26 -44 Q16 -54 14 -64 Z" fill="{color}" {S}/>',
             f'<path d="M-18 -66 H18" stroke="{INK}" stroke-width="5" stroke-linecap="round"/>', top)


def stone(x, y, rx=18, ry=12, color=STONE):
    return f'<ellipse cx="{x}" cy="{y}" rx="{rx}" ry="{ry}" fill="{color}" {S2}/>'


def flame(x, y, s=1.0):
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M0 0 Q-26 -10 -18 -40 Q-14 -56 -4 -70 Q0 -50 10 -46 Q14 -66 6 -84 Q36 -64 30 -30 Q30 -4 0 0 Z" fill="{ORANGE}" {S2}/>',
             f'<path d="M2 -6 Q-12 -12 -8 -28 Q-2 -40 4 -46 Q8 -32 14 -30 Q20 -14 2 -6 Z" fill="{YELLOW}"/>')


def wall(x, y, w, h, color=STONE, rows=4):
    parts = [f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="{color}" {S}/>']
    rh = h / rows
    for r in range(1, rows):
        parts.append(f'<line x1="{x}" y1="{y + r * rh:.1f}" x2="{x + w}" y2="{y + r * rh:.1f}" stroke="{INK}" stroke-width="2"/>')
    for r in range(rows):
        off = 0 if r % 2 == 0 else 20
        for bx in range(int(x + 20 + off), int(x + w), 40):
            parts.append(f'<line x1="{bx}" y1="{y + r * rh:.1f}" x2="{bx}" y2="{y + (r + 1) * rh:.1f}" stroke="{INK}" stroke-width="2"/>')
    return "".join(parts)


def zzz(x, y, color=INK):
    return text(x, y, "z", 18, color) + text(x + 14, y - 14, "z", 22, color) + text(x + 32, y - 32, "Z", 28, color)


def lamp(x, y, s=1.0):
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M-22 0 Q-24 -14 0 -14 Q20 -14 30 -8 L22 0 Z" fill="#C98A3E" {S2}/>',
             flame(28, -10, 0.35))


def drawings():
    d = {}

    # --- Turmbau zu Babel -------------------------------------------------
    d["turmbau_vorher"] = svg(SKY,
        ground(240, "#E8D9B5"),
        f'<path d="M150 170 L200 120 L280 120 L330 170 Z" fill="none"/>',
        # Funkgeräte mit verwirrten Sprechblasen
        g("translate(130 150) rotate(-12)", f'<rect x="-26" y="-50" width="52" height="100" rx="10" fill="{GRAY_D}" {S}/>',
          f'<rect x="-16" y="-36" width="32" height="26" rx="4" fill="#BFE3C8" {S2}/>', f'<line x1="14" y1="-50" x2="18" y2="-90" {S}/>',
          "".join(f'<circle cx="{cx}" cy="{cy}" r="4" fill="{INK}"/>' for cx in (-10, 0, 10) for cy in (10, 24))),
        g("translate(350 150) rotate(12)", f'<rect x="-26" y="-50" width="52" height="100" rx="10" fill="{RED}" {S}/>',
          f'<rect x="-16" y="-36" width="32" height="26" rx="4" fill="#BFE3C8" {S2}/>', f'<line x1="-14" y1="-50" x2="-18" y2="-90" {S}/>',
          "".join(f'<circle cx="{cx}" cy="{cy}" r="4" fill="{INK}"/>' for cx in (-10, 0, 10) for cy in (10, 24))),
        f'<path d="M150 40 h120 a14 14 0 0 1 14 14 v34 a14 14 0 0 1 -14 14 h-80 l-24 20 v-20 h-16 a14 14 0 0 1 -14 -14 v-34 a14 14 0 0 1 14 -14 Z" fill="{WHITE}" {S}/>',
        text(210, 82, "Ziegel?!", 26),
        f'<path d="M330 30 h100 a14 14 0 0 1 14 14 v34 a14 14 0 0 1 -14 14 h-16 v20 l-24 -20 h-60 a14 14 0 0 1 -14 -14 v-34 a14 14 0 0 1 14 -14 Z" fill="{WHITE}" {S}/>',
        text(380, 72, "Grmbl?", 26),
        text(240, 280, "? ? ?", 30, GRAY_D))
    d["turmbau_nachher"] = svg(SKY,
        cloud(90, 60, 1.1), cloud(400, 44, 0.9),
        ground(250, "#E8D9B5"),
        f'<path d="M170 250 L190 60 L290 60 L310 250 Z" fill="#D9A066" {S}/>',
        "".join(f'<line x1="{172 + (i * 4)}" y1="{250 - i * 38}" x2="{308 - (i * 4)}" y2="{250 - i * 38}" stroke="{INK}" stroke-width="3"/>' for i in range(1, 5)),
        "".join(f'<rect x="{224}" y="{226 - i * 38}" width="32" height="20" rx="10" fill="{BROWN_D}"/>' for i in range(0, 5)),
        f'<path d="M190 60 L196 34 L284 34 L290 60" fill="none" stroke="{INK}" stroke-width="3" stroke-dasharray="6 6"/>',
        f'<line x1="300" y1="250" x2="330" y2="90" {S2}/><line x1="330" y1="90" x2="300" y2="90" {S2}/>',
        person(90, 262, 0.8, ORANGE, arms="up"), person(390, 262, 0.8, GREEN_D, arms="wide", flip=True),
        f'<path d="M40 120 h70 v40 h-50 l-14 12 v-12 h-6 Z" fill="{WHITE}" {S2}/>', text(75, 148, "Ba-ba?", 18),
        f'<path d="M370 120 h80 v40 h-6 v12 l-14 -12 h-60 Z" fill="{WHITE}" {S2}/>', text(410, 148, "Lu-lu!", 18))

    # --- Esau und das Linsengericht --------------------------------------
    d["linsen_vorher"] = svg(CREAM,
        f'<rect x="0" y="210" width="{W}" height="90" fill="#C9A27A"/>',
        f'<path d="M140 170 Q240 260 340 170 Z" fill="{WHITE}" {S}/>',
        f'<ellipse cx="240" cy="170" rx="100" ry="18" fill="#E7B04A" {S}/>',
        f'<path d="M210 150 q-10 -20 0 -40 M240 146 q-10 -24 0 -48 M270 150 q-10 -20 0 -40" fill="none" stroke="{GRAY}" stroke-width="4" stroke-linecap="round"/>',
        g("translate(360 120) rotate(18)", f'<path d="M-50 -24 H40 L60 0 L40 24 H-50 Z" fill="{YELLOW}" {S}/>', f'<circle cx="40" cy="0" r="6" fill="{CREAM}" {S2}/>', text(-6, 10, "€€€", 28, RED)),
        f'<path d="M338 104 Q300 80 280 150" fill="none" stroke="{INK}" stroke-width="2.5"/>',
        f'<line x1="110" y1="200" x2="80" y2="120" {S}/><ellipse cx="78" cy="112" rx="10" ry="16" fill="{GRAY}" {S2}/>')
    d["linsen_nachher"] = svg("#F6E1C2",
        ground(220, "#D8B98C"),
        person(110, 262, 1.0, "#8D5A2B", skin=SKIN2, hair="#B04A2A", beard="#B04A2A", arms="front"),
        f'<line x1="70" y1="200" x2="40" y2="110" stroke="{BROWN_D}" stroke-width="5"/><path d="M40 110 Q20 140 44 170" fill="none" stroke="{INK}" stroke-width="3"/>',
        person(370, 262, 1.0, "#5C7FA8", arms="front", flip=True, beard="#6B4523"),
        f'<path d="M190 200 Q240 250 290 200 Z" fill="#E9D3B0" {S}/>', f'<ellipse cx="240" cy="200" rx="50" ry="10" fill="#C0392B" {S2}/>',
        "".join(f'<circle cx="{220 + i * 9}" cy="{199 + (i % 2) * 3}" r="2.5" fill="#F0A060"/>' for i in range(5)),
        f'<path d="M222 182 q-6 -14 0 -26 M246 180 q-6 -16 0 -30" fill="none" stroke="{GRAY}" stroke-width="3"/>',
        g("translate(240 100)", f'<path d="M-40 -20 H40 V20 H-40 Z" fill="{CREAM}" {S2}/>', f'<circle cx="-40" cy="0" r="8" fill="{CREAM}" {S2}/><circle cx="40" cy="0" r="8" fill="{CREAM}" {S2}/>', text(0, 8, "Recht", 18, BROWN_D)),
        f'<path d="M150 150 Q190 120 200 110" fill="none" stroke="{INK}" stroke-width="2.5" stroke-dasharray="5 5"/>')

    # --- Jakobs Himmelsleiter ---------------------------------------------
    d["himmelsleiter_vorher"] = svg("#E9E4F2",
        f'<rect x="0" y="200" width="{W}" height="100" fill="#B9A8D6"/>',
        f'<path d="M90 190 Q80 140 140 130 H300 Q350 140 340 190 Q330 214 290 214 H130 Q96 214 90 190 Z" fill="{WHITE}" {S}/>',
        f'<path d="M120 150 Q200 170 310 150" fill="none" stroke="#D8D0EA" stroke-width="4"/>',
        stone(380, 196, 46, 26, GRAY), f'<path d="M360 186 l12 6 M392 182 l8 10" stroke="{INK}" stroke-width="2"/>',
        text(240, 70, "VS", 40, PURPLE), zzz(370, 140, PURPLE))
    d["himmelsleiter_nachher"] = svg(NIGHT,
        stars([(40, 30), (90, 70), (150, 20), (420, 40), (450, 100), (360, 20), (60, 140), (410, 160)]),
        f'<path d="M0 240 Q240 220 480 240 V300 H0 Z" fill="#3C4A6B"/>',
        f'<path d="M210 250 L250 10 M270 250 L310 10" stroke="#F6E7A6" stroke-width="6"/>',
        "".join(f'<line x1="{214 + i * 4.4:.1f}" y1="{226 - i * 26.6:.1f}" x2="{274 + i * 4.4:.1f}" y2="{226 - i * 26.6:.1f}" stroke="#F6E7A6" stroke-width="5"/>' for i in range(9)),
        f'<circle cx="290" cy="0" r="70" fill="#F6E7A6" opacity="0.35"/>',
        person(245, 140, 0.55, WHITE, hair=YELLOW, arms="wide"), person(282, 80, 0.5, WHITE, hair=YELLOW, arms="up"),
        g("translate(110 256)", f'<path d="M-60 -6 Q-40 -30 20 -24 L50 -10 Q40 6 -50 6 Z" fill="{BLUE}" {S}/>', f'<circle cx="62" cy="-14" r="13" fill="{SKIN}" {S}/>'),
        stone(178, 252, 20, 12, GRAY), zzz(150, 210, "#F6E7A6"))

    # --- Lots Frau ----------------------------------------------------------
    d["lots_frau_vorher"] = svg("#EAF2F4",
        f'<rect x="0" y="230" width="{W}" height="70" fill="#B9C8CE"/>',
        g("translate(220 150) rotate(-35)", f'<path d="M-30 -60 Q-30 -80 0 -80 Q30 -80 30 -60 L36 60 Q0 70 -36 60 Z" fill="{WHITE}" {S}/>',
          f'<path d="M-30 -60 Q0 -50 30 -60 L30 -74 Q0 -96 -30 -74 Z" fill="{GRAY}" {S2}/>',
          "".join(f'<circle cx="{cx}" cy="{cy}" r="3" fill="{INK}"/>' for cx, cy in ((-10, -70), (0, -76), (10, -70))),
          text(0, 20, "SALZ", 20, INK)),
        "".join(f'<rect x="{x}" y="{y}" width="5" height="5" fill="{WHITE}" stroke="{GRAY_D}" stroke-width="1"/>' for x, y in
                ((280, 240), (300, 236), (330, 250), (350, 244), (310, 260), (370, 256), (390, 248), (290, 256), (342, 232))),
        f'<path d="M270 252 Q330 230 420 258" fill="none" stroke="{WHITE}" stroke-width="10" stroke-linecap="round"/>')
    d["lots_frau_nachher"] = svg("#F7D7B5",
        f'<rect x="0" y="0" width="{W}" height="300" fill="#F6C99A"/>',
        g("translate(0 0)", *[flame(x, 170, s) for x, s in ((330, 1.0), (380, 1.3), (430, 1.1), (300, 0.8), (460, 0.9))]),
        f'<path d="M290 175 V120 H320 V175 M340 175 V100 H370 V175 M390 175 V130 H430 V175" fill="#8A6A5A" {S2}/>',
        ground(175, "#E5C08E"),
        f'<path d="M140 250 Q138 160 160 128 Q180 118 196 132 Q214 170 206 250 Z" fill="{WHITE}" {S}/>',
        f'<circle cx="176" cy="112" r="20" fill="{WHITE}" {S}/>',
        "".join(f'<circle cx="{x}" cy="{y}" r="1.8" fill="{GRAY}"/>' for x, y in ((160, 160), (180, 180), (170, 210), (190, 230), (176, 106), (166, 140))),
        person(80, 265, 0.9, BROWN, beard=GRAY, arms="left"), person(40, 265, 0.7, PURPLE, arms="down"))

    # --- Josef --------------------------------------------------------------
    d["josef_vorher"] = svg("#F2EEF7",
        f'<line x1="80" y1="40" x2="400" y2="40" stroke="{GRAY_D}" stroke-width="8" stroke-linecap="round"/>',
        f'<path d="M240 40 v16 M210 70 Q240 50 270 70" fill="none" {S}/>',
        f'<path d="M210 70 L150 100 L170 130 L190 120 L186 260 H294 L290 120 L310 130 L330 100 L270 70 Q240 84 210 70 Z" fill="{RED}" {S}/>',
        f'<path d="M188 150 H292 L291 175 H189 Z" fill="{YELLOW}"/><path d="M188 190 H292 L292 215 H188 Z" fill="{GREEN}"/><path d="M187 230 H293 V255 H187 Z" fill="{BLUE}"/>',
        f'<path d="M188 120 H292" stroke="{PURPLE}" stroke-width="12"/>',
        g("translate(340 150) rotate(12)", f'<rect x="0" y="0" width="80" height="44" rx="6" fill="{WHITE}" {S2}/>', text(40, 30, "-50%", 22, RED)),
        f'<line x1="300" y1="110" x2="342" y2="150" stroke="{INK}" stroke-width="2"/>')
    d["josef_nachher"] = svg("#F7E4C0",
        ground(200, "#E2C38F"),
        f'<ellipse cx="180" cy="230" rx="80" ry="26" fill="#5B4636" {S}/><ellipse cx="180" cy="230" rx="62" ry="16" fill="#2E241C"/>',
        g("translate(180 254)", f'<circle cx="0" cy="-30" r="12" fill="{SKIN}" {S2}/><path d="M-8 -50 L-16 -72 M8 -50 L16 -72" stroke="{SKIN}" stroke-width="5" stroke-linecap="round"/>'),
        person(330, 220, 0.85, GREEN_D, beard=BROWN_D, arms="right"),
        person(400, 220, 0.85, ORANGE, beard=BROWN_D, arms="down", flip=True),
        g("translate(360 150)", f'<path d="M-30 -20 L-50 0 L-40 14 L-30 8 L-30 40 H30 L30 8 L40 14 L50 0 L30 -20 Z" fill="{RED}" {S2}/>',
          f'<path d="M-30 16 H30" stroke="{YELLOW}" stroke-width="6"/><path d="M-30 28 H30" stroke="{BLUE}" stroke-width="6"/>'),
        g("translate(70 160)", f'<path d="M-30 30 Q-34 0 -10 -4 Q0 -24 14 -8 Q30 -6 30 30 Z" fill="#D9A066" {S2}/>', f'<path d="M14 -8 Q20 -30 34 -30 Q40 -20 30 -12" fill="#D9A066" {S2}/>',
          f'<line x1="-24" y1="30" x2="-24" y2="50" {S2}/><line x1="24" y1="30" x2="24" y2="50" {S2}/>'))

    # --- Mose im Körbchen ---------------------------------------------------
    d["mose_korb_vorher"] = svg("#E2F1D8",
        f'<rect x="0" y="180" width="{W}" height="120" fill="{GREEN}"/>',
        f'<path d="M60 230 L240 190 L440 230 L260 290 Z" fill="{WHITE}" {S}/>',
        "".join(f'<path d="M{60 + i * 45} {230 - i * 10} L{260 + i * 45} {290 - i * 15}" stroke="{RED}" stroke-width="10" opacity="0.7"/>' for i in range(5)),
        f'<path d="M180 210 Q170 150 250 150 Q330 150 320 210 Q250 236 180 210 Z" fill="#D9A066" {S}/>',
        f'<path d="M200 160 Q250 100 300 160" fill="none" stroke="#B5803F" stroke-width="10"/>',
        "".join(f'<path d="M{188 + i * 22} 166 v42" stroke="#B5803F" stroke-width="3"/>' for i in range(6)),
        f'<circle cx="370" cy="200" r="16" fill="{RED}" {S2}/><path d="M370 184 q4 -10 10 -12" stroke="{GREEN_D}" stroke-width="3" fill="none"/>',
        f'<path d="M110 200 Q100 170 130 170 L140 210 Z" fill="{YELLOW}" {S2}/>',
        sun(420, 60, 24))
    d["mose_korb_nachher"] = svg(SKY,
        f'<rect x="0" y="0" width="{W}" height="150" fill="{SKY}"/>',
        f'<path d="M0 120 Q240 150 480 120 V180 H0 Z" fill="{GREEN}" {S2}/>',
        waves(170),
        "".join(f'<path d="M{x} 300 Q{x - 4} 200 {x + 6} {150 + (x * 7) % 40}" fill="none" stroke="{GREEN_D}" stroke-width="5"/>' +
                f'<ellipse cx="{x + 6}" cy="{150 + (x * 7) % 40}" rx="5" ry="14" fill="{BROWN}" {S2}/>' for x in (30, 52, 74, 400, 424, 448)),
        f'<path d="M170 210 Q170 180 240 180 Q310 180 310 210 Q240 236 170 210 Z" fill="#D9A066" {S}/>',
        "".join(f'<path d="M{182 + i * 22} 188 v30" stroke="#B5803F" stroke-width="3"/>' for i in range(6)),
        f'<circle cx="240" cy="182" r="14" fill="{SKIN}" {S2}/><path d="M220 196 Q240 186 260 196" fill="{WHITE}" {S2}/>',
        person(120, 140, 0.55, YELLOW, head_cover=WHITE, arms="right"),
        person(370, 145, 0.5, PURPLE, arms="pray", flip=True))

    # --- Dornbusch ----------------------------------------------------------
    d["dornbusch_vorher"] = svg("#2E2A3F",
        stars([(40, 40), (120, 20), (380, 30), (450, 70)]),
        ground(220, "#4C4256"),
        f'<path d="M180 230 L300 230 L280 250 L200 250 Z" fill="{GRAY_D}" {S}/>',
        "".join(f'<line x1="{200 + i * 16}" y1="226" x2="{204 + i * 16}" y2="250" stroke="{INK}" stroke-width="3"/>' for i in range(6)),
        flame(240, 222, 1.1),
        f'<path d="M60 260 Q60 240 80 238 L130 236 Q140 246 132 260 Z" fill="{BROWN}" {S}/>',
        f'<path d="M78 238 Q96 226 110 238 M84 246 h40" fill="none" stroke="{INK}" stroke-width="2.5"/>',
        f'<path d="M340 262 Q340 242 360 240 L410 238 Q420 248 412 262 Z" fill="{BROWN}" {S}/>',
        f'<path d="M358 240 Q376 228 390 240 M364 248 h40" fill="none" stroke="{INK}" stroke-width="2.5"/>',
        text(240, 70, "Barfuß-Grillen", 26, YELLOW, family="Arial, sans-serif"))
    d["dornbusch_nachher"] = svg("#F4D9A8",
        f'<path d="M0 170 L120 70 L220 150 L320 60 L480 170 V300 H0 Z" fill="#C9A57A" {S2}/>',
        ground(220, "#E3C28C"),
        bush(300, 230, 1.2, GREEN_D),
        flame(270, 190, 1.0), flame(310, 180, 1.3), flame(345, 195, 0.9),
        f'<circle cx="310" cy="160" r="90" fill="{YELLOW}" opacity="0.2"/>',
        g("translate(130 262)", f'<path d="M-30 0 Q-34 -40 -10 -50 L16 -40 Q30 -20 26 0 Z" fill="{BLUE}" {S}/>', f'<circle cx="18" cy="-58" r="13" fill="{SKIN}" {S}/>',
          f'<path d="M6 -60 Q4 -42 18 -40 Q30 -44 28 -58" fill="{GRAY}" {S2}/>', f'<line x1="40" y1="0" x2="58" y2="-110" stroke="{BROWN_D}" stroke-width="5"/>'),
        f'<path d="M60 268 Q60 256 74 256 L100 254 Q106 262 100 268 Z" fill="{BROWN}" {S2}/>')

    # --- Schilfmeer ---------------------------------------------------------
    d["schilfmeer_vorher"] = svg("#DCEAF5",
        "".join(f'<line x1="{x}" y1="{y}" x2="{x - 6}" y2="{y + 18}" stroke="{WATER}" stroke-width="3" stroke-linecap="round"/>' for x, y in
                ((40, 20), (90, 60), (140, 30), (200, 80), (330, 40), (380, 90), (430, 30), (460, 120), (60, 130), (30, 200))),
        f'<path d="M200 100 Q300 30 400 100 Z" fill="{RED}" {S}/><path d="M300 66 V200 q0 16 -16 16 q-14 0 -14 -14" fill="none" {S}/>',
        f'<path d="M100 270 V170 H150 V250 H180 V270 Z" fill="{YELLOW}" {S}/>',
        f'<path d="M190 270 V180 H236 V252 H262 V270 Z" fill="{YELLOW}" {S}/>',
        f'<ellipse cx="240" cy="284" rx="230" ry="12" fill="{WATER_L}"/>')
    d["schilfmeer_nachher"] = svg(SKY,
        f'<path d="M0 60 Q40 40 80 70 Q110 120 150 300 H0 Z" fill="{WATER}" {S}/>',
        f'<path d="M480 60 Q440 40 400 70 Q370 120 330 300 H480 Z" fill="{WATER}" {S}/>',
        f'<path d="M30 90 q20 -10 40 0 M20 150 q20 -10 40 0 M40 210 q20 -10 40 0" fill="none" stroke="{WATER_L}" stroke-width="4"/>',
        f'<path d="M410 90 q20 -10 40 0 M420 150 q20 -10 40 0 M400 210 q20 -10 40 0" fill="none" stroke="{WATER_L}" stroke-width="4"/>',
        f'<path d="M150 300 Q240 280 330 300 Z" fill="#E3C28C"/><path d="M120 300 L170 150 H310 L360 300 Z" fill="#E3C28C" {S2}/>',
        person(220, 250, 0.6, BLUE, beard=GRAY, arms="up"), person(260, 270, 0.55, ORANGE), person(190, 290, 0.6, GREEN_D),
        person(290, 292, 0.6, PURPLE), person(240, 205, 0.45, RED), person(270, 200, 0.42, YELLOW))

    # --- Bileams Eselin -----------------------------------------------------
    d["bileam_vorher"] = svg("#E8F4E4",
        f'<path d="M60 250 Q240 200 420 250 V300 H60 Z" fill="{GRAY_D}"/>',
        f'<line x1="240" y1="300" x2="240" y2="230" stroke="{WHITE}" stroke-width="6" stroke-dasharray="16 12"/>',
        g("translate(240 140)", f'<rect x="-110" y="-60" width="220" height="130" rx="18" fill="{INK}"/>', f'<rect x="-98" y="-48" width="196" height="106" rx="10" fill="#9ED6A8"/>',
          f'<path d="M-40 40 L0 -30 L40 40 L0 20 Z" fill="{BLUE}" {S2}/>', f'<path d="M-98 10 Q0 -10 98 30" stroke="{WHITE}" stroke-width="10" fill="none"/>'),
        f'<path d="M290 20 h160 a12 12 0 0 1 12 12 v36 a12 12 0 0 1 -12 12 h-110 l-30 22 l6 -22 h-26 a12 12 0 0 1 -12 -12 v-36 a12 12 0 0 1 12 -12 Z" fill="{WHITE}" {S}/>',
        text(370, 46, "Bitte", 20, INK), text(370, 70, "wenden!", 20, RED))
    d["bileam_nachher"] = svg("#F4E2C4",
        f'<path d="M0 220 Q120 150 240 200 Q360 150 480 220 V300 H0 Z" fill="#C9B07E"/>',
        wall(0, 140, 60, 120, STONE, 5), wall(420, 140, 60, 120, STONE, 5),
        g("translate(170 250)", f'<path d="M-60 -20 Q-60 -60 0 -60 Q40 -60 50 -40 L76 -70 Q90 -74 92 -60 L70 -20 Q60 -10 50 -20 L50 0 M-50 0 V-20" fill="{GRAY}" {S}/>',
          f'<line x1="-46" y1="-10" x2="-46" y2="20" {S}/><line x1="-26" y1="-10" x2="-26" y2="20" {S}/><line x1="24" y1="-14" x2="24" y2="20" {S}/><line x1="44" y1="-14" x2="44" y2="20" {S}/>',
          f'<path d="M80 -70 L86 -94 L94 -70" fill="{GRAY}" {S2}/><circle cx="82" cy="-60" r="3" fill="{INK}"/>',
          f'<path d="M96 -66 h40 a8 8 0 0 1 8 8 v12 a8 8 0 0 1 -8 8 h-30 l-8 8 v-8 a8 8 0 0 1 -2 -8 Z" fill="{WHITE}" {S2}/>', text(120, -50, "Warum?", 12)),
        person(150, 196, 0.7, "#8D5A2B", beard=GRAY, arms="up"),
        person(370, 250, 1.1, WHITE, hair=YELLOW, arms="left", flip=False),
        f'<path d="M330 172 L270 150" stroke="{GRAY_D}" stroke-width="7" stroke-linecap="round"/><path d="M276 140 L262 160" stroke="{YELLOW}" stroke-width="6"/>',
        f'<path d="M354 150 Q320 120 340 100 Q360 130 368 140 Z M386 150 Q420 120 400 100 Q380 130 372 140 Z" fill="{WHITE}" {S2}/>')

    # --- Jericho ------------------------------------------------------------
    d["jericho_vorher"] = svg("#E9F1E4",
        f'<rect x="30" y="60" width="420" height="200" rx="100" fill="#D96B4B" {S}/>',
        f'<rect x="80" y="100" width="320" height="120" rx="60" fill="{GREEN}" {S}/>',
        f'<rect x="55" y="80" width="370" height="160" rx="80" fill="none" stroke="{WHITE}" stroke-width="3" stroke-dasharray="10 8"/>',
        g("translate(240 160)", f'<rect x="-60" y="-34" width="120" height="68" rx="10" fill="{INK}"/>', text(0, 6, "RUNDE", 16, YELLOW, family="Arial, sans-serif"), text(0, 30, "7 / 7", 22, WHITE, family="Arial, sans-serif")),
        g("translate(420 240)", f'<circle cx="0" cy="0" r="22" fill="{YELLOW}" {S2}/>', f'<path d="M0 -12 V0 L10 6" stroke="{INK}" stroke-width="3" fill="none"/>'))
    d["jericho_nachher"] = svg("#F6E0B8",
        ground(240, "#D8B98C"),
        f'<path d="M150 240 V120 L190 110 L210 150 L240 100 L270 140 L300 106 L330 120 V240 Z" fill="{STONE}" {S}/>',
        f'<path d="M190 110 l-14 -20 M240 100 l6 -24 M300 106 l14 -20" stroke="{INK}" stroke-width="3"/>',
        stone(200, 228, 16, 10), stone(260, 232, 20, 10), stone(320, 226, 14, 8),
        f'<path d="M210 160 L230 190 L220 210 M270 150 L280 180" fill="none" stroke="{INK}" stroke-width="3"/>',
        person(70, 270, 0.75, WHITE, head_cover=WHITE, arms="right"), f'<path d="M100 196 Q130 180 150 150 L160 156 Q140 190 104 206 Z" fill="#E8C070" {S2}/>',
        person(420, 270, 0.75, WHITE, head_cover=WHITE, arms="left", flip=True), f'<path d="M386 196 Q356 180 336 150 L326 156 Q346 190 382 206 Z" fill="#E8C070" {S2}/>',
        f'<path d="M156 130 l-14 -8 M152 146 l-18 2 M330 130 l14 -8 M334 146 l18 2" stroke="{INK}" stroke-width="3" stroke-linecap="round"/>',
        f'<rect x="306" y="190" width="18" height="14" fill="{RED}" {S2}/>')

    # --- Ehud ---------------------------------------------------------------
    d["ehud_vorher"] = svg("#EFE7DA",
        f'<rect x="150" y="30" width="180" height="250" rx="6" fill="#B07A45" {S}/>',
        f'<rect x="168" y="50" width="144" height="210" rx="4" fill="#C58C55" {S2}/>',
        f'<path d="M240 82 C230 66 206 74 214 96 L240 118 L266 96 C274 74 250 66 240 82 Z" fill="{INK}"/>',
        f'<circle cx="300" cy="170" r="9" fill="{YELLOW}" {S2}/>',
        g("translate(240 210)", f'<rect x="-60" y="-18" width="120" height="36" rx="6" fill="{RED}" {S2}/>', text(0, 8, "BESETZT", 18, WHITE, family="Arial, sans-serif")),
        person(70, 280, 0.8, GREEN_D, arms="front"), person(410, 280, 0.8, ORANGE, arms="front", flip=True),
        text(70, 140, "…", 30), text(410, 140, "…", 30))
    d["ehud_nachher"] = svg("#EADCF0",
        f'<rect x="0" y="0" width="{W}" height="300" fill="#E4D2EE"/>',
        f'<rect x="300" y="40" width="120" height="100" fill="{SKY}" {S}/><line x1="360" y1="40" x2="360" y2="140" {S2}/>',
        f'<rect x="0" y="240" width="{W}" height="60" fill="#B49AC4"/>',
        g("translate(130 240)", f'<path d="M-50 0 V-110 Q0 -140 50 -110 V0 Z" fill="{YELLOW}" {S}/>', f'<path d="M-64 0 V-50 H64 V0" fill="#D9A066" {S}/>',
          f'<path d="M-40 -110 l10 -20 l10 14 l10 -22 l10 22 l10 -14 l10 20" fill="{ORANGE}" {S2}/>'),
        person(320, 270, 0.95, BROWN, beard=BROWN_D, arms="left"),
        f'<path d="M276 186 L248 174" stroke="{GRAY_D}" stroke-width="6" stroke-linecap="round"/><path d="M250 166 L246 184" stroke="{BROWN_D}" stroke-width="5"/>',
        g("translate(278 200)", f'<path d="M-12 0 q-10 -4 -14 4 q4 8 14 4" fill="{SKIN}" {S2}/>'),
        text(250, 150, "L", 28, RED), f'<path d="M360 140 L400 100" stroke="{INK}" stroke-width="3" stroke-dasharray="6 6"/>')

    # --- Gideon -------------------------------------------------------------
    d["gideon_vorher"] = svg("#E8F1F7",
        f'<rect x="0" y="230" width="{W}" height="70" fill="#C9D9E3"/>',
        f'<path d="M200 240 Q200 210 240 210 H320 Q360 210 360 240 Z" fill="{BLUE}" {S}/><ellipse cx="280" cy="216" rx="60" ry="9" fill="{WATER_L}" {S2}/>',
        g("translate(150 200)", f'<path d="M-80 30 Q-90 -20 -40 -30 L30 -30 Q50 -30 60 -10" fill="#D9A066" {S}/>',
          f'<path d="M30 -30 Q60 -40 90 0 Q96 16 80 20 Q60 20 50 10 L60 -10" fill="#D9A066" {S}/>',
          f'<path d="M36 -38 Q30 -70 50 -60 L54 -36 Z" fill="#B5803F" {S2}/>', f'<circle cx="66" cy="-14" r="3.5" fill="{INK}"/>',
          f'<path d="M86 14 q10 10 26 6" fill="#E8738A" {S2}/>',
          f'<line x1="-70" y1="30" x2="-70" y2="40" {S}/><line x1="-30" y1="30" x2="-30" y2="40" {S}/><path d="M-84 -10 Q-110 -30 -100 -50" fill="none" {S}/>'),
        text(340, 110, "schlabber", 26, BLUE, family="Arial, sans-serif", rotate=-8))
    d["gideon_nachher"] = svg(NIGHT,
        stars([(30, 30), (80, 90), (200, 20), (300, 60), (440, 30), (460, 110)]), moon(400, 70, 20),
        f'<path d="M0 240 Q240 200 480 240 V300 H0 Z" fill="#2F3C5C"/>',
        *[g(f"translate({x} 250)",
            person(0, 0, 0.75, c, arms="up", eyes=False),
            flame(-24, -86, 0.45),
            f'<path d="M14 -80 Q40 -110 30 -130 L38 -134 Q50 -100 20 -76 Z" fill="#E8C070" {S2}/>') for x, c in ((110, BROWN), (240, GREEN_D), (370, PURPLE))],
        "".join(f'<path d="M{x} 270 l-12 10 l8 6 l10 -4 l12 6 l4 -12 Z" fill="#B5653B" {S2}/>' for x in (70, 200, 330, 430)))

    # --- Simson -------------------------------------------------------------
    d["simson_vorher"] = svg(WHITE,
        g("translate(110 150)", f'<rect x="-22" y="-110" width="44" height="220" rx="22" fill="{WHITE}" {S}/>',
          *[f'<path d="M-22 {-90 + i * 40} L22 {-60 + i * 40}" stroke="{RED}" stroke-width="12"/>' for i in range(4)],
          *[f'<path d="M-22 {-70 + i * 40} L22 {-40 + i * 40}" stroke="{BLUE}" stroke-width="8"/>' for i in range(4)],
          f'<rect x="-26" y="-120" width="52" height="16" rx="6" fill="{GRAY}" {S2}/><rect x="-26" y="104" width="52" height="16" rx="6" fill="{GRAY}" {S2}/>'),
        g("translate(300 150) rotate(-30)", f'<circle cx="-30" cy="60" r="20" fill="none" stroke="{RED}" stroke-width="8"/><circle cx="30" cy="60" r="20" fill="none" stroke="{RED}" stroke-width="8"/>',
          f'<path d="M-18 44 L20 -90 L6 -90 L0 30 Z M18 44 L-20 -90 L-6 -90 L0 30 Z" fill="{GRAY}" {S2}/>'),
        g("translate(420 150)", f'<rect x="-14" y="-100" width="28" height="200" rx="4" fill="{BROWN_D}" {S}/>',
          "".join(f'<line x1="14" y1="{-90 + i * 10}" x2="30" y2="{-90 + i * 10}" stroke="{INK}" stroke-width="3"/>' for i in range(19))),
        "".join(f'<path d="M{x} 270 q10 -14 20 0" fill="none" stroke="{BROWN_D}" stroke-width="4"/>' for x in (200, 240, 280, 330)))
    d["simson_nachher"] = svg("#EFDCC2",
        f'<path d="M20 60 H460 L440 30 H40 Z" fill="{STONE}" {S}/>',
        f'<rect x="130" y="60" width="44" height="200" fill="#D8CDB8" {S}/><rect x="306" y="60" width="44" height="200" fill="#D8CDB8" {S}/>',
        f'<path d="M174 120 l-20 30 l14 20 M306 140 l20 26" fill="none" stroke="{INK}" stroke-width="3"/>',
        ground(260, "#CDB28A"),
        g("translate(240 262)", f'<path d="M-66 -150 L-24 -110 M66 -150 L24 -110" stroke="{INK}" stroke-width="12" stroke-linecap="round"/>',
          f'<path d="M-66 -150 L-24 -110 M66 -150 L24 -110" stroke="{SKIN2}" stroke-width="8" stroke-linecap="round"/>',
          f'<path d="M-24 -112 Q0 -118 24 -112 L30 0 Q0 6 -30 0 Z" fill="#8D5A2B" {S}/>', f'<circle cx="0" cy="-130" r="17" fill="{SKIN2}" {S}/>',
          f'<path d="M-15 -134 Q0 -142 15 -134" stroke="{INK}" stroke-width="3" fill="none"/>', f'<path d="M-10 -126 h20" stroke="{INK}" stroke-width="5"/>'),
        stone(80, 120, 14, 10), stone(400, 110, 12, 8), stone(420, 150, 10, 7),
        f'<path d="M60 90 l-10 -10 M410 90 l10 -12" stroke="{INK}" stroke-width="3"/>')

    # --- Ruth und der Schuh -------------------------------------------------
    d["ruth_vorher"] = svg("#F4EEE6",
        f'<rect x="40" y="70" width="400" height="12" fill="{BROWN}" {S2}/><rect x="40" y="170" width="400" height="12" fill="{BROWN}" {S2}/><rect x="40" y="270" width="400" height="12" fill="{BROWN}" {S2}/>',
        *[g(f"translate({x} {y})", f'<path d="M-36 0 V-36 Q-36 -44 -26 -44 H-6 Q4 -24 26 -18 Q40 -14 40 0 Z" fill="{c}" {S2}/>', f'<path d="M-36 -8 H40" stroke="{INK}" stroke-width="2"/>')
          for x, y, c in ((100, 70, RED), (220, 70, BLUE), (350, 70, GREEN), (110, 170, ORANGE), (240, 170, PURPLE), (360, 170, BROWN_D), (120, 270, YELLOW), (250, 270, GRAY_D))],
        g("translate(380 250) rotate(-10)", f'<rect x="-40" y="-20" width="80" height="34" rx="6" fill="{WHITE}" {S2}/>', text(0, 6, "SALE", 18, RED, family="Arial, sans-serif")))
    d["ruth_nachher"] = svg("#F3E1BE",
        f'<path d="M140 220 V80 Q240 0 340 80 V220 Z" fill="{STONE}" {S}/><path d="M190 220 V120 Q240 80 290 120 V220 Z" fill="#7A6450" {S2}/>',
        ground(220, "#D8B98C"),
        person(140, 280, 0.95, GREEN_D, beard=BROWN_D, arms="right"),
        person(340, 280, 0.95, BLUE, beard=GRAY, arms="left", flip=True),
        g("translate(240 196) rotate(-8)", f'<path d="M-30 6 Q-34 -10 -20 -12 L18 -12 Q34 -10 30 6 Z" fill="{BROWN}" {S2}/>', f'<path d="M-14 -12 L0 -24 L12 -12" fill="none" stroke="{INK}" stroke-width="3"/>'),
        "".join(person(x, 150, 0.4, c, beard=GRAY, eyes=False) for x, c in ((30, GRAY_D), (60, BROWN), (420, PURPLE), (450, GRAY_D))),
        person(430, 286, 0.6, RED, head_cover=PURPLE, arms="pray", flip=True))

    # --- Samuel -------------------------------------------------------------
    d["samuel_vorher"] = svg(NIGHT,
        stars([(40, 40), (100, 90), (420, 50), (380, 120), (60, 200)]), moon(90, 60, 22),
        g("translate(240 160)", f'<path d="M-62 60 L-72 76 M62 60 L72 76" {S}/>', f'<circle cx="0" cy="0" r="72" fill="{RED}" {S}/>', f'<circle cx="0" cy="0" r="58" fill="{CREAM}" {S2}/>',
          f'<path d="M0 0 V-40 M0 0 L28 14" stroke="{INK}" stroke-width="5" stroke-linecap="round"/>',
          f'<circle cx="-50" cy="-66" r="20" fill="{YELLOW}" {S}/><circle cx="50" cy="-66" r="20" fill="{YELLOW}" {S}/>',
          f'<path d="M-82 -80 l-14 -10 M-88 -60 l-18 0 M82 -80 l14 -10 M88 -60 l18 0" stroke="{YELLOW}" stroke-width="4" stroke-linecap="round"/>'),
        text(240, 284, "RRRRING!", 28, YELLOW, family="Arial, sans-serif"))
    d["samuel_nachher"] = svg("#2B2A45",
        f'<rect x="0" y="0" width="{W}" height="300" fill="#352F52"/>',
        f'<path d="M300 40 V250 H440 V40 Q370 0 300 40 Z" fill="#4A4370" {S2}/>',
        g("translate(370 150)", f'<rect x="-30" y="-20" width="60" height="40" fill="{YELLOW}" {S}/>', f'<path d="M-36 -20 H36 M-36 20 H36" stroke="{INK}" stroke-width="4"/>',
          f'<path d="M-30 -20 L-50 -40 M30 -20 L50 -40" stroke="{YELLOW}" stroke-width="5"/>'),
        lamp(380, 230, 1.3), f'<circle cx="408" cy="216" r="40" fill="{YELLOW}" opacity="0.18"/>',
        f'<rect x="0" y="250" width="{W}" height="50" fill="#272340"/>',
        g("translate(150 252)", f'<path d="M-90 -4 Q-60 -36 20 -26 L60 -10 Q50 6 -80 6 Z" fill="{CREAM}" {S}/>', f'<circle cx="72" cy="-28" r="15" fill="{SKIN}" {S}/>',
          f'<path d="M60 -32 Q64 -46 80 -42" fill="{BROWN_D}" stroke="{INK}" stroke-width="2.5"/>'),
        f'<path d="M200 140 h110 a10 10 0 0 1 10 10 v30 a10 10 0 0 1 -10 10 h-70 l-20 18 v-18 h-20 a10 10 0 0 1 -10 -10 v-30 a10 10 0 0 1 10 -10 Z" fill="{WHITE}" {S2}/>',
        text(255, 172, "Samuel!", 20, PURPLE))

    # --- David und Goliath --------------------------------------------------
    d["goliath_vorher"] = svg("#EAF3E6",
        f'<rect x="0" y="0" width="{W}" height="300" fill="{GREEN}"/>',
        f'<circle cx="240" cy="160" r="90" fill="none" stroke="{WHITE}" stroke-width="4" stroke-dasharray="10 8"/>',
        *[f'<circle cx="{x}" cy="{y}" r="16" fill="{c}" {S2}/><circle cx="{x - 5}" cy="{y - 5}" r="4" fill="{WHITE}" opacity="0.7"/>' for x, y, c in
          ((200, 140, BLUE), (270, 180, RED), (240, 120, YELLOW), (290, 130, PURPLE), (220, 190, ORANGE))],
        g("translate(400 230)", f'<path d="M-40 -30 Q-44 30 0 34 Q44 30 40 -30 Q20 -40 0 -36 Q-20 -40 -40 -30 Z" fill="{BROWN}" {S}/>',
          f'<path d="M-30 -34 Q0 -20 30 -34" fill="none" stroke="{YELLOW}" stroke-width="4"/>'),
        g("translate(90 240)", f'<path d="M-10 0 Q-30 -40 -10 -50" fill="none" stroke="{SKIN}" stroke-width="14" stroke-linecap="round"/>', f'<circle cx="-8" cy="-54" r="10" fill="{SKIN}" {S2}/>'))
    d["goliath_nachher"] = svg("#DCEBF4",
        f'<path d="M0 200 Q120 170 240 200 Q360 170 480 200 V300 H0 Z" fill="#B9C88E" {S2}/>',
        g("translate(360 240)", f'<path d="M-30 -150 Q0 -160 30 -150 L46 0 Q0 8 -46 0 Z" fill="{GRAY_D}" {S}/>',
          f'<circle cx="0" cy="-176" r="26" fill="{SKIN2}" {S}/>', f'<path d="M-28 -184 Q0 -220 28 -184 Z" fill="{GRAY}" {S}/>',
          f'<path d="M-30 -150 L-60 -90 M30 -150 L60 -90" stroke="{INK}" stroke-width="14" stroke-linecap="round"/><path d="M-30 -150 L-60 -90 M30 -150 L60 -90" stroke="{GRAY_D}" stroke-width="10" stroke-linecap="round"/>',
          f'<line x1="70" y1="-200" x2="56" y2="0" stroke="{BROWN_D}" stroke-width="7"/><path d="M64 -214 L76 -196 L64 -190 Z" fill="{GRAY}" {S2}/>',
          f'<circle cx="0" cy="-186" r="5" fill="{RED}"/>'),
        person(110, 262, 0.75, "#B5803F", arms="up"),
        f'<path d="M86 172 Q60 120 92 110" fill="none" stroke="{BROWN_D}" stroke-width="3"/><path d="M134 172 Q170 140 330 70" fill="none" stroke="{INK}" stroke-width="2.5" stroke-dasharray="6 6"/>',
        f'<circle cx="340" cy="66" r="6" fill="{STONE}" {S2}/>',
        *[stone(x, 276, 7, 5) for x in (170, 186, 202, 218)])

    # --- Absalom ------------------------------------------------------------
    d["absalom_vorher"] = svg("#F6EEF3",
        g("translate(240 150) rotate(-30)", f'<rect x="-30" y="20" width="60" height="140" rx="20" fill="{PURPLE}" {S}/>',
          f'<ellipse cx="0" cy="-30" rx="80" ry="90" fill="{PURPLE}" {S}/>', f'<ellipse cx="0" cy="-30" rx="62" ry="72" fill="#E9DDF2" {S2}/>',
          "".join(f'<circle cx="{x}" cy="{y}" r="3" fill="{INK}"/>' for x in range(-40, 50, 16) for y in range(-80, 30, 16) if (x * x) / 3600 + ((y + 30) ** 2) / 4900 < 1)),
        f'<path d="M190 70 Q260 40 300 110 Q330 160 380 140 M200 90 Q250 80 280 140 Q320 200 380 170 M210 110 Q260 120 270 170" fill="none" stroke="{BROWN_D}" stroke-width="4" stroke-linecap="round"/>',
        text(100, 260, "Autsch!", 30, RED, family="Arial, sans-serif", rotate=-8))
    d["absalom_nachher"] = svg("#DDEFD9",
        ground(240, "#A9C98A"),
        f'<path d="M80 240 Q100 160 90 110 L120 110 Q120 170 140 240 Z" fill="{BROWN}" {S}/>',
        f'<path d="M110 120 Q200 90 330 120" fill="none" stroke="{BROWN}" stroke-width="16" stroke-linecap="round"/><path d="M110 120 Q200 90 330 120" fill="none" stroke="{INK}" stroke-width="3"/>',
        f'<path d="M10 120 Q0 30 90 30 Q140 0 200 30 Q290 20 340 70 Q380 110 330 130 Q240 120 200 110 Q120 130 40 140 Q10 140 10 120 Z" fill="{GREEN_D}" {S}/>',
        f'<path d="M240 106 Q236 120 244 130 M250 106 Q256 124 248 132" stroke="#B04A2A" stroke-width="5" fill="none"/>',
        g("translate(246 214)", f'<path d="M-16 -80 Q0 -86 16 -80 L22 -10 Q0 -4 -22 -10 Z" fill="{RED}" {S}/>', f'<circle cx="0" cy="-94" r="14" fill="{SKIN}" {S}/>',
          f'<path d="M-14 -100 Q-4 -126 6 -104 Q14 -118 14 -96" fill="#B04A2A" stroke="{INK}" stroke-width="2.5"/>', f'<path d="M-16 -10 L-24 20 M16 -10 L24 20" {S}/>',
          f'<path d="M-14 -76 L-34 -50 M14 -76 L34 -50" {S}/>'),
        g("translate(400 250)", f'<path d="M-50 -20 Q-50 -50 0 -50 Q30 -50 40 -34 L60 -56 Q70 -60 72 -48 L56 -16 L40 -20 L40 0 M-40 0 V-20" fill="{GRAY}" {S}/>',
          f'<line x1="-36" y1="-10" x2="-50" y2="16" {S}/><line x1="-20" y1="-10" x2="-12" y2="16" {S}/><line x1="24" y1="-14" x2="14" y2="16" {S}/><line x1="38" y1="-14" x2="52" y2="16" {S}/>',
          f'<path d="M-70 -30 l-20 0 M-70 -16 l-26 0" stroke="{INK}" stroke-width="3"/>'))

    # --- Salomos Urteil -----------------------------------------------------
    d["salomo_vorher"] = svg("#FDF0F3",
        f'<ellipse cx="240" cy="240" rx="170" ry="26" fill="{WHITE}" {S}/>',
        f'<path d="M110 230 V150 Q110 130 130 130 H226 V230 Z" fill="#F7B6C8" {S}/><path d="M254 230 V130 H350 Q370 130 370 150 V230 Z" fill="#F7B6C8" {S}/>',
        f'<path d="M110 170 H226 M254 170 H370" stroke="{WHITE}" stroke-width="10"/>',
        f'<path d="M110 150 H226 M254 150 H370" stroke="#8B5A3C" stroke-width="10"/>',
        f'<circle cx="160" cy="118" r="12" fill="{RED}" {S2}/><circle cx="310" cy="118" r="12" fill="{RED}" {S2}/>',
        g("translate(240 60) rotate(90)", f'<path d="M-8 -60 H8 V40 Q0 54 -8 40 Z" fill="{GRAY}" {S2}/>', f'<rect x="-12" y="-100" width="24" height="44" rx="6" fill="{BROWN_D}" {S2}/>'),
        text(240, 290, "½ + ½", 24, RED))
    d["salomo_nachher"] = svg("#F2E6D0",
        f'<rect x="0" y="250" width="{W}" height="50" fill="#C9A27A"/>',
        g("translate(240 250)", f'<path d="M-60 0 V-130 Q0 -170 60 -130 V0 Z" fill="{YELLOW}" {S}/>', f'<rect x="-76" y="-60" width="152" height="60" fill="#D9A066" {S}/>'),
        person(240, 200, 0.85, PURPLE, beard=BROWN_D, arms="front", head_cover=None),
        f'<path d="M222 104 l6 -16 l6 12 l6 -16 l6 16 l6 -12 l6 16 Z" fill="{ORANGE}" {S2}/>',
        person(100, 280, 0.9, RED, head_cover=RED, arms="wide"), person(380, 280, 0.9, GREEN_D, head_cover=GREEN_D, arms="front", flip=True),
        g("translate(410 206)", f'<ellipse cx="0" cy="0" rx="22" ry="12" fill="{WHITE}" {S2}/>', f'<circle cx="-18" cy="-4" r="9" fill="{SKIN}" {S2}/>'),
        person(40, 280, 0.75, GRAY_D, arms="right"), g("translate(70 196) rotate(-60)", f'<path d="M-4 -40 H4 V20 Q0 28 -4 20 Z" fill="{GRAY}" {S2}/>'))

    # --- Elia und die Raben -------------------------------------------------
    d["elia_raben_vorher"] = svg("#E9F2FA",
        cloud(80, 60), cloud(400, 80, 0.8),
        g("translate(240 140)", f'<rect x="-40" y="-10" width="80" height="50" rx="6" fill="{RED}" {S}/>', text(0, 24, "EXPRESS", 13, WHITE, family="Arial, sans-serif"),
          f'<line x1="-60" y1="-40" x2="60" y2="-40" {S}/><line x1="-30" y1="-40" x2="-20" y2="-10" stroke="{INK}" stroke-width="3"/><line x1="30" y1="-40" x2="20" y2="-10" stroke="{INK}" stroke-width="3"/>',
          *[f'<ellipse cx="{x}" cy="-44" rx="26" ry="5" fill="{GRAY}" {S2}/>' for x in (-60, 60)],
          f'<rect x="-14" y="-52" width="28" height="14" rx="4" fill="{GRAY_D}" {S2}/>'),
        f'<path d="M120 230 h240 v30 h-240 Z" fill="{SAND}" {S2}/>',
        g("translate(390 250)", f'<rect x="-30" y="-50" width="60" height="50" fill="{CREAM}" {S2}/>', f'<path d="M-36 -50 L0 -76 L36 -50" fill="{RED}" {S2}/>'),
        text(160, 252, "Lieferung!", 18, INK, family="Arial, sans-serif"))
    d["elia_raben_nachher"] = svg("#F1E8D2",
        f'<path d="M0 150 Q100 120 200 160 L260 300 H0 Z" fill="#B9A27A" {S2}/>',
        f'<path d="M480 130 Q380 110 300 170 L260 300 H480 Z" fill="#A8916B" {S2}/>',
        f'<path d="M200 300 Q230 220 270 170 Q290 150 300 170 Q270 220 280 300 Z" fill="{WATER_L}" {S2}/>',
        person(120, 250, 0.9, "#8D5A2B", beard=GRAY, arms="up"),
        *[g(f"translate({x} {y}) scale({s})", f'<path d="M-30 0 Q-10 -30 0 -6 Q10 -30 30 0 Q10 -10 0 4 Q-10 -10 -30 0 Z" fill="{INK}"/>', f'<circle cx="0" cy="2" r="7" fill="{INK}"/>',
            f'<path d="M6 2 L14 6 L6 8 Z" fill="{ORANGE}"/>') for x, y, s in ((200, 70, 1.3), (300, 110, 1.0))],
        f'<ellipse cx="210" cy="92" rx="14" ry="8" fill="#D9A066" {S2}/>', f'<rect x="298" y="122" width="18" height="10" rx="4" fill="{RED}" {S2}/>',
        bush(400, 160, 0.6, GREEN_D))

    # --- Elia auf dem Karmel ------------------------------------------------
    d["karmel_vorher"] = svg("#2F2A40",
        ground(230, "#4A4256"),
        f'<path d="M190 240 L290 240 L270 210 L210 210 Z" fill="{GRAY_D}" {S}/>', flame(240, 210, 0.9),
        g("translate(330 180) rotate(-20)", f'<rect x="-22" y="-60" width="44" height="100" rx="12" fill="{RED}" {S}/>', f'<rect x="-12" y="-80" width="24" height="22" fill="{INK}"/>',
          f'<path d="M12 -76 Q40 -80 50 -60 L44 -54" fill="none" stroke="{INK}" stroke-width="6" stroke-linecap="round"/>',
          f'<rect x="-16" y="-20" width="32" height="24" rx="4" fill="{WHITE}" {S2}/>'),
        f'<path d="M275 140 Q260 160 252 196" fill="none" stroke="{WHITE}" stroke-width="5" stroke-dasharray="4 8" stroke-linecap="round"/>',
        g("translate(110 210)", f'<path d="M-26 -50 H26 L20 0 H-20 Z" fill="{GRAY}" {S}/>', f'<path d="M-20 -50 Q0 -80 20 -50" fill="none" {S2}/>',
          f'<ellipse cx="0" cy="-50" rx="26" ry="6" fill="{WATER}" {S2}/>'),
        text(240, 70, "Löschen?", 28, YELLOW, family="Arial, sans-serif"))
    d["karmel_nachher"] = svg("#F1D9B0",
        f'<path d="M0 230 Q140 120 240 150 Q360 110 480 230 V300 H0 Z" fill="#B49A70" {S2}/>',
        f'<path d="M160 40 L210 140 L250 90 L300 170" fill="none" stroke="{YELLOW}" stroke-width="10" stroke-linejoin="round"/>',
        f'<path d="M200 0 L240 150 L280 0 Z" fill="{ORANGE}" opacity="0.35"/>',
        g("translate(240 230)", "".join(stone(x, y, 18, 12) for x, y in ((-40, 0), (0, 0), (40, 0), (-20, -20), (20, -20), (0, -40))),
          flame(-10, -50, 1.1), flame(16, -46, 0.9)),
        f'<path d="M150 260 Q240 290 330 260" fill="none" stroke="{WATER}" stroke-width="8" stroke-linecap="round"/>',
        person(80, 280, 0.8, "#8D5A2B", beard=GRAY, arms="up"),
        person(400, 280, 0.6, RED, arms="wide", flip=True), person(440, 280, 0.6, ORANGE, arms="wide", flip=True))

    # --- Elia fährt zum Himmel ---------------------------------------------
    d["feuerwagen_vorher"] = svg("#E3EEF7",
        f'<rect x="0" y="230" width="{W}" height="70" fill="{GRAY_D}"/>',
        f'<line x1="0" y1="266" x2="{W}" y2="266" stroke="{WHITE}" stroke-width="5" stroke-dasharray="26 18"/>',
        g("translate(240 200)", f'<path d="M-130 30 V-10 Q-126 -30 -100 -32 L-60 -70 H60 L100 -32 Q130 -30 130 -10 V30 Z" fill="{YELLOW}" {S}/>',
          f'<path d="M-50 -60 H-6 V-34 H-84 Z M6 -60 H50 L84 -34 H6 Z" fill="{SKY}" {S2}/>',
          f'<rect x="-24" y="-90" width="48" height="20" rx="4" fill="{WHITE}" {S2}/>', text(0, -74, "TAXI", 14, INK, family="Arial, sans-serif"),
          f'<circle cx="-76" cy="30" r="22" fill="{INK}"/><circle cx="76" cy="30" r="22" fill="{INK}"/><circle cx="-76" cy="30" r="9" fill="{GRAY}"/><circle cx="76" cy="30" r="9" fill="{GRAY}"/>'),
        g("translate(410 120)", f'<rect x="-46" y="-26" width="92" height="40" rx="6" fill="{WHITE}" {S2}/>', text(0, 0, "nur Hinfahrt", 12, RED, family="Arial, sans-serif"), f'<line x1="0" y1="14" x2="0" y2="110" {S2}/>'))
    d["feuerwagen_nachher"] = svg("#F6E4C2",
        f'<path d="M0 260 Q240 230 480 260 V300 H0 Z" fill="#C9B07E"/>',
        f'<path d="M150 270 Q170 200 260 180 Q340 150 300 90 Q260 50 320 20" fill="none" stroke="{GRAY}" stroke-width="18" stroke-linecap="round" opacity="0.5"/>',
        g("translate(320 150) rotate(-14) scale(0.9)",
          f'<path d="M-40 0 H40 L30 30 H-30 Z" fill="{ORANGE}" {S}/>', f'<circle cx="0" cy="34" r="20" fill="{YELLOW}" {S}/>',
          flame(-20, -2, 0.5), flame(10, -4, 0.6), flame(30, 0, 0.4),
          f'<path d="M-40 10 L-120 -4 M-40 20 L-120 20" stroke="{INK}" stroke-width="3"/>',
          *[g(f"translate({x} {y})", f'<path d="M-30 0 Q-30 -20 0 -20 L20 -36 L30 -28 L20 -6 Q20 10 0 10 H-24 Z" fill="{RED}" {S2}/>', flame(-10, -14, 0.4),
              f'<path d="M-24 10 L-34 26 M10 10 L18 26" {S2}/>') for x, y in ((-140, -10), (-130, 26))],
          person(4, 4, 0.45, "#8D5A2B", beard=GRAY, arms="up")),
        person(110, 280, 0.85, GREEN_D, beard=BROWN_D, arms="up"),
        g("translate(180 250) rotate(20)", f'<path d="M-30 -10 Q0 -20 30 -10 L36 20 Q0 26 -36 20 Z" fill="#8D5A2B" {S2}/>'))

    # --- Naaman -------------------------------------------------------------
    d["naaman_vorher"] = svg("#E7F4F7",
        "".join(f'<rect x="{x}" y="{y}" width="40" height="40" fill="none" stroke="#C8DDE3" stroke-width="2"/>' for x in range(0, W, 40) for y in range(0, 300, 40)),
        f'<path d="M80 150 H400 Q400 250 320 250 H160 Q80 250 80 150 Z" fill="{WHITE}" {S}/>',
        f'<path d="M96 160 H384 Q380 236 316 236 H164 Q100 236 96 160 Z" fill="{WATER_L}"/>',
        f'<path d="M120 250 l-10 30 M360 250 l10 30" {S}/>',
        "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{WHITE}" {S2}/>' for x, y, r in ((150, 150, 18), (180, 140, 14), (330, 146, 16), (360, 154, 12), (250, 140, 10))),
        g("translate(250 160)", f'<path d="M-24 0 Q-30 -26 -6 -26 Q-6 -46 12 -44 Q28 -42 22 -24 L34 -20 L22 -12 Q24 4 0 6 Z" fill="{YELLOW}" {S2}/>', f'<circle cx="12" cy="-34" r="3" fill="{INK}"/>'),
        f'<path d="M80 60 V150 M80 60 Q80 40 110 40 H130 V60" fill="none" stroke="{GRAY_D}" stroke-width="10" stroke-linecap="round"/>',
        text(400, 70, "7×", 40, BLUE))
    d["naaman_nachher"] = svg("#E9F1DC",
        f'<path d="M0 0 H480 V120 Q240 150 0 120 Z" fill="{SKY}"/>',
        f'<path d="M0 130 Q240 160 480 130 L480 150 Q240 180 0 150 Z" fill="{GREEN}"/>',
        waves(170),
        person(240, 250, 1.0, "none", skin=SKIN, arms="up", beard=BROWN_D),
        f'<rect x="200" y="200" width="80" height="60" fill="{WATER}"/>',
        f'<path d="M200 206 q20 -10 40 0 t40 0" fill="none" stroke="{WATER_L}" stroke-width="4"/>',
        "".join(f'<circle cx="{x}" cy="{y}" r="4" fill="{WATER_L}" {S2}/>' for x, y in ((200, 140), (290, 130), (180, 170), (300, 166))),
        g("translate(70 160)", f'<path d="M0 0 h50" stroke="{INK}" stroke-width="3"/>', text(25, -6, "7", 28, BLUE)),
        person(410, 150, 0.6, RED, head_cover=GRAY, arms="front", flip=True), f'<rect x="440" y="96" width="10" height="40" fill="{GRAY_D}" {S2}/>')

    # --- Axt ----------------------------------------------------------------
    d["axt_vorher"] = svg("#E4F1F8",
        waves(160),
        g("translate(240 180)", f'<circle cx="0" cy="0" r="66" fill="{RED}" {S}/>', f'<circle cx="0" cy="0" r="30" fill="{WATER}" {S}/>',
          *[f'<path d="M{48 * math.cos(a):.1f} {48 * math.sin(a):.1f} L{48 * math.cos(a + 0.5):.1f} {48 * math.sin(a + 0.5):.1f}" stroke="{WHITE}" stroke-width="30"/>' for a in (0.3, 1.87, 3.44, 5.01)],
          f'<circle cx="0" cy="0" r="66" fill="none" {S}/><circle cx="0" cy="0" r="30" fill="none" {S}/>'),
        g("translate(240 172) rotate(-15)", f'<path d="M-30 -14 L18 -18 Q36 0 18 18 L-30 14 Z" fill="{GRAY}" {S2}/>'),
        text(240, 60, "Rettung?", 30, RED, family="Arial, sans-serif"))
    d["axt_nachher"] = svg("#EAF3E1",
        tree(60, 140, 0.7), tree(420, 130, 0.6, GREEN_D),
        f'<path d="M0 140 Q240 120 480 140 V160 H0 Z" fill="#B9A27A"/>',
        waves(160),
        g("translate(250 210) rotate(-8)", f'<path d="M-30 -12 L16 -16 Q34 0 16 16 L-30 12 Z" fill="{GRAY}" {S}/>', f'<ellipse cx="-30" cy="0" rx="6" ry="12" fill="{GRAY_D}" {S2}/>'),
        f'<path d="M200 206 q20 -10 40 0 q20 10 40 0 q20 -10 40 0" fill="none" stroke="{WATER_L}" stroke-width="4"/>',
        g("translate(330 180) rotate(30)", f'<rect x="-30" y="-5" width="60" height="10" rx="4" fill="{BROWN}" {S2}/>'),
        person(140, 150, 0.8, "#8D5A2B", beard=GRAY, arms="right"),
        person(380, 150, 0.7, GREEN_D, arms="up", flip=True),
        g("translate(410 110) rotate(-30)", f'<line x1="0" y1="0" x2="0" y2="50" stroke="{BROWN}" stroke-width="6"/>'))

    # --- Feuerofen ----------------------------------------------------------
    d["feuerofen_vorher"] = svg("#E8D2B5",
        "".join(f'<rect x="0" y="{y}" width="{W}" height="28" fill="{"#D9B28A" if (y // 30) % 2 == 0 else "#CDA27A"}" stroke="#B88B5E" stroke-width="2"/>' for y in range(0, 300, 30)),
        f'<rect x="40" y="200" width="400" height="30" fill="#B07A45" {S}/><rect x="40" y="240" width="400" height="60" fill="#9A6A3A" {S}/>',
        g("translate(380 110)", f'<rect x="-24" y="-80" width="48" height="160" rx="24" fill="{WHITE}" {S}/>', f'<rect x="-8" y="-60" width="16" height="110" rx="8" fill="#FBE3E0"/>',
          f'<rect x="-8" y="-30" width="16" height="80" rx="8" fill="{RED}"/>', f'<circle cx="0" cy="60" r="16" fill="{RED}" {S2}/>', text(36, -40, "90°", 20, RED, anchor="start")),
        g("translate(140 170)", f'<path d="M-40 30 Q-40 0 0 0 Q40 0 40 30 Z" fill="{GRAY_D}" {S}/>', *[stone(x, -4, 10, 7, GRAY) for x in (-20, 0, 20)],
          f'<path d="M-10 -14 q-6 -12 0 -24 M10 -14 q-6 -12 0 -24" fill="none" stroke="{WHITE}" stroke-width="4"/>'),
        g("translate(240 200)", f'<rect x="-14" y="-40" width="28" height="40" fill="#B07A45" {S2}/>', f'<line x1="14" y1="-30" x2="40" y2="-60" stroke="{BROWN_D}" stroke-width="6"/>'))
    d["feuerofen_nachher"] = svg("#3A2622",
        f'<path d="M60 300 V90 Q240 -20 420 90 V300 Z" fill="#7A4A36" {S}/>',
        f'<path d="M110 300 V130 Q240 40 370 130 V300 Z" fill="{ORANGE}" {S}/>',
        *[flame(x, 300, s) for x, s in ((130, 1.2), (190, 1.6), (260, 1.4), (330, 1.5), (360, 1.0))],
        *[person(x, 270, s, c, arms=a, eyes=True) for x, s, c, a in ((150, 0.75, BLUE, "up"), (210, 0.75, GREEN_D, "pray"), (270, 0.75, PURPLE, "up"))],
        person(330, 270, 0.8, WHITE, hair=YELLOW, arms="wide"),
        f'<circle cx="330" cy="200" r="50" fill="{WHITE}" opacity="0.25"/>',
        text(400, 40, "4?", 34, YELLOW, family="Arial, sans-serif"))

    # --- Belsazar -----------------------------------------------------------
    d["belsazar_vorher"] = svg("#DCDCE2",
        wall(0, 0, W, 230, "#C7C2BA", 6),
        f'<rect x="0" y="230" width="{W}" height="70" fill="#8C8C96"/>',
        f'<path d="M70 70 Q120 20 170 80 Q210 130 260 60 Q300 10 340 90" fill="none" stroke="{RED}" stroke-width="16" stroke-linecap="round"/>',
        f'<path d="M80 150 L130 110 L150 160 L200 120" fill="none" stroke="{BLUE}" stroke-width="12" stroke-linecap="round"/>',
        text(300, 170, "WOW!", 44, PURPLE, family="Arial, sans-serif", rotate=-6),
        g("translate(400 230) rotate(20)", f'<rect x="-22" y="-80" width="44" height="100" rx="8" fill="{YELLOW}" {S}/>', f'<rect x="-10" y="-100" width="20" height="22" rx="4" fill="{GRAY_D}" {S2}/>',
          f'<path d="M0 -110 l-14 -24 M0 -110 l0 -28 M0 -110 l14 -24" stroke="{PURPLE}" stroke-width="4" stroke-linecap="round"/>'))
    d["belsazar_nachher"] = svg("#3A2E40",
        f'<rect x="0" y="0" width="{W}" height="210" fill="#E9DCC0"/>',
        text(260, 110, "MENE MENE", 34, INK, family="Georgia, serif"), text(260, 150, "TEKEL UPHARSIN", 26, INK, family="Georgia, serif"),
        g("translate(420 80) rotate(-30)", f'<path d="M-20 0 Q-24 -30 -14 -50 L-8 -50 L-6 -26 L-2 -60 L4 -60 L6 -24 L10 -56 L16 -56 L16 -20 L22 -40 L28 -38 Q24 0 0 20 Z" fill="{SKIN}" {S2}/>'),
        f'<rect x="0" y="210" width="{W}" height="90" fill="#5A3E52"/>',
        f'<rect x="40" y="230" width="400" height="20" fill="#B07A45" {S2}/>',
        jar(110, 230, 0.5, YELLOW), jar(330, 230, 0.5, YELLOW),
        g("translate(220 230)", f'<path d="M-14 -40 H14 L8 -14 H-8 Z" fill="{YELLOW}" {S2}/><line x1="0" y1="-14" x2="0" y2="0" {S2}/>'),
        g("translate(60 120)", f'<line x1="0" y1="0" x2="0" y2="90" stroke="{YELLOW}" stroke-width="6"/>', flame(0, 0, 0.4)),
        person(180, 300, 0.7, PURPLE, beard=BROWN_D, arms="wide", eyes=True), f'<path d="M166 214 l4 -12 l6 8 l6 -10 l6 10 l6 -8 l4 12 Z" fill="{YELLOW}" {S2}/>')

    # --- Daniel in der Löwengrube -------------------------------------------
    d["loewen_vorher"] = svg("#F2F7EA",
        g("translate(240 150) rotate(-6)", f'<rect x="-170" y="-80" width="340" height="160" rx="14" fill="{YELLOW}" {S}/>',
          f'<line x1="90" y1="-80" x2="90" y2="80" stroke="{INK}" stroke-width="3" stroke-dasharray="8 8"/>',
          text(-30, -30, "ZOO", 44, GREEN_D, family="Arial, sans-serif"), text(-30, 10, "Eintritt", 22, INK, family="Arial, sans-serif"),
          text(-30, 50, "Übernachtung", 18, RED, family="Arial, sans-serif"), text(130, 10, "Nr. 6", 18, INK, family="Arial, sans-serif", rotate=-90)),
        f'<path d="M40 260 q20 -30 40 0 q20 -30 40 0" fill="none" stroke="{GREEN}" stroke-width="5"/>', f'<path d="M360 270 q20 -30 40 0 q20 -30 40 0" fill="none" stroke="{GREEN}" stroke-width="5"/>')

    def lion(x, y, s=1.0, flip=False, sleeping=True):
        sx = -s if flip else s
        return g(f"translate({x} {y}) scale({sx} {s})",
                 f'<path d="M-50 0 Q-60 -40 -10 -40 H30 Q50 -40 50 -10 L50 0 Z" fill="#E0A84C" {S}/>',
                 f'<path d="M-50 -10 Q-80 -20 -78 -40" fill="none" {S}/><circle cx="-80" cy="-42" r="5" fill="#B5803F"/>',
                 f'<circle cx="52" cy="-34" r="30" fill="#B5803F" {S}/>', f'<circle cx="56" cy="-30" r="18" fill="#E0A84C" {S2}/>',
                 f'<path d="M50 -34 q4 3 8 0 M60 -34 q4 3 8 0" fill="none" stroke="{INK}" stroke-width="2.5"/>' if sleeping else f'<circle cx="54" cy="-34" r="2.5" fill="{INK}"/><circle cx="64" cy="-34" r="2.5" fill="{INK}"/>',
                 f'<path d="M58 -24 q4 3 8 0" fill="none" stroke="{INK}" stroke-width="2.5"/>')

    d["loewen_nachher"] = svg("#3A3550",
        f'<path d="M0 0 H480 V60 Q240 110 0 60 Z" fill="#5B5378" {S2}/>',
        f'<circle cx="240" cy="30" r="24" fill="{SKY}"/>',
        f'<path d="M0 250 Q240 230 480 250 V300 H0 Z" fill="#6E6385"/>',
        lion(90, 260, 0.9), lion(390, 262, 0.9, flip=True), lion(120, 200, 0.6, sleeping=False),
        person(250, 262, 0.95, BLUE, beard=GRAY, arms="pray"),
        person(300, 190, 0.7, WHITE, hair=YELLOW, arms="wide"),
        f'<circle cx="300" cy="140" r="60" fill="{WHITE}" opacity="0.15"/>',
        zzz(130, 210, "#F6E7A6"))

    # --- Jona ---------------------------------------------------------------
    d["jona_vorher"] = svg("#FCEFF0",
        g("translate(170 200)", f'<path d="M-120 0 A120 120 0 0 0 120 0 Z" fill="{GREEN}" {S}/>', f'<path d="M-104 0 A104 104 0 0 0 104 0 Z" fill="#F2F7E6"/>',
          f'<path d="M-96 0 A96 96 0 0 0 96 0 Z" fill="{RED}"/>', *[f'<ellipse cx="{x}" cy="{y}" rx="4" ry="7" fill="{INK}"/>' for x, y in ((-50, 30), (-20, 50), (10, 40), (40, 26), (-10, 20), (60, 50))]),
        g("translate(330 110)", *[f'<ellipse cx="{x}" cy="{y}" rx="5" ry="8" fill="{INK}" transform="rotate(30 {x} {y})"/>' for x, y in ((0, 0), (40, -20), (80, -6))],
          f'<path d="M-20 10 q-20 4 -30 14 M30 -10 q-20 4 -30 14" fill="none" stroke="{GRAY}" stroke-width="3" stroke-dasharray="4 6"/>'),
        text(380, 230, "Ptuh!", 40, RED, family="Arial, sans-serif", rotate=-10))
    d["jona_nachher"] = svg(SKY,
        sun(420, 50, 22),
        f'<path d="M0 190 Q100 170 200 200 L200 300 H0 Z" fill="{SAND}" {S2}/>',
        waves(200),
        g("translate(330 210) scale(-1 1)", f'<path d="M-110 0 Q-60 -90 60 -50 Q100 -40 120 -10 Q100 40 40 40 Q-60 50 -110 0 Z" fill="#5F8FB0" {S}/>',
          f'<path d="M-104 -6 L-150 -50 L-140 0 L-150 40 Z" fill="#5F8FB0" {S}/>', f'<circle cx="70" cy="-30" r="7" fill="{WHITE}" {S2}/><circle cx="72" cy="-30" r="3" fill="{INK}"/>',
          f'<path d="M120 -10 L80 4 L120 14" fill="#2E4E66" {S2}/>', f'<path d="M-20 10 q30 20 60 0" fill="none" stroke="#9CC2DB" stroke-width="4"/>'),
        g("translate(150 190) rotate(-40)", person(0, 0, 0.7, "#8D5A2B", beard=BROWN_D, arms="up")),
        "".join(f'<circle cx="{x}" cy="{y}" r="4" fill="{WATER_L}" {S2}/>' for x, y in ((200, 160), (220, 140), (240, 170))),
        g("translate(60 60)", f'<path d="M0 40 L20 0 H60 L80 40 Z" fill="{STONE}" {S2}/>', text(40, 30, "Ninive →", 12, INK, family="Arial, sans-serif")))

    # --- Der zwölfjährige Jesus im Tempel ----------------------------------
    d["jesus_tempel_vorher"] = svg("#F3F1EC",
        g("translate(240 150)", f'<rect x="-120" y="-130" width="240" height="260" fill="{WHITE}" {S}/>', text(0, -90, "VERMISST", 34, RED, family="Arial, sans-serif"),
          f'<rect x="-60" y="-70" width="120" height="100" fill="#E3E8EF" {S2}/>', text(0, -6, "?", 64, GRAY_D),
          text(0, 62, "seit 3 Tagen", 20, INK, family="Arial, sans-serif"), text(0, 96, "12 Jahre alt", 18, GRAY_D, family="Arial, sans-serif")),
        "".join(f'<circle cx="{x}" cy="{y}" r="6" fill="{RED}" {S2}/>' for x, y in ((130, 30), (350, 30))))
    d["jesus_tempel_nachher"] = svg("#EDE3D0",
        "".join(f'<rect x="{x}" y="40" width="30" height="200" fill="#E9DFC9" {S2}/>' for x in (40, 410)),
        f'<path d="M20 40 H460 L440 14 H40 Z" fill="{STONE}" {S2}/>',
        f'<rect x="0" y="240" width="{W}" height="60" fill="#C9B48E"/>',
        person(240, 250, 0.7, WHITE, arms="wide"),
        *[g(f"translate({x} 262)", f'<path d="M-30 0 Q-34 -40 -10 -50 L16 -40 Q30 -20 26 0 Z" fill="{c}" {S}/>', f'<circle cx="0" cy="-62" r="13" fill="{SKIN}" {S}/>',
            f'<path d="M-12 -60 Q-12 -42 0 -40 Q12 -42 12 -60" fill="{GRAY}" stroke="{INK}" stroke-width="2.5"/>', f'<path d="M-16 -74 Q0 -86 16 -74 Z" fill="{WHITE}" {S2}/>') for x, c in ((120, PURPLE), (170, BLUE), (320, GREEN_D), (370, BROWN))],
        g("translate(110 210)", f'<rect x="-6" y="-14" width="40" height="28" fill="{CREAM}" {S2}/><circle cx="-6" cy="0" r="6" fill="{BROWN}" {S2}/>'),
        f'<path d="M210 120 h60 v30 h-24 l-10 10 v-10 h-26 Z" fill="{WHITE}" {S2}/>', text(240, 142, "?!", 18, BLUE))

    # --- Hochzeit zu Kana ---------------------------------------------------
    d["kana_vorher"] = svg("#EAF4FA",
        f'<rect x="0" y="230" width="{W}" height="70" fill="#D1E3EE"/>',
        g("translate(150 100)", f'<path d="M-30 0 H40 Q60 0 60 20 V40" fill="none" stroke="{GRAY}" stroke-width="22" stroke-linecap="round"/>',
          f'<path d="M-30 0 H40 Q60 0 60 20 V40" fill="none" stroke="{INK}" stroke-width="3"/>', f'<rect x="-50" y="-26" width="30" height="52" rx="6" fill="{GRAY_D}" {S2}/>',
          f'<rect x="-6" y="-34" width="30" height="14" rx="6" fill="{BLUE}" {S2}/>', f'<path d="M60 52 q-8 14 0 20 q8 -6 0 -20" fill="{WATER_L}" {S2}/>'),
        g("translate(330 230)", f'<path d="M-30 0 V-120 Q-30 -150 -10 -160 V-190 H10 V-160 Q30 -150 30 -120 V0 Z" fill="{WATER_L}" opacity="0.8" {S}/>',
          f'<rect x="-20" y="-110" width="40" height="40" fill="{WHITE}" {S2}/>', text(0, -84, "H₂O", 14, BLUE, family="Arial, sans-serif")),
        g("translate(200 240)", f'<path d="M-16 0 V-50 H16 V0 Z" fill="{WATER_L}" {S2}/>'))
    d["kana_nachher"] = svg("#F8EBDD",
        "".join(f'<path d="M{x} 20 q20 20 40 0" fill="none" stroke="{c}" stroke-width="4"/>' for x, c in ((20, RED), (60, YELLOW), (100, BLUE), (340, RED), (380, YELLOW), (420, BLUE))),
        f'<rect x="0" y="240" width="{W}" height="60" fill="#C9A27A"/>',
        *[jar(x, 252, 0.8, STONE, fill_top="#8E2B3E") for x in (60, 120, 180, 300, 360, 420)],
        g("translate(240 140)", f'<path d="M-24 -40 H24 Q24 0 0 6 Q-24 0 -24 -40 Z" fill="#8E2B3E" {S}/>', f'<line x1="0" y1="6" x2="0" y2="40" {S}/>', f'<path d="M-16 40 H16" {S}/>'),
        f'<path d="M200 90 l-10 -10 M280 90 l10 -10 M240 80 v-14" stroke="{YELLOW}" stroke-width="4" stroke-linecap="round"/>')

    # --- Gelähmter durchs Dach ---------------------------------------------
    d["dach_vorher"] = svg("#DDEDF7",
        cloud(90, 50, 0.9),
        f'<path d="M80 140 L240 50 L400 140 Z" fill="{RED}" {S}/>',
        "".join(f'<path d="M{100 + i * 30} {130 - (i if i < 5 else 10 - i) * 0} q15 10 30 0" fill="none" stroke="#A33" stroke-width="3"/>' for i in range(0)),
        "".join(f'<path d="M{120 + j * 26 - i * 13} {120 - i * 16} h26" stroke="#A33" stroke-width="3"/>' for i in range(4) for j in range(i + 3)),
        f'<rect x="110" y="140" width="260" height="140" fill="{CREAM}" {S}/>',
        f'<path d="M250 120 L290 100 L300 120 Z" fill="{SKY}" {S2}/>',
        g("translate(410 170) rotate(-20)", f'<line x1="-20" y1="120" x2="0" y2="-100" stroke="{BROWN}" stroke-width="6"/><line x1="20" y1="120" x2="40" y2="-100" stroke="{BROWN}" stroke-width="6"/>',
          *[f'<line x1="{-18 + i * 2}" y1="{100 - i * 22}" x2="{22 + i * 2}" y2="{100 - i * 22}" stroke="{BROWN}" stroke-width="5"/>' for i in range(10)]),
        person(320, 90, 0.6, ORANGE, head_cover=YELLOW, arms="front"),
        text(170, 230, "Dachdecker", 20, BROWN_D, family="Arial, sans-serif"), text(170, 256, "Meisterbetrieb", 14, BROWN_D, family="Arial, sans-serif"))
    d["dach_nachher"] = svg("#EAD9BF",
        f'<rect x="0" y="0" width="{W}" height="70" fill="#9A7A55"/>',
        f'<rect x="170" y="0" width="140" height="70" fill="{SKY}" {S2}/>',
        f'<line x1="190" y1="0" x2="200" y2="150" stroke="{BROWN_D}" stroke-width="3"/><line x1="290" y1="0" x2="280" y2="150" stroke="{BROWN_D}" stroke-width="3"/>',
        g("translate(240 156)", f'<rect x="-50" y="-8" width="100" height="16" rx="4" fill="{PURPLE}" {S2}/>', f'<path d="M-40 -8 Q0 -26 30 -14" fill="{CREAM}" {S2}/>', f'<circle cx="38" cy="-18" r="11" fill="{SKIN}" {S2}/>'),
        *[f'<circle cx="{x}" cy="-4" r="10" fill="{SKIN}" {S2}/>' for x in (190, 290)],
        f'<rect x="0" y="250" width="{W}" height="50" fill="#C9A27A"/>',
        person(100, 270, 0.85, WHITE, arms="right", beard=BROWN_D),
        *[person(x, 280, 0.6, c, eyes=False) for x, c in ((330, BLUE), (370, GREEN_D), (410, ORANGE), (450, GRAY_D), (30, RED))])

    # --- Legion / Schweine -------------------------------------------------
    def pig(x, y, s=1.0, flip=False, color="#F2A7B8"):
        sx = -s if flip else s
        return g(f"translate({x} {y}) scale({sx} {s})",
                 f'<ellipse cx="0" cy="0" rx="40" ry="28" fill="{color}" {S}/>', f'<ellipse cx="40" cy="-4" rx="10" ry="12" fill="{color}" {S2}/>',
                 f'<circle cx="38" cy="-6" r="2" fill="{INK}"/><circle cx="43" cy="-2" r="2" fill="{INK}"/>', f'<path d="M14 -24 L22 -40 L28 -22" fill="{color}" {S2}/>',
                 f'<circle cx="22" cy="-10" r="3" fill="{INK}"/>', f'<path d="M-40 -6 q-12 -8 -8 -16" fill="none" {S2}/>',
                 f'<line x1="-24" y1="24" x2="-24" y2="38" {S}/><line x1="20" y1="24" x2="20" y2="38" {S}/>')

    d["legion_vorher"] = svg("#F7EEF0",
        f'<rect x="0" y="230" width="{W}" height="70" fill="#E3D3D8"/>',
        g("translate(240 160) scale(2.1)", f'<ellipse cx="0" cy="0" rx="40" ry="28" fill="#F2A7B8" {S}/>', f'<ellipse cx="40" cy="-4" rx="10" ry="12" fill="#F2A7B8" {S2}/>',
          f'<circle cx="38" cy="-6" r="2" fill="{INK}"/><circle cx="43" cy="-2" r="2" fill="{INK}"/>', f'<path d="M14 -24 L22 -40 L28 -22" fill="#F2A7B8" {S2}/>',
          f'<circle cx="22" cy="-10" r="3" fill="{INK}"/>', f'<rect x="-14" y="-30" width="22" height="5" rx="2" fill="{INK}"/>',
          f'<line x1="-24" y1="24" x2="-24" y2="34" {S}/><line x1="20" y1="24" x2="20" y2="34" {S}/>'),
        *[f'<circle cx="{x}" cy="{y}" r="14" fill="{YELLOW}" {S2}/>' + text(x, y + 6, "€", 16, ORANGE) for x, y in ((90, 250), (120, 266), (380, 258))],
        text(240, 60, "× 2000", 34, RED, family="Arial, sans-serif"))
    d["legion_nachher"] = svg("#E6F0F6",
        f'<path d="M0 60 L260 60 L330 300 H0 Z" fill="#B9C88E" {S2}/>',
        f'<path d="M260 60 L330 300 H480 V160 Q380 150 300 120 Z" fill="none"/>',
        f'<rect x="300" y="200" width="180" height="100" fill="{WATER}"/>', f'<path d="M300 200 q30 -10 60 0 t60 0 t60 0" fill="none" stroke="{WATER_L}" stroke-width="5"/>',
        pig(150, 100, 0.6), pig(210, 100, 0.6), pig(250, 140, 0.6), g("translate(300 190) rotate(50)", pig(0, 0, 0.6)), g("translate(280 160) rotate(30)", pig(0, 0, 0.55)),
        "".join(f'<circle cx="{x}" cy="{y}" r="6" fill="{WHITE}" {S2}/>' for x, y in ((360, 200), (420, 210), (330, 210))),
        person(80, 280, 0.8, WHITE, beard=BROWN_D, arms="right"), person(160, 284, 0.75, "#9AA3AE", arms="pray", beard=GRAY))

    # --- Speisung der 5000 --------------------------------------------------
    d["speisung_vorher"] = svg("#FFF4DE",
        f'<rect x="0" y="230" width="{W}" height="70" fill="#E8D2A8"/>',
        g("translate(240 170)", f'<rect x="-120" y="-50" width="240" height="110" rx="20" fill="{BLUE}" {S}/>', f'<rect x="-120" y="-70" width="240" height="40" rx="16" fill="#5B8CD0" {S}/>',
          f'<rect x="-20" y="-80" width="40" height="18" rx="6" fill="{YELLOW}" {S2}/>', text(0, 20, "Pausenbrot", 24, WHITE, family="Arial, sans-serif")),
        g("translate(130 80) rotate(-14)", f'<rect x="-40" y="-26" width="80" height="52" rx="16" fill="#E2B472" {S}/>', f'<rect x="-30" y="-16" width="60" height="32" rx="10" fill="#FBEED2"/>'),
        g("translate(360 80) rotate(10)", f'<path d="M-40 10 Q-40 -30 0 -30 Q40 -30 40 10 Z" fill="{RED}" {S}/><circle cx="-10" cy="-10" r="4" fill="{WHITE}"/>'),
        text(240, 280, "für 5000?", 24, RED, family="Arial, sans-serif"))
    d["speisung_nachher"] = svg("#E3F0D9",
        f'<path d="M0 120 Q240 80 480 120 V300 H0 Z" fill="{GREEN}" {S2}/>',
        *[person(x, y, 0.4, c, eyes=False) for x, y, c in ((40, 140, RED), (80, 132, BLUE), (120, 126, ORANGE), (360, 126, PURPLE), (400, 132, GREEN_D), (440, 140, YELLOW), (30, 190, BROWN), (450, 190, GRAY_D))],
        person(240, 210, 0.85, WHITE, beard=BROWN_D, arms="up"),
        person(170, 230, 0.55, ORANGE, arms="front"),
        g("translate(240 112)", *[g(f"translate({x} 0)", f'<ellipse cx="0" cy="0" rx="14" ry="9" fill="#D9A066" {S2}/>') for x in (-40, -20, 0, 20, 40)], fish(-20, 24, 0.45, GRAY), fish(26, 24, 0.45, GRAY, flip=True)),
        *[g(f"translate({x} 280)", f'<path d="M-22 -24 H22 L16 4 H-16 Z" fill="#C9935A" {S2}/>', f'<ellipse cx="-6" cy="-26" rx="8" ry="5" fill="#E8C07A" {S2}/><ellipse cx="8" cy="-28" rx="8" ry="5" fill="#E8C07A" {S2}/>') for x in range(40, 480, 36)][:12])

    # --- Petrus auf dem Wasser ---------------------------------------------
    d["seewandel_vorher"] = svg("#DDF1FA",
        sun(70, 60, 24),
        waves(190),
        g("translate(260 170) rotate(-20)", f'<path d="M-130 0 Q-120 -26 0 -26 Q120 -26 140 0 Q120 20 0 20 Q-120 20 -130 0 Z" fill="{ORANGE}" {S}/>', f'<path d="M-110 0 H120" stroke="{WHITE}" stroke-width="6"/>'),
        g("translate(380 120)", f'<circle cx="0" cy="0" r="26" fill="{WHITE}" {S}/>', f'<path d="M-30 -30 L30 30" stroke="{RED}" stroke-width="8"/>', f'<circle cx="0" cy="0" r="30" fill="none" stroke="{RED}" stroke-width="8"/>'),
        text(160, 80, "Surfen?", 30, BLUE, family="Arial, sans-serif"))
    d["seewandel_nachher"] = svg("#3A4C6E",
        f'<path d="M0 0 H480 V120 Q240 90 0 120 Z" fill="#2A3655"/>', moon(420, 50, 18),
        f'<path d="M30 60 L50 40 M70 80 L96 60" stroke="#AFC4DE" stroke-width="4" stroke-linecap="round"/>',
        waves(180, "#3C6E9E", "#9BC1E0"),
        g("translate(110 186)", f'<path d="M-80 -10 H80 L60 20 H-60 Z" fill="{BROWN}" {S}/>', f'<line x1="0" y1="-10" x2="0" y2="-110" stroke="{BROWN_D}" stroke-width="6"/>',
          f'<path d="M4 -104 Q50 -60 6 -24 Z" fill="{CREAM}" {S2}/>', person(-50, -6, 0.4, BLUE, eyes=False), person(-20, -6, 0.4, ORANGE, eyes=False), person(40, -6, 0.4, GREEN_D, eyes=False)),
        person(370, 190, 0.85, WHITE, beard=BROWN_D, arms="left"),
        f'<circle cx="370" cy="130" r="60" fill="{WHITE}" opacity="0.12"/>',
        g("translate(270 220)", f'<path d="M-16 -50 Q0 -56 16 -50 L22 0 Q0 6 -22 0 Z" fill="{BLUE}" {S}/>', f'<circle cx="0" cy="-66" r="14" fill="{SKIN}" {S}/>',
          f'<path d="M-12 -64 Q-12 -50 0 -48 Q12 -50 12 -64" fill="{GRAY}" stroke="{INK}" stroke-width="2.5"/>', f'<path d="M14 -48 L52 -80" stroke="{INK}" stroke-width="9" stroke-linecap="round"/><path d="M14 -48 L52 -80" stroke="{BLUE}" stroke-width="5" stroke-linecap="round"/>'),
        f'<path d="M230 220 q20 -12 40 0 t40 0" fill="none" stroke="#9BC1E0" stroke-width="5"/><rect x="246" y="210" width="50" height="40" fill="#3C6E9E"/>')

    # --- Münze im Fischmaul -------------------------------------------------
    d["muenze_vorher"] = svg("#EEF6EA",
        f'<path d="M60 280 Q100 120 260 40" fill="none" stroke="{BROWN}" stroke-width="8" stroke-linecap="round"/>',
        f'<line x1="260" y1="40" x2="300" y2="150" stroke="{INK}" stroke-width="2"/>',
        f'<path d="M300 150 q0 16 -10 16 q-8 0 -8 -8" fill="none" stroke="{GRAY_D}" stroke-width="4"/>',
        g("translate(300 210)", f'<rect x="-60" y="-40" width="120" height="80" rx="12" fill="{BROWN_D}" {S}/>', f'<path d="M-60 -10 H40 Q60 -10 60 10 Q60 30 40 30 H-60" fill="#8A5A30" {S2}/>',
          f'<circle cx="34" cy="10" r="7" fill="{YELLOW}" {S2}/>', f'<rect x="-40" y="-56" width="70" height="26" fill="#7FB37F" {S2}/>', text(-5, -38, "€", 18, GREEN_D)),
        f'<path d="M290 166 L300 170" stroke="{GRAY_D}" stroke-width="4"/>',
        "".join(f'<circle cx="{x}" cy="{y}" r="12" fill="{YELLOW}" {S2}/>' for x, y in ((420, 250), (440, 270), (400, 274))))
    d["muenze_nachher"] = svg("#DDEFF8",
        f'<path d="M0 100 H120 V130 H0 Z" fill="{BROWN}" {S2}/>',
        waves(130),
        person(70, 100, 0.75, BLUE, beard=GRAY, arms="right"),
        f'<path d="M104 46 Q200 20 300 60" fill="none" stroke="{BROWN}" stroke-width="5"/><line x1="300" y1="60" x2="300" y2="150" stroke="{INK}" stroke-width="2"/>',
        g("translate(320 180)", f'<path d="M-60 0 Q0 -46 54 0 Q0 46 -60 0 Z" fill="#8FB8C8" {S}/>', f'<path d="M52 0 L86 -24 L84 24 Z" fill="#8FB8C8" {S}/>',
          f'<circle cx="-34" cy="-8" r="5" fill="{INK}"/>', f'<path d="M-60 0 L-44 8" stroke="{INK}" stroke-width="3"/>'),
        f'<circle cx="250" cy="182" r="16" fill="{YELLOW}" {S}/>', text(250, 188, "1", 14, ORANGE),
        f'<path d="M234 162 l-8 -10 M250 160 v-12 M266 162 l8 -10" stroke="{YELLOW}" stroke-width="3" stroke-linecap="round"/>')

    # --- Zachäus ------------------------------------------------------------
    d["zachaeus_vorher"] = svg("#E1F0F7",
        tree(240, 280, 1.4),
        g("translate(300 120)", f'<ellipse cx="0" cy="0" rx="26" ry="18" fill="{ORANGE}" {S}/>', f'<circle cx="24" cy="-16" r="15" fill="{ORANGE}" {S}/>',
          f'<path d="M14 -28 L16 -42 L24 -30 M28 -30 L36 -42 L36 -26" fill="{ORANGE}" {S2}/>', f'<circle cx="20" cy="-18" r="2" fill="{INK}"/><circle cx="30" cy="-18" r="2" fill="{INK}"/>',
          f'<path d="M-26 0 Q-50 -10 -46 -30" fill="none" stroke="{ORANGE}" stroke-width="7" stroke-linecap="round"/>'),
        f'<path d="M350 60 h70 v34 h-50 l-14 12 v-12 h-6 Z" fill="{WHITE}" {S2}/>', text(385, 84, "Miau!", 18),
        g("translate(80 220)", f'<rect x="-40" y="-26" width="80" height="40" rx="8" fill="{RED}" {S}/>', f'<circle cx="-20" cy="16" r="10" fill="{INK}"/><circle cx="24" cy="16" r="10" fill="{INK}"/>',
          f'<line x1="-40" y1="-34" x2="30" y2="-60" stroke="{GRAY}" stroke-width="6"/>'))
    d["zachaeus_nachher"] = svg("#F3E9D2",
        ground(240, "#D8C092"),
        tree(260, 250, 1.4),
        g("translate(300 130)", f'<path d="M-12 -40 Q0 -44 12 -40 L16 0 Q0 4 -16 0 Z" fill="{PURPLE}" {S2}/>', f'<circle cx="0" cy="-50" r="11" fill="{SKIN}" {S2}/>',
          f'<path d="M-10 -52 Q-10 -38 0 -36 Q10 -38 10 -52" fill="{BROWN_D}" stroke="{INK}" stroke-width="2"/>', f'<path d="M-12 -34 L-30 -40 M12 -34 L30 -20" stroke="{INK}" stroke-width="6" stroke-linecap="round"/>'),
        person(140, 280, 0.9, WHITE, beard=BROWN_D, arms="up", flip=False),
        *[person(x, 286, 0.6, c, eyes=False) for x, c in ((60, BLUE), (380, ORANGE), (420, GREEN_D), (460, RED))],
        g("translate(330 200)", *[f'<circle cx="{x}" cy="{y}" r="6" fill="{YELLOW}" {S2}/>' for x, y in ((0, 0), (12, 10), (-8, 14))]))

    # --- Lazarus ------------------------------------------------------------
    d["lazarus_vorher"] = svg("#F1F3F6",
        g("translate(240 150)", f'<rect x="-150" y="-120" width="300" height="240" rx="14" fill="{WHITE}" {S}/>', f'<rect x="-150" y="-120" width="300" height="50" rx="14" fill="{RED}" {S}/>',
          f'<rect x="-150" y="-90" width="300" height="20" fill="{RED}"/>', f'<circle cx="-90" cy="-128" r="8" fill="{GRAY}" {S2}/><circle cx="90" cy="-128" r="8" fill="{GRAY}" {S2}/>',
          text(0, -84, "TAG", 22, WHITE, family="Arial, sans-serif"),
          *[text(-105 + (i % 4) * 70, -30 + (i // 4) * 60, str(i + 1), 26, GRAY if i < 3 else INK, family="Arial, sans-serif") for i in range(8)],
          *[f'<path d="M{-120 + (i % 4) * 70} {-50 + (i // 4) * 60} l30 30 M{-90 + (i % 4) * 70} {-50 + (i // 4) * 60} l-30 30" stroke="{RED}" stroke-width="4"/>' for i in range(3)],
          f'<circle cx="105" cy="-38" r="26" fill="none" stroke="{RED}" stroke-width="5"/>'))
    d["lazarus_nachher"] = svg("#E9E1CF",
        f'<path d="M80 280 Q60 80 240 60 Q420 80 400 280 Z" fill="#B7A68A" {S}/>',
        f'<path d="M170 280 Q170 160 240 150 Q310 160 310 280 Z" fill="#3A3028" {S}/>',
        f'<circle cx="390" cy="230" r="56" fill="{STONE}" {S}/><path d="M360 220 q20 -14 40 4" fill="none" stroke="{INK}" stroke-width="2.5"/>',
        g("translate(240 282)", f'<path d="M-20 -110 Q0 -118 20 -110 L24 0 Q0 6 -24 0 Z" fill="{WHITE}" {S}/>', f'<circle cx="0" cy="-126" r="16" fill="{WHITE}" {S}/>',
          *[f'<path d="M-22 {-100 + i * 18} L22 {-92 + i * 18}" stroke="{GRAY}" stroke-width="2.5"/>' for i in range(6)],
          f'<path d="M-14 -130 L14 -122" stroke="{GRAY}" stroke-width="2.5"/>', f'<circle cx="-5" cy="-124" r="2" fill="{INK}"/><circle cx="6" cy="-122" r="2" fill="{INK}"/>'),
        person(80, 290, 0.75, RED, head_cover=RED, arms="wide"), person(40, 290, 0.75, GREEN_D, head_cover=GREEN_D, arms="pray"),
        person(440, 160, 0.6, WHITE, beard=BROWN_D, arms="left", flip=True))

    # --- Hahn ---------------------------------------------------------------
    def rooster(x, y, s=1.0):
        return g(f"translate({x} {y}) scale({s})",
                 f'<path d="M-40 -10 Q-70 -60 -40 -80 Q-30 -50 -20 -40 Q-40 -80 -10 -90 Q-10 -60 0 -46" fill="{GREEN_D}" {S2}/>',
                 f'<path d="M-30 -20 Q-30 20 10 20 Q40 18 40 -10 Q40 -30 30 -46 L34 -76 Q20 -90 10 -76 L4 -40 Q-20 -40 -30 -20 Z" fill="{ORANGE}" {S}/>',
                 f'<path d="M16 -88 q4 -14 10 -2 q6 -12 10 0" fill="{RED}" {S2}/>', f'<path d="M34 -70 L48 -66 L34 -62 Z" fill="{YELLOW}" {S2}/>',
                 f'<circle cx="24" cy="-70" r="3" fill="{INK}"/>', f'<path d="M30 -58 q4 10 -2 14" fill="{RED}" {S2}/>',
                 f'<line x1="0" y1="20" x2="-4" y2="44" {S}/><line x1="16" y1="20" x2="20" y2="44" {S}/>')

    d["hahn_vorher"] = svg("#FDF6E8",
        g("translate(240 170)", f'<circle cx="0" cy="0" r="100" fill="{WHITE}" {S}/>', *[f'<line x1="{86 * math.cos(a):.1f}" y1="{86 * math.sin(a):.1f}" x2="{96 * math.cos(a):.1f}" y2="{96 * math.sin(a):.1f}" stroke="{INK}" stroke-width="4"/>' for a in [i * math.pi / 6 for i in range(12)]],
          f'<path d="M0 0 V-60 M0 0 L46 20" stroke="{INK}" stroke-width="6" stroke-linecap="round"/>', f'<path d="M-84 -60 L-110 -96 M84 -60 L110 -96" {S}/>'),
        rooster(240, 210, 0.7),
        text(380, 60, "Kikeriki!", 26, RED, family="Arial, sans-serif", rotate=8))
    d["hahn_nachher"] = svg("#2B2A40",
        stars([(40, 30), (110, 60), (400, 30), (450, 90)]), moon(80, 50, 18),
        wall(260, 60, 220, 180, "#6A6070", 5),
        f'<rect x="0" y="240" width="{W}" height="60" fill="#44404F"/>',
        g("translate(200 250)", f'<path d="M-40 0 L40 0 L30 -10 L-30 -10 Z" fill="{BROWN_D}" {S2}/>', flame(0, -8, 1.0)),
        f'<circle cx="200" cy="210" r="70" fill="{ORANGE}" opacity="0.18"/>',
        person(110, 270, 0.85, BLUE, beard=GRAY, arms="wide"),
        person(290, 270, 0.75, RED, head_cover=PURPLE, arms="left", flip=True),
        rooster(420, 60, 0.6),
        f'<path d="M380 40 h-60 v26 h40 l10 10 v-10 h10 Z" fill="{WHITE}" {S2}/>', text(350, 60, "Kikeriki", 12, RED, family="Arial, sans-serif"))

    # --- 153 Fische ---------------------------------------------------------
    d["fischfang_vorher"] = svg("#F5F1FA",
        g("translate(230 160) rotate(-4) scale(0.88)", f'<rect x="-170" y="-90" width="340" height="180" rx="12" fill="{WHITE}" {S}/>', text(0, -46, "LOTTO", 30, RED, family="Arial, sans-serif"),
          *[f'<rect x="{-140 + (i % 7) * 40}" y="{-26 + (i // 7) * 36}" width="32" height="28" fill="none" stroke="{RED}" stroke-width="2"/>' + text(-124 + (i % 7) * 40, -6 + (i // 7) * 36, str((i * 23) % 200), 12, RED, weight="normal", family="Arial, sans-serif") for i in range(21)],
          f'<path d="M-30 -22 l24 24 M-6 -22 l-24 24" stroke="{BLUE}" stroke-width="4"/>'),
        g("translate(380 240)", f'<circle cx="0" cy="0" r="40" fill="{YELLOW}" {S}/>', text(0, 12, "153", 30, RED, family="Arial, sans-serif")))
    d["fischfang_nachher"] = svg("#FDE9CF",
        sun(80, 60, 26),
        f'<path d="M300 300 Q340 170 480 160 V300 Z" fill="{SAND}" {S2}/>',
        waves(150),
        g("translate(170 168)", f'<path d="M-110 -10 H110 L84 30 H-84 Z" fill="{BROWN}" {S}/>', f'<line x1="-10" y1="-10" x2="-10" y2="-110" stroke="{BROWN_D}" stroke-width="6"/>',
          person(-60, -8, 0.45, BLUE, eyes=False, arms="front"), person(30, -8, 0.45, GREEN_D, eyes=False, arms="front"), person(70, -8, 0.45, ORANGE, eyes=False, arms="front")),
        f'<path d="M110 200 Q170 290 260 200" fill="#8FB8C8" fill-opacity="0.5" {S2}/>',
        "".join(f'<path d="M{x} 200 L{x + 40} 280" stroke="{INK}" stroke-width="1.5"/>' for x in range(110, 260, 20)),
        *[fish(x, y, 0.35, c, flip=f) for x, y, c, f in ((150, 230, GRAY, False), (180, 250, ORANGE, True), (210, 232, GRAY, False), (190, 220, "#8FB8C8", True), (230, 222, ORANGE, False), (160, 210, "#8FB8C8", True))],
        g("translate(390 196)", f'<path d="M-24 0 L24 0 L18 -8 L-18 -8 Z" fill="{BROWN_D}" {S2}/>', flame(0, -6, 0.6), fish(0, -40, 0.3, GRAY)),
        person(430, 230, 0.6, WHITE, beard=BROWN_D, arms="left", flip=True))

    # --- Paulus im Korb -----------------------------------------------------
    d["korb_vorher"] = svg("#E3F0F7",
        f'<path d="M260 0 L480 0 V300 H300 Z" fill="#A49A8E" {S}/>',
        f'<path d="M300 40 l20 10 M330 120 l24 -6 M310 200 l18 14" stroke="{INK}" stroke-width="3"/>',
        f'<line x1="300" y1="0" x2="220" y2="300" stroke="{RED}" stroke-width="5"/>',
        g("translate(250 180)", f'<path d="M-20 -50 L20 -50 L26 0 L-26 0 Z" fill="{ORANGE}" {S}/>', f'<circle cx="0" cy="-66" r="14" fill="{SKIN}" {S}/>',
          f'<path d="M-16 -70 Q-16 -90 0 -90 Q16 -90 16 -70 Z" fill="{RED}" {S2}/>', f'<path d="M-20 -40 L-6 -60 M20 -40 L28 -70" stroke="{INK}" stroke-width="8" stroke-linecap="round"/>',
          f'<path d="M-20 0 L-34 30 M20 0 L40 20" {S}/>'),
        text(110, 80, "Abseilen", 30, BLUE, family="Arial, sans-serif"), text(110, 110, "für Anfänger", 18, BLUE, family="Arial, sans-serif"))
    d["korb_nachher"] = svg(NIGHT,
        stars([(30, 40), (90, 20), (150, 70), (60, 120)]), moon(120, 60, 20),
        wall(220, 20, 260, 280, "#6A6070", 8),
        f'<rect x="280" y="40" width="40" height="50" fill="{YELLOW}" {S2}/>',
        person(300, 90, 0.35, BROWN, eyes=False, arms="front"),
        f'<line x1="290" y1="70" x2="260" y2="200" stroke="{CREAM}" stroke-width="3"/><line x1="310" y1="70" x2="290" y2="200" stroke="{CREAM}" stroke-width="3"/>',
        g("translate(275 220)", f'<path d="M-36 -20 H36 L28 20 H-28 Z" fill="#C9935A" {S}/>', *[f'<line x1="{-30 + i * 12}" y1="-20" x2="{-24 + i * 10}" y2="20" stroke="#8A5A30" stroke-width="2"/>' for i in range(6)],
          f'<circle cx="0" cy="-34" r="13" fill="{SKIN}" {S2}/>', f'<path d="M-10 -36 Q-10 -24 0 -22 Q10 -24 10 -36" fill="{BROWN_D}" stroke="{INK}" stroke-width="2"/>'),
        f'<path d="M0 280 Q120 260 220 280 V300 H0 Z" fill="#3A4766"/>')

    # --- Rhode --------------------------------------------------------------
    d["rhode_vorher"] = svg("#F4EEE6",
        f'<rect x="150" y="20" width="180" height="250" rx="6" fill="{GREEN_D}" {S}/>',
        f'<rect x="170" y="40" width="140" height="90" rx="4" fill="#5E9A4F" {S2}/><rect x="170" y="150" width="140" height="100" rx="4" fill="#5E9A4F" {S2}/>',
        f'<circle cx="300" cy="140" r="9" fill="{YELLOW}" {S2}/>',
        f'<path d="M120 270 H360 V292 H120 Z" fill="#C9935A" {S2}/>', text(240, 288, "WILLKOMMEN", 14, BROWN_D, family="Arial, sans-serif"),
        g("translate(400 130)", f'<rect x="-22" y="-34" width="44" height="68" rx="8" fill="{WHITE}" {S}/>', f'<circle cx="0" cy="0" r="12" fill="{YELLOW}" {S2}/>',
          f'<path d="M28 -20 q10 0 10 10 M36 -30 q16 0 16 18" fill="none" stroke="{INK}" stroke-width="3"/>'),
        text(70, 80, "Ding", 26, RED, family="Arial, sans-serif", rotate=-10), text(80, 120, "Dong?", 26, RED, family="Arial, sans-serif", rotate=-6))
    d["rhode_nachher"] = svg("#2E2A40",
        stars([(30, 30), (100, 60), (180, 20)]),
        f'<rect x="240" y="0" width="240" height="300" fill="#E9D9B8"/>',
        f'<rect x="200" y="60" width="50" height="220" fill="#8A5A30" {S}/>',
        f'<rect x="0" y="270" width="{W}" height="30" fill="#5A5068"/>',
        person(130, 280, 0.9, BLUE, beard=GRAY, arms="right"),
        f'<path d="M180 140 l14 -6 M182 156 l16 0 M180 172 l14 6" stroke="{YELLOW}" stroke-width="4" stroke-linecap="round"/>',
        g("translate(360 280)", person(0, 0, 0.8, RED, head_cover=YELLOW, arms="up", flip=True),
          f'<path d="M30 -40 l16 -4 M32 -24 l18 2" stroke="{INK}" stroke-width="3" stroke-linecap="round"/>'),
        f'<path d="M400 120 h60 v30 h-44 l-10 10 v-10 h-6 Z" fill="{WHITE}" {S2}/>', text(430, 142, "Petrus!", 13, RED))

    # --- Eutychus -----------------------------------------------------------
    d["eutychus_vorher"] = svg("#EEE8F4",
        f'<rect x="0" y="210" width="{W}" height="90" fill="#C9B9DA"/>',
        *[g(f"translate(0 {y})", f'<rect x="40" y="0" width="400" height="16" rx="6" fill="#9A6A3A" {S2}/>', f'<rect x="40" y="-46" width="400" height="12" rx="6" fill="#9A6A3A" {S2}/>',
            f'<line x1="70" y1="16" x2="70" y2="40" {S2}/><line x1="410" y1="16" x2="410" y2="40" {S2}/>') for y in (190,)],
        person(160, 192, 0.7, GREEN_D, arms="front"), person(320, 192, 0.7, ORANGE, arms="front"),
        g("translate(240 192)", f'<path d="M-14 -70 Q0 -76 14 -70 L20 0 Q0 4 -20 0 Z" fill="{BLUE}" {S}/>', g("rotate(-30 0 -70)", f'<circle cx="0" cy="-84" r="13" fill="{SKIN}" {S}/>',
          f'<path d="M-6 -86 q3 2 6 0 M3 -86 q3 2 6 0" stroke="{INK}" stroke-width="2" fill="none"/>')),
        zzz(260, 90, PURPLE), text(240, 40, "Predigt Teil 5", 22, GRAY_D, family="Arial, sans-serif"))
    d["eutychus_nachher"] = svg("#2E2A40",
        stars([(30, 30), (60, 120), (440, 280)]),
        f'<rect x="200" y="0" width="280" height="240" fill="#B8A88A" {S}/>',
        *[f'<rect x="{x}" y="{y}" width="56" height="50" fill="{YELLOW}" {S2}/>' for x, y in ((230, 30), (320, 30), (410, 30))],
        *[lamp(x + 28, y + 44, 0.6) for x, y in ((230, 30), (320, 30), (410, 30))],
        f'<path d="M226 80 L210 140" stroke="{INK}" stroke-width="3" stroke-dasharray="6 6"/>',
        f'<rect x="0" y="240" width="{W}" height="60" fill="#4A4258"/>',
        g("translate(150 262)", f'<path d="M-60 -6 Q-40 -26 20 -20 L44 -8 Q40 6 -50 6 Z" fill="{BLUE}" {S}/>', f'<circle cx="56" cy="-14" r="13" fill="{SKIN}" {S}/>'),
        person(250, 270, 0.85, "#8D5A2B", beard=GRAY, arms="front", flip=True),
        person(340, 270, 0.6, GREEN_D, arms="up", eyes=False), person(380, 270, 0.6, ORANGE, arms="up", eyes=False))

    # --- Malta / Schlange ---------------------------------------------------
    d["malta_vorher"] = svg("#2A2B44",
        stars([(40, 30), (120, 60), (380, 40), (440, 90), (250, 20)]),
        ground(220, "#3E4A3C"),
        g("translate(240 230)", f'<path d="M-50 0 L50 0 M-40 6 L40 -16 M-40 -16 L40 6" stroke="{BROWN}" stroke-width="12" stroke-linecap="round"/>', flame(0, -10, 1.2)),
        f'<circle cx="240" cy="190" r="90" fill="{ORANGE}" opacity="0.15"/>',
        g("translate(330 150) rotate(-35)", f'<line x1="0" y1="0" x2="0" y2="90" stroke="{BROWN}" stroke-width="5"/>', f'<rect x="-10" y="-22" width="20" height="24" rx="10" fill="{WHITE}" {S2}/>'),
        g("translate(150 150) rotate(30)", f'<line x1="0" y1="0" x2="0" y2="90" stroke="{BROWN}" stroke-width="5"/>', f'<rect x="-10" y="-22" width="20" height="24" rx="10" fill="#F7C6D3" {S2}/>'),
        text(240, 80, "Marshmallows!", 26, YELLOW, family="Arial, sans-serif"))
    d["malta_nachher"] = svg("#5A6A80",
        f'<path d="M0 120 Q120 100 200 130 L170 300 H0 Z" fill="#7A8AA0"/>',
        waves(150, "#4B6E92", "#9BB8D6"),
        f'<path d="M140 300 Q200 200 480 210 V300 Z" fill="#C9B07E" {S2}/>',
        g("translate(70 140) rotate(-20)", f'<path d="M-40 0 H60 L50 20 H-30 Z" fill="{BROWN_D}" {S2}/>', f'<line x1="10" y1="0" x2="20" y2="-50" stroke="{BROWN_D}" stroke-width="5"/>'),
        g("translate(280 270)", f'<path d="M-40 0 L40 0 M-30 6 L30 -12" stroke="{BROWN}" stroke-width="10" stroke-linecap="round"/>', flame(0, -6, 1.0)),
        person(390, 272, 0.95, "#8D5A2B", beard=GRAY, arms="left"),
        g("translate(342 196)", f'<path d="M0 0 Q-20 -6 -26 10 Q-30 26 -50 20 Q-60 16 -64 30" fill="none" stroke="{GREEN_D}" stroke-width="8" stroke-linecap="round"/>',
          f'<path d="M0 0 Q-20 -6 -26 10 Q-30 26 -50 20 Q-60 16 -64 30" fill="none" stroke="{INK}" stroke-width="2" stroke-dasharray="1 7"/>', f'<ellipse cx="-66" cy="34" rx="8" ry="6" fill="{GREEN_D}" {S2}/>'),
        person(200, 272, 0.7, RED, arms="wide", eyes=True), person(150, 280, 0.6, ORANGE, arms="pray"),
        "".join(f'<line x1="{x}" y1="{y}" x2="{x - 4}" y2="{y + 14}" stroke="#C7D5E6" stroke-width="2"/>' for x, y in ((40, 30), (120, 60), (220, 20), (300, 70), (420, 40), (460, 100))))

    return d


if __name__ == "__main__":
    import json
    import pathlib
    out = pathlib.Path(__file__).parent / "drawings"
    out.mkdir(exist_ok=True)
    for name, content in drawings().items():
        (out / f"{name}.svg").write_text(content, encoding="utf-8")
    ids = [s["id"] for s in json.loads((pathlib.Path(__file__).parent / "stories.json").read_text(encoding="utf-8"))]
    missing = [f"{i}_{k}" for i in ids for k in ("vorher", "nachher") if f"{i}_{k}" not in drawings()]
    print("fehlend:", missing)

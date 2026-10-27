"""Zeichnungen für die schweren Rätsel-Geschichten (stories_schwer.json).

Gleiches Prinzip wie drawings.py: "<id>_vorher" spielt mit dem Rätseltitel und
legt eine falsche Fährte, "<id>_nachher" zeigt die eigentliche Szene.
"""
from drawings import (
    BLUE, BROWN, BROWN_D, CREAM, GRAY, GRAY_D, GREEN, GREEN_D, INK, NIGHT, ORANGE, PURPLE, RED, S, S2, SAND, SKIN,
    SKIN2, SKY, STONE, W, WATER, WHITE, YELLOW, bush, cloud, flame, g, ground, jar, lamp, moon, person, palm, stars,
    stone, sun, svg, text, tree, wall, waves, zzz,
)

SANS = "Arial, sans-serif"
WOOD = "#B07A45"
GOLD = "#E8B830"
SILVER = "#C8CED6"


def tent(x, y, s=1.0, color="#C8A070", stripe="#9A6A3A"):
    return g(f"translate({x} {y}) scale({s})",
             f'<path d="M-90 0 L0 -100 L90 0 Z" fill="{color}" {S}/>',
             f'<path d="M-45 -50 L45 -50" stroke="{stripe}" stroke-width="6"/>',
             f'<path d="M0 -100 L-22 0 L22 0 Z" fill="#5A4030" {S2}/>')


def bed(x, y, w=200, color="#8A5A30", blanket=BLUE):
    return (f'<rect x="{x}" y="{y - 40}" width="{w}" height="40" rx="6" fill="{color}" {S}/>'
            f'<rect x="{x - 10}" y="{y - 80}" width="16" height="80" rx="4" fill="{color}" {S}/>'
            f'<path d="M{x + 30} {y - 40} Q{x + 40} {y - 70} {x + w / 2} {y - 66} Q{x + w - 30} {y - 70} {x + w} {y - 40} Z" fill="{blanket}" {S}/>')


def scroll(x, y, s=1.0, rot=0, lines=True):
    rows = "".join(f'<line x1="-26" y1="{yy}" x2="26" y2="{yy}" stroke="{GRAY_D}" stroke-width="3"/>' for yy in (-14, -4, 6, 16)) if lines else ""
    return g(f"translate({x} {y}) rotate({rot}) scale({s})",
             f'<rect x="-34" y="-26" width="68" height="52" fill="{CREAM}" {S2}/>', rows,
             f'<rect x="-42" y="-32" width="10" height="64" rx="5" fill="{WOOD}" {S2}/>',
             f'<rect x="32" y="-32" width="10" height="64" rx="5" fill="{WOOD}" {S2}/>')


def animal(x, y, s=1.0, color=GRAY, kind="esel", flip=False):
    """Einfaches Vierbeiner-Profil, Kopf rechts. kind: esel, kamel, rind, schaf."""
    sx = -s if flip else s
    legs = "".join(f'<line x1="{lx}" y1="-30" x2="{lx}" y2="0" stroke="{INK}" stroke-width="7" stroke-linecap="round"/>' for lx in (-36, -22, 22, 36))
    if kind == "kamel":
        body = f'<path d="M-50 -30 Q-50 -60 -24 -62 Q-14 -96 4 -64 Q20 -60 40 -40 L48 -30 Z" fill="{color}" {S}/>'
        head = f'<path d="M40 -40 Q54 -80 62 -92 Q76 -96 82 -88 L66 -82 Q60 -60 48 -30 Z" fill="{color}" {S}/>'
    elif kind == "schaf":
        body = f'<path d="M-46 -30 Q-58 -46 -42 -60 Q-30 -76 -8 -66 Q14 -78 32 -62 Q50 -52 42 -30 Z" fill="{WHITE}" {S}/>'
        head = f'<ellipse cx="50" cy="-56" rx="14" ry="10" fill="{GRAY_D}" {S2}/>'
    elif kind == "rind":
        body = f'<rect x="-50" y="-66" width="96" height="40" rx="14" fill="{color}" {S}/>'
        head = (f'<rect x="40" y="-76" width="30" height="28" rx="8" fill="{color}" {S}/>'
                f'<path d="M44 -76 Q36 -92 46 -96 M64 -76 Q72 -92 62 -96" fill="none" stroke="{INK}" stroke-width="4"/>')
    else:
        body = f'<rect x="-48" y="-62" width="90" height="36" rx="16" fill="{color}" {S}/>'
        head = (f'<path d="M34 -54 L50 -84 Q70 -88 72 -74 L56 -48 Z" fill="{color}" {S}/>'
                f'<path d="M50 -84 L44 -104 L56 -86 M58 -86 L60 -106 L64 -84" fill="{color}" {S2}/>')
    eye = f'<circle cx="{64 if kind != "schaf" else 54}" cy="{-74 if kind == "esel" else (-86 if kind == "kamel" else (-66 if kind == "rind" else -58))}" r="2.5" fill="{INK}"/>'
    return g(f"translate({x} {y}) scale({sx} {s})", legs, body, head, eye)


def table(x, y, w=240, color=WOOD):
    return (f'<rect x="{x}" y="{y}" width="{w}" height="14" rx="4" fill="{color}" {S}/>'
            f'<line x1="{x + 20}" y1="{y + 14}" x2="{x + 20}" y2="{y + 60}" {S}/><line x1="{x + w - 20}" y1="{y + 14}" x2="{x + w - 20}" y2="{y + 60}" {S}/>')


def bubble(x, y, w, t, size=16, color=INK, fill=WHITE):
    h = size + 18
    return (f'<path d="M{x} {y} h{w} v{h} h-{w - 30} l-12 12 v-12 h-18 Z" fill="{fill}" {S2}/>'
            + text(x + w / 2, y + h / 2 + size / 3, t, size, color, family=SANS))


def ark(x, y, s=1.0):
    return g(f"translate({x} {y}) scale({s})",
             f'<rect x="-50" y="-40" width="100" height="40" fill="{GOLD}" {S}/>',
             f'<rect x="-56" y="-46" width="112" height="10" fill="{GOLD}" {S2}/>',
             f'<path d="M-40 -46 Q-44 -70 -20 -66 L-14 -46 Z M40 -46 Q44 -70 20 -66 L14 -46 Z" fill="{GOLD}" {S2}/>',
             f'<line x1="-80" y1="-20" x2="80" y2="-20" stroke="{BROWN_D}" stroke-width="6" stroke-linecap="round"/>')


def drawings():
    d = {}

    # --- Jiftach ----------------------------------------------------------
    d["s_jiftach_vorher"] = svg(SKY, ground(240, "#E8D9B5"),
        f'<rect x="170" y="70" width="140" height="170" fill="#8A5A30" {S}/>', f'<circle cx="290" cy="160" r="6" fill="{GOLD}" {S2}/>',
        f'<rect x="150" y="240" width="180" height="22" rx="4" fill="{GREEN_D}" {S2}/>', text(240, 257, "WILLKOMMEN", 15, WHITE, family=SANS),
        "".join(f'<path d="M{x} 60 l10 -24 l10 24 Z" fill="{c}" {S2}/>' for x, c in ((60, RED), (90, YELLOW), (360, BLUE), (390, ORANGE))),
        f'<path d="M40 60 Q120 80 200 50 M280 50 Q360 80 440 60" fill="none" stroke="{INK}" stroke-width="2"/>')
    d["s_jiftach_nachher"] = svg(SKY, ground(240),
        f'<rect x="330" y="90" width="120" height="150" fill="{STONE}" {S}/>', f'<rect x="360" y="150" width="50" height="90" fill="#5A4030" {S2}/>',
        person(150, 250, 1.0, GRAY_D, beard=BROWN_D, arms="wide"),
        f'<path d="M140 190 l-6 26 M160 190 l6 26" stroke="{INK}" stroke-width="3"/>',
        person(300, 252, 0.8, PURPLE, hair=BROWN_D, arms="up"),
        f'<circle cx="324" cy="150" r="14" fill="{YELLOW}" {S2}/>', text(350, 120, "♪", 30, PURPLE), text(270, 110, "♫", 26, PURPLE))

    # --- Achan ------------------------------------------------------------
    d["s_achan_vorher"] = svg(CREAM, f'<rect x="0" y="220" width="{W}" height="80" fill="#D8C8A8"/>',
        f'<rect x="60" y="40" width="160" height="200" fill="{WHITE}" {S}/>',
        "".join(f'<rect x="80" y="{60 + i * 36}" width="18" height="18" fill="{WHITE}" {S2}/><line x1="110" y1="{69 + i * 36}" x2="200" y2="{69 + i * 36}" stroke="{GRAY_D}" stroke-width="3"/>' for i in range(5)),
        "".join(f'<path d="M83 {68 + i * 36} l6 6 l10 -12" fill="none" stroke="{GREEN_D}" stroke-width="4"/>' for i in range(4)),
        text(140, 32, "INVENTUR", 20, INK, family=SANS),
        *[f'<rect x="{x}" y="{y}" width="60" height="44" fill="#C9A06A" {S2}/>' for x, y in ((280, 176), (350, 176), (315, 132))],
        text(420, 120, "?", 60, RED))
    d["s_achan_nachher"] = svg(SKY, ground(220),
        tent(240, 220, 1.2), f'<ellipse cx="240" cy="258" rx="80" ry="22" fill="#7A5A3A" {S2}/>',
        f'<rect x="200" y="240" width="40" height="16" fill="{GOLD}" {S2}/>', f'<circle cx="262" cy="250" r="8" fill="{SILVER}" {S2}/><circle cx="276" cy="256" r="8" fill="{SILVER}" {S2}/>',
        f'<path d="M180 258 q20 -24 40 -6" fill="{RED}" {S2}/>',
        person(100, 270, 0.9, GREEN_D, beard=BROWN_D, arms="front"),
        g("translate(118 220) rotate(30)", f'<line x1="0" y1="0" x2="0" y2="60" stroke="{BROWN}" stroke-width="6"/>', f'<path d="M-12 60 h24 l-4 16 h-16 Z" fill="{GRAY}" {S2}/>'),
        person(380, 275, 0.85, BLUE, beard=GRAY, arms="left", flip=True))

    # --- Usa --------------------------------------------------------------
    d["s_usa_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        f'<rect x="80" y="150" width="120" height="80" fill="{WOOD}" {S}/>',
        g("translate(250 150) rotate(30)", f'<path d="M-20 0 Q-34 -30 -16 -60 L16 -60 Q34 -30 20 0 Z" fill="{BLUE}" {S}/>', f'<path d="M-10 -20 h20" stroke="{WHITE}" stroke-width="4"/>'),
        person(360, 260, 1.0, ORANGE, arms="left", flip=False),
        f'<path d="M236 104 q-10 -10 -4 -20 M268 108 q10 -14 4 -24" fill="none" stroke="{INK}" stroke-width="3"/>',
        text(360, 70, "Hoppla!", 26, RED, family=SANS))
    d["s_usa_nachher"] = svg(SKY, ground(230),
        g("translate(220 230)", f'<rect x="-80" y="-50" width="160" height="20" fill="{WOOD}" {S}/>',
          f'<circle cx="-50" cy="-20" r="20" fill="{BROWN}" {S}/><circle cx="50" cy="-20" r="20" fill="{BROWN}" {S}/>'),
        g("translate(220 180) rotate(-8)", ark(0, 0, 0.9)),
        animal(390, 236, 0.9, "#B07040", "rind"),
        f'<path d="M100 240 l120 -10" stroke="{INK}" stroke-width="3"/>',
        g("translate(110 240) rotate(80)", person(0, 0, 0.8, GREEN_D, beard=BROWN_D, arms="up", eyes=False)),
        person(60, 240, 0.7, PURPLE, arms="wide"))

    # --- Endor ------------------------------------------------------------
    d["s_endor_vorher"] = svg(NIGHT, stars([(40, 40), (120, 30), (420, 50), (380, 110)]), moon(420, 60),
        f'<rect x="0" y="230" width="{W}" height="70" fill="#3A3550"/>', f'<rect x="150" y="200" width="180" height="30" fill="{WOOD}" {S}/>',
        g("translate(240 200)", f'<path d="M-50 0 L-40 -40 H40 L50 0 Z" fill="{RED}" {S}/>',
          f'<path d="M-50 -46 Q0 -70 50 -46 L42 -36 Q0 -54 -42 -36 Z" fill="{RED}" {S}/>', f'<circle cx="0" cy="-20" r="14" fill="{CREAM}" {S2}/>'),
        f'<path d="M290 180 q20 -10 10 -30 q-10 -20 10 -40" fill="none" stroke="{INK}" stroke-width="4"/>',
        text(360, 160, "RING!", 24, YELLOW, family=SANS), text(140, 150, "03:00", 22, WHITE, family=SANS))
    d["s_endor_nachher"] = svg("#2A2540", f'<rect x="0" y="240" width="{W}" height="60" fill="#3A3550"/>',
        f'<circle cx="250" cy="130" r="110" fill="#8E86B8" opacity="0.25"/>',
        g("translate(250 230)", f'<path d="M-30 0 Q-40 -60 -20 -100 Q0 -130 20 -100 Q40 -60 30 0 Z" fill="#D8D4EA" opacity="0.85" {S2}/>',
          f'<circle cx="0" cy="-110" r="16" fill="#E8E4F4" opacity="0.9" {S2}/>', f'<path d="M-10 -104 Q0 -84 10 -104" fill="#E8E4F4" {S2}/>'),
        person(110, 260, 0.95, GRAY_D, beard=BROWN_D, head_cover="#4A4060", arms="front"),
        person(390, 262, 0.85, PURPLE, head_cover="#5A2A4A", arms="up", flip=True),
        flame(250, 262, 0.6))

    # --- Abigajil ---------------------------------------------------------
    d["s_abigajil_vorher"] = svg(SKY, sun(410, 60, 30),
        f'<rect x="0" y="220" width="{W}" height="80" fill="#D8C8A8"/>', bed(60, 240, 220),
        g("translate(120 186)", f'<circle cx="0" cy="0" r="16" fill="{SKIN}" {S}/>', f'<rect x="-22" y="-26" width="44" height="12" rx="4" fill="{WHITE}" {S2}/>'),
        f'<rect x="340" y="190" width="18" height="50" rx="6" fill="{GREEN_D}" {S2}/><rect x="370" y="200" width="16" height="40" rx="6" fill="{GREEN_D}" {S2}/>',
        text(240, 80, "Aua, mein Kopf …", 24, INK, family=SANS))
    d["s_abigajil_nachher"] = svg(SKY, ground(230),
        animal(120, 250, 0.9, GRAY, "esel"), animal(220, 250, 0.9, GRAY_D, "esel"),
        f'<rect x="90" y="176" width="60" height="22" rx="6" fill="{ORANGE}" {S2}/><rect x="190" y="176" width="60" height="22" rx="6" fill="{BROWN}" {S2}/>',
        person(300, 262, 0.85, PURPLE, head_cover=YELLOW, arms="pray"),
        person(400, 262, 1.0, RED, beard=BROWN_D, arms="left", flip=True),
        f'<path d="M430 200 L460 140" stroke="{GRAY_D}" stroke-width="5"/>')

    # --- Jaël -------------------------------------------------------------
    d["s_jael_vorher"] = svg(NIGHT, stars([(60, 40), (140, 70), (400, 30)]), moon(400, 70, 26),
        f'<rect x="0" y="230" width="{W}" height="70" fill="#3E3A55"/>', f'<rect x="140" y="214" width="200" height="16" fill="{WOOD}" {S2}/>',
        g("translate(240 214)", f'<path d="M-30 0 L-26 -90 H26 L30 0 Z" fill="{WHITE}" opacity="0.9" {S}/>', f'<rect x="-26" y="-60" width="52" height="56" fill="{CREAM}"/>'),
        f'<path d="M224 110 q8 -12 0 -24 M248 110 q8 -12 0 -24" fill="none" stroke="{WHITE}" stroke-width="3"/>',
        zzz(330, 120, WHITE), text(110, 140, "Gute Nacht!", 22, YELLOW, family=SANS))
    d["s_jael_nachher"] = svg(SKY, ground(240),
        tent(300, 240, 1.3, "#B89060", "#7A5A3A"),
        g("translate(240 252)", f'<path d="M-90 0 Q-60 -26 30 -20 L60 -6 Q50 10 -80 8 Z" fill="{RED}" {S}/>', f'<circle cx="74" cy="-10" r="15" fill="{SKIN2}" {S}/>'),
        zzz(330, 210),
        person(140, 250, 0.9, PURPLE, head_cover=GREEN_D, arms="right"),
        g("translate(186 172) rotate(20)", f'<line x1="0" y1="0" x2="0" y2="40" stroke="{BROWN}" stroke-width="6"/>', f'<rect x="-14" y="-12" width="28" height="14" rx="3" fill="{GRAY_D}" {S2}/>'),
        jar(70, 250, 0.6, fill_top=WHITE))

    # --- Abimelech --------------------------------------------------------
    d["s_abimelech_vorher"] = svg(SKY, cloud(80, 50), f'<rect x="260" y="20" width="200" height="280" fill="{CREAM}" {S}/>',
        *[f'<rect x="{x}" y="{y}" width="44" height="50" fill="{SKY}" {S2}/>' for x, y in ((290, 50), (370, 50), (290, 150), (370, 150))],
        f'<rect x="250" y="210" width="80" height="10" fill="{GRAY_D}" {S2}/>',
        g("translate(200 170) rotate(-20)", f'<path d="M-16 -20 h32 l-6 28 h-20 Z" fill="#C0603A" {S2}/>', f'<path d="M-4 -20 q-12 -20 4 -30 q14 10 0 30" fill="{GREEN}" {S2}/>'),
        f'<path d="M210 140 l6 -10 M190 136 l-6 -10" stroke="{INK}" stroke-width="3"/>', person(170, 290, 0.8, BLUE, arms="up"),
        text(110, 130, "Achtung!", 24, RED, family=SANS))
    d["s_abimelech_nachher"] = svg(SKY, ground(250),
        wall(250, 100, 140, 150, STONE, 4), f'<rect x="240" y="90" width="160" height="16" fill="{STONE}" {S2}/>',
        person(300, 92, 0.6, PURPLE, head_cover=YELLOW, arms="front"),
        f'<circle cx="230" cy="150" r="22" fill="{GRAY}" {S}/><circle cx="230" cy="150" r="6" fill="{INK}"/>',
        f'<path d="M248 124 l-8 10 M256 140 l-10 4" stroke="{INK}" stroke-width="3"/>',
        person(190, 260, 1.0, RED, beard=BROWN_D, arms="up"), flame(320, 252, 0.6),
        person(90, 262, 0.75, GREEN_D, arms="front"))

    # --- Elisas Gebeine ---------------------------------------------------
    d["s_elisa_grab_vorher"] = svg(SKY, ground(240, "#D8E6C0"), sun(60, 50),
        *[person(x, 250, 0.75, c, arms=a) for x, c, a in ((150, RED, "wide"), (250, BLUE, "left"), (350, GREEN_D, "up"))],
        "".join(f'<path d="M{x + 30} {y} h30 M{x + 34} {y + 10} h22" stroke="{GRAY_D}" stroke-width="3"/>' for x, y in ((150, 170), (250, 170), (350, 170))),
        text(240, 60, "Schnell weg!", 28, INK, family=SANS))
    d["s_elisa_grab_nachher"] = svg(SKY, ground(200, "#C9B48E"),
        f'<path d="M80 300 Q80 200 240 200 Q400 200 400 300 Z" fill="#6B5040" {S}/>',
        f'<path d="M140 270 l40 -6 M150 284 l26 4 M300 276 l40 -8" stroke="{CREAM}" stroke-width="8" stroke-linecap="round"/>',
        f'<circle cx="320" cy="264" r="12" fill="{CREAM}" {S2}/>',
        person(240, 280, 0.95, WHITE, beard=False, arms="up"),
        f'<path d="M200 170 l-10 -10 M280 170 l10 -10 M240 150 v-14" stroke="{YELLOW}" stroke-width="4" stroke-linecap="round"/>',
        person(440, 200, 0.6, ORANGE, arms="wide"), person(40, 200, 0.6, GREEN_D, arms="wide"))

    # --- Vier Aussätzige --------------------------------------------------
    d["s_aussaetzige_vorher"] = svg("#2F6B4A", f'<ellipse cx="240" cy="170" rx="210" ry="110" fill="#2E8A55" {S}/>',
        *[g(f"translate({x} {y})", f'<circle r="22" fill="{c}" {S2}/>', f'<circle r="12" fill="none" stroke="{WHITE}" stroke-width="3" stroke-dasharray="4 4"/>') for x, y, c in ((140, 150, RED), (175, 170, BLUE), (150, 195, "#222"))],
        f'<rect x="250" y="120" width="60" height="86" rx="6" fill="{WHITE}" {S2}/>', text(280, 172, "A", 30, RED),
        f'<rect x="320" y="130" width="60" height="86" rx="6" fill="{WHITE}" {S2}/>', text(350, 182, "♠", 30, INK),
        text(240, 290, "ALL IN", 26, YELLOW, family=SANS))
    d["s_aussaetzige_nachher"] = svg(SKY, ground(230),
        tent(130, 230, 0.9), tent(360, 230, 0.9, "#B8A080"),
        f'<rect x="230" y="200" width="40" height="30" fill="{GOLD}" {S2}/>', jar(290, 230, 0.6), f'<ellipse cx="210" cy="226" rx="18" ry="8" fill="{SILVER}" {S2}/>',
        animal(440, 236, 0.6, BROWN, "esel"),
        *[person(x, 290, 0.6, c, arms=a, head_cover=GRAY) for x, c, a in ((150, "#C8B898", "wide"), (210, "#B8A888", "up"), (270, "#C8B898", "wide"), (330, "#B8A888", "up"))])

    # --- Tod im Topf ------------------------------------------------------
    d["s_topf_vorher"] = svg(CREAM, f'<rect x="0" y="210" width="{W}" height="90" fill="#E0E0E8"/>',
        f'<rect x="40" y="40" width="160" height="100" rx="8" fill="{GRAY_D}" {S}/>', f'<rect x="52" y="52" width="136" height="76" fill="#9BD0E8"/>',
        text(120, 100, "TV", 24, WHITE, family=SANS),
        person(320, 230, 1.0, WHITE, arms="front"),
        f'<path d="M296 112 Q296 92 320 94 Q344 92 344 112 Z" fill="{WHITE}" {S2}/>',
        f'<rect x="250" y="190" width="140" height="20" fill="{GRAY}" {S2}/>', text(320, 50, "Heute: Wildkräuter", 18, INK, family=SANS))
    d["s_topf_nachher"] = svg(SKY, ground(240),
        g("translate(240 230)", f'<path d="M-70 -50 H70 L60 10 H-60 Z" fill="{GRAY_D}" {S}/>', f'<ellipse cx="0" cy="-50" rx="70" ry="12" fill="#7A9A40" {S2}/>'),
        flame(220, 262, 0.5), flame(260, 262, 0.5),
        f'<path d="M210 170 l-6 -18 M240 166 v-20 M270 170 l6 -18" stroke="{GREEN_D}" stroke-width="4"/>',
        person(370, 250, 0.95, GRAY_D, beard=GRAY, arms="left"),
        "".join(f'<circle cx="{x}" cy="{y}" r="3" fill="{WHITE}"/>' for x, y in ((300, 150), (290, 162), (280, 158), (270, 170))),
        person(110, 252, 0.8, GREEN_D, arms="up"), text(110, 110, "!!", 30, RED))

    # --- Hiskia / Sonnenuhr -----------------------------------------------
    d["s_sonnenuhr_vorher"] = svg(SKY,
        f'<circle cx="240" cy="150" r="110" fill="{WHITE}" {S}/>',
        "".join(f'<line x1="{240 + 92 * __import__("math").sin(i * 0.5236):.0f}" y1="{150 - 92 * __import__("math").cos(i * 0.5236):.0f}" x2="{240 + 102 * __import__("math").sin(i * 0.5236):.0f}" y2="{150 - 102 * __import__("math").cos(i * 0.5236):.0f}" stroke="{INK}" stroke-width="4"/>' for i in range(12)),
        f'<line x1="240" y1="150" x2="240" y2="80" stroke="{INK}" stroke-width="6" stroke-linecap="round"/><line x1="240" y1="150" x2="290" y2="150" stroke="{INK}" stroke-width="5" stroke-linecap="round"/>',
        f'<path d="M380 80 A160 160 0 0 0 380 220" fill="none" stroke="{RED}" stroke-width="5"/><path d="M372 228 l10 -12 l6 14 Z" fill="{RED}"/>',
        text(240, 290, "−1 Stunde", 20, RED, family=SANS))
    d["s_sonnenuhr_nachher"] = svg(SKY, sun(70, 60, 30), ground(250),
        *[f'<rect x="{150 + i * 30}" y="{250 - (i + 1) * 18}" width="{330 - 150 - i * 30}" height="18" fill="{STONE}" {S2}/>' for i in range(8)],
        f'<path d="M150 250 L150 232 L300 232 L330 214 L330 250 Z" fill="#4A4A60" opacity="0.35"/>',
        f'<path d="M290 120 q-30 -20 -60 0" fill="none" stroke="{RED}" stroke-width="4"/><path d="M228 112 l4 14 l10 -10 Z" fill="{RED}"/>',
        person(400, 250, 0.85, PURPLE, beard=GRAY, head_cover=GOLD, arms="pray"))

    # --- Gesetzbuch -------------------------------------------------------
    d["s_gesetzbuch_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        f'<rect x="120" y="120" width="240" height="110" fill="#C9A06A" {S}/>', f'<path d="M120 120 l40 -30 h160 l40 30" fill="#D8B07A" {S}/>',
        text(240, 190, "FUNDBÜRO", 26, INK, family=SANS),
        f'<path d="M160 100 q10 -30 30 -10" fill="{RED}" {S2}/>', f'<circle cx="300" cy="96" r="14" fill="{BLUE}" {S2}/>',
        g("translate(220 80) rotate(-20)", f'<rect x="-8" y="-30" width="16" height="40" rx="4" fill="{GREEN}" {S2}/>'))
    d["s_gesetzbuch_nachher"] = svg(SKY, wall(40, 40, 400, 200, STONE, 5), f'<rect x="0" y="240" width="{W}" height="60" fill="#D8C8A8"/>',
        f'<rect x="200" y="120" width="80" height="60" fill="#5A4030" {S2}/>', scroll(240, 150, 0.8),
        f'<path d="M210 110 l-10 -12 M240 104 v-16 M270 110 l10 -12" stroke="{YELLOW}" stroke-width="4"/>',
        person(120, 260, 0.9, BROWN, arms="up"), person(360, 260, 0.9, WHITE, beard=GRAY, head_cover=BLUE, arms="front", flip=True),
        g("translate(80 220) rotate(-30)", f'<line x1="0" y1="0" x2="0" y2="40" stroke="{BROWN}" stroke-width="5"/>', f'<rect x="-12" y="-6" width="24" height="10" fill="{GRAY_D}" {S2}/>'))

    # --- Schlaflose Nacht -------------------------------------------------
    d["s_schlaflos_vorher"] = svg(NIGHT, stars([(40, 30), (440, 40), (400, 100)]), moon(80, 60),
        f'<rect x="0" y="230" width="{W}" height="70" fill="#3A3550"/>', bed(110, 250, 260, "#8A5A30", "#6A8AC0"),
        g("translate(330 180)", f'<circle cx="0" cy="0" r="22" fill="#B07A45" {S}/>', f'<circle cx="-16" cy="-18" r="9" fill="#B07A45" {S2}/><circle cx="16" cy="-18" r="9" fill="#B07A45" {S2}/>',
          f'<circle cx="-7" cy="-3" r="2.5" fill="{INK}"/><circle cx="7" cy="-3" r="2.5" fill="{INK}"/>'),
        g("translate(220 150)", f'<path d="M-50 0 L0 -10 L50 0 L50 40 L0 30 L-50 40 Z" fill="{RED}" {S}/>', f'<line x1="0" y1="-10" x2="0" y2="30" stroke="{INK}" stroke-width="3"/>'),
        text(220, 90, "Es war einmal …", 22, YELLOW, family=SANS))
    d["s_schlaflos_nachher"] = svg(SKY, ground(240),
        f'<rect x="20" y="60" width="120" height="180" fill="{CREAM}" {S}/>', f'<path d="M20 60 l60 -30 l60 30" fill="{RED}" {S}/>',
        animal(260, 250, 1.1, WHITE, "esel"),
        person(250, 200, 0.75, PURPLE, beard=GRAY, head_cover=GOLD, arms="up"),
        person(380, 260, 0.9, RED, beard="#222", arms="left", flip=True),
        f'<path d="M380 120 h90 v34 h-60 l-12 12 v-12 h-18 Z" fill="{WHITE}" {S2}/>', text(425, 143, "Ehre ihm!", 14, INK, family=SANS))

    # --- Nehemia ----------------------------------------------------------
    d["s_nehemia_vorher"] = svg(SKY, ground(240, "#D8C8A8"),
        f'<path d="M140 120 L240 30 L340 120 Z" fill="{YELLOW}" {S}/>', text(240, 105, "!", 56, INK),
        g("translate(240 210)", f'<path d="M-60 0 Q-60 -50 0 -54 Q60 -50 60 0 Z" fill="{ORANGE}" {S}/>', f'<rect x="-76" y="-4" width="152" height="12" rx="6" fill="{ORANGE}" {S}/>'),
        text(240, 280, "Schutzhelm tragen!", 22, INK, family=SANS))
    d["s_nehemia_nachher"] = svg(SKY, ground(250),
        wall(40, 150, 300, 100, STONE, 4), f'<path d="M340 250 L340 190 L380 220 L420 250 Z" fill="{STONE}" {S2}/>',
        person(180, 150, 0.85, BLUE, beard=BROWN_D, arms="wide"),
        g("translate(144 76) rotate(-40)", f'<line x1="0" y1="0" x2="0" y2="-50" stroke="{SILVER}" stroke-width="6" stroke-linecap="round"/>', f'<line x1="-10" y1="0" x2="10" y2="0" stroke="{INK}" stroke-width="5"/>'),
        g("translate(220 74) rotate(30)", f'<path d="M0 0 l18 -8 l-4 18 Z" fill="{GRAY}" {S2}/>'),
        person(420, 260, 0.8, GREEN_D, arms="up"),
        f'<path d="M440 150 q20 -20 30 -40 l-12 0 Z" fill="{GOLD}" {S2}/>')

    # --- Totengebeine -----------------------------------------------------
    d["s_totenfeld_vorher"] = svg(CREAM, f'<rect x="0" y="200" width="{W}" height="100" fill="#C9B08A"/>',
        f'<rect x="190" y="70" width="100" height="70" fill="{WOOD}" {S}/>', person(240, 120, 0.7, GRAY_D, arms="wide"),
        *[f'<rect x="{x}" y="{y}" width="80" height="20" rx="4" fill="#8A5A30" {S2}/>' for x in (60, 200, 340) for y in (200, 240)],
        text(240, 40, "Hallo? Hört mich jemand?", 22, INK, family=SANS))
    d["s_totenfeld_nachher"] = svg("#E8DDC8", ground(220, "#C9B48E"),
        "".join(f'<path d="M{x} {y} l30 -4" stroke="{CREAM}" stroke-width="9" stroke-linecap="round"/><path d="M{x} {y} l30 -4" stroke="{INK}" stroke-width="1"/>' for x, y in ((40, 260), (100, 280), (380, 270), (420, 250))),
        f'<circle cx="80" cy="250" r="10" fill="{CREAM}" {S2}/><circle cx="430" cy="280" r="10" fill="{CREAM}" {S2}/>',
        *[person(x, 240, 0.65, c, arms=a, eyes=True) for x, c, a in ((170, "#B8C0C8", "up"), (230, GREEN_D, "wide"), (300, ORANGE, "up"))],
        person(390, 210, 0.75, PURPLE, beard=GRAY, arms="wide", flip=True),
        f'<path d="M20 80 q40 -20 80 0 t80 0" fill="none" stroke="{GRAY_D}" stroke-width="3" stroke-dasharray="8 6"/>',
        f'<path d="M300 60 q40 -20 80 0 t80 0" fill="none" stroke="{GRAY_D}" stroke-width="3" stroke-dasharray="8 6"/>')

    # --- Jeremia in der Zisterne ------------------------------------------
    d["s_zisterne_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        g("translate(240 230)", f'<path d="M-90 0 L-70 -110 H70 L90 0 Z" fill="{GREEN_D}" {S}/>', text(0, -50, "ALTKLEIDER", 18, WHITE, family=SANS),
          f'<rect x="-40" y="-100" width="80" height="12" fill="{INK}"/>'),
        f'<path d="M80 230 q-10 -40 20 -40 q30 0 20 40 Z" fill="{RED}" {S2}/>', f'<path d="M370 230 q0 -30 30 -36 q30 6 30 36 Z" fill="{BLUE}" {S2}/>',
        f'<path d="M110 120 l20 -10 l-6 24 Z" fill="{YELLOW}" {S2}/>')
    d["s_zisterne_nachher"] = svg(SKY, ground(120, "#C9B48E"),
        f'<rect x="170" y="120" width="140" height="180" fill="#5A4636" {S}/>', f'<rect x="170" y="250" width="140" height="50" fill="#3E3024"/>',
        g("translate(240 240)", person(0, 0, 0.75, GRAY_D, beard=GRAY, arms="up")),
        f'<path d="M218 160 L200 40 M262 160 L280 40" stroke="{BROWN}" stroke-width="4"/>',
        f'<path d="M210 166 q8 -8 16 0 M254 166 q8 -8 16 0" fill="{CREAM}" stroke="{INK}" stroke-width="2"/>',
        person(120, 124, 0.85, "#E0C060", skin=SKIN2, hair="#222", arms="right"),
        person(360, 124, 0.75, BLUE, arms="left", flip=True), person(420, 124, 0.7, GREEN_D, arms="left", flip=True))

    # --- Rebekka ----------------------------------------------------------
    d["s_rebekka_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#C8D0D8"/>',
        table(110, 170, 260), person(150, 230, 0.8, BLUE, beard=GRAY, arms="front"), person(330, 230, 0.8, GRAY_D, hair="#222", arms="front", flip=True),
        f'<rect x="220" y="150" width="40" height="20" fill="{WHITE}" {S2}/>', f'<rect x="300" y="150" width="20" height="20" rx="4" fill="{WHITE}" {S2}/>',
        text(240, 60, "Bewerbung", 26, INK, family=SANS), text(240, 90, "Warum sollten wir Sie nehmen?", 16, GRAY_D, family=SANS))
    d["s_rebekka_nachher"] = svg(SKY, sun(420, 50), ground(240),
        f'<ellipse cx="200" cy="240" rx="56" ry="16" fill="{STONE}" {S}/><rect x="146" y="200" width="108" height="40" fill="{STONE}" {S}/>',
        f'<ellipse cx="200" cy="200" rx="54" ry="12" fill="{WATER}" {S2}/>',
        person(270, 250, 0.85, RED, head_cover=YELLOW, arms="front"), jar(296, 194, 0.5),
        animal(400, 250, 0.9, "#D8B070", "kamel"), animal(90, 250, 0.8, "#C8A060", "kamel", flip=True),
        person(160, 290, 0.7, GRAY_D, beard=GRAY, arms="pray"))

    # --- Josefs Becher ----------------------------------------------------
    d["s_becher_vorher"] = svg("#E0E4EA", f'<rect x="0" y="210" width="{W}" height="90" fill="#B8C0C8"/>',
        f'<rect x="120" y="80" width="220" height="140" fill="{GRAY_D}" {S}/>', f'<rect x="140" y="100" width="180" height="90" fill="#3A6A8A"/>',
        g("translate(230 150)", f'<rect x="-50" y="-26" width="100" height="52" rx="6" fill="none" stroke="#9BD0E8" stroke-width="4"/>',
          f'<path d="M-10 -10 h20 l-4 20 h-12 Z" fill="none" stroke="{RED}" stroke-width="4"/>'),
        f'<rect x="0" y="200" width="{W}" height="14" fill="{INK}"/>', person(400, 230, 0.8, BLUE, head_cover=BLUE, arms="front", flip=True),
        text(230, 60, "Sicherheitskontrolle", 20, INK, family=SANS))
    d["s_becher_nachher"] = svg(SKY, ground(230),
        g("translate(200 240)", f'<path d="M-40 0 Q-50 -60 -30 -70 H30 Q50 -60 40 0 Z" fill="#C8A878" {S}/>'),
        g("translate(200 160)", f'<path d="M-16 0 h32 l-6 26 h-20 Z M-4 26 h8 v10 h-8 Z M-12 36 h24" fill="{SILVER}" {S2}/>'),
        f'<path d="M170 150 l-10 -10 M230 150 l10 -10 M200 140 v-14" stroke="{YELLOW}" stroke-width="4"/>',
        person(80, 250, 0.9, "#7A3A8A", beard="#222", arms="right"), person(320, 250, 0.7, GREEN, arms="wide"),
        person(400, 252, 0.9, ORANGE, beard=BROWN_D, arms="up"))

    # --- Amalek -----------------------------------------------------------
    d["s_amalek_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#C8D0D8"/>',
        person(240, 240, 1.1, RED, arms="up"),
        f'<rect x="150" y="96" width="180" height="10" fill="{GRAY_D}" {S2}/>', f'<rect x="130" y="80" width="20" height="42" rx="4" fill="{INK}"/><rect x="330" y="80" width="20" height="42" rx="4" fill="{INK}"/>',
        f'<path d="M200 70 q-6 -14 4 -20 M282 70 q6 -14 -4 -20" fill="none" stroke="{WATER}" stroke-width="3"/>',
        text(240, 290, "Noch eine Wiederholung!", 20, INK, family=SANS))
    d["s_amalek_nachher"] = svg(SKY, sun(420, 230, 30),
        f'<path d="M0 300 L0 230 Q120 120 240 120 Q360 120 480 230 L480 300 Z" fill="#B8A070" {S}/>',
        stone(240, 130, 26, 12), person(240, 124, 0.75, GRAY_D, beard=GRAY, arms="up"),
        f'<line x1="268" y1="40" x2="282" y2="-10" stroke="{BROWN}" stroke-width="5"/>',
        person(190, 140, 0.6, BLUE, beard=GRAY, arms="right"), person(290, 140, 0.6, GREEN_D, beard=BROWN_D, arms="left", flip=True),
        *[person(x, 296, 0.5, c, arms="up") for x, c in ((80, BLUE), (130, BLUE), (360, RED), (410, RED))])

    # --- Aarons Stab ------------------------------------------------------
    d["s_aaronstab_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        g("translate(240 160)", f'<rect x="-60" y="-80" width="120" height="160" rx="8" fill="{GREEN}" {S}/>',
          f'<circle cx="0" cy="-20" r="34" fill="{YELLOW}" {S2}/>', text(0, 50, "Samen", 22, INK, family=SANS)),
        g("translate(380 200)", f'<rect x="-30" y="-10" width="60" height="40" fill="#C0603A" {S2}/>', f'<path d="M0 -10 q-20 -30 0 -50 q20 20 0 50" fill="{GREEN}" {S2}/>'),
        text(110, 120, "Über", 22, INK, family=SANS), text(110, 150, "Nacht?", 22, INK, family=SANS))
    d["s_aaronstab_nachher"] = svg("#E8E0D0", f'<rect x="0" y="240" width="{W}" height="60" fill="#C9B48E"/>',
        *[f'<line x1="{x}" y1="250" x2="{x + 4}" y2="110" stroke="{BROWN}" stroke-width="7" stroke-linecap="round"/>' for x in (70, 110, 150, 330, 370, 410)],
        f'<line x1="240" y1="250" x2="240" y2="80" stroke="{BROWN}" stroke-width="8" stroke-linecap="round"/>',
        f'<path d="M240 140 q-30 -10 -40 10 M240 110 q30 -10 40 10 M240 170 q30 0 34 20" fill="none" stroke="{GREEN_D}" stroke-width="4"/>',
        "".join(f'<circle cx="{x}" cy="{y}" r="9" fill="#F8D8E4" {S2}/><circle cx="{x}" cy="{y}" r="3" fill="{YELLOW}"/>' for x, y in ((200, 150), (280, 120), (240, 80), (270, 186))),
        "".join(f'<ellipse cx="{x}" cy="{y}" rx="6" ry="9" fill="#C8A060" {S2}/>' for x, y in ((214, 166), (290, 136), (226, 104))))

    # --- Dagon ------------------------------------------------------------
    d["s_dagon_vorher"] = svg("#ECE8E0", f'<rect x="0" y="240" width="{W}" height="60" fill="#B8A890"/>',
        f'<rect x="80" y="40" width="120" height="90" fill="#7AA0C0" {S}/>', f'<path d="M80 130 l40 -50 l30 30 l20 -20 l30 40 Z" fill="{GREEN_D}"/>',
        f'<rect x="300" y="200" width="100" height="40" fill="{STONE}" {S}/>', person(350, 200, 0.9, "#D8D0C0", skin="#D8D0C0", hair="#D8D0C0", arms="pray"),
        f'<path d="M80 240 v-40 M200 240 v-40" stroke="{RED}" stroke-width="3"/><path d="M80 210 h120" stroke="{RED}" stroke-width="5"/>',
        text(140, 30, "Museum", 18, INK, family=SANS))
    d["s_dagon_nachher"] = svg("#E8DCC4", f'<rect x="0" y="240" width="{W}" height="60" fill="#A89070"/>',
        f'<rect x="40" y="20" width="30" height="220" fill="{STONE}" {S2}/><rect x="410" y="20" width="30" height="220" fill="{STONE}" {S2}/>',
        ark(330, 220, 0.9),
        g("translate(170 250)", f'<path d="M-90 -10 Q-80 -34 -10 -30 L30 -24 Q40 -10 30 0 L-80 4 Z" fill="#B8B0A0" {S}/>',
          f'<path d="M30 -24 L80 -40 L70 -6 L30 0 Z" fill="#7AA0C0" {S}/>'),
        f'<circle cx="110" cy="200" r="16" fill="#B8B0A0" {S}/>', f'<path d="M240 270 l20 -6 M60 274 l16 0" stroke="{INK}" stroke-width="3"/>')

    # --- Saul sucht Eselinnen ---------------------------------------------
    d["s_eselinnen_vorher"] = svg(CREAM, f'<rect x="120" y="30" width="240" height="250" fill="{WHITE}" {S}/>',
        text(240, 80, "VERMISST", 36, RED, family=SANS),
        g("translate(240 170)", f'<circle cx="0" cy="0" r="44" fill="{ORANGE}" {S}/>', f'<path d="M-40 -20 l4 -40 l20 26 M40 -20 l-4 -40 l-20 26" fill="{ORANGE}" {S}/>',
          f'<circle cx="-14" cy="-4" r="4" fill="{INK}"/><circle cx="14" cy="-4" r="4" fill="{INK}"/>', f'<path d="M-30 10 h-20 M30 10 h20 M-30 18 h-20 M30 18 h20" stroke="{INK}" stroke-width="2"/>'),
        text(240, 250, "Tel. 0815", 18, GRAY_D, family=SANS))
    d["s_eselinnen_nachher"] = svg(SKY, ground(240), tree(420, 240, 0.7),
        person(180, 250, 1.2, BLUE, beard=BROWN_D, arms="left"),
        person(260, 250, 0.75, GRAY_D, beard=GRAY, arms="front", flip=True),
        person(90, 254, 0.75, GREEN_D, arms="down"),
        g("translate(260 160)", f'<path d="M-10 0 h20 l6 -26 h-32 Z" fill="{GOLD}" {S2}/>'),
        animal(360, 290, 0.6, GRAY, "esel"), animal(440, 290, 0.6, GRAY_D, "esel"))

    # --- Jonatans Pfeile --------------------------------------------------
    d["s_pfeile_vorher"] = svg("#2A2A3A", f'<rect x="60" y="60" width="360" height="180" rx="10" fill="#1A3A2A" {S}/>',
        text(240, 120, "··· — — — ···", 30, "#7AE0A0", family="monospace"),
        text(240, 180, "STRENG GEHEIM", 22, RED, family=SANS),
        g("translate(240 260)", f'<rect x="-50" y="-10" width="100" height="20" fill="{GRAY_D}" {S2}/>'))
    d["s_pfeile_nachher"] = svg(SKY, ground(240, "#D8E6C0"), stone(380, 236, 40, 16),
        person(120, 250, 1.0, PURPLE, beard=BROWN_D, arms="left"),
        f'<path d="M80 150 Q60 180 80 210" fill="none" stroke="{BROWN}" stroke-width="5"/>',
        f'<path d="M100 150 Q300 40 450 200" fill="none" stroke="{GRAY_D}" stroke-width="2" stroke-dasharray="6 6"/>',
        g("translate(450 210) rotate(60)", f'<line x1="0" y1="0" x2="0" y2="-40" stroke="{BROWN_D}" stroke-width="4"/>', f'<path d="M-6 0 l6 10 l6 -10 Z" fill="{GRAY}"/>'),
        person(300, 250, 0.55, ORANGE, arms="up"),
        f'<path d="M190 120 h100 v34 h-70 l-12 12 v-12 h-18 Z" fill="{WHITE}" {S2}/>', text(240, 143, "Weiter hinten!", 14, INK, family=SANS))

    # --- Michal -----------------------------------------------------------
    d["s_michal_vorher"] = svg("#2A2A44", f'<rect x="0" y="230" width="{W}" height="70" fill="#4A4060"/>',
        bed(110, 250, 260, "#8A5A30", "#5A7AB0"),
        f'<path d="M250 190 L420 110 L420 180 Z" fill="{YELLOW}" opacity="0.5"/>',
        f'<rect x="230" y="186" width="28" height="12" rx="4" fill="{GRAY_D}" {S2}/>',
        stars([(60, 40), (420, 40)]), text(240, 80, "Psst!", 26, YELLOW, family=SANS))
    d["s_michal_nachher"] = svg("#3A3A5A", stars([(40, 40), (100, 90)]),
        f'<rect x="200" y="0" width="280" height="300" fill="{CREAM}" {S}/>', f'<rect x="220" y="60" width="70" height="80" fill="#2A2A44" {S}/>',
        f'<line x1="250" y1="140" x2="240" y2="300" stroke="{BROWN}" stroke-width="4"/>',
        person(180, 300, 0.75, BLUE, beard=BROWN_D, arms="up"),
        bed(300, 280, 160, "#8A5A30", "#7A5AA0"), f'<circle cx="310" cy="226" r="14" fill="#8A7A6A" {S2}/>',
        f'<path d="M296 220 q-4 -14 14 -14 q16 0 14 14" fill="#5A4A3A" {S2}/>',
        person(255, 140, 0.55, RED, head_cover=YELLOW, arms="front"))

    # --- Nathans Gleichnis ------------------------------------------------
    d["s_schaf_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#C9A06A"/>',
        f'<rect x="120" y="150" width="240" height="80" fill="#8A5A30" {S}/>',
        g("translate(240 120) rotate(-30)", f'<rect x="-40" y="-14" width="80" height="28" rx="6" fill="{BROWN_D}" {S}/>', f'<rect x="-6" y="14" width="12" height="60" fill="{BROWN_D}" {S2}/>'),
        f'<rect x="200" y="200" width="80" height="20" fill="{BROWN_D}" {S2}/>', text(240, 60, "Ruhe im Saal!", 26, INK, family=SANS),
        text(400, 120, "§", 60, GRAY_D))
    d["s_schaf_nachher"] = svg(SKY, f'<rect x="0" y="240" width="{W}" height="60" fill="#C8B898"/>',
        f'<rect x="300" y="140" width="120" height="100" fill="{PURPLE}" {S}/>', person(360, 240, 0.95, RED, beard=BROWN_D, head_cover=GOLD, arms="front", flip=True),
        person(160, 250, 1.0, GRAY_D, beard=GRAY, arms="right"),
        animal(70, 254, 0.55, WHITE, "schaf"),
        f'<path d="M180 70 h140 v40 h-100 l-12 12 v-12 h-28 Z" fill="{WHITE}" {S2}/>', text(250, 97, "Du bist der Mann!", 16, RED, family=SANS))

    # --- Elia unter dem Ginster -------------------------------------------
    d["s_ginster_vorher"] = svg("#E8ECF0", f'<rect x="0" y="230" width="{W}" height="70" fill="#B8C0C8"/>',
        table(100, 170, 280, GRAY), f'<rect x="250" y="110" width="90" height="60" rx="4" fill="{GRAY_D}" {S2}/><rect x="258" y="118" width="74" height="44" fill="#9BD0E8"/>',
        g("translate(180 166)", f'<path d="M-40 0 Q-40 -30 0 -30 Q40 -30 40 0 Z" fill="{BLUE}" {S}/>', f'<circle cx="-30" cy="-30" r="16" fill="{SKIN}" {S}/>'),
        *[f'<rect x="{x}" y="{150 - i * 8}" width="40" height="8" fill="{WHITE}" {S2}/>' for i, x in enumerate((110, 112, 108, 111, 109))],
        zzz(200, 100), text(380, 60, "Akku leer", 22, RED, family=SANS))
    d["s_ginster_nachher"] = svg(SKY, sun(420, 60, 30), ground(230, "#E8D0A0"),
        bush(140, 230, 1.4, GREEN), "".join(f'<circle cx="{x}" cy="{y}" r="4" fill="{YELLOW}"/>' for x, y in ((110, 180), (150, 170), (180, 196), (130, 206))),
        g("translate(170 262)", f'<path d="M-70 -6 Q-50 -26 20 -20 L44 -8 Q40 6 -60 6 Z" fill="{BROWN}" {S}/>', f'<circle cx="56" cy="-14" r="13" fill="{SKIN}" {S}/>'),
        f'<ellipse cx="300" cy="266" rx="24" ry="10" fill="#C8904A" {S2}/>', jar(340, 274, 0.45, fill_top=WATER),
        g("translate(330 200)", person(0, 0, 0.8, WHITE, arms="front", hair=YELLOW),
          f'<path d="M-16 -70 Q-60 -110 -40 -40 Z M16 -70 Q60 -110 40 -40 Z" fill="{WHITE}" {S2}/>'))

    # --- Nebukadnezar -----------------------------------------------------
    d["s_nebukadnezar_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8D0C0"/>',
        g("translate(240 200)", f'<path d="M-110 0 Q-100 70 0 70 Q100 70 110 0 Z" fill="{WHITE}" {S}/>',
          "".join(f'<path d="M{x} 0 q20 -40 40 0" fill="{c}" {S2}/>' for x, c in ((-100, GREEN), (-60, GREEN_D), (-20, GREEN), (20, GREEN_D), (60, GREEN))),
          f'<circle cx="-30" cy="-10" r="12" fill="{RED}" {S2}/><circle cx="30" cy="-6" r="10" fill="{RED}" {S2}/>'),
        text(240, 80, "100 % vegetarisch", 26, GREEN_D, family=SANS))
    d["s_nebukadnezar_nachher"] = svg(SKY, ground(220, GREEN), cloud(80, 50),
        f'<rect x="330" y="40" width="130" height="180" fill="{CREAM}" {S}/>', f'<path d="M320 40 h150 v-12 h-150 Z" fill="{GOLD}" {S2}/>',
        g("translate(200 250)", f'<path d="M-70 -10 Q-60 -50 0 -50 Q50 -50 60 -20 L60 0 L-70 0 Z" fill="{BROWN}" {S}/>',
          f'<circle cx="74" cy="-26" r="18" fill="{SKIN}" {S}/>', f'<path d="M60 -40 Q90 -70 110 -30 Q100 -10 90 -14" fill="{GRAY_D}" {S2}/>',
          f'<path d="M80 -10 q10 20 20 10" fill="{GRAY}" {S2}/>', f'<path d="M66 -42 l4 -12 l6 10 l6 -12 l4 12" fill="{GOLD}" {S2}/>'),
        "".join(f'<path d="M{x} 260 l4 -18 M{x + 8} 260 l-2 -14" stroke="{GREEN_D}" stroke-width="3"/>' for x in (300, 330, 60, 90)),
        animal(430, 280, 0.6, "#B07040", "rind", flip=True))

    # --- Hananias und Saphira ---------------------------------------------
    d["s_hananias_vorher"] = svg(CREAM, f'<rect x="60" y="80" width="360" height="150" rx="10" fill="{WHITE}" {S}/>',
        text(240, 130, "SPENDE", 34, GREEN_D, family=SANS), text(240, 190, "10.000 €", 40, INK, family=SANS),
        f'<path d="M100 210 q40 -20 80 0" fill="none" stroke="{BLUE}" stroke-width="3"/>',
        g("translate(380 60)", f'<path d="M0 0 q-20 -30 0 -40 q20 10 0 40" fill="{RED}" {S2}/>', f'<path d="M0 0 q20 -30 0 -40" fill="{RED}" {S2}/>'),
        text(240, 270, "Danke!", 26, RED, family=SANS))
    d["s_hananias_nachher"] = svg(SKY, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        f'<rect x="40" y="60" width="30" height="170" fill="{STONE}" {S2}/><rect x="410" y="60" width="30" height="170" fill="{STONE}" {S2}/>',
        person(330, 240, 1.0, BLUE, beard=GRAY, arms="left", flip=True),
        g("translate(200 252)", f'<path d="M-70 -8 Q-50 -28 20 -22 L44 -8 Q40 6 -60 6 Z" fill="{ORANGE}" {S}/>', f'<circle cx="-82" cy="-10" r="14" fill="{SKIN}" {S}/>'),
        g("translate(250 230)", f'<path d="M-18 0 Q-24 -30 0 -30 Q24 -30 18 0 Z" fill="#C8A060" {S2}/>', f'<path d="M-6 -30 l6 -10 l6 10" fill="none" stroke="{INK}" stroke-width="3"/>'),
        f'<circle cx="270" cy="236" r="6" fill="{GOLD}" {S2}/><circle cx="282" cy="240" r="6" fill="{GOLD}" {S2}/>')

    # --- Kämmerer ---------------------------------------------------------
    d["s_kaemmerer_vorher"] = svg(SKY, sun(70, 60), f'<rect x="0" y="210" width="{W}" height="90" fill="{GRAY_D}"/>',
        f'<path d="M0 252 h60 M100 252 h60 M200 252 h60 M300 252 h60 M400 252 h60" stroke="{WHITE}" stroke-width="5"/>',
        person(240, 214, 1.0, GREEN_D, arms="right"),
        f'<rect x="300" y="80" width="170" height="60" fill="#C9A06A" {S}/>', text(385, 118, "MITFAHRT?", 22, INK, family=SANS),
        f'<path d="M310 140 L290 150" stroke="{INK}" stroke-width="3"/>')
    d["s_kaemmerer_nachher"] = svg(SKY, ground(220, "#E8D0A0"), waves(272, WATER, "#8EC3E6", 28),
        g("translate(200 230)", f'<path d="M-80 -60 H60 L70 0 H-80 Z" fill="{GOLD}" {S}/>', f'<circle cx="-50" cy="0" r="24" fill="{BROWN}" {S}/><circle cx="40" cy="0" r="24" fill="{BROWN}" {S}/>'),
        animal(370, 230, 0.9, WHITE, "esel"), f'<path d="M270 190 h50" stroke="{INK}" stroke-width="3"/>',
        person(160, 170, 0.6, "#E0B040", skin=SKIN2, hair="#222", head_cover=PURPLE, arms="front"), scroll(186, 120, 0.4),
        person(230, 170, 0.6, BLUE, beard=BROWN_D, arms="left", flip=True))

    # --- Petrus und das Tuch ----------------------------------------------
    d["s_tuch_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        table(120, 200, 240), f'<path d="M180 190 q60 -40 120 0 Z" fill="#E8C080" {S}/>', f'<path d="M182 190 h116" stroke="{GREEN}" stroke-width="6"/>',
        f'<path d="M182 196 h116" stroke="{RED}" stroke-width="5"/>', f'<path d="M180 200 q60 14 120 0" fill="#E8C080" {S2}/>',
        g("translate(380 120)", f'<circle r="40" fill="{WHITE}" {S}/>', f'<line x1="0" y1="0" x2="0" y2="-28" {S}/><line x1="0" y1="0" x2="20" y2="0" {S}/>'),
        text(160, 80, "Mittag!", 30, INK, family=SANS))
    d["s_tuch_nachher"] = svg(SKY, f'<rect x="0" y="230" width="{W}" height="70" fill="{CREAM}" {S}/>',
        f'<path d="M140 20 L100 160 Q240 190 380 160 L340 20" fill="none" stroke="{GRAY_D}" stroke-width="2" stroke-dasharray="6 6"/>',
        f'<path d="M100 160 Q240 190 380 160 L360 120 Q240 140 120 120 Z" fill="{WHITE}" {S}/>',
        g("translate(170 122) scale(0.5)", f'<path d="M-30 0 Q0 -30 30 0 Z" fill="#E89AA0" {S2}/>', f'<circle cx="30" cy="-6" r="12" fill="#E89AA0" {S2}/>'),
        g("translate(230 118)", f'<path d="M0 0 Q20 -20 40 0" fill="none" stroke="{GREEN_D}" stroke-width="6"/>'),
        g("translate(300 114)", f'<ellipse rx="16" ry="10" fill="{GRAY_D}" {S2}/>', f'<path d="M10 -6 l14 -6" stroke="{INK}" stroke-width="3"/>'),
        person(240, 280, 0.9, BLUE, beard=GRAY, arms="wide"))

    # --- Söhne des Skevas -------------------------------------------------
    d["s_skevas_vorher"] = svg("#E0E4EA", f'<rect x="0" y="230" width="{W}" height="70" fill="#B8C0C8"/>',
        f'<rect x="120" y="120" width="240" height="110" rx="8" fill="{GRAY}" {S}/>', f'<rect x="140" y="100" width="200" height="30" fill="{GRAY_D}" {S2}/>',
        f'<path d="M150 230 l30 30 h120 l30 -30" fill="{WHITE}" {S2}/>', *[f'<rect x="{x}" y="{y}" width="60" height="80" fill="{WHITE}" {S2}/>' for x, y in ((60, 60), (66, 66))],
        text(96, 110, "ORIGINAL", 9, INK, family=SANS), text(240, 270, "KOPIE", 14, GRAY_D, family=SANS),
        text(400, 90, "Papierstau", 18, RED, family=SANS))
    d["s_skevas_nachher"] = svg(SKY, ground(240),
        f'<rect x="280" y="60" width="180" height="180" fill="{CREAM}" {S}/>', f'<rect x="300" y="120" width="60" height="120" fill="#3A3030" {S2}/>',
        person(330, 240, 0.9, GRAY_D, hair="#222", arms="wide"), text(330, 100, "!!!", 26, RED),
        *[person(x, 260, 0.6, SKIN, arms=a, eyes=True, flip=True) for x, a in ((240, "up"), (190, "wide"), (140, "up"), (90, "wide"))],
        f'<path d="M250 200 h20 M200 210 h20 M150 200 h20" stroke="{INK}" stroke-width="3"/>')

    # --- Philippi ---------------------------------------------------------
    d["s_philippi_vorher"] = svg(NIGHT, stars([(40, 30), (440, 50)]),
        f'<rect x="40" y="200" width="400" height="30" fill="#5A4A70" {S}/>',
        *[f'<path d="M{x} 0 L{x - 40} 200 L{x + 40} 200 Z" fill="{YELLOW}" opacity="0.25"/>' for x in (140, 340)],
        person(200, 200, 0.85, RED, arms="up"), person(290, 200, 0.85, BLUE, arms="front"),
        text(240, 70, "♪ ♫ ♪", 36, YELLOW), *[f'<circle cx="{x}" cy="270" r="14" fill="#2A2A44" {S2}/>' for x in range(40, 460, 50)])
    d["s_philippi_nachher"] = svg("#3A3A50", wall(0, 0, W, 240, "#7A7A8A", 6), f'<rect x="0" y="240" width="{W}" height="60" fill="#4A4A5A"/>',
        f'<path d="M200 0 l-20 80 l30 40 l-20 80" fill="none" stroke="{INK}" stroke-width="4"/>',
        g("translate(380 240) rotate(-20)", f'<rect x="-40" y="-150" width="80" height="150" fill="#6A4A2A" {S}/>'),
        person(100, 260, 0.8, GRAY_D, beard=BROWN_D, arms="up"), person(170, 260, 0.8, BROWN, beard=GRAY, arms="up"),
        f'<rect x="70" y="250" width="130" height="16" fill="{WOOD}" {S2}/>',
        person(300, 270, 0.85, RED, arms="wide"), lamp(330, 190, 0.8), text(130, 80, "♪", 30, YELLOW))

    # --- Ehebrecherin -----------------------------------------------------
    d["s_ehebrecherin_vorher"] = svg(SKY, ground(240, "#D8E6C0"),
        f'<line x1="60" y1="240" x2="60" y2="80" stroke="{WHITE}" stroke-width="8"/><line x1="160" y1="240" x2="160" y2="80" stroke="{WHITE}" stroke-width="8"/><line x1="60" y1="84" x2="160" y2="84" stroke="{WHITE}" stroke-width="8"/>',
        g("translate(300 200)", f'<circle r="20" fill="{WHITE}" {S}/>', f'<path d="M-10 -10 l10 6 l10 -6 M0 -4 v14" fill="none" stroke="{INK}" stroke-width="3"/>'),
        person(380, 250, 0.8, RED, arms="up"), person(240, 250, 0.8, BLUE, arms="front"),
        text(240, 50, "Wer hat Anstoß?", 24, INK, family=SANS))
    d["s_ehebrecherin_nachher"] = svg(SKY, f'<rect x="0" y="230" width="{W}" height="70" fill="#E0CFA8"/>',
        f'<rect x="20" y="40" width="30" height="190" fill="{STONE}" {S2}/><rect x="430" y="40" width="30" height="190" fill="{STONE}" {S2}/>',
        g("translate(200 250)", f'<path d="M-30 0 Q-30 -50 0 -54 Q20 -54 30 -30 L40 0 Z" fill="{WHITE}" {S}/>', f'<circle cx="34" cy="-50" r="14" fill="{SKIN}" {S}/>',
          f'<path d="M34 -36 L60 0" stroke="{INK}" stroke-width="5"/>'),
        f'<path d="M250 268 q10 -6 20 0 t20 0" fill="none" stroke="{BROWN_D}" stroke-width="3"/>',
        person(330, 250, 0.8, PURPLE, head_cover=RED, arms="pray"),
        *[person(x, 250, 0.6, c, beard=GRAY, arms="down", flip=True) for x, c in ((410, GRAY_D), (110, BLUE))],
        stone(380, 270, 10, 7), stone(90, 274, 10, 7))

    # --- Blindgeborener ---------------------------------------------------
    d["s_siloah_vorher"] = svg("#F4ECEC", f'<rect x="0" y="230" width="{W}" height="70" fill="#E8D8D8"/>',
        g("translate(240 150)", f'<circle r="80" fill="{SKIN}" {S}/>', f'<path d="M-60 -10 Q0 60 60 -10 Q40 70 -40 60 Z" fill="#7A9A60" opacity="0.8"/>',
          f'<circle cx="-30" cy="-20" r="18" fill="#9AC870" {S2}/><circle cx="30" cy="-20" r="18" fill="#9AC870" {S2}/>',
          f'<path d="M-10 40 q10 8 20 0" fill="none" stroke="{INK}" stroke-width="3"/>', f'<path d="M-80 -30 Q0 -120 80 -30 Q60 -70 0 -76 Q-60 -70 -80 -30 Z" fill="{WHITE}" {S2}/>'),
        text(240, 40, "Wellness-Tag", 26, INK, family=SANS))
    d["s_siloah_nachher"] = svg(SKY, sun(70, 50), ground(220, "#D8C8A8"),
        f'<path d="M140 300 V250 Q240 230 400 250 V300 Z" fill="{WATER}" {S}/>', *[f'<rect x="{x}" y="226" width="24" height="12" fill="{STONE}" {S2}/>' for x in range(130, 420, 40)],
        person(220, 250, 0.9, GREEN_D, beard=BROWN_D, arms="up"),
        f'<path d="M196 130 l-14 -10 M244 130 l14 -10 M220 120 v-16" stroke="{YELLOW}" stroke-width="4"/>',
        "".join(f'<circle cx="{x}" cy="{y}" r="4" fill="{WATER}"/>' for x, y in ((200, 160), (240, 166), (210, 176))),
        person(380, 220, 0.6, ORANGE, arms="wide", flip=True), person(430, 220, 0.6, BLUE, arms="wide", flip=True))

    # --- Betesda ----------------------------------------------------------
    d["s_betesda_vorher"] = svg("#ECEEF2", f'<rect x="0" y="230" width="{W}" height="70" fill="#C8CCD4"/>',
        g("translate(380 90)", f'<rect x="-50" y="-34" width="100" height="68" rx="6" fill="{INK}"/>', text(0, 14, "038", 34, "#FF6050", family="monospace")),
        *[person(x, 240, 0.65, c, arms="down") for x, c in ((60, BLUE), (110, GREEN_D), (160, ORANGE), (210, PURPLE), (260, RED))],
        g("translate(262 150) rotate(10)", f'<rect x="-10" y="-14" width="20" height="28" fill="{WHITE}" {S2}/>'), text(150, 60, "Bitte warten", 24, GRAY_D, family=SANS))
    d["s_betesda_nachher"] = svg(SKY, f'<rect x="0" y="230" width="{W}" height="70" fill="{STONE}"/>',
        *[f'<rect x="{x}" y="40" width="20" height="190" fill="{CREAM}" {S2}/>' for x in (20, 120, 220, 320, 420)], f'<rect x="10" y="30" width="440" height="16" fill="{CREAM}" {S2}/>',
        f'<path d="M30 300 V270 H190 V300 Z" fill="{WATER}" {S2}/>', f'<path d="M50 282 q10 -6 20 0 t20 0" fill="none" stroke="#8EC3E6" stroke-width="3"/>',
        person(290, 260, 0.95, BROWN, beard=BROWN_D, arms="up"),
        g("translate(290 150) rotate(-8)", f'<rect x="-50" y="-10" width="100" height="20" rx="6" fill="#C8A060" {S2}/>'),
        person(400, 262, 0.75, GRAY_D, beard="#222", arms="left", flip=True), text(420, 120, "!", 30, RED))

    # --- Zehn Aussätzige --------------------------------------------------
    d["s_zehn_vorher"] = svg("#3A3550", f'<rect x="0" y="220" width="{W}" height="80" fill="#C8A070"/>',
        f'<path d="M0 220 L240 140 L480 220 Z" fill="#B89060"/>',
        *[f'<g transform="translate({x} {y}) rotate({r})"><path d="M-8 0 Q-12 -30 -6 -40 Q0 -46 6 -40 Q12 -30 8 0 Z" fill="{WHITE}" {S2}/><path d="M-7 -28 h14" stroke="{RED}" stroke-width="3"/></g>' for x, y, r in ((120, 240, 80), (160, 250, -70), (210, 244, 90), (260, 252, -85), (300, 240, 75), (340, 256, -60), (380, 246, 85), (420, 254, -80), (90, 260, 60))],
        g("translate(240 200)", f'<path d="M-8 0 Q-12 -30 -6 -40 Q0 -46 6 -40 Q12 -30 8 0 Z" fill="{WHITE}" {S2}/><path d="M-7 -28 h14" stroke="{RED}" stroke-width="3"/>'),
        f'<circle cx="70" cy="190" r="22" fill="#222" {S2}/>', text(240, 70, "9 von 10", 34, YELLOW, family=SANS))
    d["s_zehn_nachher"] = svg(SKY, ground(230),
        person(120, 250, 0.95, WHITE, beard=BROWN_D, arms="front", flip=True),
        g("translate(190 250)", f'<path d="M-24 0 Q-30 -40 0 -44 Q24 -40 24 0 Z" fill="{ORANGE}" {S}/>', f'<circle cx="-24" cy="-36" r="13" fill="{SKIN2}" {S}/>'),
        *[person(x, 236, 0.45, "#C8B898", arms="down", flip=True) for x in range(290, 470, 20)],
        f'<path d="M290 200 h170" stroke="{GRAY_D}" stroke-width="2" stroke-dasharray="6 6"/>')

    # --- Emmaus -----------------------------------------------------------
    d["s_emmaus_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        g("translate(240 170)", f'<ellipse rx="100" ry="70" fill="#F4A0B0" {S}/>', f'<rect x="-30" y="-74" width="60" height="10" rx="4" fill="{INK}"/>',
          f'<path d="M90 -10 l30 -10 l-6 24 Z" fill="#F4A0B0" {S2}/>', f'<circle cx="60" cy="-20" r="5" fill="{INK}"/>',
          f'<rect x="-60" y="60" width="16" height="20" fill="#F4A0B0" {S2}/><rect x="44" y="60" width="16" height="20" fill="#F4A0B0" {S2}/>'),
        g("translate(240 60)", f'<circle r="20" fill="{GOLD}" {S}/>', text(0, 7, "1", 18, INK, family=SANS)),
        f'<path d="M240 84 v14" stroke="{INK}" stroke-width="3" stroke-dasharray="3 3"/>', text(400, 60, "Klick!", 22, RED, family=SANS))
    d["s_emmaus_nachher"] = svg("#3A3A5A", f'<rect x="0" y="0" width="{W}" height="300" fill="#E8D8B8"/>',
        f'<rect x="360" y="40" width="80" height="80" fill="#2A2A44" {S}/>', stars([(380, 60), (420, 90)]),
        table(80, 190, 320), lamp(330, 186, 0.7),
        person(140, 190, 0.8, GREEN_D, beard=BROWN_D, arms="wide"), person(340, 190, 0.8, ORANGE, beard=GRAY, arms="wide", flip=True),
        g("translate(240 190)", f'<path d="M-24 0 Q-30 -90 0 -96 Q30 -90 24 0 Z" fill="{WHITE}" opacity="0.55" {S2}/>', f'<circle cx="0" cy="-104" r="14" fill="{SKIN}" opacity="0.55" {S2}/>'),
        f'<path d="M216 180 q10 -10 20 0 M244 180 q10 -10 20 0" fill="#C8904A" {S2}/>')

    # --- Nikodemus --------------------------------------------------------
    d["s_nikodemus_vorher"] = svg("#1E2A3A", f'<rect x="80" y="60" width="320" height="180" rx="12" fill="{GRAY_D}" {S}/>',
        f'<rect x="100" y="80" width="280" height="140" fill="#3A6A9A"/>',
        g("translate(240 150)", f'<circle r="40" fill="none" stroke="{WHITE}" stroke-width="8"/>', f'<rect x="-6" y="-56" width="12" height="40" fill="#3A6A9A"/>', f'<line x1="0" y1="-56" x2="0" y2="-20" stroke="{WHITE}" stroke-width="8" stroke-linecap="round"/>'),
        text(240, 280, "Neu starten?", 24, WHITE, family=SANS))
    d["s_nikodemus_nachher"] = svg(NIGHT, stars([(40, 30), (120, 60), (200, 20), (420, 40), (460, 100)]), moon(380, 60),
        f'<rect x="0" y="200" width="{W}" height="100" fill="#4A4060"/>', f'<rect x="0" y="190" width="{W}" height="14" fill="#5A5070" {S2}/>',
        lamp(240, 200, 1.0), f'<circle cx="260" cy="180" r="60" fill="{YELLOW}" opacity="0.18"/>',
        person(170, 260, 0.95, WHITE, beard=BROWN_D, arms="front"),
        person(320, 260, 0.95, PURPLE, beard=GRAY, head_cover="#3A3060", arms="pray", flip=True),
        f'<path d="M60 130 q20 -10 40 0 t40 0" fill="none" stroke="#8E9AC0" stroke-width="3"/>')

    # --- Thomas -----------------------------------------------------------
    d["s_thomas_vorher"] = svg(CREAM, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        g("translate(200 140)", f'<circle r="60" fill="{WHITE}" opacity="0.6" {S}/>', f'<line x1="42" y1="42" x2="100" y2="100" stroke="{BROWN_D}" stroke-width="16" stroke-linecap="round"/>',
          "".join(f'<ellipse cx="0" cy="0" rx="{r}" ry="{r * 1.3}" fill="none" stroke="{GRAY_D}" stroke-width="2"/>' for r in (8, 16, 24, 32))),
        f'<rect x="330" y="60" width="110" height="140" fill="{WHITE}" {S2}/>', text(385, 100, "BEWEIS", 16, INK, family=SANS), text(385, 130, "Nr. 1", 16, GRAY_D, family=SANS),
        text(385, 180, "?", 34, RED))
    d["s_thomas_nachher"] = svg(SKY, f'<rect x="0" y="230" width="{W}" height="70" fill="#D8C8A8"/>',
        f'<rect x="400" y="60" width="60" height="170" fill="#8A5A30" {S}/>', f'<rect x="420" y="130" width="24" height="10" fill="{GRAY_D}" {S2}/>',
        g("translate(200 240)", person(0, 0, 1.0, WHITE, beard=BROWN_D, arms="wide"),
          f'<circle cx="-44" cy="-96" r="4" fill="{RED}"/><circle cx="44" cy="-96" r="4" fill="{RED}"/>'),
        f'<circle cx="200" cy="140" r="80" fill="{YELLOW}" opacity="0.15"/>',
        g("translate(310 250)", f'<path d="M-24 0 Q-30 -40 0 -44 Q24 -40 24 0 Z" fill="{GREEN_D}" {S}/>', f'<circle cx="-24" cy="-40" r="13" fill="{SKIN}" {S}/>'),
        person(80, 240, 0.65, ORANGE, arms="up"), person(130, 244, 0.6, BLUE, arms="up"))

    return d


if __name__ == "__main__":
    import json
    import pathlib
    here = pathlib.Path(__file__).parent
    out = here / "drawings"
    out.mkdir(exist_ok=True)
    scenes = drawings()
    for name, content in scenes.items():
        (out / f"{name}.svg").write_text(content, encoding="utf-8")
    ids = [s["id"] for s in json.loads((here / "stories_schwer.json").read_text(encoding="utf-8"))]
    missing = [f"{i}_{k}" for i in ids for k in ("vorher", "nachher") if f"{i}_{k}" not in scenes]
    print(len(scenes), "Bilder, fehlend:", missing)

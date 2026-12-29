"""Dibujos de la 4.0 que no existían: bomba, escarcha y bocadillo de historia. Escribe ParDos/Art/art_mega.json."""
import json
import math
import os

K = 0.5523


def circle(cx, cy, r, ry=None):
    ry = r if ry is None else ry
    return [0, cx + r, cy,
            2, cx + r, cy + K * ry, cx + K * r, cy + ry, cx, cy + ry,
            2, cx - K * r, cy + ry, cx - r, cy + K * ry, cx - r, cy,
            2, cx - r, cy - K * ry, cx - K * r, cy - ry, cx, cy - ry,
            2, cx + K * r, cy - ry, cx + r, cy - K * ry, cx + r, cy, 3]


def poly(*pts, close=True):
    out = [0, pts[0][0], pts[0][1]]
    for x, y in pts[1:]:
        out += [1, x, y]
    return out + ([3] if close else [])


def line(p, color, w, o=1.0):
    return {"p": p, "k": color, "w": w, "c": 1, "j": 1, "o": o}


def fill(p, f, k=None, w=0, o=1.0):
    s = {"p": p, "f": f, "o": o, "j": 1}
    if k:
        s["k"], s["w"] = k, w
    return s


def radial(cx, cy, r, *stops):
    return {"t": "r", "p": [cx, cy, r], "st": [list(s) for s in stops]}


def linear(x0, y0, x1, y1, *stops):
    return {"t": "l", "p": [x0, y0, x1, y1], "st": [list(s) for s in stops]}


def star(cx, cy, r, inner=0.34, points=4):
    pts = []
    for i in range(points * 2):
        a = -math.pi / 2 + i * math.pi / points
        rr = r if i % 2 == 0 else r * inner
        pts.append((round(cx + math.cos(a) * rr, 2), round(cy + math.sin(a) * rr, 2)))
    return poly(*pts)


bomb = [
    fill(circle(48, 90, 30, 6), "#00000030"),
    fill(circle(46, 58, 31), radial(36, 46, 46, (0, "#6D7292"), (0.55, "#3A3E5C"), (1, "#1C1F33")), "#14162A", 2.2),
    fill(poly((56, 30), (70, 20), (80, 33), (68, 42)), linear(60, 22, 76, 40, (0, "#8C91AE"), (1, "#494E6E")), "#14162A", 2.2),
    line([0, 74, 25, 2, 82, 14, 90, 18, 86, 8], "#C9955A", 3.4),
    fill(star(86, 9, 10), "#FFB02E"),
    fill(star(86, 9, 5.5), "#FFF3B0"),
    fill(circle(35, 47, 8, 6), "#FFFFFF", o=0.55),
    fill(circle(31, 58, 2.6), "#FFFFFF", o=0.35),
]

ice = [
    fill(poly((8, 8), (44, 8), (30, 18), (18, 16), (16, 30), (8, 42)), "#FFFFFF", o=0.75),
    fill(poly((92, 92), (58, 92), (72, 82), (82, 84), (84, 70), (92, 58)), "#FFFFFF", o=0.6),
    line(poly((70, 12), (80, 30), close=False), "#FFFFFF", 2.4, 0.8),
    line(poly((80, 14), (86, 24), close=False), "#FFFFFF", 2.0, 0.6),
    fill(star(78, 22, 8), "#FFFFFF", o=0.95),
    fill(star(22, 76, 6), "#FFFFFF", o=0.9),
]

speech = [
    fill([0, 14, 20, 2, 14, 12, 20, 8, 28, 8, 1, 74, 8, 2, 84, 8, 90, 14, 90, 22, 1, 90, 58, 2, 90, 68, 84, 72, 74, 72,
          1, 46, 72, 1, 24, 90, 1, 30, 72, 2, 20, 72, 14, 66, 14, 58, 3], linear(20, 8, 80, 72, (0, "#FFFFFF"), (1, "#EDE7F8")), "#5A4A8A", 3),
    line(poly((30, 30), (74, 30), close=False), "#8A7AB8", 5),
    line(poly((30, 48), (60, 48), close=False), "#8A7AB8", 5),
]

U = [0, 24, 18, 1, 24, 52, 2, 24, 70, 36, 82, 50, 82, 2, 64, 82, 76, 70, 76, 52, 1, 76, 18]

magnet = [
    line(U, "#2B1030", 30),
    line(U, "#F4F1FA", 24),
    line([0, 24, 34, 1, 24, 52, 2, 24, 70, 36, 82, 50, 82, 2, 64, 82, 76, 70, 76, 52, 1, 76, 34], "#E8405A", 24),
    line(poly((17, 34), (31, 34), close=False), "#2B1030", 2.5),
    line(poly((69, 34), (83, 34), close=False), "#2B1030", 2.5),
    fill(star(50, 40, 11), "#FFE066"),
]

chain = []
for i in range(6):
    cx, cy = 10 + i * 16, 83
    rx, ry = (12, 8) if i % 2 == 0 else (11, 4)
    chain += [line(circle(cx, cy, rx, ry), "#2E2A3A", 7.5), line(circle(cx, cy, rx, ry), "#C9CCE0", 3.8)]
chain += [fill(poly((40, 70), (60, 70), (62, 94), (38, 94)), "#F1C95A", "#2E2A3A", 2.5), line([0, 44, 71, 2, 44, 60, 56, 60, 56, 71], "#2E2A3A", 4)]

art = {
    "mega.magnet": {"w": 100, "h": 100, "s": magnet},
    "mega.chain": {"w": 100, "h": 100, "s": chain},
    "mega.bomb": {"w": 100, "h": 100, "s": bomb},
    "mega.ice": {"w": 100, "h": 100, "s": ice},
    "mega.story": {"w": 100, "h": 100, "s": speech},
}

out = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "ParDos", "Art", "art_mega.json")
with open(out, "w", encoding="utf-8") as fh:
    json.dump(art, fh, separators=(",", ":"))
print("listo", os.path.abspath(out))

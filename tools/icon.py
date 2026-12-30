"""Draws the icon: a heart that was hurt once and turns into something that nothing hurts."""
import os
import numpy as np
from PIL import Image, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
N = 24
HEART = ['..#####....#####..', '.#######..#######.', '##################', '##################', '##################', '##################', '##################',
         '.################.', '..##############..', '...############...', '....##########....', '.....########.....', '......######......', '.......####.......', '........##........']
# the wound runs down the middle, one step to the side at a time
WOUND = [8, 8, 7, 8, 9, 10, 9, 8, 7, 8, 9, 9, 8, 8, 8]
SPARKS = [(21, 3), (22, 6), (19, 2), (22, 10), (20, 16), (17, 19)]

y, x = np.mgrid[0:N, 0:N]
away = np.hypot(x - 11.5, y - 11.5) / 17
picture = np.array([14, 14, 30]) * (1.25 - away)[..., None]
glow = np.zeros((N, N, 3))
top, left = 5, 3


def solid(row, column):
    return 0 <= row < len(HEART) and 0 <= column < 18 and HEART[row][column] == '#'


for row in range(len(HEART)):
    for column in range(18):
        if not solid(row, column):
            continue
        edge = not all(solid(row + a, column + b) for a, b in ((0, 1), (0, -1), (1, 0), (-1, 0)))
        shade = 1.1 - row * 0.035
        side = column - WOUND[row]
        if side in (0, 1):
            color = np.array([255, 255, 255]) if side == 0 else np.array([190, 255, 246])
            glow[top + row, left + column] = (120, 255, 235)
        elif side < 0:
            color = np.array([120, 12, 26] if edge else [222, 34, 46]) * shade
            if (row, column) in ((2, 3), (2, 4), (3, 3)):
                color = np.array([255, 170, 170])
        else:
            facet = (column * 2 + row * 3) // 7 % 3
            color = np.array([20, 112, 140] if edge else [[58, 208, 214], [104, 236, 228], [36, 168, 196]][facet]) * shade
            if (row, column) in ((2, 13), (2, 14), (3, 14)):
                color = np.array([240, 255, 255])
            glow[top + row, left + column] = (10, 60, 66)
        picture[top + row, left + column] = color
for px, py in SPARKS:
    picture[py, px] = (120, 255, 240)
    glow[py, px] = (60, 160, 150)

light = np.asarray(Image.fromarray(glow.clip(0, 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.8)), float)
picture = Image.fromarray((picture + light * 1.6).clip(0, 255).astype(np.uint8))
picture.resize((384, 384), Image.NEAREST).save(HERE + '/../src/main/resources/assets/instant-adaptation/icon.png')

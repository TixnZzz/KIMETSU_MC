"""Writes hair-strands.grid: the 40x32 strand tile for the 3D hair boxes.

Greys are markers: the game multiplies each slot colour by grey/128, so
H (#808080) is the exact slot colour, D darker, L/S lighter. Light comes from
the upper left, strands run top to bottom, tips darken in the last rows.
Render with:  mc-asset render hair-strands.grid --output hair-strands.png
"""
import random

W, H = 40, 32
rng = random.Random(1912)  # Taisho 1
grid = [["H"] * W for _ in range(H)]
x = 0
while x < W:
    w = rng.choice((3, 4, 4, 5))
    cols = list(range(x, min(W, x + w)))
    lit_end = rng.randrange(8, 20)        # highlight runs down the lit edge to here
    gap_start = rng.randrange(0, 12)      # dark parting line starts here
    for y in range(H):
        if y < lit_end:
            grid[y][cols[0]] = "L"
        if y >= gap_start and len(cols) > 2:
            grid[y][cols[-1]] = "D"
    # anime shine band (angel ring) across the upper strands
    if rng.random() < 0.6 and len(cols) > 2:
        y0 = rng.choice((3, 4))
        for cx in cols[:-1]:
            grid[y0][cx] = "S"
        grid[y0 + 1][cols[1]] = "S"
    # tips: strands taper to dark at different lengths
    tip = H - rng.choice((2, 3, 4))
    for y in range(tip, H):
        for cx in cols[len(cols) // 2:]:
            grid[y][cx] = "D"
    x += w
out = ["[palette]", ". = #00000000", "D = #4A4A4AFF", "H = #808080FF", "L = #A8A8A8FF", "S = #D2D2D2FF", "", "[grid]"]
out += ["".join(r) for r in grid]
open("hair-strands.grid", "w").write("\n".join(out) + "\n")
print("\n".join(out[8:]))

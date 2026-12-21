import sys, subprocess
from PIL import Image, ImageDraw, ImageFont
F = "/usr/share/fonts/opentype/noto/NotoSansCJK-Medium.ttc"
fs = ImageFont.truetype(F, 22, index=2)
out, names = sys.argv[1], sys.argv[2:]
ims = []
for n in names:
    nm, _, opts = n.partition(":")
    a = opts.split(",") if opts else []
    subprocess.run(["python3", "gallery.py", f"/home/claude/gal/{nm}.txt", f"/home/claude/gal/{nm}.png"] + a, check=True, capture_output=True)
    ims.append((nm, Image.open(f"/home/claude/gal/{nm}.png").convert("RGB")))
cols = min(len(ims), 2 if len(ims) == 4 else 3)
TW = 760
rows = []
for nm, im in ims: im.thumbnail((TW, 700))
H = max(im.height for _, im in ims) + 34
sheet = Image.new("RGB", (cols * TW, ((len(ims) + cols - 1) // cols) * H), (240, 240, 236))
d = ImageDraw.Draw(sheet)
for i, (nm, im) in enumerate(ims):
    x, y = (i % cols) * TW, (i // cols) * H
    sheet.paste(im, (x + (TW - im.width) // 2, y + 32)); d.text((x + 10, y + 4), nm, font=fs, fill=(30, 30, 30))
sheet.save(out); print(sheet.size)

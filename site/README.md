# 安缦京都园区生成器（site generator）

- `aman_kyoto_site.json` — 园区总图数据：每栋建筑的位置、尺寸、层数、所在台地高度，花园、道路、溪流。
  以后的生成器直接读这个文件造园区；要挪建筑、改尺寸，只改这里。
- `render_blueprint.py` — 把总图画成俯视蓝图 PNG：`python3 render_blueprint.py`
- 坐标单位是方块：x 向东，z 向南。台地高度 = 相对入口道路抬高的格数。

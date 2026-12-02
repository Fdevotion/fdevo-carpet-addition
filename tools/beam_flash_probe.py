"""把存档里两扇自定义折跃门的 Age 改小，让它们进世界时处于「刚生成」的 200 tick 动画里。

这样不用在游戏里输入任何命令，就能直接在画面上看到折跃门光柱有没有被染色成 MAX 红 / MIN 蓝。
（原版逻辑：isSpawning() == age < 200 时，光柱高度 = scale * level.getMaxY()，通到建筑高度。）

只改 run/saves/fca-visual 这个开发用存档，不碰别的东西。
"""

import os
import shutil
import struct
import sys
import zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import nbtlib  # noqa: E402

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WORLD = os.path.join(ROOT, "run", "saves", "fca-visual")
REGION = os.path.join(WORLD, "dimensions", "minecraft", "overworld", "region", "r.0.0.mca")

# 要改的折跃门（(5,-59,0) 是 MAX，(10,-59,0) 是 MIN）
TARGETS = {(5, -59, 0), (10, -59, 0)}
NEW_AGE = 20  # < 200 即处于生成动画


def read_chunks(path):
    data = open(path, "rb").read()
    chunks = {}
    for idx in range(1024):
        off = struct.unpack(">I", data[idx * 4:idx * 4 + 4])[0]
        if off == 0:
            continue
        start = (off >> 8) * 4096
        length = struct.unpack(">I", data[start:start + 4])[0]
        ctype = data[start + 4]
        payload = data[start + 5:start + 4 + length]
        if ctype == 1:
            raw = zlib.decompress(payload)
        elif ctype == 2:
            raw = zlib.decompress(payload)
        elif ctype == 3:
            raw = payload
        else:
            raise ValueError("unsupported compression %d" % ctype)
        chunks[idx] = raw
    return chunks


def write_chunks(path, chunks):
    header = bytearray(8192)
    body = bytearray()
    sector = 2
    for idx in sorted(chunks):
        comp = zlib.compress(chunks[idx], 6)
        length = len(comp) + 1
        sectors = (4 + length + 4095) // 4096
        header[idx * 4:idx * 4 + 4] = struct.pack(">I", (sector << 8) | sectors)
        blob = struct.pack(">I", length) + b"\x02" + comp
        blob += b"\x00" * (sectors * 4096 - len(blob))
        body += blob
        sector += sectors
    tmp = path + ".tmp"
    with open(tmp, "wb") as f:
        f.write(bytes(header))
        f.write(bytes(body))
    shutil.move(tmp, path)


def chunk_index(cx, cz):
    return (cz & 31) * 32 + (cx & 31)


def pos_of(be):
    # 26.3 的区块里方块实体用 x / y / z 三个 int 记坐标（不是 Pos）
    try:
        return (be["x"][1], be["y"][1], be["z"][1])
    except KeyError:
        node = be.get("Pos") or be.get("pos")
        if node and node[0] == nbtlib.TAG_INT_ARRAY:
            return tuple(int(v) for v in node[1])
    return None


def main():
    if not os.path.exists(REGION):
        raise SystemExit("找不到区域文件: %s" % REGION)
    chunks = read_chunks(REGION)
    print("区域文件里有 %d 个区块" % len(chunks))

    index = chunk_index(5 >> 4, 0 >> 4)
    raw = chunks.get(index)
    if raw is None:
        raise SystemExit("区块 %d 不存在" % index)

    name, root = nbtlib.Reader(raw).root()
    tag, data = root
    bes_node = data.get("block_entities")
    if not bes_node:
        raise SystemExit("区块里没有 block_entities")

    touched = []
    for be in bes_node[1][1]:
        pos = pos_of(be)
        if pos in TARGETS:
            be["Age"] = (nbtlib.TAG_LONG, NEW_AGE)
            touched.append(pos)

    if not touched:
        raise SystemExit("没找到目标折跃门（%s）" % sorted(TARGETS))

    chunks[index] = nbtlib.Writer().root(name, root)
    write_chunks(REGION, chunks)
    print("已把 Age 改成 %d 的折跃门: %s" % (NEW_AGE, touched))


if __name__ == "__main__":
    main()

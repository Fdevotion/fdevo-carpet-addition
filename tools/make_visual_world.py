"""把测试服的世界复制成单人存档，并把出生点摆到能看见测试折跃门的位置。

用法：
    python tools/make_visual_world.py <源世界目录> <目标存档目录> <x> <y> <z> <yaw> <pitch>

例：
    python tools/make_visual_world.py run-test/world run/saves/fca-visual 7 -61 12 180 -5
"""

import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import nbtlib


def main():
    if len(sys.argv) < 8:
        print(__doc__)
        return 1
    src, dst = sys.argv[1], sys.argv[2]
    x, y, z = (int(v) for v in sys.argv[3:6])
    yaw, pitch = (float(v) for v in sys.argv[6:8])

    if os.path.exists(dst):
        shutil.rmtree(dst)
    shutil.copytree(src, dst)
    print("copied %s -> %s" % (src, dst))

    level = os.path.join(dst, "level.dat")
    name, root = nbtlib.load(level)
    spawn = nbtlib.get(root, "Data", "spawn")[1]
    spawn["pos"] = (nbtlib.TAG_LIST, (nbtlib.TAG_INT, [x, y, z]))
    spawn["yaw"] = (nbtlib.TAG_FLOAT, yaw)
    spawn["pitch"] = (nbtlib.TAG_FLOAT, pitch)

    nbtlib.set_value(root, ("Data", "allowCommands"), (nbtlib.TAG_BYTE, 1))
    nbtlib.set_value(root, ("Data", "LevelName"), (nbtlib.TAG_STRING, os.path.basename(dst)))

    nbtlib.save(level, name, root)
    print("spawn set to (%d, %d, %d) yaw=%.1f pitch=%.1f, allowCommands=1" % (x, y, z, yaw, pitch))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

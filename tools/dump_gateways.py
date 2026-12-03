"""打印龙蛋折跃门存档（egg_gateways.dat）里的龙蛋与折跃门登记表。

用法：
    python tools/dump_gateways.py [世界目录]

世界目录默认 run-test/world。存档是 gzip 的 NBT，结构是：
    {"data": {"eggs": [{pos, name, dimension}, ...], "gateways": [{pos, name, color, exit, dimension}, ...]}}
"""

import sys

sys.path.insert(0, "tools")

import nbtlib  # noqa: E402


def unwrap(node):
    """把 (tag, payload) 拆成 payload；不是 pair 就原样返回。"""
    if isinstance(node, tuple) and len(node) == 2 and isinstance(node[1], (dict, list, tuple)):
        return node[1]
    return node


def main():
    world = sys.argv[1] if len(sys.argv) > 1 else "run-test/world"
    path = world + "/dimensions/minecraft/overworld/data/fdevo/egg_gateways.dat"
    root = nbtlib.load(path)
    payload = unwrap(root[1])
    data = unwrap(payload.get("data"))

    for key in ("eggs", "gateways"):
        entry = data.get(key)
        if not entry:
            print(f"{key}: (none)")
            continue
        items = unwrap(unwrap(entry))
        if isinstance(items, (int, float)):
            print(f"{key}: (empty)")
            continue
        print(f"{key}: {len(items)}")
        for item in items:
            fields = unwrap(item)
            pretty = {k: unwrap(v) for k, v in fields.items()}
            print("   ", pretty)


if __name__ == "__main__":
    main()

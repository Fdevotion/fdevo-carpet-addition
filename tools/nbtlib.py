"""最小的 NBT 读写库（BigEndian，level.dat 走 gzip）。

节点表示成 (tagId, payload)：
- compound 的 payload 是 dict[name] = 节点
- list 的 payload 是 (元素 tagId, [元素 payload, ...])
- 其余是 python 原生值（字符串 / int / float / list）

只实现构建脚本要用的东西，够用就好。
"""

import gzip
import struct

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


class Reader:
    def __init__(self, buf):
        self.b = buf
        self.i = 0

    def take(self, n):
        v = self.b[self.i:self.i + n]
        if len(v) != n:
            raise ValueError("unexpected end of nbt data")
        self.i += n
        return v

    def num(self, fmt, size):
        return struct.unpack(">" + fmt, self.take(size))[0]

    def string(self):
        n = self.num("H", 2)
        return self.take(n).decode("utf-8")

    def payload(self, t):
        if t == TAG_BYTE:
            return self.num("b", 1)
        if t == TAG_SHORT:
            return self.num("h", 2)
        if t == TAG_INT:
            return self.num("i", 4)
        if t == TAG_LONG:
            return self.num("q", 8)
        if t == TAG_FLOAT:
            return self.num("f", 4)
        if t == TAG_DOUBLE:
            return self.num("d", 8)
        if t == TAG_BYTE_ARRAY:
            n = self.num("i", 4)
            return list(self.take(n))
        if t == TAG_STRING:
            return self.string()
        if t == TAG_LIST:
            et = self.num("b", 1)
            n = self.num("i", 4)
            return (et, [self.payload(et) for _ in range(n)])
        if t == TAG_COMPOUND:
            out = {}
            while True:
                tt = self.num("b", 1)
                if tt == TAG_END:
                    break
                name = self.string()
                out[name] = (tt, self.payload(tt))
            return out
        if t == TAG_INT_ARRAY:
            n = self.num("i", 4)
            return [self.num("i", 4) for _ in range(n)]
        if t == TAG_LONG_ARRAY:
            n = self.num("i", 4)
            return [self.num("q", 8) for _ in range(n)]
        raise ValueError("unknown tag %d" % t)

    def root(self):
        t = self.num("b", 1)
        name = self.string()
        return name, (t, self.payload(t))


class Writer:
    def __init__(self):
        self.parts = []

    def num(self, fmt, v):
        self.parts.append(struct.pack(">" + fmt, v))

    def string(self, s):
        raw = s.encode("utf-8")
        self.num("H", len(raw))
        self.parts.append(raw)

    def payload(self, t, v):
        if t == TAG_BYTE:
            self.num("b", v)
        elif t == TAG_SHORT:
            self.num("h", v)
        elif t == TAG_INT:
            self.num("i", v)
        elif t == TAG_LONG:
            self.num("q", v)
        elif t == TAG_FLOAT:
            self.num("f", v)
        elif t == TAG_DOUBLE:
            self.num("d", v)
        elif t == TAG_BYTE_ARRAY:
            self.num("i", len(v))
            self.parts.append(bytes(bytearray(v)))
        elif t == TAG_STRING:
            self.string(v)
        elif t == TAG_LIST:
            et, items = v
            self.num("b", et)
            self.num("i", len(items))
            for item in items:
                self.payload(et, item)
        elif t == TAG_COMPOUND:
            for name, (tt, val) in v.items():
                self.num("b", tt)
                self.string(name)
                self.payload(tt, val)
            self.num("b", TAG_END)
        elif t == TAG_INT_ARRAY:
            self.num("i", len(v))
            for item in v:
                self.num("i", item)
        elif t == TAG_LONG_ARRAY:
            self.num("i", len(v))
            for item in v:
                self.num("q", item)
        else:
            raise ValueError("unknown tag %d" % t)

    def root(self, name, node):
        t, v = node
        self.num("b", t)
        self.string(name)
        self.payload(t, v)
        return b"".join(self.parts)


def load(path, compressed=True):
    opener = gzip.open if compressed else open
    with opener(path, "rb") as f:
        buf = f.read()
    return Reader(buf).root()


def save(path, name, node, compressed=True):
    data = Writer().root(name, node)
    opener = gzip.open if compressed else open
    with opener(path, "wb") as f:
        f.write(data)


def get(node, *path):
    """按路径取节点，例如 get(root, 'Data', 'spawn', 'pos')。"""
    cur = node
    for key in path:
        tag, payload = cur
        if tag == TAG_COMPOUND:
            cur = payload[key]
        elif tag == TAG_LIST:
            et, items = payload
            cur = (et, items[key])
        else:
            raise KeyError("cannot descend into tag %d" % tag)
    return cur


def set_value(node, path, value_node):
    """把 path 指向的节点整体替换成 value_node（父节点必须存在）。"""
    parent = get(node, *path[:-1])
    tag, payload = parent
    if tag != TAG_COMPOUND:
        raise KeyError("parent is not a compound")
    payload[path[-1]] = value_node

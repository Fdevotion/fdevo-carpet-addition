"""把 .dat（gzip+NBT）结构打印成易读文本，用来核对 egg_gateways.dat 里记了什么。"""

import gzip
import struct
import sys


class Reader:
    def __init__(self, data):
        self.data = data
        self.pos = 0

    def u1(self):
        v = self.data[self.pos]
        self.pos += 1
        return v

    def i1(self):
        v = self.data[self.pos]
        self.pos += 1
        return v - 256 if v > 127 else v

    def i2(self):
        v = struct.unpack_from(">h", self.data, self.pos)[0]
        self.pos += 2
        return v

    def i4(self):
        v = struct.unpack_from(">i", self.data, self.pos)[0]
        self.pos += 4
        return v

    def i8(self):
        v = struct.unpack_from(">q", self.data, self.pos)[0]
        self.pos += 8
        return v

    def f4(self):
        v = struct.unpack_from(">f", self.data, self.pos)[0]
        self.pos += 4
        return v

    def f8(self):
        v = struct.unpack_from(">d", self.data, self.pos)[0]
        self.pos += 8
        return v

    def string(self):
        n = self.i2()
        raw = self.data[self.pos:self.pos + n]
        self.pos += n
        return raw.decode("utf-8", "replace")

    def payload(self, tag_id):
        if tag_id == 1:
            return self.i1()
        if tag_id == 2:
            return self.i2()
        if tag_id == 3:
            return self.i4()
        if tag_id == 4:
            return self.i8()
        if tag_id == 5:
            return self.f4()
        if tag_id == 6:
            return self.f8()
        if tag_id == 7:
            n = self.i4()
            v = list(self.data[self.pos:self.pos + n])
            self.pos += n
            return v
        if tag_id == 8:
            return self.string()
        if tag_id == 9:
            elem = self.u1()
            n = self.i4()
            return [self.payload(elem) for _ in range(n)]
        if tag_id == 10:
            out = {}
            while True:
                tid = self.u1()
                if tid == 0:
                    return out
                name = self.string()
                out[name] = self.payload(tid)
        if tag_id == 11:
            n = self.i4()
            v = list(struct.unpack_from(">" + "i" * n, self.data, self.pos))
            self.pos += 4 * n
            return v
        if tag_id == 12:
            n = self.i4()
            v = list(struct.unpack_from(">" + "q" * n, self.data, self.pos))
            self.pos += 8 * n
            return v
        raise ValueError(f"unknown tag id {tag_id}")


def main():
    p = sys.argv[1]
    raw = gzip.open(p, "rb").read()
    r = Reader(raw)
    tid = r.u1()
    name = r.string()
    value = r.payload(tid)
    print(f"root({name}) =")
    print(value)


if __name__ == "__main__":
    main()

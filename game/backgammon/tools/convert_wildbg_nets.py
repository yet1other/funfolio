#!/usr/bin/env python3
"""One-off maintainer tool: convert the CC0 wildbg-training networks to Funfolio's weight files.

Not part of any source set and not run by the build. It reads
  data/0021/contact.onnx and data/0022/race.onnx
from https://github.com/carsten-wenderdel/wildbg-training at commit
3c9f2655bd7ca26e4991af24732004a2a425a061 (CC0 1.0) and writes
  backgammon_contact.bin and backgammon_race.bin
(moko file resources of :game:backgammon).

It stops on any difference from what the Kotlin MlpEvaluator expects:
  * the SHA-256 of each source file must equal the value in engine/wildbg/NOTICE;
  * the graph must be exactly Gemm, act, Gemm, act, Gemm, act, Gemm, Softmax, where act is
    HardSigmoid(alpha = 1/6, beta = 0.5) for contact and Relu for race;
  * every Gemm must be alpha = beta = 1, transA = 0, transB = 1, with the exact shapes
    contact 202 -> 300 -> 250 -> 200 -> 6 and race 186 -> 300 -> 250 -> 200 -> 6;
  * Softmax must run over the last axis.

Output format (little endian):
  magic  4 bytes  b"BGNN"
  u16    version  1
  u8     activation  1 = HardSigmoid, 2 = ReLU
  u8     dtype       1 = float16, 2 = float32
  u16    number of layer sizes N (5)
  u16[N] layer sizes (inputs, hidden 1..3, outputs)
  then for each of the N - 1 Gemm layers: weights [out][in] row-major, then bias [out],
  in dtype.

Usage:
  python3 -I convert_wildbg_nets.py <wildbg-training checkout> <output dir> [--float32]

No third-party package is needed: a minimal protobuf reader covers the ONNX fields used.
"""

import hashlib
import math
import pathlib
import re
import struct
import sys

EXPECTED_SHA256_FROM_NOTICE = re.compile(r"^\s*(contact|race)\.onnx\s+([0-9a-f]{64})\s*$", re.MULTILINE)
NOTICE = pathlib.Path(__file__).resolve().parent.parent / "src/commonMain/kotlin/ge/yet/game/backgammon/engine/wildbg/NOTICE"

NETS = {
    "contact": ("data/0021/contact.onnx", "HardSigmoid", 1, [202, 300, 250, 200, 6]),
    "race": ("data/0022/race.onnx", "Relu", 2, [186, 300, 250, 200, 6]),
}


def fail(message):
    sys.exit(f"convert_wildbg_nets: {message}")


# ---- minimal protobuf wire-format reader ----

def read_varint(buf, pos):
    result = shift = 0
    while True:
        b = buf[pos]
        pos += 1
        result |= (b & 0x7F) << shift
        if not b & 0x80:
            return result, pos
        shift += 7


def fields(buf):
    """Yields (field number, wire type, value) of one message; value is int or bytes."""
    pos = 0
    while pos < len(buf):
        key, pos = read_varint(buf, pos)
        number, wire = key >> 3, key & 7
        if wire == 0:
            value, pos = read_varint(buf, pos)
        elif wire == 1:
            value, pos = buf[pos:pos + 8], pos + 8
        elif wire == 2:
            length, pos = read_varint(buf, pos)
            value, pos = buf[pos:pos + length], pos + length
        elif wire == 5:
            value, pos = buf[pos:pos + 4], pos + 4
        else:
            fail(f"unsupported wire type {wire}")
        yield number, wire, value


def first(buf, number):
    for n, _, v in fields(buf):
        if n == number:
            return v
    return None


def all_of(buf, number):
    return [v for n, _, v in fields(buf) if n == number]


def packed_int64(values):
    out = []
    for v in values:
        if isinstance(v, int):
            out.append(v)
        else:
            pos = 0
            while pos < len(v):
                x, pos = read_varint(v, pos)
                out.append(x)
    return out


# ONNX field numbers (onnx.proto3)
MODEL_GRAPH = 7
GRAPH_NODE, GRAPH_INITIALIZER, GRAPH_INPUT, GRAPH_OUTPUT = 1, 5, 11, 12
NODE_INPUT, NODE_OUTPUT, NODE_OP_TYPE, NODE_ATTRIBUTE = 1, 2, 4, 5
ATTR_NAME, ATTR_F, ATTR_I = 1, 2, 3
TENSOR_DIMS, TENSOR_DATA_TYPE, TENSOR_FLOAT_DATA, TENSOR_NAME, TENSOR_RAW_DATA = 1, 2, 4, 8, 9
FLOAT = 1


def attributes(node):
    out = {}
    for attr in all_of(node, NODE_ATTRIBUTE):
        name = first(attr, ATTR_NAME).decode()
        f = first(attr, ATTR_F)
        i = first(attr, ATTR_I)
        out[name] = struct.unpack("<f", f)[0] if f is not None else i
    return out


def tensor(t):
    dims = packed_int64(all_of(t, TENSOR_DIMS))
    if first(t, TENSOR_DATA_TYPE) != FLOAT:
        fail("only float32 initializers are expected")
    raw = first(t, TENSOR_RAW_DATA)
    count = math.prod(dims)
    if raw is not None:
        values = list(struct.unpack(f"<{count}f", raw))
    else:
        floats = all_of(t, TENSOR_FLOAT_DATA)
        values = []
        for chunk in floats:
            values.extend(struct.unpack(f"<{len(chunk) // 4}f", chunk))
    if len(values) != count:
        fail("initializer size does not match its dims")
    return first(t, TENSOR_NAME).decode(), dims, values


def convert(name, source, activation, activation_code, sizes, out_dir, dtype):
    data = source.read_bytes()
    digest = hashlib.sha256(data).hexdigest()
    expected = dict(EXPECTED_SHA256_FROM_NOTICE.findall(NOTICE.read_text()))
    if expected.get(name) != digest:
        fail(f"{source}: SHA-256 {digest} does not match NOTICE ({expected.get(name)})")

    graph = first(data, MODEL_GRAPH)
    nodes = all_of(graph, GRAPH_NODE)
    ops = [first(n, NODE_OP_TYPE).decode() for n in nodes]
    expected_ops = ["Gemm", activation] * 3 + ["Gemm", "Softmax"]
    if ops != expected_ops:
        fail(f"{name}: op list {ops} is not {expected_ops}")
    inits = {}
    for t in all_of(graph, GRAPH_INITIALIZER):
        tname, dims, values = tensor(t)
        inits[tname] = (dims, values)

    layers = []
    for index, node in enumerate(n for n, op in zip(nodes, ops) if op == "Gemm"):
        attrs = attributes(node)
        if attrs.get("alpha", 1.0) != 1.0 or attrs.get("beta", 1.0) != 1.0 or attrs.get("transA", 0) != 0 or attrs.get("transB", 0) != 1:
            fail(f"{name}: Gemm {index} has attributes {attrs}")
        inputs = [i.decode() for i in all_of(node, NODE_INPUT)]
        weight_dims, weights = inits[inputs[1]]
        bias_dims, bias = inits[inputs[2]]
        if weight_dims != [sizes[index + 1], sizes[index]] or bias_dims != [sizes[index + 1]]:
            fail(f"{name}: Gemm {index} shapes {weight_dims} / {bias_dims} are not [{sizes[index + 1]}, {sizes[index]}] / [{sizes[index + 1]}]")
        layers.append((weights, bias))
    for node, op in zip(nodes, ops):
        attrs = attributes(node)
        if op == "HardSigmoid" and (abs(attrs.get("alpha", 0.2) - 1.0 / 6.0) > 1e-7 or attrs.get("beta", 0.5) != 0.5):
            fail(f"{name}: HardSigmoid is {attrs}, expected alpha = 1/6, beta = 0.5")
        if op == "Softmax" and attrs.get("axis", -1) not in (-1, 1):
            fail(f"{name}: Softmax axis is {attrs}")
    if len(inits) != 2 * len(layers):
        fail(f"{name}: unexpected extra initializers {sorted(inits)}")

    fmt = "e" if dtype == 1 else "f"
    out = bytearray(b"BGNN")
    out += struct.pack("<HBBH", 1, activation_code, dtype, len(sizes))
    out += struct.pack(f"<{len(sizes)}H", *sizes)
    for weights, bias in layers:
        out += struct.pack(f"<{len(weights)}{fmt}", *weights)
        out += struct.pack(f"<{len(bias)}{fmt}", *bias)
    target = out_dir / f"backgammon_{name}.bin"
    target.write_bytes(out)
    print(f"{target}: {len(out)} bytes, sha256 {hashlib.sha256(out).hexdigest()}")


def main():
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if len(args) != 2:
        sys.exit(__doc__)
    checkout, out_dir = pathlib.Path(args[0]), pathlib.Path(args[1])
    dtype = 2 if "--float32" in sys.argv else 1
    for name, (path, activation, code, sizes) in NETS.items():
        convert(name, checkout / path, activation, code, sizes, out_dir, dtype)


if __name__ == "__main__":
    main()

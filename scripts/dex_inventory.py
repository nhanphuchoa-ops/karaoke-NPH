#!/usr/bin/env python3
"""Inspect class/field/method metadata in DEX files inside an APK.

This is a read-only, standard-library-only inventory tool. It deliberately does
not claim to decompile method bodies or recover source code. It is intended to
produce reproducible metadata for comparing reference APKs.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import struct
import sys
import zipfile
from dataclasses import asdict, dataclass
from pathlib import Path
from typing import Any


class DexFormatError(ValueError):
    pass


def uleb128(data: bytes, offset: int) -> tuple[int, int]:
    value = 0
    shift = 0
    while True:
        if offset >= len(data) or shift > 28:
            raise DexFormatError(f"Invalid ULEB128 at offset 0x{offset:x}")
        byte = data[offset]
        offset += 1
        value |= (byte & 0x7F) << shift
        if byte < 0x80:
            return value, offset
        shift += 7


def decode_mutf8(raw: bytes) -> str:
    """Decode a DEX modified-UTF-8 payload, including surrogate pairs."""
    raw = raw.replace(b"\xc0\x80", b"\x00")
    decoded = raw.decode("utf-8", errors="surrogatepass")
    return decoded.encode("utf-16-le", errors="surrogatepass").decode("utf-16-le", errors="replace")


def access_names(flags: int, kind: str) -> list[str]:
    common = [
        (0x0001, "public"), (0x0002, "private"), (0x0004, "protected"),
        (0x0008, "static"), (0x0010, "final"),
    ]
    if kind == "class":
        extra = [(0x0200, "interface"), (0x0400, "abstract"), (0x1000, "synthetic"), (0x2000, "annotation"), (0x4000, "enum")]
    elif kind == "field":
        extra = [(0x0040, "volatile"), (0x0080, "transient"), (0x1000, "synthetic"), (0x4000, "enum")]
    else:
        extra = [(0x0020, "synchronized"), (0x0040, "bridge"), (0x0080, "varargs"), (0x0100, "native"), (0x0400, "abstract"), (0x0800, "strictfp"), (0x1000, "synthetic"), (0x2000, "constructor"), (0x4000, "declared-synchronized")]
    return [name for bit, name in common + extra if flags & bit]


@dataclass
class FieldInfo:
    name: str
    type: str
    access_flags: int
    access: list[str]
    static: bool


@dataclass
class MethodInfo:
    name: str
    return_type: str
    parameters: list[str]
    access_flags: int
    access: list[str]
    direct: bool
    code_offset: int

    @property
    def signature(self) -> str:
        return f"{self.name}({''.join(self.parameters)}){self.return_type}"


class DexFile:
    def __init__(self, data: bytes, name: str):
        self.data = data
        self.name = name
        if len(data) < 112 or not data.startswith(b"dex\n") or data[7] != 0:
            raise DexFormatError(f"{name}: invalid DEX magic/header")
        endian = struct.unpack_from("<I", data, 40)[0]
        if endian != 0x12345678:
            raise DexFormatError(f"{name}: unsupported endian tag 0x{endian:08x}")
        file_size = struct.unpack_from("<I", data, 32)[0]
        if file_size > len(data) or file_size < 112:
            raise DexFormatError(f"{name}: inconsistent file_size {file_size}")

        self.string_size, self.string_off = struct.unpack_from("<II", data, 56)
        self.type_size, self.type_off = struct.unpack_from("<II", data, 64)
        self.proto_size, self.proto_off = struct.unpack_from("<II", data, 72)
        self.field_size, self.field_off = struct.unpack_from("<II", data, 80)
        self.method_size, self.method_off = struct.unpack_from("<II", data, 88)
        self.class_size, self.class_off = struct.unpack_from("<II", data, 96)
        self._strings = [self._read_string(i) for i in range(self.string_size)]
        self._types = [self._read_type(i) for i in range(self.type_size)]

    def _read_string(self, index: int) -> str:
        off = struct.unpack_from("<I", self.data, self.string_off + index * 4)[0]
        _, pos = uleb128(self.data, off)
        end = self.data.find(b"\0", pos)
        if end < 0:
            raise DexFormatError(f"{self.name}: unterminated string_data_item {index}")
        return decode_mutf8(self.data[pos:end])

    def _read_type(self, index: int) -> str:
        string_index = struct.unpack_from("<I", self.data, self.type_off + index * 4)[0]
        return self._strings[string_index]

    def _proto(self, index: int) -> tuple[str, list[str]]:
        off = self.proto_off + index * 12
        _, return_idx, parameters_off = struct.unpack_from("<III", self.data, off)
        params: list[str] = []
        if parameters_off:
            count = struct.unpack_from("<I", self.data, parameters_off)[0]
            for i in range(count):
                type_idx = struct.unpack_from("<H", self.data, parameters_off + 4 + i * 2)[0]
                params.append(self._types[type_idx])
        return self._types[return_idx], params

    def _field_id(self, index: int) -> tuple[str, str, str]:
        class_idx, type_idx, name_idx = struct.unpack_from("<HHI", self.data, self.field_off + index * 8)
        return self._types[class_idx], self._types[type_idx], self._strings[name_idx]

    def _method_id(self, index: int) -> tuple[str, str, list[str], str]:
        class_idx, proto_idx, name_idx = struct.unpack_from("<HHI", self.data, self.method_off + index * 8)
        return_type, parameters = self._proto(proto_idx)
        return self._types[class_idx], return_type, parameters, self._strings[name_idx]

    def _class_data(self, offset: int) -> tuple[list[FieldInfo], list[FieldInfo], list[MethodInfo], list[MethodInfo]]:
        if offset == 0:
            return [], [], [], []
        static_count, offset = uleb128(self.data, offset)
        instance_count, offset = uleb128(self.data, offset)
        direct_count, offset = uleb128(self.data, offset)
        virtual_count, offset = uleb128(self.data, offset)

        def read_fields(count: int, static: bool) -> list[FieldInfo]:
            nonlocal offset
            items: list[FieldInfo] = []
            idx = 0
            for _ in range(count):
                diff, offset = uleb128(self.data, offset)
                flags, offset = uleb128(self.data, offset)
                idx += diff
                _, typ, name = self._field_id(idx)
                items.append(FieldInfo(name, typ, flags, access_names(flags, "field"), static))
            return items

        def read_methods(count: int, direct: bool) -> list[MethodInfo]:
            nonlocal offset
            items: list[MethodInfo] = []
            idx = 0
            for _ in range(count):
                diff, offset = uleb128(self.data, offset)
                flags, offset = uleb128(self.data, offset)
                code_off, offset = uleb128(self.data, offset)
                idx += diff
                _, return_type, params, name = self._method_id(idx)
                items.append(MethodInfo(name, return_type, params, flags, access_names(flags, "method"), direct, code_off))
            return items

        static_fields = read_fields(static_count, True)
        instance_fields = read_fields(instance_count, False)
        direct_methods = read_methods(direct_count, True)
        virtual_methods = read_methods(virtual_count, False)
        return static_fields, instance_fields, direct_methods, virtual_methods

    @staticmethod
    def _instruction_width(opcode: int) -> int:
        # Dalvik instruction widths in 16-bit code units.
        if opcode in (0x02, 0x05, 0x08, 0x13, 0x15, 0x16, 0x19,
                      0x1A, 0x1C, 0x1F, 0x20, 0x22, 0x23, 0x29,
                      0x2D, 0x2E, 0x2F, 0x30, 0x31, 0x32, 0x33,
                      0x34, 0x35, 0x36, 0x37, 0x38, 0x39, 0x3A,
                      0x3B, 0x3C, 0x3D, 0xD0, 0xD1, 0xD2, 0xD3,
                      0xD4, 0xD5, 0xD6, 0xD7, 0xD8, 0xD9, 0xDA,
                      0xDB, 0xDC, 0xDD, 0xDE, 0xDF, 0xE0, 0xE1,
                      0xE2, 0xFE, 0xFF):
            return 2
        if opcode in (0x03, 0x06, 0x09, 0x14, 0x17, 0x1B, 0x24,
                      0x25, 0x26, 0x2A, 0x2B, 0x2C, 0x6E, 0x6F,
                      0x70, 0x71, 0x72, 0x74, 0x75, 0x76, 0x77,
                      0x78, 0xFC, 0xFD):
            return 3
        if opcode == 0x18:
            return 5
        if opcode in (0xFA, 0xFB):
            return 4
        if 0x44 <= opcode <= 0x6D or 0x90 <= opcode <= 0xAF:
            return 2
        if 0xD0 <= opcode <= 0xE2:
            return 2
        return 1

    def _code_references(self, code_offset: int) -> dict[str, list[str]]:
        refs: dict[str, list[str]] = {"strings": [], "method_calls": [], "field_accesses": [], "types": []}
        if not code_offset:
            return refs
        if code_offset + 16 > len(self.data):
            raise DexFormatError(f"{self.name}: code_item outside DEX bounds")
        insns_size = struct.unpack_from("<I", self.data, code_offset + 12)[0]
        insns_off = code_offset + 16
        if insns_off + insns_size * 2 > len(self.data):
            raise DexFormatError(f"{self.name}: truncated instruction array")
        units = struct.unpack_from(f"<{insns_size}H", self.data, insns_off) if insns_size else ()
        pc = 0
        while pc < insns_size:
            first = units[pc]
            opcode = first & 0xFF
            if opcode == 0 and first in (0x0100, 0x0200, 0x0300):
                if first == 0x0100:
                    width = 4 + 2 * units[pc + 1]
                elif first == 0x0200:
                    width = 2 + 4 * units[pc + 1]
                else:
                    element_width = units[pc + 1]
                    count = units[pc + 2] | (units[pc + 3] << 16)
                    width = 4 + (element_width * count + 1) // 2
                pc += width
                continue
            width = self._instruction_width(opcode)
            if pc + width > insns_size:
                raise DexFormatError(f"{self.name}: instruction overruns code_item at unit {pc}")
            if opcode == 0x1A:
                idx = units[pc + 1]
                if idx < len(self._strings):
                    refs["strings"].append(self._strings[idx])
            elif opcode == 0x1B:
                idx = units[pc + 1] | (units[pc + 2] << 16)
                if idx < len(self._strings):
                    refs["strings"].append(self._strings[idx])
            elif opcode in (0x6E, 0x6F, 0x70, 0x71, 0x72, 0x74, 0x75, 0x76, 0x77, 0x78, 0xFA, 0xFB):
                idx = units[pc + 1]
                if idx < self.method_size:
                    owner, ret, params, name = self._method_id(idx)
                    refs["method_calls"].append(f"{owner}->{name}({''.join(params)}){ret}")
            elif 0x52 <= opcode <= 0x6D:
                idx = units[pc + 1]
                if idx < self.field_size:
                    owner, typ, name = self._field_id(idx)
                    refs["field_accesses"].append(f"{owner}->{name}:{typ}")
            elif opcode in (0x1C, 0x1F, 0x20, 0x22, 0x23, 0x24, 0x25):
                idx = units[pc + 1]
                if idx < len(self._types):
                    refs["types"].append(self._types[idx])
            pc += width
        return {key: list(dict.fromkeys(values)) for key, values in refs.items()}

    def classes(self, target: str | None = None, include_code_refs: bool = False) -> list[dict[str, Any]]:
        output: list[dict[str, Any]] = []
        for i in range(self.class_size):
            off = self.class_off + i * 32
            class_idx, flags, super_idx, interfaces_off, source_idx, annotations_off, class_data_off, static_values_off = struct.unpack_from("<8I", self.data, off)
            descriptor = self._types[class_idx]
            if target and descriptor != target:
                continue
            static_fields, instance_fields, direct_methods, virtual_methods = self._class_data(class_data_off)
            output.append({
                "descriptor": descriptor,
                "access_flags": flags,
                "access": access_names(flags, "class"),
                "superclass": self._types[super_idx] if super_idx != 0xFFFFFFFF else None,
                "source_file": self._strings[source_idx] if source_idx != 0xFFFFFFFF else None,
                "static_fields": [asdict(x) for x in static_fields],
                "instance_fields": [asdict(x) for x in instance_fields],
                "direct_methods": [
                    {**asdict(x), "signature": x.signature,
                     **({"code_references": self._code_references(x.code_offset)} if include_code_refs else {})}
                    for x in direct_methods
                ],
                "virtual_methods": [
                    {**asdict(x), "signature": x.signature,
                     **({"code_references": self._code_references(x.code_offset)} if include_code_refs else {})}
                    for x in virtual_methods
                ],
            })
        return output


def inspect_apk(apk_path: Path, target: str | None, include_code_refs: bool = False) -> dict[str, Any]:
    apk_bytes = apk_path.read_bytes()
    result: dict[str, Any] = {
        "apk": str(apk_path),
        "apk_size": len(apk_bytes),
        "apk_sha256": hashlib.sha256(apk_bytes).hexdigest(),
        "dex_files": [],
    }
    try:
        with zipfile.ZipFile(apk_path) as apk:
            names = sorted(n for n in apk.namelist() if n == "classes.dex" or (n.startswith("classes") and n.endswith(".dex")))
            if not names:
                raise DexFormatError("No classes*.dex entries found in APK")
            for name in names:
                data = apk.read(name)
                dex = DexFile(data, name)
                classes = dex.classes(target, include_code_refs=include_code_refs)
                result["dex_files"].append({
                    "name": name,
                    "size": len(data),
                    "sha256": hashlib.sha256(data).hexdigest(),
                    "class_definition_count": dex.class_size,
                    "target_class_found": bool(classes),
                    "target_classes": classes,
                })
    except zipfile.BadZipFile as exc:
        raise DexFormatError(f"Invalid APK/ZIP: {exc}") from exc
    return result


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="APK file to inspect")
    parser.add_argument("--class", dest="target", default="LW0/G;", help="DEX class descriptor (default: LW0/G;)")
    parser.add_argument("--json", dest="json_path", type=Path, help="Write full JSON output to this path")
    parser.add_argument("--code-refs", action="store_true", help="Scan method bodies for referenced strings, calls, fields and types")
    args = parser.parse_args()
    if not args.apk.is_file():
        parser.error(f"APK does not exist: {args.apk}")
    try:
        report = inspect_apk(args.apk, args.target, include_code_refs=args.code_refs)
    except (OSError, DexFormatError, struct.error) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 2

    print(f"APK: {report['apk']}")
    print(f"APK size: {report['apk_size']} bytes")
    print(f"APK SHA-256: {report['apk_sha256']}")
    for dex in report["dex_files"]:
        print(f"\n{dex['name']}: {dex['size']} bytes; SHA-256 {dex['sha256']}")
        print(f"Class definitions: {dex['class_definition_count']}")
        for cls in dex["target_classes"]:
            fields = cls["static_fields"] + cls["instance_fields"]
            methods = cls["direct_methods"] + cls["virtual_methods"]
            print(f"Target class: {cls['descriptor']} (super {cls['superclass']})")
            print(f"Fields: {len(fields)} total ({len(cls['static_fields'])} static, {len(cls['instance_fields'])} instance)")
            print(f"Methods: {len(methods)} total ({len(cls['direct_methods'])} direct, {len(cls['virtual_methods'])} virtual)")
            print("Field signatures:")
            for field in fields:
                print(f"  {', '.join(field['access']) or 'package-private'} {field['type']} {field['name']}")
            print("Method signatures:")
            for method in methods:
                print(f"  {', '.join(method['access']) or 'package-private'} {method['signature']} [code_off=0x{method['code_offset']:x}]")
                refs = method.get("code_references")
                if refs:
                    for value in refs["strings"]:
                        print(f"      string: {value}")
                    for value in refs["method_calls"]:
                        print(f"      call: {value}")
    found = any(dex["target_class_found"] for dex in report["dex_files"])
    if args.json_path:
        args.json_path.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
        print(f"\nJSON report: {args.json_path}")
    if not found:
        print(f"\nTarget class not found: {args.target}")
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

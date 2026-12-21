#!/usr/bin/env python3
"""Read Android binary XML manifest metadata from an APK using stdlib only."""
from __future__ import annotations

import argparse
import json
import struct
import sys
import zipfile
from pathlib import Path
from typing import Any

RES_XML_TYPE = 0x0003
RES_STRING_POOL_TYPE = 0x0001
RES_XML_START_ELEMENT_TYPE = 0x0102
TYPE_STRING = 0x03
TYPE_INT_DEC = 0x10
TYPE_INT_HEX = 0x11
TYPE_INT_BOOLEAN = 0x12


class BinaryXmlError(ValueError):
    """Raised when Android binary XML is malformed or unsupported."""


def _u8_length(data: bytes, offset: int) -> tuple[int, int]:
    if offset >= len(data):
        raise BinaryXmlError("Truncated UTF-8 string length")
    first = data[offset]
    offset += 1
    if first & 0x80:
        if offset >= len(data):
            raise BinaryXmlError("Truncated extended UTF-8 string length")
        return ((first & 0x7F) << 8) | data[offset], offset + 1
    return first, offset


def _u16_length(data: bytes, offset: int) -> tuple[int, int]:
    if offset + 2 > len(data):
        raise BinaryXmlError("Truncated UTF-16 string length")
    first = struct.unpack_from("<H", data, offset)[0]
    offset += 2
    if first & 0x8000:
        if offset + 2 > len(data):
            raise BinaryXmlError("Truncated extended UTF-16 string length")
        second = struct.unpack_from("<H", data, offset)[0]
        offset += 2
        return ((first & 0x7FFF) << 16) | second, offset
    return first, offset


def _parse_string_pool(data: bytes, offset: int, chunk_size: int) -> list[str]:
    if offset + 28 > len(data):
        raise BinaryXmlError("Truncated string-pool header")
    chunk_type, header_size, declared_size = struct.unpack_from("<HHI", data, offset)
    if chunk_type != RES_STRING_POOL_TYPE or declared_size != chunk_size:
        raise BinaryXmlError("Invalid string-pool chunk")
    if header_size < 28 or offset + declared_size > len(data):
        raise BinaryXmlError("Invalid string-pool size")

    string_count, _style_count, flags, strings_start, _styles_start = struct.unpack_from(
        "<5I", data, offset + 8
    )
    offsets_start = offset + header_size
    offsets_end = offsets_start + string_count * 4
    if offsets_end > offset + declared_size:
        raise BinaryXmlError("String-pool offsets exceed chunk")
    utf8 = bool(flags & 0x100)
    strings: list[str] = []

    for index in range(string_count):
        relative = struct.unpack_from("<I", data, offsets_start + index * 4)[0]
        position = offset + strings_start + relative
        if position < offset or position >= offset + declared_size:
            raise BinaryXmlError(f"String offset {index} is outside string pool")
        if utf8:
            _utf16_length, position = _u8_length(data, position)
            byte_length, position = _u8_length(data, position)
            end = position + byte_length
            if end > offset + declared_size:
                raise BinaryXmlError(f"UTF-8 string {index} exceeds string pool")
            value = data[position:end].decode("utf-8", errors="replace")
        else:
            char_length, position = _u16_length(data, position)
            end = position + char_length * 2
            if end > offset + declared_size:
                raise BinaryXmlError(f"UTF-16 string {index} exceeds string pool")
            value = data[position:end].decode("utf-16-le", errors="replace")
        strings.append(value)
    return strings


def _string(strings: list[str], index: int) -> str | None:
    if index == 0xFFFFFFFF:
        return None
    if index < 0 or index >= len(strings):
        raise BinaryXmlError(f"String index {index} is outside string pool")
    return strings[index]


def _typed_value(strings: list[str], raw_index: int, data_type: int, value: int) -> Any:
    if raw_index != 0xFFFFFFFF:
        return _string(strings, raw_index)
    if data_type == TYPE_STRING:
        return _string(strings, value)
    if data_type == TYPE_INT_DEC:
        return value
    if data_type == TYPE_INT_HEX:
        return f"0x{value:x}"
    if data_type == TYPE_INT_BOOLEAN:
        return bool(value)
    if data_type == 0x01:
        return f"@0x{value:08x}"
    if data_type == 0x02:
        return f"?0x{value:08x}"
    return {"type": f"0x{data_type:02x}", "data": value}


def parse_binary_manifest(data: bytes) -> list[dict[str, Any]]:
    """Parse start-element names and attributes from Android binary XML."""
    if len(data) < 8:
        raise BinaryXmlError("Manifest is too short")
    xml_type, xml_header_size, xml_size = struct.unpack_from("<HHI", data, 0)
    if xml_type != RES_XML_TYPE or xml_header_size < 8:
        raise BinaryXmlError("Not an Android binary XML document")
    if xml_size > len(data) or xml_size < xml_header_size:
        raise BinaryXmlError("Invalid binary XML size")

    strings: list[str] | None = None
    elements: list[dict[str, Any]] = []
    position = xml_header_size

    while position < xml_size:
        if position + 8 > xml_size:
            raise BinaryXmlError("Truncated XML chunk header")
        chunk_type, chunk_header_size, chunk_size = struct.unpack_from("<HHI", data, position)
        if chunk_header_size < 8 or chunk_size < chunk_header_size:
            raise BinaryXmlError(f"Invalid chunk at offset {position}")
        if position + chunk_size > xml_size:
            raise BinaryXmlError(f"Chunk at offset {position} exceeds XML size")

        if chunk_type == RES_STRING_POOL_TYPE:
            strings = _parse_string_pool(data, position, chunk_size)
        elif chunk_type == RES_XML_START_ELEMENT_TYPE:
            if strings is None:
                raise BinaryXmlError("Start element appears before string pool")
            if chunk_header_size < 16 or chunk_size < 36:
                raise BinaryXmlError("Truncated start-element chunk")
            namespace_index, name_index = struct.unpack_from("<II", data, position + 16)
            attribute_start, attribute_size, attribute_count = struct.unpack_from(
                "<HHH", data, position + 24
            )
            if attribute_size < 20:
                raise BinaryXmlError("Unsupported attribute size")
            attributes_offset = position + 16 + attribute_start
            attributes_end = attributes_offset + attribute_size * attribute_count
            if attributes_offset < position + 36 or attributes_end > position + chunk_size:
                raise BinaryXmlError("Attributes exceed start-element chunk")

            attributes: dict[str, Any] = {}
            for index in range(attribute_count):
                attr_offset = attributes_offset + index * attribute_size
                _namespace, attr_name_index, raw_index = struct.unpack_from(
                    "<III", data, attr_offset
                )
                value_size, _reserved, data_type, value = struct.unpack_from(
                    "<HBBI", data, attr_offset + 12
                )
                if value_size < 8:
                    raise BinaryXmlError("Invalid typed value size")
                attr_name = _string(strings, attr_name_index)
                if attr_name is None:
                    raise BinaryXmlError("Attribute name is null")
                attributes[attr_name] = _typed_value(
                    strings, raw_index, data_type, value
                )

            element_name = _string(strings, name_index)
            if element_name is None:
                raise BinaryXmlError("Element name is null")
            elements.append({
                "name": element_name,
                "attributes": attributes,
            })

        position += chunk_size

    return elements


def inspect_apk_manifest(apk_path: Path) -> dict[str, Any]:
    try:
        with zipfile.ZipFile(apk_path) as archive:
            manifest = archive.read("AndroidManifest.xml")
    except (OSError, KeyError, zipfile.BadZipFile) as exc:
        raise BinaryXmlError(f"Cannot read AndroidManifest.xml from {apk_path}: {exc}") from exc

    elements = parse_binary_manifest(manifest)
    by_name = {item["name"]: item["attributes"] for item in elements}
    manifest_attrs = by_name.get("manifest", {})
    sdk_attrs = by_name.get("uses-sdk", {})
    application_attrs = by_name.get("application", {})
    permissions = [
        item["attributes"].get("name")
        for item in elements
        if item["name"] == "uses-permission"
    ]
    features = [
        item["attributes"]
        for item in elements
        if item["name"] == "uses-feature"
    ]
    activities = [
        item["attributes"]
        for item in elements
        if item["name"] == "activity"
    ]

    return {
        "apk": str(apk_path),
        "manifest": manifest_attrs,
        "uses_sdk": sdk_attrs,
        "application": application_attrs,
        "permissions": permissions,
        "features": features,
        "activities": activities,
    }


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="APK to inspect")
    parser.add_argument(
        "--max-min-sdk",
        type=int,
        default=None,
        help="fail if minSdkVersion is missing or higher than this API level",
    )
    parser.add_argument("--json", dest="json_path", type=Path, help="write JSON report")
    args = parser.parse_args(argv)

    try:
        report = inspect_apk_manifest(args.apk)
    except (OSError, BinaryXmlError, struct.error) as exc:
        print(f"ERROR: {exc}", file=sys.stderr)
        return 2

    summary = {
        "package": report["manifest"].get("package"),
        "versionName": report["manifest"].get("versionName"),
        "versionCode": report["manifest"].get("versionCode"),
        "minSdkVersion": report["uses_sdk"].get("minSdkVersion"),
        "targetSdkVersion": report["uses_sdk"].get("targetSdkVersion"),
        "applicationClass": report["application"].get("name"),
        "permissions": report["permissions"],
        "activityCount": len(report["activities"]),
    }
    print(json.dumps(summary, indent=2, ensure_ascii=False))

    if args.json_path:
        args.json_path.parent.mkdir(parents=True, exist_ok=True)
        args.json_path.write_text(
            json.dumps(report, indent=2, ensure_ascii=False) + "\n",
            encoding="utf-8",
        )

    if args.max_min_sdk is not None:
        minimum = summary["minSdkVersion"]
        if not isinstance(minimum, int) or minimum > args.max_min_sdk:
            print(
                f"ERROR: minSdkVersion {minimum!r} is not compatible with API {args.max_min_sdk}",
                file=sys.stderr,
            )
            return 2
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

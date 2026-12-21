import importlib.util
import sys
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "scripts" / "dex_inventory.py"
SPEC = importlib.util.spec_from_file_location("dex_inventory", SCRIPT)
assert SPEC and SPEC.loader
module = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = module
SPEC.loader.exec_module(module)


class DexInventoryTests(unittest.TestCase):
    def test_uleb128_single_byte(self):
        self.assertEqual(module.uleb128(bytes([0x7F]), 0), (127, 1))

    def test_uleb128_multiple_bytes(self):
        self.assertEqual(module.uleb128(bytes([0xE5, 0x8E, 0x26]), 0), (624485, 3))

    def test_uleb128_rejects_truncated_value(self):
        with self.assertRaises(module.DexFormatError):
            module.uleb128(bytes([0x80]), 0)

    def test_modified_utf8_null_and_surrogate_pair(self):
        self.assertEqual(module.decode_mutf8(b"A\xc0\x80B"), "A\x00B")
        self.assertEqual(module.decode_mutf8(bytes.fromhex("eda0bdedb880")), "😀")

    def test_instruction_widths(self):
        self.assertEqual(module.DexFile._instruction_width(0x00), 1)
        self.assertEqual(module.DexFile._instruction_width(0x1A), 2)
        self.assertEqual(module.DexFile._instruction_width(0x1B), 3)
        self.assertEqual(module.DexFile._instruction_width(0x18), 5)
        self.assertEqual(module.DexFile._instruction_width(0x6E), 3)
        self.assertEqual(module.DexFile._instruction_width(0xFA), 4)


if __name__ == "__main__":
    unittest.main()

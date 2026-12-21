import importlib.util
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = ROOT / "scripts" / "dex_inventory.py"
REPOSITORY_APK = ROOT / "VXM-Karaoke-1.4.3-kitkat.apk"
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
        encoded_null = bytes([0x41, 0xC0, 0x80, 0x42])
        self.assertEqual(module.decode_mutf8(encoded_null), "A" + chr(0) + "B")
        self.assertEqual(module.decode_mutf8(bytes.fromhex("eda0bdedb880")), "😀")

    def test_instruction_widths(self):
        self.assertEqual(module.DexFile._instruction_width(0x00), 1)
        self.assertEqual(module.DexFile._instruction_width(0x1A), 2)
        self.assertEqual(module.DexFile._instruction_width(0x1B), 3)
        self.assertEqual(module.DexFile._instruction_width(0x18), 5)
        self.assertEqual(module.DexFile._instruction_width(0x6E), 3)
        self.assertEqual(module.DexFile._instruction_width(0xFA), 4)

    @unittest.skipUnless(REPOSITORY_APK.is_file(), "repository APK is not present")
    def test_repository_apk_contains_main_activity_in_primary_dex(self):
        report = module.inspect_apk(
            REPOSITORY_APK,
            "Lcom/vxm/karaoke/MainActivity;",
            include_code_refs=False,
        )
        self.assertEqual([item["name"] for item in report["dex_files"]], ["classes.dex", "classes2.dex"])
        self.assertTrue(report["dex_files"][0]["target_class_found"])
        self.assertFalse(report["dex_files"][1]["target_class_found"])
        activity = report["dex_files"][0]["target_classes"][0]
        method_names = {item["name"] for item in activity["direct_methods"] + activity["virtual_methods"]}
        self.assertIn("onCreate", method_names)
        self.assertIn("onDestroy", method_names)


if __name__ == "__main__":
    unittest.main()

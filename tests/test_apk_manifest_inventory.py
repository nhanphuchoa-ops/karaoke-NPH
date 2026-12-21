import importlib.util
import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = ROOT / "scripts" / "apk_manifest_inventory.py"
REPOSITORY_APK = ROOT / "VXM-Karaoke-1.4.3-kitkat.apk"
SPEC = importlib.util.spec_from_file_location("apk_manifest_inventory", SCRIPT)
assert SPEC and SPEC.loader
module = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = module
SPEC.loader.exec_module(module)


class BinaryManifestInventoryTests(unittest.TestCase):
    def test_utf8_short_length(self):
        self.assertEqual(module._u8_length(bytes([0x7F]), 0), (127, 1))

    def test_utf8_extended_length(self):
        self.assertEqual(module._u8_length(bytes([0x81, 0x23]), 0), (0x123, 2))

    def test_utf16_short_length(self):
        self.assertEqual(module._u16_length(bytes([0x05, 0x00]), 0), (5, 2))

    def test_utf16_extended_length(self):
        self.assertEqual(
            module._u16_length(bytes([0x01, 0x80, 0x02, 0x00]), 0),
            ((1 << 16) | 2, 4),
        )

    def test_rejects_non_binary_xml(self):
        with self.assertRaises(module.BinaryXmlError):
            module.parse_binary_manifest(b"not Android XML")

    def test_rejects_truncated_xml_header(self):
        with self.assertRaises(module.BinaryXmlError):
            module.parse_binary_manifest(bytes([3, 0, 8, 0, 20, 0, 0, 0]))

    @unittest.skipUnless(REPOSITORY_APK.is_file(), "repository APK is not present")
    def test_repository_apk_manifest_has_kitkat_minimum(self):
        report = module.inspect_apk_manifest(REPOSITORY_APK)
        self.assertEqual(report["manifest"].get("package"), "com.vxm.karaoke")
        self.assertEqual(report["uses_sdk"].get("minSdkVersion"), 19)
        self.assertLessEqual(report["uses_sdk"]["minSdkVersion"], 19)
        self.assertEqual(report["application"].get("name"), "com.vxm.karaoke.SecureApplication")


if __name__ == "__main__":
    unittest.main()

import importlib.util
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SCRIPT = ROOT / "scripts" / "apk_abi_inventory.py"
REPOSITORY_APK = ROOT / "VXM-Karaoke-1.4.3-kitkat.apk"
SPEC = importlib.util.spec_from_file_location("apk_abi_inventory", SCRIPT)
assert SPEC and SPEC.loader
module = importlib.util.module_from_spec(SPEC)
sys.modules[SPEC.name] = module
SPEC.loader.exec_module(module)


class ApkAbiInventoryTests(unittest.TestCase):
    def make_apk(self, entries):
        handle = tempfile.NamedTemporaryFile(suffix=".apk", delete=False)
        handle.close()
        path = Path(handle.name)
        with zipfile.ZipFile(path, "w") as apk:
            for name in entries:
                apk.writestr(name, b"native-library")
        self.addCleanup(path.unlink, missing_ok=True)
        return path

    def test_detects_armv7_and_arm64_libraries(self):
        path = self.make_apk([
            "lib/armeabi-v7a/libplayer.so",
            "lib/arm64-v8a/libplayer.so",
            "assets/remote.html",
        ])
        report = module.inspect_apk_abis(path)
        self.assertEqual(report["abis"], ["arm64-v8a", "armeabi-v7a"])
        self.assertEqual(report["libraries"]["armeabi-v7a"], ["libplayer.so"])

    def test_does_not_treat_non_library_entries_as_abis(self):
        path = self.make_apk([
            "lib/armeabi-v7a/",
            "lib/armeabi-v7a/readme.txt",
            "assets/libfake.so",
            "lib/arm64-v8a/libreal.so",
        ])
        report = module.inspect_apk_abis(path)
        self.assertEqual(report["abis"], ["arm64-v8a"])

    def test_missing_required_armv7_is_detected(self):
        path = self.make_apk(["lib/arm64-v8a/libplayer.so"])
        report = module.inspect_apk_abis(path)
        missing = sorted({"armeabi-v7a"} - set(report["abis"]))
        self.assertEqual(missing, ["armeabi-v7a"])

    def test_invalid_zip_is_rejected(self):
        handle = tempfile.NamedTemporaryFile(suffix=".apk", delete=False)
        handle.write(b"not an apk")
        handle.close()
        path = Path(handle.name)
        self.addCleanup(path.unlink, missing_ok=True)
        with self.assertRaises(ValueError):
            module.inspect_apk_abis(path)

    @unittest.skipUnless(REPOSITORY_APK.is_file(), "repository APK is not present")
    def test_repository_apk_includes_armv7(self):
        report = module.inspect_apk_abis(REPOSITORY_APK)
        self.assertIn("armeabi-v7a", report["abis"])


if __name__ == "__main__":
    unittest.main()

#!/usr/bin/env python3
"""Compare the repository APK with the APK originally supplied for Karaoke NPH.

The script reads the APK in place and reports per-entry SHA-256 comparisons.
It never modifies the APK.
"""
from __future__ import annotations

import hashlib
import os
import sys
import zipfile

EXPECTED_APK_SHA256 = "ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8"
EXPECTED = {
    "classes.dex": "57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba",
    "classes2.dex": "82fa98063e7bd8da146ac018d1cecc94850b701396814bf589690faab70e10f1",
    "assets/remote.html": "d27436c4d8b276c074d2c2b4a15b545b10f47f76f33b2e613bd0afd0d92711c2",
    "assets/donate.png": "78e59628b33b2456f5c8cd2242c8a01f69f2d1425ddfabf1236a9762168b91fe",
    "lib/armeabi-v7a/libkaraokepitch.so": "7c11fe5092080a883ee7a2777da275063eed4a4eebce085a23db2bba761b3394",
    "lib/arm64-v8a/libkaraokepitch.so": "5bc45bcde7bcda7e2babd4bd6e74e6307da1f75433d23cafb0a3a59ace6873b2",
    "lib/armeabi-v7a/libconscrypt_jni.so": "afc1b6b0773522a808b204d93a464194b41f790eb98e4dc0b344e0f6310d04ee",
    "lib/arm64-v8a/libconscrypt_jni.so": "e56cef08ace020564ec2de3899cdc0c7bb3ae3123dc547df544055f23636acb6",
    "resources.arsc": "67286d11efeb74f95b101ef92945cdfa5a9f1d091595186892e0e918356e99af",
    "AndroidManifest.xml": "092f0afb478d5b8314003c9fd30b243ff3f0a1c0edb76d904c2f5cd37c23d76d",
    "META-INF/CERT.RSA": "ae2ad94250ede9b5fc424b3f81828fde3c30563c3cb0e06414c7cf5dc05150fd",
}


def sha256(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def main() -> int:
    apk = sys.argv[1] if len(sys.argv) > 1 else "VXM-Karaoke-1.4.3-kitkat.apk"
    if not os.path.isfile(apk) or os.path.getsize(apk) == 0:
        print(f"ERROR: APK missing or empty: {apk}")
        return 2

    with open(apk, "rb") as handle:
        whole_hash = sha256(handle.read())

    print("KARAOKE NPH APK REFERENCE COMPARISON")
    print(f"Candidate: {apk}")
    print(f"Candidate size: {os.path.getsize(apk)} bytes")
    print(f"Candidate APK SHA256: {whole_hash}")
    print(f"Supplied reference APK SHA256: {EXPECTED_APK_SHA256}")
    print(f"Whole APK identical: {'YES' if whole_hash == EXPECTED_APK_SHA256 else 'NO'}")
    print()
    print("PER-ENTRY SHA256 COMPARISON")
    print("STATUS\tENTRY\tSIZE_BYTES\tCANDIDATE_SHA256")

    matches = differences = missing = 0
    dex_results: dict[str, bool] = {}
    try:
        with zipfile.ZipFile(apk, "r") as archive:
            bad_member = archive.testzip()
            if bad_member:
                print(f"ERROR: ZIP CRC test failed at {bad_member}")
                return 3

            available = set(archive.namelist())
            for name, expected_hash in EXPECTED.items():
                if name not in available:
                    print(f"MISSING\t{name}\t-\t-")
                    missing += 1
                    if name in ("classes.dex", "classes2.dex"):
                        dex_results[name] = False
                    continue

                data = archive.read(name)
                candidate_hash = sha256(data)
                same = candidate_hash == expected_hash
                print(f"{'MATCH' if same else 'DIFFER'}\t{name}\t{len(data)}\t{candidate_hash}")
                if same:
                    matches += 1
                else:
                    differences += 1
                if name in ("classes.dex", "classes2.dex"):
                    dex_results[name] = same

    except (OSError, zipfile.BadZipFile) as exc:
        print(f"ERROR: Cannot read APK ZIP: {exc}")
        return 4

    print()
    print(f"SUMMARY: {matches} matched, {differences} differed, {missing} missing")
    both_dex_match = all(dex_results.get(name, False) for name in ("classes.dex", "classes2.dex"))
    print("DEX RESULT: " + (
        "BOTH DEX FILES MATCH THE SUPPLIED APK"
        if both_dex_match else
        "AT LEAST ONE DEX FILE DIFFERS OR IS MISSING"
    ))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

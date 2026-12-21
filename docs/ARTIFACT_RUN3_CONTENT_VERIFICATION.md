# Run #3 artifact content verification

Verification date: 2026-12-21  
Workflow run: [50696851670](https://github.com/nhanphuchoa-ops/karaoke-NPH/actions/runs/50696851670)  
Artifact ID: `17393854196`  
Artifact name: `karaoke-nph-decompiled-reference`

## Direct archive inspection

The artifact ZIP was downloaded using the connected GitHub artifact integration and inspected locally. Its SHA-256 was:

```
780631eb103aaaa2c3ca63febc76a895226156264f613d526df2f2699934bd81
```

The ZIP contained:
- `karaoke-nph-decompiled-reference.tar.gz`
- `karaoke-nph-decompiled-reference.tar.gz.sha256`

The nested TAR.GZ was listed with `tar -tzf`. The exact member below was present:

```
./reports/reference-apk-comparison.txt
```

This is direct evidence from the downloaded artifact archive, not an inference from workflow YAML or job logs.

## Scope

This confirms the report file is included in the nested TAR.GZ for run #3. It does not establish that the exact same report file is committed in the repository; it is a runtime-generated CI report. A later workflow update also adds the loose report as a separate path in the outer Actions artifact for easier inspection in future runs.

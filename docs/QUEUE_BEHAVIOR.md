# Queue behavior reconstructed from the supplied APK

## Reference

- APK SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`
- Primary DEX SHA-256: `57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba`

## Original data model

The obfuscated queue class is `A.j`:
- `A.j.i` stores the current song (`LW0/t`).
- `A.j.h` stores pending songs in an `ArrayList`.

The current song and waiting list are separate. The first song is not simply element zero of the waiting array.

## State transitions directly observed in DEX

| Operation | Original method | Observed transition |
|---|---|---|
| Add song | `MainActivity.a(LW0/t;)` | If current is null, assign the new item to current; otherwise append to pending. |
| Play selected now | `MainActivity.h(String)` | Find a matching pending queue item by its unique UUID, remove it, assign it to current, then call `MainActivity.j()`. |
| Prioritize selected | `MainActivity.i(String)` | Remove the matching pending item and insert it at index 0; call `MainActivity.j()`. |
| Delete selected | `MainActivity.l(String)` | Use `removeIf` with a predicate carrying the selected video ID; call `MainActivity.j()`. |
| Advance to next | `A.j.E()` | Set current to the first pending item and remove it; set current to null if pending is empty. |
| Refresh / apply current | `MainActivity.j()` | Read current, update the player when its video ID changes, schedule/preload the first pending item and refresh the TV UI. |
| Refresh TV waiting list | `MainActivity.s()` | Pass a snapshot of pending items into `LW0/G;.p(ArrayList)`. |

The TV button-to-method mapping is documented with the DEX evidence chain in `TV_SELECTION_UI_RECOVERY.md`.

## Reconstructed framework-independent class

`core/src/main/java/com/vxm/karaoke/core/SongQueue.java` mirrors these state transitions without Android imports. It is synchronized to preserve the original queue object's synchronized access pattern.

The class deliberately keeps the current song separate from pending items. Its ID provider must return the unique queue-item UUID (`SongItem.getQueueId()`), not the YouTube video ID; this preserves independent operations on duplicate videos. It does not impose a new deduplication policy. The original add path appends to pending; it does not demonstrate a dedupe check at that point.

## Current limits

- The Android activity and Media3 player are not yet reconstructed or connected to this core class.
- Playback-completion handling is identified through DEX call sites that advance the queue; each trigger and error branch still needs a full control-flow pass.
- Duplicate video IDs are possible in the underlying list; behavior for multiple identical IDs depends on the specific original method's loop/predicate.
- No APK has been built from this source yet.

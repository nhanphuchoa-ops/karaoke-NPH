# TV song-selection UI recovery — supplied APK

## Reference identity

All findings in this document come from the conversation-upload APK, not the repository APK used in the earlier CI run.

- APK SHA-256: `ea17de70810a3c5f4a17e256d97263dc12774f89e9ebd9e6fe95cd890889f8d8`
- `classes.dex` SHA-256: `57f25b0773a75a0b6a0865ac07d3ce4ed9cfede656bbb3ee9e1f2d9a5e35d5ba`
- `classes2.dex` SHA-256: `82fa98063e7bd8da146ac018d1cecc94850b701396814bf589690faab70e10f1`
- DEX class definitions: 2,510 in `classes.dex` plus 673 in `classes2.dex` (3,183 total).

The inventory was produced with `scripts/dex_inventory.py`, a read-only, Python-standard-library tool. It extracts class, field and method metadata and can scan method instruction streams for referenced string constants and method calls. It is an inventory tool, not a Java/Smali decompiler.

## Primary TV UI class: `LW0/G;`

The supplied primary DEX defines `LW0/G;`; the repository/CI APK previously decompiled does not. The class metadata is:

- 31 fields: 1 static and 30 instance fields.
- 19 methods: 5 direct and 14 virtual.
- Constructor: `LW0/G;-><init>(Lcom/vxm/karaoke/MainActivity;LI/h;)V`.
- Holds a reference to `MainActivity`, a `Handler`, an `ExecutorService`, an `LruCache`, a `FrameLayout`, several `LinearLayout` containers, a `HorizontalScrollView`, a `ScrollView`, text views, buttons, an image view and an `ArrayList`.

### Confirmed UI text and controls

String constants referenced by the UI constructor and queue renderer include:

- Search / keyboard: `NHẬP TÊN BÀI…`, `TÌM`, `QWERTYUIOP`, `ASDFGHJKL`, `ZXCVBNM`, `1234567890`, `CÁCH`, `⌫`.
- Connection hint: `Quét mã để vào web chọn bài`.
- Playback controls: `TẠM DỪNG`, `BÀI TIẾP`.
- Queue: `DANH SÁCH ĐÃ CHỌN`, `Chưa có bài chờ`, `PHÁT`, `ƯU TIÊN`, `XÓA`.
- Exit confirmation: `Thoát Karaoke?`, `Ở LẠI`, `THOÁT`.

The keyboard row strings and the constructor's `View` focus setup indicate an on-TV keyboard that supports focus navigation. The class also attaches a key listener and a focus-change listener to queue-related views.

## Method-level evidence

Names are obfuscated, so the responsibilities below are based on referenced instructions, constants and call sites rather than guessed source-level names.

| Method | Direct evidence from its DEX code | Supported interpretation |
|---|---|---|
| `<init>(MainActivity, I/h)` | Creates layout containers, search text field, key buttons, scroll containers, focus links and playback controls; calls `p(ArrayList)` | Builds the TV search/keyboard/queue UI. |
| `k(boolean)` | Uses the heading `DANH SÁCH ĐÃ CHỌN`; changes view visibility and focus | Opens/closes or switches the selected-queue panel. |
| `o(String)` | Reads and edits the search `TextView` contents one character at a time | Handles virtual-key input, including text edits. |
| `p(ArrayList)` | Shows the empty-queue message; creates queue rows; references `PHÁT`, `ƯU TIÊN`, `XÓA`; attaches key/focus listeners | Rebuilds the TV waiting-list display and its row controls. |
| `b(LinearLayout)` | Reads child tags and updates activated/visibility state | Updates visual selection/focus state. |
| `n(LW0/t, String)` | Creates a card with image, text and an `LruCache`; uses an executor for work | Builds an item/card with asynchronously loaded image data. |
| `i()` | Checks current activity focus and view visibility | Handles focus or keyboard/view state; exact intent needs instruction-level review. |

## Related callbacks and activity integration

The supplied `MainActivity` contains 32 fields and 29 methods. Its `onCreate()` directly constructs `LW0/G;`, so this UI is part of the app's startup layout rather than an unrelated asset.

Other observed integration points:

- `MainActivity.s()` calls `LW0/G;.p(ArrayList)` to refresh the queue display.
- `MainActivity.dispatchKeyEvent()` and `onBackPressed()` call `LW0/G;.k(boolean)`, showing that TV key/back navigation controls the queue panel.
- `MainActivity.c()` hides the Android soft keyboard via `InputMethodManager`; the TV UI also has its own on-screen keyboard.
- `LW0/A.run()` reads the search text, trims it, updates a “Đang tìm karaoke” status, dispatches background work and later interacts with the activity/UI.
- `LW0/C.onClick()` adds a `LW0/t` song item through `MainActivity.a(LW0/t;)`.
- `LW0/E.onKey()` and `LW0/F.onFocusChange()` call back into `LW0/G;` to update focus/selection state.
- `LW0/D.run()` dispatches to three activity methods (`l(String)`, `i(String)`, `h(String)`) from the queue row actions. The exact mapping from each displayed button to each obfuscated action branch remains to be verified before reimplementation.

## Engineering implications

1. Reconstruct this TV layer as a first-class part of the app. Do not replace it with only the phone remote page.
2. Preserve the on-screen keyboard, D-pad focus movement, queue rendering, play/priority/delete actions, panel visibility and exit confirmation.
3. Keep phone remote/server behavior separate from the TV UI, while using the activity's existing queue/playback operations as the integration boundary.
4. Do not alter the matching `classes2.dex`, resources or native libraries unless a feature requires it and a regression test is available.
5. A full source reconstruction still requires a proper decompiler/Smali pass over this exact supplied `classes.dex`. This report provides reliable class and call-reference evidence, not recovered Java source.
6. This APK validates its signing certificate at startup. A modified APK signed with an unknown key may fail the app's existing integrity check; do not claim a modified release will launch until signing is resolved.

## Reproduce the inventory

Run from a shell with Python 3:

```bash
python3 scripts/dex_inventory.py path/to/reference.apk --class 'LW0/G;' --code-refs --json tv-ui-inventory.json
python3 scripts/dex_inventory.py path/to/reference.apk --class 'Lcom/vxm/karaoke/MainActivity;' --code-refs --json main-activity-inventory.json
```

The tool reads the APK and writes reports only; it never modifies the APK.

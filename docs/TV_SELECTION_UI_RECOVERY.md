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
- `LW0/D.run()` reads an action index and dispatches through a packed-switch to `MainActivity.h(String)`, `i(String)` or `l(String)`. The queue renderer creates the visible labels and callback objects in corresponding order, so the button-to-method mapping can be traced.

### Verified button-to-action mapping

The instruction stream in `LW0/G;.p(ArrayList)` creates the label array in this order: `PHÁT`, `ƯU TIÊN`, `XÓA`. It creates three `LW0/D` callback objects with action values 0, 1 and 2, then iterates both arrays by the same index when creating the buttons.

The `packed-switch` inside `LW0/D.run()` resolves those action values as follows:

| TV button | Callback action | MainActivity method | Direct behavior observed in the method |
|---|---:|---|---|
| `PHÁT` | 0 | `h(String)` | Finds a matching queue entry, removes it, then calls `j()` to refresh/process playback. |
| `ƯU TIÊN` | 1 | `i(String)` | Finds a matching queue entry, removes it and inserts it at index 0, then calls `j()`. |
| `XÓA` | 2 (switch default) | `l(String)` | Uses `removeIf` with a predicate carrying the selected string, then calls `j()`. |

This mapping is derived from the button-label array, callback action values, packed-switch targets and the called MainActivity methods. It is stronger than inferring behavior from the Vietnamese labels alone.

### Search and result selection flow

The supplied DEX also exposes the adjacent search pipeline:

1. `LW0/A.run()` reads and trims the TV search field.
2. The activity has `MainActivity.t(String)`, which validates and extracts IDs from supported YouTube URL forms (including youtu.be, youtube.com watch URLs, /shorts/ and /embed/ paths). A valid direct video link is converted into a `LW0/t` item and passed to `MainActivity.a(LW0/t)`.
3. The same search runnable also dispatches a background worker, `LW0/i`, which calls `android.support.v4.media.session.b.w(String,String)` to obtain a JSON array, then posts a UI callback with `runOnUiThread`.
4. `LB0/c.run()` consumes JSON result fields `id`, `title`, `channel`, `len`, `nam`, `nu` and `ca`; it constructs `LW0/t` song objects and builds selectable result cards using `LW0/G;.n(LW0/t,String)`.
5. Each result card gets an `LW0/C` click listener. `LW0/C.onClick()` passes the selected song to `MainActivity.a(LW0/t)`, which appends it to the queue and refreshes the UI/playback state.
6. The result callback handles an empty result set with `Không tìm thấy bài` and shows the guidance `Chọn bài để thêm vào hàng chờ`.

The full request implementation behind the obfuscated helper `b.w(String,String)` still needs dedicated inspection before its network endpoint, API-key handling, paging and error behavior are documented.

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


## Verified queue-button semantics from supplied primary DEX

A second instruction-level pass confirmed the packed-switch targets and the order in which the label and callback arrays are paired. This resolves the exact action mapping:

| Visible TV button | Callback value | MainActivity method | State operation |
|---|---:|---|---|
| `PHÁT` | 0 | `h(String)` | Find the selected pending song, remove it from the waiting list, assign it as the current song, then call `j()` to apply playback. |
| `ƯU TIÊN` | 1 | `i(String)` | Move the selected pending song to index 0 of the waiting list, then call `j()` to refresh/preload state. |
| `XÓA` | 2 | `l(String)` | Remove pending entries matching the selected song's unique queue-item UUID using `removeIf`, then call `j()`. |

Evidence chain:
1. `LW0/G;.p(ArrayList)` creates the text labels in the visible order `PHÁT`, `ƯU TIÊN`, `XÓA`.
2. It constructs three `LW0/D` Runnable callbacks with action values 0, 1 and 2, stores them into a Runnable array at matching indexes, and pairs each label and callback by the same loop index when creating its button.
3. `LW0/D.run()` reads its action field and uses a packed-switch: case 0 targets the block calling `MainActivity.h(String)`; case 1 targets `MainActivity.i(String)`; the default/case 2 block calls `MainActivity.l(String)`.
4. The actual supplied `MainActivity` DEX method bodies confirm that `h(String)` writes the selected song into the queue's current-song field and removes it from pending; `i(String)` removes and inserts the selected item at index 0; `l(String)` invokes `removeIf` with a predicate constructed using the selected ID.

## Current / waiting queue lifecycle

The queue model is `A.j` in the DEX:
- One field stores the current song; another stores the waiting `ArrayList`.
- `MainActivity.a(LW0/t;)` sets current when current is null; otherwise it appends the new song to the waiting list.
- `A.j.E()` assigns current to the first waiting item (or null if empty) and removes that item from the list.
- A playback callback invokes `A.j.E()` and then `MainActivity.j()`, connecting the waiting list to automatic next-song playback.

The standalone reconstruction of these state operations is in `core/src/main/java/com/vxm/karaoke/core/SongQueue.java`. See `docs/QUEUE_BEHAVIOR.md`.

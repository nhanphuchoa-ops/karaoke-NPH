# Song metadata parser reconstructed from the supplied APK

## Evidence

The supplied APK's primary DEX contains `LW0/u`, which defines five compiled regular-expression patterns and a static method that returns an ordered list of label/value pairs.

Recovered patterns and outputs:

| Detection | Pattern | Output label | Output value |
|---|---|---|---|
| Female vocal | `tone\s*n(ữ|ư|u)` | `Tone Nữ` | `nu` |
| Male vocal | `tone\s*nam` | `Tone Nam` | `nam` |
| Duet | `song\s*ca` | `Song ca` | `ca` |
| Named key | Tone / Key / Giọng followed by a note | `key` | matched note |
| Bracketed key | note inside round or square brackets | `key` | matched note |

The note syntax recovered from DEX is `[A-G][#b]?m?`, e.g. `C`, `D#m`, or `Bb`.

## Reconstructed Java component

`core/src/main/java/com/vxm/karaoke/core/SongMetadataParser.java` implements these rules without Android dependencies. It returns ordered `Tag(label, value)` objects and an unmodifiable list.

The component is intentionally small and isolated so it can later be called by the TV search-result and waiting-queue cards without coupling metadata parsing to the Android UI.

## Tests

The lightweight Java test runner covers female tone, male tone plus named key, duet plus bracketed flat key, titles without metadata, null/empty titles, and immutability of the returned list.

Run with Java 8 or later:

```bash
mkdir -p build/core-java
javac --release 8 -d build/core-java \
  core/src/main/java/com/vxm/karaoke/core/SongMetadataParser.java \
  core/src/test/java/com/vxm/karaoke/core/SongMetadataParserTest.java
java -cp build/core-java com.vxm.karaoke.core.SongMetadataParserTest
```

Java 8 compilation here is used to restrict the API surface; the implementation itself uses basic collections, locale and regular-expression APIs available to the Android 4.4 target. It is not yet integrated into an Android app module because the repository does not yet contain the reconstructed Gradle application project.

# Black Lantern Corps

An addon for [In Brightest Day](https://github.com/amblelabs/in-brightest-day) that adds the Black Lantern Corps.
It does not change In Brightest Day's code; it hooks in with mixins, so the base mod can be updated separately.

## Requirements

- Minecraft 26.3, Fabric Loader 0.19.5+, Fabric API
- In Brightest Day and its own requirements (Player Animation Library, Fabric Language Kotlin, Fzzy Config)

## Building

1. Build In Brightest Day (`gradlew build` in its repo) and copy its jar from `build/libs` into this project's `libs` folder.
2. Run `gradlew build` here. The addon jar is in `build/libs`.
3. Put both jars (plus In Brightest Day's requirements) in your `mods` folder.

## Notes

- Blocks, items and powers use the addon's own `blacklantern:` ids. Worlds made with the old fork version will lose those blocks and items.
- Settings live in their own config, `blacklantern/server`, separate from In Brightest Day's.

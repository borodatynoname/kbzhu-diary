# Repository screenshots

These are real captures from the running app on separate Android and iPhone simulators.
The foods, profile, and diary records are fictional demo data. Production code was not
changed for the captures.

| File | Screen |
| --- | --- |
| `android-home.png` | Android Home |
| `iphone-home.png` | iPhone Home |
| `android-diary.png` | Diary by date |
| `android-add.png` | Portion weight and live nutrition calculation |
| `android-profile.png` | Manual daily targets |

Device frames are schematic: they distinguish Android and iPhone without claiming to
reproduce a specific model. The screenshots are drawn inside the frames without changing
their content; surrounding captions are separate from the app UI.

To refresh the gallery, replace the source PNGs with new captures of the same screens.
Use a separate test installation with fictional data, light mode, and a closed keyboard.
Current Android captures are 1080×2340; the iPhone capture is 1206×2622.
The simulator status-bar tools set the displayed time to 9:41.

Then run from the repository root on macOS:

```sh
swift scripts/render-readme.swift
```

The script uses system AppKit/CoreGraphics and writes `docs/images/overview.png` and
`docs/images/screens.png`. It needs no external libraries, image-generation services,
or image hosting. Visually inspect both outputs before committing them.

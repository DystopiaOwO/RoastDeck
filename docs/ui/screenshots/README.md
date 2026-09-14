# UI Screenshot Catalog

This directory stores real rendered Compose screenshots used by the component
catalog. Filenames should identify the surface and mode, for example:

```text
warm-workshop-light.png
warm-workshop-dark.png
```

Each screenshot record must include:

- app commit or version;
- emulator/device model and Android version;
- theme mode and language mode;
- screen density/size;
- capture date;
- the catalog components visible in the image.

`ART-18` defines the catalog structure and demo screen. At implementation time
this workspace has no Android emulator/AVD available, so real PNG captures are
pending emulator or physical-device rendering. The concept board generated for
visual direction selection is intentionally not copied here as screenshot
evidence; it is not a runtime render.

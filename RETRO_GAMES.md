# Local retro games

The dark Android launcher theme shows **Retro games** when a local catalog is present. Free My TV hands games to RetroArch (32-bit). Set up the emulator and compatible cores on your own device.

Place the JSON catalog in **Android/media/io.freemytv/RetroGames/catalog.json** on internal storage. Use a JSON array.

    [
      {"title": "Example game", "system": "SNES", "file": "example.sfc"}
    ]

Place your own game in **RetroGames/SNES/example.sfc**. The optional preview is **RetroGames/SNES/example.png**.

For removable storage, keep the JSON on internal storage in **Android/media/io.freemytv/UsbCatalog/<volume-id>/catalog.json**. Place the preview alongside it in the system subfolder. Put your game files in **Android/media/io.freemytv/RetroGames/<system>/** on the removable volume. The launcher lists the volume's catalog when Android reports that volume as mounted. The emulator needs permission to open the files.

Supported system names are SNES, GBA, PSX, and PS2. PS2 support depends on the available Play! build, GPU driver, and hardware.

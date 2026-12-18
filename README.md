# NoneClient Free

A client-side Fabric mod for Minecraft Java 1.21.11. Free includes the NoneClient ClickGUI with 28 visual controls and 21 sky styles.

## Install

Use Java 21, Fabric Loader 0.20.1 or later and Fabric API for Minecraft 1.21.11. Place the release JAR in the profile's mods directory. Use a separate profile from the paid NoneClient mod.

## Controls

- Press Right Shift to open ClickGUI. Use the size buttons to scale the menu from 52% to 96%. Left-click a module to toggle it. Ctrl+F searches modules.
- Drag a header to move a column or drop it on another header to reorder. Right-click a header to fold it. Drag the dots to reorder modules within a column.
- Right-click any module for its settings and keybind. Right-click Sky shaders to browse animated previews, scroll through all 21 styles, and right-click a tile to favorite it. Change the sky with the footer arrows. Reset layout restores the default column and module order.
- Enable Zoom and hold C to zoom. Escape closes the menu.
- Preferences are local to the profile in `config/nonefree.properties`. No license key or network authentication is required by this edition.

## Build

From this directory with JDK 21 installed, run `gradlew.bat build` on Windows or `sh gradlew build` on macOS and Linux. The first build downloads dependencies. The release artifact is `build/libs/nonefree-1.25.4.jar`.

Run `gradlew.bat runSmokeTest` or `sh gradlew runSmokeTest` to open a separate development client. The test renders ClickGUI and exits with a NONEFREE_OK log marker. The smoke harness is excluded from release builds.

## Credits and rights

Work Sans is included with its SIL Open Font License in `src/main/resources/assets/nonefree/font/work-sans-license.txt`. The client code is all rights reserved. Publishing readable source does not grant an additional redistribution license.

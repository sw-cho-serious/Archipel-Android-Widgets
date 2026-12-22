# Archipel — Android Widget Engine

**Create Android home screen widgets with AI and JSON. No coding required.**<br>
*Your life, an archipelago.*

[Download RC3](https://github.com/sw-cho-serious/Archipel-Android-Widgets/releases/tag/v1.0.0-rc3) · [Creator Kit](creator/README.md) · [繁體中文](README.zh-Hant.md)

![Three built-in island widgets on Android home screens](archipel_device_showcase_rc3.png)

Build a weather widget, a task list or a floating harbor whose lighthouse turns on after dark. Give an AI the [schema](widget.schema.json) and describe your idea, or write the JSON yourself. Import one file into Archipel without recompiling the app.

![Vesper Keep, Season Grove and Lantern Harbor by day and night](exhibit.png)

[Privacy](PRIVACY.md) · [Release notes](CHANGELOG.md)

## Why Archipel

Try asking an AI to “build a floating café whose sign lights up when I plug in my phone.” You choose the idea, the AI describes the layers and conditions, and Android draws the scene using local state when the widget refreshes.

- **Public and private by design.** Share the engine, examples and Creator Kit. Keep your private feeds, signing keys and automations separate.
- **Offline from the start.** The three islands work without an account. Google Drive sync through Apps Script is optional.
- **An open experiment.** Original work is shared as-is under [Apache 2.0](LICENSE). Fork it and invite different AIs to populate your archipelago.

## Built With a Crew of AIs

This started as a “useless toy” experiment. Each collaborator claimed a territory on the same home screen.

| Member | Territory & contribution |
| --- | --- |
| **Spark** | Industrial and marine islands, home screen showcase and social preview |
| **Muse** | Forests and natural scenes |
| **Anti** | Field monitoring and status station |
| **Stitch** | Visual concepts and design direction |
| **Codex** | Android engine, world map and sky castle |
| **Founder** | Chief Wish Officer and on-device QA |

*Flip and cube transitions in third-party demos come from the launcher, such as Square Home.*

## Inside the app

Three samples are included. No cloud account or network connection is required for the islands. The built-in weather panel uses Open-Meteo when available. Each artwork is a declarative scene redrawn from local state. Home screen transitions belong to your launcher.

| Try an island | What changes |
| --- | --- |
| [Vesper Keep](app/src/main/assets/islands/archipel_vesper.json) | Hour hand and illuminated windows |
| [Season Grove](app/src/main/assets/islands/archipel_grove.json) | Seasonal colors and fireflies |
| [Lantern Harbor](app/src/main/assets/islands/archipel_harbor.json) | Lighthouse beam after dark |

Open **Library → ••• → Share creation** to send a JSON file with Android’s share sheet. The original HTML, API URLs and original data are included. Review private information first. Cached live responses, device readings and pairing credentials are not added. To create a new island use **Settings → Copy AI prompt** and give your AI the [schema](widget.schema.json) and [example](app/src/main/assets/islands/archipel_vesper.json). Choose a new ID. Use **Settings → Restore sample islands** to bring back deleted examples.

See [optional sync setup](gas/README.md). The dashboard, widget picker and cloud screens follow system appearance. Each creation controls its own colors.

[繁體中文](README.zh-Hant.md) · [Widget schema](widget.schema.json) · [Five-language example](examples/starport.json)

Archipel turns small bundles of HTML and JSON into Android home screen widgets. Add the same provider more than once to give each tile a different scene, metric or list. A tap opens the interactive page. The world map gathers installed scenes inside the app.

## Try a first island

1. Download the debug APK from the RC3 prerelease or build it as described below. Install it on an Android 6+ device.
2. Open Library and try one of the three included scenes. For a fourth island, tap **Import** and choose [starport.json](examples/starport.json). Only enable creations you trust. Their detail pages can run JavaScript locally.
3. Long-press your home screen, select **Widgets → Archipel** and choose **Starport Observatory**. Plug in your phone and refresh the widget to see the charging effect.
4. Under **Settings → Language**, select the system default or English, Traditional Chinese, Japanese, Korean or French. Chinese locales use Traditional Chinese. Other unsupported languages fall back to English.
5. Under **Settings → Weather location**, enter a name and tap Search cities. Pick a match and tap Apply. You can also enter coordinates directly. For Kyoto try 35.0116, 135.7681. The Douliu button restores the default. Changing location clears the old weather cache and requests a new forecast.

## Create a widget

Import a JSON object with keys `widget`, `data` and `html`, or a ZIP with `widget.json`, `data.json` and `index.html` at the root. Use a unique ID. Imported files with matching IDs can replace installed copies after confirmation. The optional title map requires Archipel 0.9 or later.

```json
{
  "widget": {
    "version": 1, "id": "my_tides", "template": "metric_card",
    "title": "Tides", "i18n": {"en":"Tides","zh-Hant":"潮汐","ja":"潮汐","ko":"조석","fr":"Marées"},
    "value": "{{height}} m"
  },
  "data": {"height": 1.2},
  "html": "<main>1.2 m</main>"
}
```

The title falls back to the original when no translation matches. Detail pages can use `window.ARCHIPEL_LANG` and `window.SPACE_DATA`. Existing IDs, user text, API data and third-party pages retain their original content. No translation service is used.

## Data and privacy

Built-in weather and shared weather fields use [Open-Meteo](https://open-meteo.com/) with coordinates and no GPS permission. A manual city search sends the typed name to Open-Meteo Geocoding (GeoNames data). Custom feeds keep their own URLs. Imported pages are disconnected from network access. Optional cloud pairing uses a user-provided Google Apps Script deployment. Read [GAS-API.md](GAS-API.md) before deploying. Keep tokens, pairing codes and signing files private. Holiday rules still use the Taiwan calendar. Background updates are subject to Android scheduling.

## Build and check

Use JDK 17, Android SDK 35 and Build Tools 34.0.0. Set ANDROID_HOME to your SDK directory.

```sh
chmod +x gradlew
./gradlew testDebugUnitTest assembleDebug
python3 -m pip install jsonschema
python3 design/check.py
```

The APK is in `app/build/outputs/apk/debug/`. The included GitHub Actions workflow builds a debug artifact. A new build environment uses its own debug signing key. An installed package can only be updated in place with a compatible signing certificate. No signing keys are included.

The application ID remains `dev.spacebox.widgettest`. Labels, titles and app-owned templates are localized. Some technical validation errors and older examples remain in Chinese. System dialogs and launcher previews follow the device language.

See [distribution notes](DISTRIBUTION.md) before publication.

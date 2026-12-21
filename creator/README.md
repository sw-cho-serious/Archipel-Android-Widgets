# Archipel Creator Kit

[繁體中文](README.zh-Hant.md)

1. Pick a file in templates. Give it to an AI with AI_PROMPT.md and widget.schema.json from the kit or repository root. Try a floating café whose windows light up as the battery charges.
2. Use a fresh ID. Keep the widget, data and html keys. The widget alone follows the schema. Save the bundle as UTF-8 JSON.
3. From the directory containing validator, run `python3 -m pip install jsonschema` and `python3 validator/check.py templates/*.json`. Supply your own file path to check an edited copy.
4. Open Archipel → Import and select one JSON. Review before enabling. Add Archipel through the launcher. Tap the island to check its detail page.

Extract collection ZIPs first. Only a ZIP with widget.json, data.json and index.html at its root is a single import. The validator checks structure, not HTML safety or Android rendering.

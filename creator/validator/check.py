"""Validate Archipel JSON bundles against the bundled widget schema."""
import json
import sys
from pathlib import Path
from jsonschema import Draft202012Validator, ValidationError

base = Path(__file__).resolve().parents[1]
schema = next(p / 'widget.schema.json' for p in (base, base.parent)
              if (p / 'widget.schema.json').is_file())
validator = Draft202012Validator(json.loads(schema.read_text(encoding='utf8')))
if not sys.argv[1:]:
    sys.exit('Usage: python3 check.py file.json [...]')
failed = False
for name in sys.argv[1:]:
    try:
        bundle = json.loads(Path(name).read_text(encoding='utf8'))
        if not isinstance(bundle, dict) or not isinstance(bundle.get('data'), dict) or not isinstance(bundle.get('html'), str) or not bundle['html'].strip():
            raise ValueError('Expected an object with data object and non-empty html string')
        validator.validate(bundle.get('widget'))
        print('OK', name)
    except (OSError, ValueError, ValidationError) as error:
        print(name, error, file=sys.stderr)
        failed = True
sys.exit(int(failed))

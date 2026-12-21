from pathlib import Path
import json,jsonschema
schema=json.load(open('widget.schema.json'))
jsonschema.Draft202012Validator.check_schema(schema)
validator=jsonschema.Draft202012Validator(schema)
for p in Path('examples').rglob('*.json'):
 if p.name=='data.json': continue
 d=json.loads(p.read_text())
 validator.validate(d.get('widget',d))
 print('OK',p)
for k in ['muse_lake','spark_lamp_works']:
 w=json.load(open('examples/'+k+'.json'))['widget']
 w['scene']['layers'][0]['execute']='not-allowed'
 assert not validator.is_valid(w)
for p in Path('app/src/main/assets/islands').glob('*.json'):
 bundle=json.loads(p.read_text())
 validator.validate(bundle['widget'])
 assert p.stem==bundle['widget']['id']
 print('OK',p)

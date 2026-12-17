"""Static integrity checks for this staged content slice (does not start Minecraft)."""
from pathlib import Path
import json,re,struct,zlib
root=Path(__file__).resolve().parents[1]
src=root/'src/main/resources'
assets=src/'assets/abyssalcraft'
data=src/'data/abyssalcraft'
manifest=json.loads((root/'content_manifest.json').read_text())
known=set(manifest['blocks'])|set(manifest['items'])|set(manifest['external'])
def read(p):return json.loads(p.read_text())
def resolve(item):assert not item.startswith('abyssalcraft:') or item.split(':',1)[1] in known,item
def inspect_entries(values):
 for obj in values:
  if obj['type']=='minecraft:item':resolve(obj['name'])
  if 'children' in obj:inspect_entries(obj['children'])
def check_png(p):
 rgb=p.read_bytes()
 assert rgb[:8]==b'\x89PNG\r\n\x1a\n'
 offset=8
 while offset<len(rgb):
  n=struct.unpack('>I',rgb[offset:offset+4])[0]
  data=rgb[offset+4:offset+8+n]
  assert struct.unpack('>I',rgb[offset+8+n:offset+12+n])[0]==zlib.crc32(data)&0xffffffff
  offset+=12+n
 assert offset==len(rgb)
def check_model(ref):
 if ref.startswith('abyssalcraft:'):
  assert (assets/'models'/(ref.split(':')[1]+'.json')).is_file(),ref
def check_texture(ref):
 if ref.startswith('abyssalcraft:'):
  assert (assets/'textures'/(ref.split(':')[1]+'.png')).is_file(),ref
for p in assets.glob('models/**/*.json'):
 d=read(p)
 if 'parent' in d:check_model(d['parent'])
 for v in d.get('textures',{}).values():check_texture(v)
for p in assets.glob('blockstates/*.json'):
 d=read(p)
 for v in d['variants'].values():check_model(v['model'])
for b in manifest['blocks']:
 for cat in ['blockstates','models/block','models/item']:
  assert (assets/cat/(b+'.json')).is_file(),(b,cat)
 d=read(data/'loot_table/blocks'/f'{b}.json')
 for pool in d['pools']:inspect_entries(pool['entries'])
for i in manifest['items']:
 assert (assets/'models/item'/f'{i}.json').is_file(),i
 check_png(assets/'textures/item'/f'{i}.png')
for i in (assets/'textures/block').glob('*.png'):check_png(i)
recipes=sorted((data/'recipe/content').glob('*.json'))
for p in recipes:
 d=read(p);resolve(d['result']['id'])
 for v in [*d.get('ingredients',[]),*d.get('key',{}).values(),*([d['ingredient']] if 'ingredient' in d else [])]:
  if 'item' in v:resolve(v['item'])
 if d['type']=='minecraft:crafting_shaped':
  assert 1<=len(d['pattern'])<=3 and len(set(map(len,d['pattern'])))==1
  assert set(''.join(d['pattern']))-{' '}==set(d['key'])
for p in data.glob('worldgen/configured_feature/content_*.json'):
 d=read(p)['config']
 for role in ['trunk','foliage']:resolve(d[role+'_provider']['state']['Name'])
s=(root/'src/main/java/com/shinoow/abyssalcraft/content/Content.java').read_text()
assert set(re.findall(r'^        block\("([a-z0-9_]+)"',s,re.M))==set(manifest['blocks'])
assert set(re.findall(r'^        addItem\("([a-z0-9_]+)"',s,re.M))==set(manifest['items'])
print(f'Content static checks: {len(manifest["blocks"])} blocks, {len(manifest["items"])} standalone items, {len(recipes)} recipes')

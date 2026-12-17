#!/usr/bin/env python3
"""Build a local 1.21.1 pack from a user-supplied official AbyssalCraft 1.12.2 JAR.

Reads ZIP entries without extracting them. Does not download or bundle textures.
The legacy models are used only to discover texture references; output model
definitions always start from the modern port's own model files.
"""
import argparse
from contextlib import nullcontext
from collections import Counter
from io import BytesIO
import json
from pathlib import Path
import re
import sys
import zipfile

NS = "abyssalcraft"
PREFIX = f"assets/{NS}/"
MODELROOT = f"{PREFIX}models/"
RESOURCE = re.compile(r"[a-z0-9_./-]+")

def safe_part(raw):
    return bool(RESOURCE.fullmatch(raw)) and all(x not in ('', '.', '..') for x in raw.split('/'))

def local_resource(raw):
    if not isinstance(raw, str) or not raw.startswith(NS + ":"):
        return None
    path = raw.split(":", 1)[1]
    return path if safe_part(path) else None

def read_bytes(archive, key, maxsize=8_000_000):
    try:
        zi = archive.getinfo(key)
    except KeyError:
        return None
    if zi.file_size > maxsize:
        raise ValueError(f"Oversize entry: {key}")
    return archive.read(zi)

def read_json(archive, key):
    value = read_bytes(archive, key, 250_000)
    if value is None:
        return None
    result = json.loads(value)
    return result if isinstance(result, dict) else None

def old_slots(archive, path, seen=None):
    seen = set() if seen is None else seen
    if path in seen or len(seen) >= 16 or not safe_part(path):
        return {}
    seen.add(path)
    doc = read_json(archive, f"{MODELROOT}{path}.json") or {}
    parent = local_resource(doc.get("parent"))
    base = old_slots(archive, parent, seen) if parent else {}
    bindings = doc.get("textures", {})
    if isinstance(bindings, dict):
        base.update(bindings)
    return base

def resolved(slots, key):
    seen = set()
    val = slots.get(key)
    while isinstance(val, str) and val.startswith("#"):
        key = val[1:]
        if key in seen:
            return None
        seen.add(key)
        val = slots.get(key)
    return local_resource(val)

def legacy_value(old, section, key, path):
    corresponding = {
        'particle': ('particle', 'all', 'side', 'top', 'layer0'),
        'side': ('side', 'all', 'texture', '0'),
        'top': ('top', 'end', 'all', 'up', '1'),
        'bottom': ('bottom', 'end', 'all', 'down', '1'),
        'all': ('all', 'side', 'texture', '0'),
        'end': ('end', 'top', 'all', '1'),
        'layer0': ('layer0', '0', 'all'),
        'cross': ('cross', '0', 'all')
    }
    options = corresponding.get(key, (key,))
    for slot in options:
        val = resolved(old, slot)
        if val:
            return val
    # Some books and utility items ship standalone texture icons.
    if section == "item" and key == "layer0":
        return f"items/{path.rsplit('/',1)[-1]}"
    return None

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('legacy_jar', type=Path)
    parser.add_argument('instance', type=Path, help='Minecraft instance folder, not the mods folder')
    parser.add_argument('--minecraft-jar', type=Path, help='Optional vanilla Minecraft 1.21.1 client JAR for layered ore backgrounds')
    src = parser.add_mutually_exclusive_group(required=True)
    src.add_argument('--mod-jar', type=Path, help='Built 1.21.1 port JAR')
    src.add_argument('--models', type=Path, help='Port assets/abyssalcraft/models directory')
    args = parser.parse_args()
    if args.mod_jar and args.legacy_jar.resolve() == args.mod_jar.resolve():
        parser.error('Select the original 1.12.2 and new 1.21.1 JARs separately')
    if not args.instance.is_dir():
        parser.error(f'Instance folder does not exist: {args.instance}')
    outdir = args.instance / 'resourcepacks'
    dest = outdir / 'AbyssalCraft Original Textures - local.zip'
    tmp = dest.with_suffix('.tmp')
    if dest.exists():
        parser.error(f'{dest.name} is already installed. Move it away first to install a fresh copy.')
    outdir.mkdir(parents=True, exist_ok=True)
    if tmp.exists():
        parser.error(f'An unfinished run left {tmp.name}; remove only that file if no import is running.')
    try:
        with zipfile.ZipFile(args.legacy_jar) as old:
            if not any(n.startswith(f'{PREFIX}textures/blocks/') for n in old.namelist()):
                parser.error('Expected an official legacy AbyssalCraft JAR with 1.12.2 texture paths.')
            if args.mod_jar:
                with zipfile.ZipFile(args.mod_jar) as new:
                    models = {n[len(MODELROOT):-5]:read_json(new,n) for n in new.namelist()
                              if n.startswith(MODELROOT) and n.endswith('.json') and safe_part(n[len(MODELROOT):-5])}
            else:
                models = {p.relative_to(args.models).as_posix()[:-5]:json.loads(p.read_bytes())
                          for p in args.models.rglob('*.json')}
            if not models:
                parser.error('No modern AbyssalCraft models were found.')
            client = args.minecraft_jar or (args.instance / 'versions/1.21.1/1.21.1.jar')
            if args.minecraft_jar and not client.is_file():
                raise ValueError(f'Minecraft client JAR was not found: {client}')
            with (zipfile.ZipFile(client) if client.is_file() else nullcontext()) as vanilla:
                mapping = json.loads(Path(__file__).with_name('legacy_texture_map.json').read_text())
                counts = import_pack(old, models, tmp, mapping, vanilla)
        if not (counts['textures']):
            raise ValueError('No matching textures were found; no pack was installed.')
        if dest.exists():
            raise ValueError(f'{dest.name} appeared during import. It was not overwritten.')
        tmp.rename(dest)
        print(f"Installed {dest}")
        print(f"{counts['models']} model overrides; {counts['textures']} textures; {counts['entity']} compatible entity textures.")
        print("Enable the pack in Minecraft Options > Resource Packs. Do not upload or share this pack.")
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        tmp.unlink(missing_ok=True)
        parser.exit(1,f'Import failed: {exc}\n')

def import_pack(old, models, out, mapping=None, vanilla=None):
    counts=Counter()
    copied=set()
    with zipfile.ZipFile(out,'x',zipfile.ZIP_DEFLATED) as pack:
        pack.writestr('pack.mcmeta',json.dumps({'pack': {'pack_format':34, 'description':'AbyssalCraft original textures • local overlay'}}))

        def copy_texture(source, target):
            if not (safe_part(source) and safe_part(target)):
                return False
            if target in copied:
                return True
            original=f'{PREFIX}textures/{source}.png'
            value=read_bytes(old,original)
            if value is None or value[:8] != b'\x89PNG\r\n\x1a\n':
                return False
            targetfile=f'{PREFIX}textures/{target}.png'
            pack.writestr(targetfile,value)
            animation=read_bytes(old,original+'.mcmeta',65536)
            if animation and isinstance(json.loads(animation), dict):
                pack.writestr(targetfile+'.mcmeta',animation)
            copied.add(target)
            counts['textures']+=1
            return True

        # Prefer reviewed ID mappings. Copy beneath current authored texture
        # locations; vanilla and old mod bytes remain local to the pack.
        mapping = mapping or {}
        mapped = set()
        modroot = f'{PREFIX}textures/'
        for target, source in mapping.get('single', {}).items():
            if target.startswith(modroot) and source.startswith(modroot):
                if copy_texture(source[len(modroot):-4],target[len(modroot):-4]):
                    mapped.add(target)
        skip = set(mapping.get('requires_review', {}))
        for target, sources in mapping.get('composite', {}).items():
            if not target.startswith(modroot) or not safe_part(target) or target in mapped:
                continue
            try:
                layers = []
                for key in sources:
                    if not safe_part(key):
                        break
                    archive = old if key.startswith(modroot) else vanilla if key.startswith('assets/minecraft/textures/') else None
                    if archive is None:
                        break
                    value = read_bytes(archive,key)
                    if value is None:
                        break
                    layers.append(value)
                if len(layers) == len(sources) and layers:
                    pack.writestr(target,compose_layers(layers))
                    mapped.add(target)
                    counts['textures'] += 1
                    counts['composites'] += 1
            except ImportError:
                break

        for path, model in sorted(models.items()):
            if not safe_part(path) or not path.startswith(('item/','block/')) or not isinstance(model,dict):
                continue
            slots=model.get('textures')
            if not isinstance(slots,dict) or not slots:
                continue
            section=path.split('/')[0]
            options=old_slots(old,path)
            replacement={}
            for key, modern in slots.items():
                if not isinstance(modern,str) or modern.startswith('#'):
                    continue
                modern_local = local_resource(modern)
                if modern_local:
                    modern_path = f'{PREFIX}textures/{modern_local}.png'
                    if modern_path in mapped or modern_path in skip or modern_path in mapping.get('composite',{}):
                        continue
                legacy=legacy_value(options,section,key,path)
                if legacy:
                    # Keep originals away from fallbacks. Only matching declared slots are activated.
                    converted=f'{section}/legacy/{legacy}'
                    if copy_texture(legacy,converted):
                        replacement[key]=f'{NS}:{converted}'
            if replacement:
                pack.writestr(f'{MODELROOT}{path}.json',json.dumps({**model,'textures':{**slots,**replacement}}))
                counts['models']+=1

        # Populated only for entity renderers that use a verified compatible UV layout.
        for source,target in ENTITY_TEXTURES.items():
            value = read_bytes(old, f'{PREFIX}textures/{source}.png')
            if value is None:
                continue
            try:
                converted = modern_zombie_skin(value)
            except ImportError:
                print('Pillow is not installed; using the port’s built-in zombie texture.', file=sys.stderr)
                continue
            if converted is not None:
                pack.writestr(f'{PREFIX}textures/{target}.png', converted)
                counts['entity']+=1
                counts['textures']+=1
    return counts

def compose_layers(values):
    from PIL import Image
    merged=None
    for value in values:
        with Image.open(BytesIO(value)) as png:
            if max(png.size)>1024:
                raise ValueError('Layer dimensions exceed 1024 pixels.')
            # The port uses stationary tile overlays, so use first frames.
            if png.height>png.width and png.height%png.width==0:
                png=png.crop((0,0,png.width,png.width))
            layer=png.convert('RGBA')
        if merged is None:
            merged=layer
        else:
            layer=layer.resize(merged.size,Image.Resampling.NEAREST)
            merged.alpha_composite(layer)
    out=BytesIO()
    merged.save(out,'PNG')
    return out.getvalue()


def modern_zombie_skin(value):
    from PIL import Image, ImageOps

    with Image.open(BytesIO(value)) as source:
        if source.size != (64, 32):
            return None
        original = source.convert('RGBA')
    new = Image.new('RGBA', (64, 64))
    new.paste(original, (0, 0))

    # Each cuboid has two 4x4 caps and four 4x12 sides. The mirrored
    # limb exchanges its inner/outer side and mirrors each face.
    for sx, dx in ((0, 16), (40, 32)):
        for rx, tx, width, row, height in [
            (4, 4, 4, 0, 4), (8, 8, 4, 0, 4),
            (8, 0, 4, 4, 12), (4, 4, 4, 4, 12),
            (0, 8, 4, 4, 12), (12, 12, 4, 4, 12),
        ]:
            face = original.crop((sx+rx,16+row,sx+rx+width,16+row+height))
            new.paste(ImageOps.mirror(face), (dx+tx,48+row))
    out = BytesIO()
    new.save(out,'PNG')
    return out.getvalue()


ENTITY_TEXTURES = {'model/abyssal_zombie':'entity/abyssalzombie'}

if __name__ == '__main__':
    main()

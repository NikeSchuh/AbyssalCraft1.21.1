#!/usr/bin/env python3
"""Build a local 1.21.1 pack from a user-supplied official AbyssalCraft 1.12.2 JAR.

Reads ZIP entries without extracting them. Does not download or bundle textures.
The legacy models are used only to discover texture references; output model
definitions always start from the modern port's own model files.
"""
import argparse
from contextlib import ExitStack, nullcontext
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
        with ExitStack() as stack:
            old = stack.enter_context(zipfile.ZipFile(args.legacy_jar))
            if not any(n.startswith(f'{PREFIX}textures/blocks/') for n in old.namelist()):
                parser.error('Expected an official legacy AbyssalCraft JAR with 1.12.2 texture paths.')
            if args.mod_jar:
                new = stack.enter_context(zipfile.ZipFile(args.mod_jar))
                models = {n[len(MODELROOT):-5]:read_json(new,n) for n in new.namelist()
                          if n.startswith(MODELROOT) and n.endswith('.json') and safe_part(n[len(MODELROOT):-5])}
                def modern_texture(key):
                    return read_bytes(new, f'{PREFIX}textures/{key}.png')
            else:
                models = {p.relative_to(args.models).as_posix()[:-5]:json.loads(p.read_bytes())
                          for p in args.models.rglob('*.json')}

                def modern_texture(key):
                    path = args.models.parent / 'textures' / f'{key}.png'
                    return path.read_bytes() if path.is_file() and path.stat().st_size <= 8_000_000 else None
            if not models:
                parser.error('No modern AbyssalCraft models were found.')
            client = args.minecraft_jar or (args.instance / 'versions/1.21.1/1.21.1.jar')
            if args.minecraft_jar and not client.is_file():
                raise ValueError(f'Minecraft client JAR was not found: {client}')
            with (zipfile.ZipFile(client) if client.is_file() else nullcontext()) as vanilla:
                mapping = json.loads(Path(__file__).with_name('legacy_texture_map.json').read_text())
                counts = import_pack(old, models, tmp, mapping, vanilla, modern_texture)
        if not (counts['textures']):
            raise ValueError('No matching textures were found; no pack was installed.')
        if dest.exists():
            raise ValueError(f'{dest.name} appeared during import. It was not overwritten.')
        tmp.rename(dest)
        print(f"Installed {dest}")
        print(f"{counts['models']} model overrides; {counts['textures']} textures; {counts['entity']} compatible entity textures.")
        print("Enable the pack at the top of Minecraft Options > Resource Packs, above Mod Resources. Do not upload or share it.")
    except (OSError, ValueError, zipfile.BadZipFile) as exc:
        tmp.unlink(missing_ok=True)
        parser.exit(1,f'Import failed: {exc}\n')

def import_pack(old, models, out, mapping=None, vanilla=None, modern_texture=None):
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

        # Entity skins are converted, never pasted over incompatible UV layouts.
        for source, target in {**ENTITY_TEXTURES, **TRANSFER_TEXTURES}.items():
            if f'{PREFIX}textures/{target}.png' in mapped:
                continue
            value = read_bytes(old, f'{PREFIX}textures/{source}.png')
            if value is None:
                continue
            try:
                if source in ENTITY_TEXTURES:
                    converted = modern_zombie_skin(value)
                else:
                    fallback = modern_texture(target) if modern_texture else None
                    size, faces, membranes, keep = TRANSFER_RULES[source]
                    converted = transfer_skin(value, fallback, size, faces, membranes, keep)
            except ImportError:
                print('Pillow is not installed; using the port’s built-in creature textures.', file=sys.stderr)
                break
            except OSError:
                print(f'Could not decode {source}; using the port’s built-in texture.', file=sys.stderr)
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



def cuboid_faces(box):
    """ModelBox/ModelPart unfolded face rectangles: top, bottom, W, N, E, S."""
    u, v, w, h, d = box
    return (
        (u + d, v, u + d + w, v + d),
        (u + d + w, v, u + d + 2 * w, v + d),
        (u, v + d, u + d, v + d + h),
        (u + d, v + d, u + d + w, v + d + h),
        (u + d + w, v + d, u + 2 * d + w, v + d + h),
        (u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h),
    )


def transfer_skin(value, fallback, source_size, faces, membranes=(), keep=()):
    """Resample known regions onto the modern mesh; retain authored UVs elsewhere."""
    from PIL import Image, ImageOps

    if fallback is None:
        return None
    with Image.open(BytesIO(value)) as png:
        if png.size != source_size:
            return None
        original = png.convert('RGBA')
    with Image.open(BytesIO(fallback)) as png:
        if png.size != (128, 64):
            return None
        output = png.convert('RGBA')

    def transfer(src, dest, overlay=True):
        if not (0 <= src[0] < src[2] <= original.width and 0 <= src[1] < src[3] <= original.height
                and 0 <= dest[0] < dest[2] <= output.width and 0 <= dest[1] < dest[3] <= output.height):
            raise ValueError(f'Invalid legacy skin UV transfer: {src} -> {dest}')
        sample = original.crop(src).resize((dest[2]-dest[0], dest[3]-dest[1]), Image.Resampling.NEAREST)
        if overlay:
            output.alpha_composite(sample, dest[:2])
        else:
            output.paste(sample, dest[:2])
        return sample

    retained = [(x, y, output.getpixel((x, y))) for x, y in keep]
    for old_box, new_box in faces:
        for src, dest in zip(cuboid_faces(old_box), cuboid_faces(new_box)):
            transfer(src, dest)
    for old_box, new_box in membranes:
        old_uv, new_uv = cuboid_faces(old_box), cuboid_faces(new_box)
        # 1.12 used a flat, alpha-cutout sheet; keep alpha on its two broad faces.
        cap = transfer(old_uv[0], new_uv[0], overlay=False)
        transfer(old_uv[1], new_uv[1], overlay=False)
        # Add cutout-matching strips to the modern thin cuboid's exposed rim.
        # The source has no side walls. Use cap edge texels, not a solid ribbon.
        w, d = cap.size
        west = cap.crop((0, 0, 1, d)).transpose(Image.Transpose.ROTATE_90)
        north = cap.crop((0, d-1, w, d))
        east = cap.crop((w-1, 0, w, d)).transpose(Image.Transpose.ROTATE_270)
        south = ImageOps.mirror(cap.crop((0, 0, w, 1)))
        for edge, dest in zip((west, north, east, south), new_uv[2:]):
            output.paste(edge.resize((dest[2]-dest[0], dest[3]-dest[1]), Image.Resampling.NEAREST), dest[:2])

    for x, y, color in retained:
        output.putpixel((x, y), color)
    result = BytesIO()
    output.save(result, 'PNG')
    return result.getvalue()


# (U, V, width, height, depth). The boss and minion share the same 1.12
# ModelDragonBoss/ModelDragonMinion chart, but are converted from their own art.
# Destination coordinates are MobClient's 1.21.1 WyrmModel. Deliberately leave
# fractional-UV bones and the wingtip, plus modern eye details, untouched.
_WYRM_FACES = (
    ((0, 0, 24, 24, 64), (0, 0, 8, 6, 14)),       # Thorax
    ((192, 104, 10, 10, 10), (46, 0, 4, 4, 7)),   # Neck
    ((112, 30, 16, 16, 16), (0, 23, 6, 5, 6)),   # Skull
    ((176, 44, 12, 5, 16), (26, 23, 4, 3, 4)),    # Snout
    ((176, 65, 12, 4, 16), (24, 34, 4, 1, 4)),    # Jaw
    ((0, 0, 2, 4, 6), (42, 23, 1, 4, 1)),        # Crown scales / horns
    ((192, 104, 10, 10, 10), (99, 0, 2, 2, 8)),   # Tail tip
)
_WYRM = ((256, 256), _WYRM_FACES,
         (((-56, 88, 56, 0, 56), (0, 42, 11, 1, 9)),),
         ((8, 30), (10, 30)))

# The classic model has many differently articulated eyes and tendrils.
# Transfer the skin of matching regions, not the eye overlay or old geometry.
_SHOGGOTH = ((128, 128), (
    ((0, 64, 14, 12, 16), (0, 0, 18, 9, 16)),    # Base of body
    ((0, 31, 13, 18, 14), (0, 26, 14, 9, 13)),    # Upper body / mantle
    ((0, 96, 6, 6, 10), (64, 0, 10, 4, 8)),      # Rear lobe / tail root
    ((34, 96, 5, 5, 8), (80, 31, 6, 3, 4)),      # Lateral tendrils
), (), ())

TRANSFER_TEXTURES = {
    'model/boss/dragonboss': 'entity/asorah',
    'model/elite/dragonminion': 'entity/dragonminion',
    'model/shoggoth/lessershoggoth': 'entity/lessershoggoth',
}
TRANSFER_RULES = dict(zip(TRANSFER_TEXTURES, (_WYRM, _WYRM, _SHOGGOTH)))


ENTITY_TEXTURES = {'model/abyssal_zombie':'entity/abyssalzombie'}

if __name__ == '__main__':
    main()

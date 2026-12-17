import import_legacy_textures as importer
from io import BytesIO
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
import zipfile

class LocalTextureOverlayTest(unittest.TestCase):
    def test_inheritance_block_model_and_declared_slots(self):
        prefix = importer.PREFIX
        with tempfile.TemporaryDirectory() as d:
            old_path = Path(d) / 'legacy.jar'
            output = Path(d) / 'local pack.zip'
            with zipfile.ZipFile(old_path, 'w') as legacy:
                legacy.writestr(prefix+'models/block/darkstone.json', json.dumps({'parent':'abyssalcraft:block/parent','textures':{'all':'#grain'}}))
                legacy.writestr(prefix+'models/block/parent.json', json.dumps({'textures':{'grain':'abyssalcraft:blocks/ds'}}))
                legacy.writestr(prefix+'textures/blocks/ds.png', b'\x89PNG\r\n\x1a\n pretend for metadata-only test')
                legacy.writestr(prefix+'textures/blocks/ds.png.mcmeta','{"animation": {}}')
                legacy.writestr(prefix+'textures/blocks/not_used.png',b'unrelated')
            with zipfile.ZipFile(old_path) as old:
                info = importer.import_pack(old, {
                    'block/darkstone': {'parent':'minecraft:block/cube_all','textures':{'all':'minecraft:block/deepslate'}},
                    '../escape': {'textures': {'layer0':'minecraft:item/book'}},
                    'item/bucket': {'textures': {'layer0':'minecraft:item/bucket'}},
                }, output)
            self.assertEqual(info['models'],1)
            with zipfile.ZipFile(output) as pack:
                self.assertEqual(len(pack.namelist()),4)
                self.assertEqual(json.loads(pack.read(prefix+'models/block/darkstone.json'))['textures']['all'],'abyssalcraft:block/legacy/blocks/ds')
                self.assertEqual(json.loads(pack.read('pack.mcmeta'))['pack']['pack_format'],34)

    def test_legacy_mob_skin_conversion_when_pillow_available(self):
        try:
            from io import BytesIO
            from PIL import Image
        except ImportError:
            self.skipTest("Pillow optional")
        source=Image.new('RGBA',(64,32))
        source.putpixel((4,20),(11,22,33,255))
        buf=BytesIO();source.save(buf,'PNG')
        out=Image.open(BytesIO(importer.modern_zombie_skin(buf.getvalue())))
        self.assertEqual(out.size,(64,64))
        self.assertEqual(out.getpixel((23,52)),(11,22,33,255))
        self.assertEqual(out.getpixel((4,20)),(11,22,33,255))

    @staticmethod
    def png(im):
        buf = BytesIO()
        im.save(buf, 'PNG')
        return buf.getvalue()

    def pillow(self):
        try:
            from PIL import Image
        except ImportError:
            self.skipTest("Pillow optional")
        return Image

    def test_faces_transfer_independently_and_keep_authored_pixels(self):
        Image = self.pillow()
        from PIL import ImageDraw

        source = Image.new('RGBA', (32, 32))
        target = Image.new('RGBA', (128, 64), (7, 11, 13, 255))
        src = (1, 2, 4, 3, 5)
        dst = (5, 6, 8, 7, 2)
        for i, (x0, y0, x1, y1) in enumerate(importer.cuboid_faces(src)):
            ImageDraw.Draw(source).rectangle((x0, y0, x1 - 1, y1 - 1), fill=(51 + i, 9, 19, 255))
        out = importer.transfer_skin(self.png(source), self.png(target), (32, 32), ((src, dst),), keep=((7, 6),))
        result = Image.open(BytesIO(out))
        for i, (x0, y0, x1, y1) in enumerate(importer.cuboid_faces(dst)):
            self.assertEqual(result.getpixel((x1 - 1, y1 - 1)), (51 + i, 9, 19, 255))
        self.assertEqual(result.getpixel((7, 6)), (7, 11, 13, 255))
        self.assertEqual(result.getpixel((127, 63)), (7, 11, 13, 255))
        self.assertIsNone(importer.transfer_skin(self.png(source), None, (32, 32), ((src, dst),)))
        self.assertIsNone(importer.transfer_skin(self.png(source), self.png(target), (16, 16), ((src, dst),)))

    def test_wing_cutout_is_retained_and_sides_follow_edges(self):
        Image = self.pillow()

        source = Image.new('RGBA', (4, 2))
        source.putpixel((0, 0), (12, 34, 56, 255))
        source.putpixel((3, 1), (12, 77, 56, 255))
        target = Image.new('RGBA', (128, 64), (7, 11, 13, 255))
        # Flat 2x2 wing caps: sheet with two independent pixels.
        shape = ((-2, 0, 2, 0, 2), (0, 2, 2, 1, 2))
        result = Image.open(BytesIO(importer.transfer_skin(
            self.png(source), self.png(target), (4, 2), (), (shape,))))
        self.assertEqual(result.getpixel((2, 2)), (12, 34, 56, 255))
        self.assertEqual(result.getpixel((3, 2))[3], 0)
        self.assertEqual(result.getpixel((5, 3)), (12, 77, 56, 255))
        self.assertEqual(result.getpixel((0, 4)), (12, 34, 56, 255))  # west
        self.assertEqual(result.getpixel((1, 4))[3], 0)
        self.assertEqual(result.getpixel((7, 4)), (12, 34, 56, 255))  # south, mirrored

    def test_installer_cli_packs_compatible_textures_and_does_not_replace_existing(self):
        Image = self.pillow()
        root = importer.PREFIX + 'textures/'
        with tempfile.TemporaryDirectory() as d:
            old_path = Path(d) / 'legacy.jar'
            mod_path = Path(d) / 'modern.jar'
            fallback = self.png(Image.new('RGBA', (128, 64), 'gray'))
            with zipfile.ZipFile(old_path, 'w') as legacy, zipfile.ZipFile(mod_path, 'w') as modern:
                legacy.writestr(root+'blocks/test.png', b'not a reviewed slot')
                modern.writestr(importer.MODELROOT+'block/test.json', '{}')
                for i, (source, target) in enumerate(importer.TRANSFER_TEXTURES.items()):
                    size = importer.TRANSFER_RULES[source][0]
                    modern.writestr(root+target+'.png', fallback)
                    # Wrong-size Shoggoth refuses to damage the default.
                    legacy.writestr(root+source+'.png', self.png(
                        Image.new('RGBA', size if i < 2 else (1, 1), (185 + i, 128, 34))))
            args = [sys.executable, importer.__file__, str(old_path), d, '--mod-jar', str(mod_path)]
            run = subprocess.run(args, text=True, capture_output=True)
            self.assertEqual(run.returncode, 0, run.stderr)
            self.assertIn('2 compatible entity textures', run.stdout)
            pack_path = Path(d) / 'resourcepacks' / 'AbyssalCraft Original Textures - local.zip'
            with zipfile.ZipFile(pack_path) as pack:
                self.assertEqual(len(set(pack.namelist())), len(pack.namelist()))
                self.assertEqual(set(pack.namelist()), {'pack.mcmeta', root+'entity/asorah.png', root+'entity/dragonminion.png'})
                for i, name in enumerate(('asorah', 'dragonminion')):
                    im = Image.open(BytesIO(pack.read(root+f'entity/{name}.png')))
                    self.assertEqual(im.getpixel((14, 14)), (185 + i, 128, 34, 255))
                    self.assertEqual(im.getpixel((127, 63)), (128, 128, 128, 255))
            before = pack_path.read_bytes()
            run = subprocess.run(args, text=True, capture_output=True)
            self.assertNotEqual(run.returncode, 0)
            self.assertIn('already installed', run.stderr)
            self.assertEqual(before, pack_path.read_bytes())


if __name__ == '__main__':
    unittest.main()

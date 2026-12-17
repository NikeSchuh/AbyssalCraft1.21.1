import import_legacy_textures as importer
import json
from pathlib import Path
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

if __name__ == '__main__':
    unittest.main()

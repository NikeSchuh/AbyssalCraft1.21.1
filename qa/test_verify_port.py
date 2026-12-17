import tempfile
import unittest
import zipfile
from pathlib import Path

from verify_port import check_entries, read_jar, read_source, jar_metadata, blob_id


class VerifyPortTests(unittest.TestCase):
    def test_strict_json_and_legacy_directories(self):
        errors, _ = check_entries({"data/abyssalcraft/recipes/old.json": b'{"a":2,"a":3}'}, {})
        self.assertEqual(len(errors), 2)
        self.assertIn("duplicate JSON key", errors[1])

    def test_rejects_reserved_file_renamed_into_new_namespace(self):
        payload = b"fixture not actual copyrighted art"
        errors, _ = check_entries({"assets/independent/textures/test.png": payload}, {blob_id(payload): ["textures/legacy.png"]})
        self.assertEqual(len(errors), 1)
        self.assertIn("textures/legacy.png", errors[0])

    def test_allows_legitimate_model_references_but_requires_local_parent_texture(self):
        model = b'{"parent":"minecraft:item/generated","textures":{"layer0":"abyssalcraft:item/gem"}}'
        files = {"assets/abyssalcraft/models/item/gem.json": model}
        self.assertIn("missing local texture", check_entries(files, {})[0][0])
        files["assets/abyssalcraft/textures/item/gem.png"] = b"fixture"
        self.assertEqual([], check_entries(files, {})[0])

    def test_recipe_stack_format(self):
        old = b'{"type":"minecraft:crafting_shaped","result":{"item":"abyssalcraft:test"}}'
        new = b'{"type":"minecraft:crafting_shaped","result":{"id":"abyssalcraft:test"}}'
        target = "data/abyssalcraft/recipe/test.json"
        self.assertEqual(1, len(check_entries({target: old}, {})[0]))
        self.assertEqual(0, len(check_entries({target: new}, {})[0]))

    def test_report_duplicate_project_resources(self):
        with tempfile.TemporaryDirectory() as td:
            root = Path(td)
            for family in ("main", "generated"):
                d = root / "src" / family / "resources"
                d.mkdir(parents=True)
                (d / "a.json").write_text("{}", encoding="utf-8")
            self.assertEqual(["a.json: duplicate resource across main/generated"], read_source(root)[1])

    def test_jar_verification(self):
        with tempfile.TemporaryDirectory() as td:
            jar = Path(td) / "fixture.jar"
            with zipfile.ZipFile(jar, "w") as archive:
                archive.writestr("META-INF/neoforge.mods.toml", '[[mods]]\nmodId="abyssalcraft"\nversion="${file.jarVersion}"\n')
                archive.writestr("com/shinoow/abyssalcraft/AbyssalCraft.class", b"fixture")
                archive.writestr("META-INF/LICENSE", b"fixture")
                archive.writestr("META-INF/COPYING", b"fixture")
            contents, errors = read_jar(jar)
            self.assertEqual([], errors + jar_metadata(contents))
            contents.pop("META-INF/COPYING")
            self.assertIn("COPYING", jar_metadata(contents)[0])

    def test_reject_invalid_jar_entry(self):
        with tempfile.TemporaryDirectory() as td:
            jar = Path(td) / "fixture.jar"
            with zipfile.ZipFile(jar, "w") as archive:
                archive.writestr("../outside", b"fixture")
            self.assertEqual(["../outside: invalid ZIP entry name"], read_jar(jar)[1])


if __name__ == "__main__":
    unittest.main()

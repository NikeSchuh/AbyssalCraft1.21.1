#!/usr/bin/env python3
"""Check an AbyssalCraft port source tree and optional built JAR, without network."""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
import tomllib
import zipfile
from collections import Counter
from pathlib import Path, PurePosixPath

BASE = Path(__file__).resolve().parent
MODID = "abyssalcraft"
OLD_DATA_DIRECTORIES = {
    "advancements", "functions", "item_modifiers", "loot_tables", "predicates",
    "recipes", "structures",
}
PATH_SEGMENT = re.compile(r"^[a-z0-9._-]+$")
NAMESPACE = re.compile(r"^[a-z0-9_.-]+$")


def dup_reject(items: list[tuple[str, object]]) -> dict[str, object]:
    result: dict[str, object] = {}
    for key, value in items:
        if key in result:
            raise ValueError(f"duplicate JSON key {key!r}")
        result[key] = value
    return result


def blob_id(b: bytes) -> str:
    return hashlib.sha1(f"blob {len(b)}\0".encode() + b).hexdigest()


def reserved(f: Path) -> dict[str, list[str]]:
    result: dict[str, list[str]] = {}
    for s in f.read_text(encoding="utf-8").splitlines():
        if s and not s.startswith("#"):
            key, path = s.split("\t", 1)
            result.setdefault(key, []).append(path)
    return result


def read_source(project: Path) -> tuple[dict[str, bytes], list[str]]:
    out: dict[str, bytes] = {}
    errors: list[str] = []
    for root in (project / "src/main/resources", project / "src/generated/resources"):
        if not root.is_dir():
            continue
        for file in sorted(root.rglob("*")):
            if not file.is_file():
                continue
            path = file.relative_to(root).as_posix()
            if path in out:
                errors.append(f"{path}: duplicate resource across main/generated")
            if file.is_symlink():
                errors.append(f"{path}: symlink is not a distributable source resource")
                continue
            out[path] = file.read_bytes()
    return out, errors


def read_jar(jar: Path) -> tuple[dict[str, bytes], list[str]]:
    out: dict[str, bytes] = {}
    errors: list[str] = []
    with zipfile.ZipFile(jar) as stream:
        for record in stream.infolist():
            if record.is_dir():
                continue
            name = record.filename
            p = PurePosixPath(name)
            if p.is_absolute() or ".." in p.parts or "\\" in name:
                errors.append(f"{name}: invalid ZIP entry name")
                continue
            if name in out:
                errors.append(f"{name}: duplicate JAR entry")
            out[name] = stream.read(record)
    return out, errors


def vanilla_typed_id(s: object) -> tuple[str, str] | None:
    if not isinstance(s, str):
        return None
    ns, sep, path = s.partition(":")
    if not sep or ns != MODID:
        return None
    return ns, path


def local_texture_exists(files: dict[str, bytes], value: object) -> bool:
    loc = vanilla_typed_id(value)
    return loc is None or ("assets/{}/textures/{}.png".format(*loc)) in files


def local_model_exists(files: dict[str, bytes], value: object) -> bool:
    loc = vanilla_typed_id(value)
    return loc is None or ("assets/{}/models/{}.json".format(*loc)) in files


def check_entries(files: dict[str, bytes], fingerprints: dict[str, list[str]]) -> tuple[list[str], Counter[str]]:
    errors: list[str] = []
    counts: Counter[str] = Counter()
    for path, data in files.items():
        parts = path.split("/")
        if parts[0] in ("assets", "data") and len(parts) >= 3:
            counts[f"{parts[0]}/{parts[2]}"] += 1
            if not NAMESPACE.fullmatch(parts[1]) or not all(PATH_SEGMENT.fullmatch(p) for p in parts[2:]):
                errors.append(f"{path}: resource IDs and filenames must be lowercase")
            if parts[0] == "data":
                if parts[2] in OLD_DATA_DIRECTORIES:
                    errors.append(f"{path}: use 1.21.1 singular directory names")
                if len(parts) >= 5 and parts[2] == "tags" and parts[3] in ("blocks", "items", "entity_types", "fluids", "game_events"):
                    errors.append(f"{path}: tags use singular registry names in 1.21.1")
        if not path.endswith(".class"):
            matched = fingerprints.get(blob_id(data))
            if matched is not None:
                errors.append(f"{path}: exact match to excluded upstream asset {matched[0]}")
        if not (path.endswith(".json") or path.endswith(".mcmeta")):
            continue
        counts["JSON documents"] += 1
        try:
            obj = json.loads(data.decode("utf-8"), object_pairs_hook=dup_reject,
                             parse_constant=lambda value: (_ for _ in ()).throw(ValueError(f"invalid JSON constant {value}")))
        except (UnicodeError, ValueError) as e:
            errors.append(f"{path}: {e}")
            continue
        if not isinstance(obj, dict):
            continue
        if path.startswith("assets/") and "/models/" in path:
            if not local_model_exists(files, obj.get("parent")):
                errors.append(f"{path}: missing local parent {obj['parent']}")
            if isinstance(obj.get("textures"), dict):
                for label, texture in obj["textures"].items():
                    if not local_texture_exists(files, texture):
                        errors.append(f"{path}: missing local texture {label}={texture}")
        if path.startswith("assets/") and "/blockstates/" in path:
            def check_models(d: object) -> None:
                if isinstance(d, dict):
                    if "model" in d and not local_model_exists(files, d["model"]):
                        errors.append(f"{path}: missing local block model {d['model']}")
                    for val in d.values():
                        check_models(val)
                elif isinstance(d, list):
                    for val in d:
                        check_models(val)
            check_models(obj)
        if path.startswith("data/") and "/recipe/" in path:
            if obj.get("type") in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless", "minecraft:smelting",
                                  "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking",
                                  "minecraft:stonecutting"):
                result = obj.get("result")
                if not isinstance(result, dict) or not isinstance(result.get("id"), str):
                    errors.append(f"{path}: 1.21.1 recipe result must be an item stack object using 'id'")
    return errors, counts


def jar_metadata(files: dict[str, bytes]) -> list[str]:
    errors: list[str] = []
    location = "META-INF/neoforge.mods.toml"
    if location not in files:
        return [f"{location}: missing from JAR"]
    try:
        # Gradle jar manifests may legitimately supply ${file.jarVersion}; allow that one alone.
        m = tomllib.loads(files[location].decode("utf-8"))
    except (UnicodeError, ValueError) as e:
        return [f"{location}: {e}"]
    if any(token != "file.jarVersion" for token in re.findall(r"\$\{([^}]+)}", files[location].decode())):
        errors.append(f"{location}: unexpanded build variables")
    if not any(d.get("modId") == MODID for d in m.get("mods", []) if isinstance(d, dict)):
        errors.append(f"{location}: no modId {MODID}")
    if not any(p.endswith(".class") and p.startswith("com/shinoow/abyssalcraft/") for p in files):
        errors.append("No compiled AbyssalCraft classes in JAR")
    present = {Path(p).name for p in files}
    if not ({"LICENSE", "COPYING"} <= present):
        errors.append("JAR must include both LICENSE and COPYING")
    return errors


def main() -> int:
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--project", type=Path, default=BASE.parent)
    p.add_argument("--jar", type=Path, help="actual mod binary; never the sources JAR")
    p.add_argument("--require-license", action="store_true", help="gate both LGPLv3 and GPLv3 documents in project")
    p.add_argument("--fingerprints", type=Path, default=BASE / "upstream-reserved-blobs.tsv")
    opts = p.parse_args()
    if not (opts.project / "src/main").is_dir():
        p.error(f"not a Gradle Java source tree: {opts.project}")
    try:
        deny = reserved(opts.fingerprints)
        source, errors = read_source(opts.project)
        recovered, counts = check_entries(source, deny)
        errors.extend(recovered)
        if opts.require_license:
            for file, phrase in (("LICENSE", "GNU LESSER GENERAL PUBLIC LICENSE"), ("COPYING", "GNU GENERAL PUBLIC LICENSE")):
                pth = opts.project / file
                if not pth.is_file() or phrase not in pth.read_text(encoding="utf-8"):
                    errors.append(f"{file}: missing required license text")
        print(f"Source: {len(source)} files, {counts['JSON documents']} parsed JSON/metadata documents")
        if opts.jar:
            binary, jar_errors = read_jar(opts.jar)
            findings, jar_counts = check_entries(binary, deny)
            errors.extend(jar_errors + findings + jar_metadata(binary))
            print(f"JAR: {len(binary)} entries, {jar_counts['JSON documents']} parsed JSON/metadata documents")
            dimensions = sorted(PurePosixPath(e).stem for e in binary if e.startswith("data/abyssalcraft/dimension/"))
            print(f"Packaged dimension IDs ({len(dimensions)}): {', '.join(dimensions)}")
    except (OSError, ValueError, zipfile.BadZipFile) as ex:
        print(f"Verification could not run: {ex}", file=sys.stderr)
        return 2
    for error in errors:
        print(f"FAIL: {error}", file=sys.stderr)
    print(f"{'FAIL' if errors else 'PASS'}: static asset and packaging gate; runtime behavior is not covered.")
    return int(bool(errors))


if __name__ == "__main__":
    sys.exit(main())

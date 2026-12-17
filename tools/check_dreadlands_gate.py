#!/usr/bin/env python3
"""Detect a declared crafting or ritual shortcut around the boss-to-machine gate."""
import argparse
import json
import re
from pathlib import Path

TARGET = 'abyssalcraft:gatewaykeyjzh'
PROJECT = Path(__file__).resolve().parents[1]
RITUAL_REL = 'src/main/java/com/shinoow/abyssalcraft/ritual/RitualCircle.java'


def check(project: Path) -> list[str]:
    errors: list[str] = []
    ritual = project / RITUAL_REL
    if not ritual.is_file():
        errors.append(f'missing ritual source: {RITUAL_REL}')
    else:
        body = re.sub(r'/\*.*?\*/|//[^\n]*', '', ritual.read_text(encoding='utf-8'), flags=re.S)
        if re.search(r'"(?:abyssalcraft:)?gatewaykeyjzh"|\bomothol_gateway\b', body):
            errors.append(f'{RITUAL_REL}: legacy temporary Omothol altar shortcut is still declared')
    data = project / 'src/main/resources/data'
    transmutator_recipe = data / 'abyssalcraft/recipe/transmutator.json'
    if not transmutator_recipe.is_file():
        errors.append(f'{transmutator_recipe.relative_to(project)}: missing survival recipe for the machine')
    for path in data.glob('*/recipe/**/*.json'):
        recipe = json.loads(path.read_text(encoding='utf-8'))
        result = recipe.get('result', '')
        output = result.get('id', result.get('item')) if isinstance(result, dict) else result
        if output == TARGET:
            errors.append(f'{path.relative_to(project)}: alternate datapack recipe emits the Omothol key')
    return errors


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--project', type=Path, default=PROJECT)
    options = parser.parse_args()
    errors = check(options.project)
    if errors:
        print('\n'.join(f'FAIL: {error}' for error in errors))
        return 1
    print('PASS: no temporary altar or crafting shortcut; Transmutator survival recipe exists')
    return 0


if __name__ == '__main__':
    raise SystemExit(main())

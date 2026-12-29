"""Offline checks for the Atlas data, distinct icon cells, choreography and timing."""
import csv
import json
from pathlib import Path

from PIL import Image


ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "src/main/resources/assets/fightingarts"
JAVA = ROOT / "src/main/java/fightingarts"


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


def check():
    book = read(ROOT / "tools/art/atlas.json")
    assert len(book) == len({form["id"] for form in book.values()}) == 22
    registration = (JAVA / "Atlas.java").read_text(encoding="utf-8")
    labels = [read(path) for path in (ASSETS / "lang").glob("*.json")]
    icons = set()
    contacts = 0
    for number, card in book.items():
        assert (JAVA / f"Form{number}.java").exists()
        table = ", ".join(f"new Move({energy},{seconds * 20})" for _, energy, seconds in card["moves"])
        expected = f'add({number}, "{card["id"]}", "{card["name"]}", "{card["wake"]}", {table});'
        assert expected in registration, number
        assert len(card["moves"]) == 7
        for key, (move, _, _) in enumerate(card["moves"], 1):
            for locale in labels:
                assert locale[f"fightingarts.atlas{number}.skill.{key}"] == move
        raw = read(ASSETS / f"animations/atlas{number}.json")["animations"]
        clips = {key[3:]: clip for key, clip in raw.items()}
        sheet = ASSETS / f"textures/gui/atlas{number}_seals.png"
        with Image.open(sheet) as image:
            assert image.size == (128, 64)
            for cell in range(8):
                x, y = cell % 4 * 32, cell // 4 * 32
                glyph = image.crop((x, y, x + 32, y + 32)).convert("RGBA")
                assert glyph.getbbox() and glyph.tobytes() not in icons, (number, cell)
                icons.add(glyph.tobytes())
        seen = {}
        with (ASSETS / f"styles/atlas{number}_score.csv").open(encoding="utf-8") as score:
            for move in csv.DictReader(score):
                name = move["clip"]
                tick, length = int(move["tick"]), int(move["length"])
                assert seen.get(name, 0) < tick < length, (number, name)
                seen[name] = tick
                for variant in (name, "fp_" + name, name + "_upper"):
                    assert abs(clips[variant]["animation_length"] * 20 - length) < .01, (number, variant)
                    contacts += 1
        assert set(seen) == {f"hit{i}" for i in (1, 2, 3)} | {f"skill{i}" for i in (1, 2, 3, 5, 6, 7)} | {
            f"skill{i}_awake" for i in (1, 2, 3)
        }
        for name in ("leap", "dive", "dive_land", "enter_mode_full", "idle"):
            assert clips[name]["animation_length"] == clips["fp_" + name]["animation_length"], (number, name)
    print(f"Atlas OK • {len(book)} schools • {len(icons)} icons • {contacts} contact/clip checks")


if __name__ == "__main__":
    check()

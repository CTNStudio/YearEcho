"""Build the international Bedrock spring couplets with Pillow and a locally installed KaiTi font."""

import argparse
import io
import json
from pathlib import Path
import re

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
BP = ROOT / "YearEcho(BP)"
RP = ROOT / "YearEcho(RP)"

# ID fragment, heading in reading order, English heading, upper line, lower line, recipe dye.
SETS = (
    ("year_of_the_goat", "羊年大吉", "Good Fortune in the Year of the Goat", "三阳开泰春光暖", "五福临门喜气浓", "yellow_dye"),
    ("good_fortune", "吉祥如意", "Good Fortune and Fulfilled Wishes", "金羊献瑞千家乐", "玉燕迎春万户欢", "orange_dye"),
    ("auspicious_home", "瑞气盈门", "A Home Brimming with Good Fortune", "瑞雪迎春千户喜", "和风送福万家欢", "white_dye"),
    ("four_seasons", "四季长安", "Peace in All Four Seasons", "天增岁月人增寿", "春满乾坤福满门", "lime_dye"),
    ("blessings_everywhere", "福满人间", "Blessings throughout the World", "门迎百福福星照", "户纳千祥祥云开", "pink_dye"),
)

NAMES = {
    "single": ("横批·{}（单格）", "Banner · {} (Single)"),
    "wide": ("横批·{}（双格）", "Banner · {} (Double)"),
    "upper": ("上联·{}", "Upper Couplet · {}"),
    "lower": ("下联·{}", "Lower Couplet · {}"),
}

# Model geometry and paper sizes stay fixed, with 8 texture pixels per model unit.
LAYOUTS = {
    "single": ((-8, 4), (16, 8), (0, 32), ("",)),
    "wide": ((-8, 2), (16, 12), (0, 16), ("_left", "_right")),
    "vertical": ((-4, 0), (8, 16), (32, 0), ("_top", "_bottom")),
}

NEAREST = Image.Resampling.NEAREST
BLACK_INK = (16, 12, 12, 255)
FONT_EM = 128
GENERATED_KEY = re.compile(r"yearecho:(?:vertical_couplet(?:_\w+)?|couplet_\w+)")


def encoded_json(value):
    return (json.dumps(value, ensure_ascii=False, indent=2) + "\n").encode("utf-8")


def png(image):
    data = io.BytesIO()
    image.save(data, format="PNG", optimize=True)
    return data.getvalue()


def artwork(base, text, layout, font):
    paper = base.resize((base.width * 4, base.height * 4), NEAREST)
    if layout == "vertical":
        rows = [44, 72, 100, 128, 156, 184, 212]
        assert len(text) == len(rows)
        glyphs = zip(text, [(32, y) for y in rows], strict=True)
        size = 27
    else:
        columns = [28, 52, 76, 100] if layout == "single" else [54, 103, 153, 202]
        assert len(text) == len(columns)
        # The outward face reads from the rightmost glyph to the leftmost glyph.
        glyphs = zip(reversed(text), [(x, paper.height // 2) for x in columns], strict=True)
        size = 22 if layout == "single" else 42

    for char, (x, y) in glyphs:
        # Render the outline at a common em size before downsampling so brush tips
        # and diagonal strokes survive in the small block and inventory textures.
        cell = Image.new("L", (FONT_EM, FONT_EM))
        center = (FONT_EM // 2, FONT_EM // 2)
        ImageDraw.Draw(cell).text(center, char, fill=255, font=font, anchor="mm", stroke_width=1)
        assert cell.getbbox(), f"No glyph rendered for {char!r}"
        mask = cell.resize((size, size), Image.Resampling.LANCZOS)
        left, top = x - size // 2, y - size // 2
        paper.paste(BLACK_INK, (left, top, left + size, top + size), mask)
    return paper


def atlas(face, offset):
    # Extend border pixels through unused atlas space so mipmaps don't darken the paper edge.
    ox, oy = offset
    pixels = face.load()
    texture = Image.new("RGBA", (128, 128))
    texture.putdata([pixels[min(max(x - ox, 0), face.width - 1), min(max(y - oy, 0), face.height - 1)]
                     for y in range(128) for x in range(128)])
    return texture


def material(texture):
    return {"*": {"texture": texture, "render_method": "alpha_test_single_sided", "ambient_occlusion": 0.0}}


def geometry(layout):
    (mx, my), (mw, mh), (u, v), _ = LAYOUTS[layout]
    return {
        "description": {"identifier": f"geometry.couplet_{layout}", "texture_width": 128, "texture_height": 128,
                        "visible_bounds_width": 1, "visible_bounds_height": 1, "visible_bounds_offset": [0, 0.5, 0]},
        "bones": [{"name": "root", "pivot": [0, 0, 0], "cubes": [{
            "origin": [mx, my, -7.9375], "size": [mw, mh, 0.125],
            "uv": {"south": {"uv": [u, v], "uv_size": [mw * 8, mh * 8]},
                   "north": {"uv": [u + mw * 8, v], "uv_size": [-mw * 8, mh * 8]}},
        }]}],
    }


def definitions(identifier, layout):
    (mx, my), (mw, mh), _, pieces = LAYOUTS[layout]
    _, stem = identifier.split(":")
    category = {"category": "items"}
    description = {"identifier": identifier, "menu_category": category,
                   "traits": {"minecraft:placement_position": {"enabled_states": ["minecraft:block_face"]}}}
    components = {
        "minecraft:geometry": f"geometry.couplet_{layout}",
        "minecraft:material_instances": material(identifier + pieces[0]),
        "minecraft:collision_box": False,
        "minecraft:selection_box": {"origin": [mx, my, -8], "size": [mw, mh, 0.5]},
        "minecraft:destructible_by_mining": {"seconds_to_destroy": 0.2},
        "minecraft:destructible_by_explosion": {"explosion_resistance": 0},
        "minecraft:map_color": "#B3261E",
        "minecraft:placement_filter": {"conditions": [{"allowed_faces": ["side"]}]},
        "minecraft:connection_rule": {"accepts_connections_from": "none"},
        "minecraft:tick": {"interval_range": [10, 15], "looping": True},
        "yearecho:couplet": {},
        "minecraft:loot": f"loot_tables/blocks/{stem}.json",
    }
    permutations = [{"condition": f"query.block_state('minecraft:block_face') == '{face}'",
                     "components": {"minecraft:transformation": {"rotation": [0, degrees, 0]}}}
                    for face, degrees in (("north", 180), ("east", 90), ("west", 270))]
    if len(pieces) == 2:
        description["states"] = {"yearecho:couplet_part": ["anchor", "extension"]}
        permutations.append({"condition": "query.block_state('yearecho:couplet_part') == 'extension'", "components": {
            "minecraft:material_instances": material(identifier + pieces[1]),
            "minecraft:loot": "loot_tables/blocks/couplet_extension.json",
        }})
    block = {"format_version": "1.26.0", "minecraft:block": {
        "description": description, "components": components, "permutations": permutations,
    }}
    item = {"format_version": "1.26.20", "minecraft:item": {
        "description": {"identifier": identifier, "menu_category": category},
        "components": {"minecraft:icon": identifier,
                       "minecraft:block_placer": {"block": identifier, "replace_block_item": True}},
    }}
    loot = {"pools": [{"rolls": 1, "entries": [{"type": "item", "name": identifier, "weight": 1}]}]}
    return block, item, loot


def recipe(result, dye=None, part=None, *, source=None):
    def item(identifier):
        return {"item": identifier}

    stem = result.split(":")[1]
    definition = {"description": {"identifier": result}, "tags": ["crafting_table"],
                  "unlock": {"context": "AlwaysUnlocked"}}
    if source:
        kind = "shapeless"
        stem = f"{source.split(':')[1]}_to_{stem.rsplit('_', 1)[1]}"
        definition["description"]["identifier"] = f"yearecho:{stem}"
        definition["ingredients"] = [item(source)]
    else:
        kind = "shaped"
        definition["assume_symmetry"] = False
        definition["key"] = {"P": item("yearecho:red_paper"), "D": item(f"minecraft:{dye}")}
        if part == "single":
            definition["pattern"] = ["PP", "GD"]
            definition["key"]["G"] = item("minecraft:gold_nugget")
        else:
            definition["pattern"] = ["I", "D", "P"] if part == "upper" else ["P", "D", "I"]
            definition["key"]["I"] = item("minecraft:ink_sac")
    definition["result"] = {"item": result, "count": 1}
    return stem, {"format_version": "1.20.10", f"minecraft:recipe_{kind}": definition}


def update_atlas(path, entries):
    data = json.loads(path.read_text(encoding="utf-8"))
    output = {}
    inserted = False
    for key, value in data["texture_data"].items():
        if not GENERATED_KEY.fullmatch(key):
            output[key] = value
        elif not inserted:
            output.update(entries)
            inserted = True
    if not inserted:
        output.update(entries)
    data["texture_data"] = output
    return encoded_json(data)


def update_lang(path, names):
    text = path.read_text(encoding="utf-8")
    for tag in ("tile", "item"):
        lines = [f"{tag}.{key}{'.name' if tag == 'tile' else ''}={name}\n" for key, name in names.items()]
        pattern = rf"(?m)^{tag}\.yearecho:(?:vertical_couplet|couplet_\w+)(?:\.name)?=[^\n]*\n"
        # Keep the generated names next to Fu in both language files.
        text = re.sub(pattern, "", text)
        anchor = re.search(rf"(?m)^{tag}\.yearecho:fu(?:\.name)?=[^\n]*\n", text)
        assert anchor
        text = text[:anchor.end()] + "".join(lines) + text[anchor.end():]
    return text.encode("utf-8")


def build(font):
    out, terrain, icons, zh, en, previews = {}, {}, {}, {}, {}, {}
    bases = {layout: Image.open(HERE / f"{layout}.png").convert("RGBA") for layout in LAYOUTS}
    for set_id, heading, english, upper, lower, dye in SETS:
        ids = {part: f"yearecho:couplet_{set_id}_{part}" for part in NAMES}
        previews[heading] = {}
        for part, identifier in ids.items():
            _, stem = identifier.split(":")
            layout = part if part in LAYOUTS else "vertical"
            _, (mw, mh), offset, pieces = LAYOUTS[layout]
            width, height = mw * 8, mh * 8
            paper = artwork(bases[layout], {"upper": upper, "lower": lower}.get(part, heading), layout, font)
            previews[heading][part] = paper
            assert paper.size == (width * (2 if layout == "wide" else 1), height * (2 if layout == "vertical" else 1))
            for i, suffix in enumerate(pieces):
                x = i * width if layout == "wide" else 0
                y = i * height if layout == "vertical" else 0
                image = atlas(paper.crop((x, y, x + width, y + height)), offset)
                path = f"textures/blocks/decoration/couplets/{stem}{suffix}"
                out[RP / f"{path}.png"] = png(image)
                terrain[identifier + suffix] = {"textures": path}

            icon = Image.new("RGBA", (128, 128))
            art = paper.copy()
            art.thumbnail((116, 116), Image.Resampling.LANCZOS)
            icon.paste(art, ((128 - art.width) // 2, (128 - art.height) // 2))
            path = f"textures/items/couplets/{stem}"
            out[RP / f"{path}.png"] = png(icon)
            icons[identifier] = {"textures": path}

            for folder, data in zip(("blocks", "items", "loot_tables/blocks"), definitions(identifier, layout), strict=True):
                out[BP / folder / f"{stem}.json"] = encoded_json(data)
            if part != "wide":
                key, value = recipe(identifier, dye, part)
                out[BP / "recipes" / f"{key}.json"] = encoded_json(value)
            zh[identifier] = NAMES[part][0].format(heading)
            en[identifier] = NAMES[part][1].format(english)
        for source, target in (("single", "wide"), ("wide", "single")):
            key, value = recipe(ids[target], source=ids[source])
            out[BP / "recipes" / f"{key}.json"] = encoded_json(value)

    out[BP / "loot_tables/blocks/couplet_extension.json"] = encoded_json({"pools": []})
    models = RP / "models/blocks/couplets.geo.json"
    out[models] = encoded_json({"format_version": "1.12.0", "minecraft:geometry": [geometry(layout) for layout in LAYOUTS]})
    for name, entries in (("terrain_texture", terrain), ("item_texture", icons)):
        path = RP / "textures" / f"{name}.json"
        out[path] = update_atlas(path, entries)
    for language, names in (("zh_CN", zh), ("en_US", en)):
        path = RP / "texts" / f"{language}.lang"
        out[path] = update_lang(path, names)
    return out, previews


def save_preview(previews, path):
    image = Image.new("RGB", (1240, 538), "#262a33")
    draw = ImageDraw.Draw(image)
    font = ImageFont.load_default(size=17)
    draw.text((22, 16), "Spring couplets | Black KaiTi lettering", font=font, fill="#f1f3f6")
    draw.text((22, 43), "Top: single-block banner. Center: double-block banner. Right column: upper line.", font=font, fill="#c9ced7")
    for i, art in enumerate(previews.values()):
        left = 20 + i * 244
        for part, y, size in [("single", 80, (108, 54)), ("wide", 170, (216, 81)),
                              ("lower", 250, (60, 240)), ("upper", 250, (60, 240))]:
            crop = art[part].resize(size, Image.Resampling.LANCZOS)
            x = left + ({"lower": 12, "upper": 144}.get(part, (216 - size[0]) // 2))
            image.paste(crop, (x, y), crop)
    draw.text((22, 509), "Offline texture preview. The banners read from right to left.", font=font, fill="#c9ced7")
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--font", required=True, type=Path, help="Installed KaiTi TTF/OTF (e.g. C:/Windows/Fonts/simkai.ttf)")
    parser.add_argument("--check", action="store_true", help="Check that the pack has the generated contents")
    parser.add_argument("--preview", type=Path, help="Optional PNG contact sheet outside the packs")
    args = parser.parse_args()
    font = ImageFont.truetype(str(args.font), FONT_EM)
    outputs, previews = build(font)
    different = []
    for path, data in outputs.items():
        existing = None
        if path.is_file():
            existing = path.read_bytes() if path.suffix == ".png" else path.read_text(encoding="utf-8").encode("utf-8")
        if existing == data:
            continue
        different.append(str(path.relative_to(ROOT)))
        if not args.check:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
    if args.check and different:
        raise SystemExit("Generated files differ:\n" + "\n".join(different))
    if args.preview:
        save_preview(previews, args.preview)
    print(f"Checked {len(outputs)} generated files for {len(SETS)} sets; updated {len(different)}.")


if __name__ == "__main__":
    main()

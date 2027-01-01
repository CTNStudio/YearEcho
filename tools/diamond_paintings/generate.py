"""Generate YearEcho diamond paintings from the installed vanilla Java banner masks."""

import argparse
import copy
import io
import json
from pathlib import Path
import re
import zipfile

from PIL import Image, ImageChops, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
BP = ROOT / "YearEcho(BP)"
RP = ROOT / "YearEcho(RP)"
STEM = "diamond_painting"
PREFIX = f"yearecho:{STEM}"
GOLD = "#f5ce88"
SHADE = "#76261e"
NEAREST = Image.Resampling.NEAREST

# ID suffix, Chinese name, English name, vanilla mask filename, crafting ingredient.
VARIANTS = (
    ("creeper", "苦力怕盾徽", "Creeper Charge", "creeper", "minecraft:creeper_banner_pattern"),
    ("flower", "花朵盾徽", "Flower Charge", "flower", "minecraft:flower_banner_pattern"),
    ("mojang", "Mojang 徽标", "Thing", "mojang", "minecraft:mojang_banner_pattern"),
    ("globe", "地球", "Globe", "globe", "minecraft:globe_banner_pattern"),
    ("piglin", "猪鼻", "Snout", "piglin", "minecraft:piglin_banner_pattern"),
    ("flow", "涡流", "Flow", "flow", "minecraft:flow_banner_pattern"),
    ("guster", "旋风", "Guster", "guster", "minecraft:guster_banner_pattern"),
    ("field_masoned", "砖纹", "Field Masoned", "bricks", "minecraft:field_masoned_banner_pattern"),
    ("bordure_indented", "波纹边", "Bordure Indented", "curly_border", "minecraft:bordure_indented_banner_pattern"),
    ("firecracker", "鞭炮", "Firecrackers", None, "yearecho:firecracker"),
    ("firework_burst", "绽放烟花", "Firework Burst", None, "minecraft:firework_rocket"),
)


def vanilla_mask(client, filename):
    path = f"assets/minecraft/textures/entity/banner/{filename}.png"
    with Image.open(io.BytesIO(client.read(path))) as image:
        assert image.size == (64, 64), path
        # Front of the banner cloth, not its duplicate on the back of the UV sheet.
        return image.convert("RGBA").getchannel("A").crop((1, 1, 21, 41))


def charge(mask, interior):
    mask = mask.crop(mask.getbbox())
    # Fit the silhouette to the usable diamond without squeezing it.
    for max_width in range(16, 5, -1):
        scale = max_width / max(mask.size)
        glyph = mask.resize(tuple(max(1, round(length * scale)) for length in mask.size), NEAREST)
        centered = Image.new("L", interior.size)
        centered.paste(glyph, ((32 - glyph.width) // 2, (32 - glyph.height) // 2))
        if ImageChops.subtract(centered, interior).getbbox() is None:
            return centered
    raise ValueError("Banner charge did not fit inside the painting")


def indented_border(source):
    mask = Image.new("L", (32, 32))
    for y in range(32):
        for x in range(32):
            u, v = x + y - 31, x - y  # coordinates along the two diagonals of the paper
            edge, along = sorted((abs(u), abs(v)), reverse=True)
            if edge > 11:
                continue
            # Put vanilla's scalloped side pattern on all four edges of the diamond.
            row = (v if abs(u) >= abs(v) else u) + 11
            source_y = 5 + round(row * 29 / 22)
            depth = (11 - edge) * 2
            if depth < source.width // 2:
                mask.putpixel((x, y), source.getpixel((depth, source_y)))
    return mask


def firecrackers(draw):
    draw.line((16, 7, 16, 23), fill="#722023", width=3)
    draw.line((15, 7, 15, 22), fill=GOLD)
    for x, y, side in [(15, 10, -1), (16, 12, 1), (15, 14, -1), (16, 16, 1), (15, 18, -1), (16, 20, 1)]:
        end = x + 5 * side
        draw.line((x, y, end, y + 3), fill="#6a2922", width=4)
        draw.line((x, y, end, y + 3), fill="#e96043", width=2)
        draw.line((end - side, y + 2, end, y + 3), fill=GOLD, width=2)
    for x, y in ((10, 10), (21, 11), (9, 19), (19, 24), (14, 24)):
        draw.point((x, y), fill="#ffe6a9")


def firework_burst(draw):
    for inner, outer, spark in [
        ((16, 14), (16, 9), (16, 7)), ((18, 14), (21, 11), (22, 10)),
        ((19, 16), (23, 16), (25, 16)), ((18, 18), (21, 21), (22, 22)),
        ((16, 19), (16, 23), (16, 25)), ((14, 18), (11, 21), (10, 22)),
        ((13, 16), (9, 16), (7, 16)), ((14, 14), (11, 11), (10, 10)),
    ]:
        draw.line((*inner, *outer), fill=GOLD)
        draw.point(outer, fill="#f39359")
        draw.point(spark, fill="#f39359")
    draw.line((15, 16, 17, 16), fill="#fff1b8")
    draw.line((16, 15, 16, 17), fill="#fff1b8")


def paint(paper, interior, client, suffix, source):
    art = paper.copy()
    if source:
        original = vanilla_mask(client, source)
        if source == "curly_border":
            motif = indented_border(original)
        elif source == "bricks":
            motif = Image.new("L", paper.size)
            motif.paste(original.crop((0, 8, 20, 32)), (6, 4))
        else:
            motif = charge(original, interior)
        shade = Image.new("L", paper.size)
        shade.paste(motif, (0, 1))
        art.paste(SHADE, mask=ImageChops.multiply(shade, interior))
        art.paste(GOLD, mask=ImageChops.multiply(motif, interior))
    else:
        layer = Image.new("RGBA", paper.size)
        (firecrackers if suffix == "firecracker" else firework_burst)(ImageDraw.Draw(layer))
        art.paste(layer, mask=ImageChops.multiply(layer.getchannel("A"), interior))
    assert art.getchannel("A").tobytes() == paper.getchannel("A").tobytes()
    return art


def json_bytes(data):
    return (json.dumps(data, ensure_ascii=False, indent=2) + "\n").encode("utf-8")


def build(client):
    with Image.open(HERE / "paper.png") as image:
        paper = image.convert("RGBA").resize((32, 32), NEAREST)
    interior = Image.new("L", paper.size)
    interior.putdata([255 if rgba in ((161, 35, 35, 255), (133, 25, 25, 255)) else 0
                      for rgba in paper.get_flattened_data()])
    template = json.loads((HERE / "block.json").read_text(encoding="utf-8"))
    files, thumbnails, atlas = {}, [], {"terrain": {}, "item": {}}
    for suffix, zh, en, source, ingredient in VARIANTS:
        stem, identifier = f"{STEM}_{suffix}", f"{PREFIX}_{suffix}"
        art = paint(paper, interior, client, suffix, source)
        png = io.BytesIO()
        art.save(png, format="PNG", optimize=True)
        for kind, folder in (("terrain", "blocks/decoration"), ("item", "items")):
            texture = f"textures/{folder}/diamond_paintings/{suffix}"
            atlas[kind][identifier] = {"textures": texture}
            files[RP / f"{texture}.png"] = png.getvalue()
        thumbnails.append((en, art))
        block = copy.deepcopy(template)
        block["minecraft:block"]["description"]["identifier"] = identifier
        components = block["minecraft:block"]["components"]
        components["minecraft:material_instances"]["*"]["texture"] = identifier
        components["minecraft:loot"] = f"loot_tables/blocks/{stem}.json"
        item = {"format_version": "1.26.20", "minecraft:item": {
            "description": {"identifier": identifier, "menu_category": {"category": "items"}},
            "components": {"minecraft:icon": identifier, "minecraft:block_placer": {"block": identifier, "replace_block_item": True}},
        }}
        recipe = {"format_version": "1.20.10", "minecraft:recipe_shapeless": {
            "description": {"identifier": identifier}, "tags": ["crafting_table"],
            "unlock": {"context": "AlwaysUnlocked"},
            "ingredients": [{"item": "yearecho:red_paper"}, {"item": ingredient}],
            "result": {"item": identifier, "count": 1},
        }}
        loot = {"pools": [{"rolls": 1, "entries": [{"type": "item", "name": identifier, "weight": 1}]}]}
        for folder, definition in (("blocks", block), ("items", item), ("recipes", recipe), ("loot_tables/blocks", loot)):
            files[BP / folder / f"{stem}.json"] = json_bytes(definition)

    for kind, entries in atlas.items():
        path = RP / "textures" / f"{kind}_texture.json"
        data = json.loads(path.read_text(encoding="utf-8"))
        updated = {}
        for key, value in data["texture_data"].items():
            if key != PREFIX and not key.startswith(PREFIX + "_"):
                updated[key] = value
            elif next(iter(entries)) not in updated:
                updated.update(entries)
        data["texture_data"] = updated | entries
        files[path] = json_bytes(data)

    for lang in ("zh_CN", "en_US"):
        path = RP / "texts" / f"{lang}.lang"
        text = path.read_text(encoding="utf-8")
        for key in ("tile", "item"):
            ending = ".name" if key == "tile" else ""
            additions = []
            for suffix, zh, en, _, _ in VARIANTS:
                name = f"菱形字画·{zh}" if lang == "zh_CN" else f"Diamond Painting · {en}"
                additions.append(f"{key}.{PREFIX}_{suffix}{ending}={name}\n")
            pattern = rf"(?m)^{key}\.{PREFIX}(?:_\w+)?{re.escape(ending)}=[^\n]*\n"
            first = re.search(pattern, text)
            assert first, f"Missing {key} anchor in {path}"
            start = first.start()
            text = text[:start] + "".join(additions) + re.sub(pattern, "", text[start:])
        files[path] = text.encode("utf-8")
    return files, thumbnails


def preview(thumbnails, path):
    image = Image.new("RGB", (792, 558), "#252a34")
    draw = ImageDraw.Draw(image)
    title = ImageFont.load_default(size=22)
    label = ImageFont.load_default(size=15)
    draw.text((22, 20), "Diamond paintings | 11 designs", font=title, fill="#f2f4f6")
    for index, (name, art) in enumerate(thumbnails):
        x, y = (index % 4) * 192 + 14, (index // 4) * 154 + 62
        large = art.resize((112, 112), NEAREST)
        image.paste(large, (x + 40, y), large)
        draw.text((x + 96, y + 128), name, anchor="mm", font=label, fill="#e0e5ec")
    draw.text((22, 534), "Offline preview. The gold edge and paper silhouette are unchanged.", font=label, fill="#b9c3d0")
    image.save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--client", required=True, type=Path, help="Path to a locally installed Minecraft Java client JAR")
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--preview", type=Path)
    args = parser.parse_args()
    with zipfile.ZipFile(args.client) as client:
        files, thumbnails = build(client)
    mismatches = []
    for path, data in files.items():
        old = None if not path.is_file() else path.read_bytes()
        if old is not None and path.suffix != ".png":
            old = old.replace(b"\r\n", b"\n")
        if old != data:
            mismatches.append(str(path.relative_to(ROOT)))
            if not args.check:
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(data)
    if args.check and mismatches:
        raise SystemExit("Generated files differ:\n" + "\n".join(mismatches))
    if args.preview:
        preview(thumbnails, args.preview)
    print(f"Checked {len(files)} resources for {len(VARIANTS)} paintings; updated {len(mismatches)}.")


if __name__ == "__main__":
    main()

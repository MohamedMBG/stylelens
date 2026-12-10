from __future__ import annotations
import argparse, csv, io, json, math, shutil, subprocess
from pathlib import Path
from urllib.request import Request, urlopen
from zipfile import ZipFile
from PIL import Image, ImageDraw
from load import upload

ROOT = Path(__file__).resolve().parents[1]
FASHIONPEDIA = "https://s3.amazonaws.com/ifashionist-dataset"
MUSEUM = "https://thumb.wikimedia.org/wikipedia/commons/thumb/e/ef/Red_Coat_in_Wool_designed_by_Sybil_Connolly_-_Full_Lenght_Front.jpg/960px-Red_Coat_in_Wool_designed_by_Sybil_Connolly_-_Full_Lenght_Front.jpg"

def download(url, target):
    if not target.is_file():
        temp = target.with_suffix(".partial")
        with urlopen(Request(url, headers={"User-Agent": "StyleLensAcademicDemo/1.0"}), timeout=90) as response, temp.open("wb") as f:
            shutil.copyfileobj(response, f)
        temp.replace(target)
    return target

def prepare(rows, images, archive):
    if all((images / f"coat-{r['id']}.jpg").is_file() for r in rows):
        return
    dest = images.parent / "coat-source"
    dest.mkdir(exist_ok=True)
    labels = json.loads(download(f"{FASHIONPEDIA}/annotations/instances_attributes_val2020.json", dest / "val.json").read_text(encoding="utf-8"))
    anns = {a["id"]: a for a in labels["annotations"]}
    meta = {r["id"]: r for r in labels["images"]}
    archive = archive or download(f"{FASHIONPEDIA}/images/val_test2020.zip", dest / "val2020.zip")
    with ZipFile(archive) as source:
        paths = {Path(p).name: p for p in source.namelist() if p.endswith(".jpg")}
        for row in rows:
            file = images / f"coat-{row['id']}.jpg"
            if file.exists():
                continue
            if row["annotation_id"] is None:
                download(MUSEUM, file)
                continue
            a = anns[row["annotation_id"]]
            im = meta[a["image_id"]]
            if a["category_id"] != 9 or im["original_url"] != row["source"]:
                raise ValueError(f"Unexpected annotation for coat {row['id']}")
            with Image.open(io.BytesIO(source.read(paths[im["file_name"]]))) as original:
                image = original.convert("RGB")
            mask = Image.new("L", image.size)
            draw = ImageDraw.Draw(mask)
            for polygon in a["segmentation"]:
                draw.polygon(list(zip(polygon[::2], polygon[1::2])), fill=255)
            garment = Image.new("RGB", image.size, "white")
            garment.paste(image, (0, 0), mask)
            x, y, w, h = map(int, a["bbox"])
            garment = garment.crop((x, y, x + w, y + h))
            garment.thumbnail((720, 900))
            garment.save(file, quality=92)

def main():
    cli = argparse.ArgumentParser(description="Import the optional coat references into the expanded DINOv2 demo.")
    cli.add_argument("--archive", type=Path, help="Already downloaded official val_test2020.zip")
    args = cli.parse_args()
    catalogue = ROOT / "ml/data/visual-expanded"
    if not (catalogue / "catalogue.csv").exists() or not (ROOT / ".env.expanded").exists():
        cli.error("Prepare and start the expanded catalogue first (see ACCURACY.md).")
    rows = json.loads((ROOT / "demo/coat-catalogue.json").read_text(encoding="utf-8"))
    images = catalogue / "images"
    images.mkdir(exist_ok=True)
    prepare(rows, images, args.archive)
    out = io.StringIO()
    out.write("CREATE TEMP TABLE coat_seed (LIKE products INCLUDING DEFAULTS);\n")
    out.write("COPY coat_seed(id,name,master_category,sub_category,article_type,base_colour,image_path,split,embedding) FROM STDIN WITH (FORMAT csv);\n")
    w = csv.writer(out, lineterminator="\n")
    for i, row in enumerate(rows, 1):
        file = images / f"coat-{row['id']}.jpg"
        result = upload("http://127.0.0.1:18000", file)
        vector = result["embedding"]
        if result["model"] != "stylelens_dino_v2" or len(vector) != 416 or not all(map(math.isfinite, vector)):
            raise ValueError("Expected the 416-dimensional DINOv2 encoder")
        name = "Manteau-cape rouge en laine — Sybil Connolly (exemple musée)" if row["annotation_id"] is None else f"Manteau — exemple Fashionpedia {i:02d}"
        w.writerow([row["id"], name, "Apparel", "Outerwear", "Coats", (row["colour"] or "").capitalize() or None,
                    f"images/{file.name}", "gallery", json.dumps(vector, separators=(",", ":"))])
    out.write("\\.\n")
    out.write("SELECT 1 / CASE WHEN EXISTS(SELECT 1 FROM catalog_meta WHERE key='model' AND value='stylelens_dino_v2') THEN 1 ELSE 0 END;\n")
    out.write("INSERT INTO products SELECT * FROM coat_seed ON CONFLICT (id) DO NOTHING;\nANALYZE products;\n")
    subprocess.run(["docker", "compose", "--env-file", ".env.expanded", "-p", "stylelens-expanded",
                    "exec", "-T", "-e", "PGCLIENTENCODING=UTF8", "postgres", "psql", "-U", "stylelens",
                    "-d", "stylelens", "-v", "ON_ERROR_STOP=1", "-1"],
                   cwd=ROOT, input=out.getvalue().encode("utf-8"), check=True)
    print(f"{len(rows)} coat references available in the expanded catalogue.")

if __name__ == "__main__":
    main()

import csv
import gzip
import io
import json
import sys
from pathlib import Path

NOT_AVAILABLE = "non disponibile"
FIELDS = ["code", "name", "address", "postalCode", "municipality", "province", "region", "type", "referenceCode", "referenceName", "management"]


def read_rows(path):
    raw = Path(path).read_bytes()
    try:
        text = raw.decode("utf-8")
    except UnicodeDecodeError:
        text = raw.decode("latin-1")
    return list(csv.DictReader(io.StringIO(text)))


def clean(value):
    value = (value or "").strip()
    return "" if value.lower() == NOT_AVAILABLE else " ".join(value.replace("\t", " ").split())


def convert(row, management):
    return {
        "code": clean(row.get("CODICESCUOLA")).upper(),
        "name": clean(row.get("DENOMINAZIONESCUOLA")),
        "address": clean(row.get("INDIRIZZOSCUOLA")),
        "postalCode": clean(row.get("CAPSCUOLA")),
        "municipality": clean(row.get("DESCRIZIONECOMUNE")),
        "province": clean(row.get("PROVINCIA")),
        "region": clean(row.get("REGIONE")),
        "type": clean(row.get("DESCRIZIONETIPOLOGIAGRADOISTRUZIONESCUOLA")),
        "referenceCode": clean(row.get("CODICEISTITUTORIFERIMENTO")).upper(),
        "referenceName": clean(row.get("DENOMINAZIONEISTITUTORIFERIMENTO")),
        "management": management,
    }


def main(source_dir, output_dir, school_year, published_on):
    sources = [
        ("SCUANAGRAFESTAT", "STATALE"),
        ("SCUANAAUTSTAT", "STATALE"),
        ("SCUANAGRAFEPAR", "PARITARIA"),
        ("SCUANAAUTPAR", "PARITARIA"),
    ]
    records = {}
    counts = {}
    for name, management in sources:
        rows = read_rows(Path(source_dir) / f"{name}.csv")
        counts[name] = len(rows)
        for row in rows:
            record = convert(row, management)
            if record["code"] and record["name"]:
                records[record["code"]] = record
    ordered = sorted(records.values(), key=lambda r: r["code"])
    buffer = io.StringIO()
    writer = csv.writer(buffer, delimiter="\t", lineterminator="\n", quoting=csv.QUOTE_NONE, quotechar=None, escapechar=None)
    writer.writerow(FIELDS)
    for record in ordered:
        writer.writerow([record[field] for field in FIELDS])
    out = Path(output_dir)
    out.mkdir(parents=True, exist_ok=True)
    with gzip.GzipFile(out / "schools.tsv.gz", "wb", mtime=0) as handle:
        handle.write(buffer.getvalue().encode("utf-8"))
    meta = {
        "schoolYear": school_year,
        "publishedOn": published_on,
        "records": len(ordered),
        "sourceRows": counts,
        "publisher": "Ministero dell'Istruzione e del Merito",
        "portal": "https://dati.istruzione.it/opendata/opendata/catalogo/",
        "license": "IODL 2.0 (Italian Open Data License 2.0)",
        "datasets": {
            "SCUANAGRAFESTAT": "Informazioni anagrafiche scuole statali",
            "SCUANAAUTSTAT": "Anagrafica scuole province autonome di Aosta, Trento e Bolzano (statali)",
            "SCUANAGRAFEPAR": "Informazioni anagrafiche scuole paritarie",
            "SCUANAAUTPAR": "Informazioni anagrafiche scuole paritarie delle province autonome",
        },
    }
    (out / "schools-source.json").write_text(json.dumps(meta, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4])

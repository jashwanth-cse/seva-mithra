"""Offline BM25 and fuzzy-name baselines on the prior PAN OCR benchmark."""
import json
import math
from pathlib import Path
import re
from collections import Counter
from difflib import SequenceMatcher

ROOT = Path(__file__).resolve().parents[2]
CASES = ROOT / "embeddinggemma-test/cases.json"
OUTPUT = ROOT / "docs/testing/retrieval_baselines.json"

def words(text):
    return re.findall(r"[a-z0-9]+", text.lower())

def bm25(query, document, corpus, k1=1.2, b=0.75):
    q = set(words(query))
    d = Counter(words(document))
    lengths = [len(words(item)) for item in corpus]
    avg = sum(lengths) / len(lengths)
    score = 0.0
    for token in q:
        df = sum(token in words(item) for item in corpus)
        idf = math.log(1 + (len(corpus) - df + 0.5) / (df + 0.5))
        tf = d[token]
        score += idf * tf * (k1 + 1) / (tf + k1 * (1 - b + b * sum(d.values()) / avg)) if tf else 0
    return score

def main():
    entries = json.loads(CASES.read_text(encoding="utf-8"))
    guides = [entry for entry in entries if entry["kind"] == "guide"]
    queries = [entry for entry in entries if entry["kind"] == "query"]
    corpus = [entry["text"] for entry in guides]
    result = {}
    for name in ("bm25", "fuzzy", "bm25_fuzzy_tiebreak"):
        ranks = []
        for query in queries:
            scores = []
            for guide in guides:
                lexical = bm25(query["text"], guide["text"], corpus)
                fuzzy = SequenceMatcher(None, " ".join(words(query["text"])),
                                        " ".join(words(guide["text"]))).ratio()
                score = lexical if name == "bm25" else fuzzy if name == "fuzzy" else (lexical, fuzzy)
                scores.append((guide["id"], score))
            scores.sort(key=lambda item: item[1], reverse=True)
            ranks.append({"text": query["text"], "expected": query["id"],
                          "predicted": scores[0][0],
                          "rank": next(i+1 for i, (identifier, _) in enumerate(scores)
                                       if identifier == query["id"])})
        result[name] = {"top1": sum(row["rank"] == 1 for row in ranks),
                        "top3": sum(row["rank"] <= 3 for row in ranks),
                        "count": len(ranks), "cases": ranks}
    OUTPUT.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    for name, value in result.items():
        print(name, "top1", value["top1"], "/", value["count"],
              "top3", value["top3"], "/", value["count"])

if __name__ == "__main__":
    main()

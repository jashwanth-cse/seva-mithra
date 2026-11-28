import json, math, statistics
from pathlib import Path

root = Path(__file__).parent
data = json.loads((root / 'phone-results.json').read_text(encoding='utf-8'))
rows = data['results']
guides = [x for x in rows if x['kind'] == 'guide']
queries = [x for x in rows if x['kind'] == 'query']
def cosine(a, b):
    return sum(x*y for x,y in zip(a,b)) / math.sqrt(sum(x*x for x in a)*sum(y*y for y in b))
report = []
for query in queries:
    ranked = sorted(((g['id'], cosine(query['vector'],g['vector'])) for g in guides),key=lambda x:x[1],reverse=True)
    report.append({'text':query['text'],'expected':query['id'],'top3':ranked[:3], 'rank':next(i+1 for i,(field,_) in enumerate(ranked) if field==query['id']), 'ms':query['ms'], 'pssKb':query['pssKb']})
timings=[x['ms'] for x in queries]
summary={'top1':sum(x['rank']==1 for x in report),'top3':sum(x['rank']<=3 for x in report),'count':len(report),'queryMedianMs':statistics.median(timings),'queryP95Ms':sorted(timings)[math.ceil(.95*len(timings))-1],'queryMaxMs':max(timings),'peakPssMb':data['peakPssKb']/1024,'initMs':data['initMs']}
(root/'scored.json').write_text(json.dumps({'summary':summary,'cases':report},indent=2,ensure_ascii=False),encoding='utf-8')
print(json.dumps(summary,indent=2))
for r in report:
    print(f"rank {r['rank']:2d} expected {r['expected']:24s} got {r['top3'][0][0]:24s} {r['ms']:.0f}ms | {r['text'][:80]}")

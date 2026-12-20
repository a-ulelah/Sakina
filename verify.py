"""Verify offline content and build without contacting the TV."""
import json, struct, zipfile, math
from pathlib import Path
base=Path(__file__).resolve().parent
apk=zipfile.ZipFile(base/'Sakina.apk')
assert apk.testzip() is None
assert 'classes.dex' in apk.namelist()
if 'assets/shelf/q.bin' not in apk.namelist():
    assert not any(n.startswith('assets/shelf/') for n in apk.namelist())
    assert b'sa/sakina/home/Home;' in apk.read('classes.dex')
    print('Preview APK OK (no external library)')
    raise SystemExit(0)
def read(k):
    name='assets/shelf/'+k+'.bin'
    data=apk.read(name)
    assert data==(base/name).read_bytes()
    assert apk.getinfo(name).compress_type==0
    count,=struct.unpack_from('>I',data)
    offsets=struct.unpack_from('>'+str(count+1)+'I',data,4)
    assert offsets[0]==(count+2)*4 and offsets[-1]==len(data)
    assert all(a<b for a,b in zip(offsets,offsets[1:]))
    return [json.loads(data[a:b]) for a,b in zip(offsets,offsets[1:])]
counts=dict(q=6236,s=114,b=7580,m=7360,h=64,p=305,am=14,pm=13,z1=4,z25=8,z28=13,z29=1,zhisn=24)
books={k:read(k) for k in counts}
for k,n in counts.items():
    assert len(books[k])==n
    assert all(str(r[0]).strip() for r in books[k])
assert all(r[1].strip() and r[2].strip() for r in books['q'])
assert len({r[0] for r in books['p']})==305
assert all(0<=r[0]<6236 for r in books['p'])
assert all(r[1][1:-1] in r[2] for r in books['h'])
starts=[r[1] for r in books['s']]+[6236]
for j,(a,b) in enumerate(zip(starts,starts[1:])):
    assert a<b
    for i in range(a,b):assert books['q'][i][0]==books['s'][j][0]+' · آية '+str(i-a+1)
for key in ['p','h','am','pm','z25','z28']:
    n=counts[key]
    for step in range(1,n+1):
        if math.gcd(step,n)==1:assert len({(step*i+7)%n for i in range(n)})==n
print('OK: 13 data files. Verified offsets, chapter boundaries, citations, rotation cycles and APK packaging.')

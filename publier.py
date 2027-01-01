#!/usr/bin/env python3
"""Prépare une nouvelle version : augmente le numéro, fabrique index.html et version.json.
Usage : python3 publier.py [--meme-version]   puis commit et push sur main."""
import base64, hashlib, json, re, sys
from pathlib import Path
R = Path(__file__).parent
src = R / 'source/app.html'
s = src.read_text('utf-8')
n = int(re.search(r'const BUILD = (\d+);', s).group(1))
if '--meme-version' not in sys.argv:
    n += 1
    s = re.sub(r'const BUILD = \d+;', f'const BUILD = {n};', s, count=1)
    src.write_bytes(s.encode())
police = base64.b64encode((R / 'source/police.woff2').read_bytes()).decode()
page = s.replace('/*FONT*/', "@font-face{font-family:'Bricolage Grotesque Variable';src:url(data:font/woff2;base64,%s) format('woff2');font-weight:200 800}" % police).encode()
(R / 'index.html').write_bytes(page)
v = R / 'version.json'
d = json.loads(v.read_text()) if v.exists() else {'android': 3, 'pc': 3}
d.update(build=n, sha256=hashlib.sha256(page).hexdigest())
v.write_text(json.dumps(d, indent=1) + '\n')
print('Version', n, 'prête')

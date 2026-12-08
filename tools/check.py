from pathlib import Path
import re, xml.etree.ElementTree as ET, subprocess
root=Path(__file__).resolve().parents[1]
p=root/'app/src/main'; ns='{http://schemas.android.com/apk/res/android}'
files=list(p.rglob('*.xml')); ids=set();res={}
for f in (p/'res').rglob('*'):
 if f.is_file():res.setdefault(f.parent.name.split('-')[0],set()).add(f.stem)
for f in files:
 for e in ET.parse(f).getroot().iter():
  v=e.get(ns+'id','')
  if v.startswith('@+id/'):ids.add(v[5:])
for f in p.rglob('*.java'):
 for typ,key in re.findall(r'(?<!android\.)R\.(id|layout|drawable|xml)\.(\w+)',f.read_text()):
  assert key in (ids if typ=='id' else res[typ]),(f,typ,key)
for f in files:
 for typ,key in re.findall(r'@(?!(?:android):)(layout|drawable|xml)/(\w+)',f.read_text()):
  assert key in res[typ],(f,typ,key)
manifest=ET.parse(p/'AndroidManifest.xml').getroot()
providers=[e for e in manifest.findall('application/receiver') if '$' in e.get(ns+'name','')]
assert len(providers)==16
print(f'{len(files)} XML documents parsed; 16 widget providers; local resource references resolved.')
subprocess.run(['java',str(root/'tools/CheckMonoPop.java'),str(p/'java')],check=True)

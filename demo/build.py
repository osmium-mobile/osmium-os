import re,glob,json,os
# screens in this folder show apps that are really built; they replace the design of the same name
own=sorted(glob.glob('*.dc.html'))
src=[f for f in sorted(glob.glob('../design/screens/*.dc.html')) if os.path.basename(f) not in own]+own
out=["// Every screen of the phone: its HTML template and its logic. {{x}} is filled from renderVals().\nwindow.SCREENS = {};\nwindow.DCLogic = class { constructor() { this.state = {}; } setState(p) { this.state = { ...this.state, ...(typeof p === 'function' ? p(this.state) : p) }; if (this.draw) this.draw(); } renderVals() { return {}; } };\n"]
for f in src:
    k=os.path.basename(f)[:-8]; t=open(f).read()
    h=t.split('</helmet>',1)[1].split('</x-dc>',1)[0].strip()
    m=re.search(r'<script type="text/x-dc"[^>]*>(.*?)</script>',t,re.S); s=m[1].strip() if m else 'class Component extends DCLogic {}'
    if k=='Settings':
        assert 'const G = [' in s
        s=s.replace('const G = [',"const G = [\n      [['Osmium Privacy', 'Who can see, hear and track you', SM.Privacy]],",1)
    assert '`' not in h
    out.append(f'\n/* ---------- {k} ---------- */\nSCREENS.{k} = {{ html: `{h}`, make() {{\n{s}\nreturn Component; }} }};\n')
open('screens.js','w').write(''.join(out).replace('</script>','<\\/script>'))

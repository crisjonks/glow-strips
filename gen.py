import json,math,colorsys
from PIL import Image,ImageDraw
def rd(p): return open(p).read()
def edit(p,a,b,c=1):
    s=rd(p); assert a in s,a; open(p,'w').write(s.replace(a,b,c))
# icon: smaller bulb, outline drawn as real geometry so nothing gets clipped
S=1728; u=S/108
def bulb(g):
    m=Image.new('L',(S,S),0); d=ImageDraw.Draw(m)
    cx,cy,r=54,48,13.5
    pts=[(45,58),(63,58),(59,63),(59,67),(49,67),(49,63)]
    d.ellipse([(cx-r-g)*u,(cy-r-g)*u,(cx+r+g)*u,(cy+r+g)*u],fill=255)
    P=[(x*u,y*u) for x,y in pts]; d.polygon(P,fill=255)
    if g:
        d.line(P+P[:2],fill=255,width=int(2*g*u),joint='curve')
        for x,y in P: d.ellipse([x-g*u,y-g*u,x+g*u,y+g*u],fill=255)
    return m
wheel=Image.new('RGB',(432,432)); px=wheel.load()
for y in range(432):
    for x in range(432):
        dx,dy=x-216,y-192
        px[x,y]=tuple(int(v*255) for v in colorsys.hsv_to_rgb((math.atan2(dy,dx)/(2*math.pi))%1,min(1,math.hypot(dx,dy)/54),1))
out=Image.new('RGBA',(S,S),(0,0,0,0)); out.paste((255,255,255,255),(0,0),bulb(2.6)); out.paste(wheel.resize((S,S),Image.BILINEAR),(0,0),bulb(0))
d=ImageDraw.Draw(out)
for x0,x1,y in [(48,60,72),(50.5,57.5,77.5)]: d.rounded_rectangle([x0*u,y*u,x1*u,(y+3.6)*u],radius=1.8*u,fill=(255,255,255,255))
out=out.resize((432,432),Image.LANCZOS); out.save('res/drawable-xxxhdpi/fg.png')
# preview through a round launcher mask
prev=Image.new('RGBA',(432,432),(20,20,24,255)); prev.alpha_composite(out); prev=prev.crop((72,72,360,360))
mask=Image.new('L',(288,288),0); ImageDraw.Draw(mask).ellipse([0,0,287,287],fill=255)
bg=Image.new('RGBA',(288,288),(255,255,255,255)); bg.paste(prev,(0,0),mask); bg.save('/tmp/prev.png')

f='assets/icons.js'; I=json.loads(rd(f)[8:-1]); I['scene']=open('/tmp/package/assets/duotone/swatches-duotone.svg').read().strip(); open(f,'w').write('const I='+json.dumps(I)+';')
u_='assets/ui.html'
edit(u_,'</style>',''':root{--line:color-mix(in srgb,var(--p) 34%,transparent)}
#scenes button,.duo button,summary,input[type=text],input[type=number]{border:1.5px solid var(--line)}#scenes button{border-radius:14px;background:color-mix(in srgb,var(--p) 8%,transparent);padding:10px 16px}#scenes svg{color:var(--p)}.sq .add{border:1.5px dashed var(--line);color:var(--p)}#sw1{border-color:var(--line)}
#status{display:flex;align-items:center;justify-content:center;gap:12px;margin:12px 0;padding:14px 16px;border-radius:20px;background:var(--s2);color:var(--on);font-size:14px;text-align:center}#status:empty{display:none}
#status.busy::before{content:"";width:18px;height:18px;flex:none;border-radius:50%;border:2.5px solid var(--line);border-top-color:var(--p);animation:spin .8s linear infinite}
#snack{position:fixed;left:16px;right:16px;bottom:calc(92px + var(--nb,0px));z-index:4;background:var(--on);color:var(--bg);border-radius:12px;padding:14px 16px;font-size:14px;animation:in .25s cubic-bezier(.2,0,0,1)}
.sq button{transition:border-radius .3s cubic-bezier(.2,0,0,1),box-shadow .2s,transform .12s}.sq button:active{transform:scale(.92)}.sq button.sel{border-radius:50%;box-shadow:0 0 0 3px var(--s1),0 0 0 5.5px #fff}
#dot{transition:left .3s cubic-bezier(.2,0,0,1),top .3s cubic-bezier(.2,0,0,1),background .2s}#wheel:active #dot{transition:none}
.page.show,#hits .dev{animation:in .3s cubic-bezier(.2,0,0,1)}nav button.on svg{animation:pill .3s cubic-bezier(.2,0,0,1)}dialog[open]{animation:pop .25s cubic-bezier(.2,0,0,1)}#chips:not([hidden]){animation:drop .22s cubic-bezier(.2,0,0,1)}
@keyframes spin{to{transform:rotate(1turn)}}@keyframes in{from{opacity:0;transform:translateY(10px)}}@keyframes pill{from{transform:scaleX(.6);opacity:.4}}@keyframes pop{from{opacity:0;transform:scale(.92)}}@keyframes drop{from{opacity:0;clip-path:inset(0 0 100% 0 round 28px)}to{clip-path:inset(0 0 0 0 round 28px)}}
@media(prefers-reduced-motion:reduce){*{animation:none!important;transition:none!important}}
</style>''')
# the wheel dot now follows quick colours, favourites and typed values; the chosen swatch is marked
edit(u_,'function show(c){','''function mark(){document.querySelectorAll("#sw button,#favs button").forEach(b=>b.classList.toggle("sel",b.dataset.c==cur))}
function dot(n){let r=n>>16,g=n>>8&255,b=n&255,m=Math.max(r,g,b),d=m-Math.min(r,g,b),h=!d?0:m==r?((g-b)/d+6)%6:m==g?(b-r)/d+2:(r-g)/d+4,s=m?d/m:0,a=h*Math.PI/3;$("dot").style.left=50+50*s*Math.cos(a)+"%";$("dot").style.top=50+50*s*Math.sin(a)+"%"}
let snackT;function toast(m){clearTimeout(snackT);let s=$("snack");s.textContent=m;s.hidden=false;snackT=setTimeout(()=>s.hidden=true,2800)}
function show(c){''')
edit(u_,'$("b").value=n&255','$("b").value=n&255;dot(n);mark()')
edit(u_,'b.style.background=c;','b.style.background=c;b.dataset.c=c;')
edit(u_,'"plus","add").setAttribute("aria-label","Save current colour")}','"plus","add").setAttribute("aria-label","Save current colour");mark()}')
edit(u_,'note("Scene saved. Hold it to delete.")','toast("Scene saved. Hold it to delete.")')
edit(u_,'<nav id="nav"></nav>','<nav id="nav"></nav><div id="snack" role="status" hidden></div>')
edit(u_,'function scanState(k){$("go").disabled=k=="scanning";','function scanState(k){$("go").disabled=k=="scanning";$("status").classList.toggle("busy",k=="scanning");')
edit('AndroidManifest.xml','versionCode="17" android:versionName="17.0"','versionCode="18" android:versionName="18.0"')

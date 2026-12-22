import cairocffi as c, math, io, zipfile
from PIL import Image
S=720;N=36;P=20;K=16
# Element tile (76 / Os) drawn smooth, then sampled into dots whose size follows coverage
s=c.ImageSurface(c.FORMAT_RGB24,N*K,N*K);x=c.Context(s);x.scale(K,K);x.set_source_rgb(1,1,1)
def rr(a,b,w,h,r):
    x.new_sub_path()
    for cx,cy,q in((a+w-r,b+r,-1),(a+w-r,b+h-r,0),(a+r,b+h-r,1),(a+r,b+r,2)): x.arc(cx,cy,r,q*math.pi/2,(q+1)*math.pi/2)
    x.close_path()
rr(1.5,1.5,33,33,4);x.set_line_width(1);x.stroke()
x.select_font_face('DejaVu Sans',0,1)
def text(t,size,cx=None,left=None,base=0):
    x.set_font_size(size);e=x.text_extents(t);x.move_to(left-e[0] if left is not None else cx-e[2]/2-e[0],base);x.show_text(t)
text('76',7.4,left=5,base=11);text('Os',19,cx=18,base=28.5)
G=Image.frombuffer('RGB',(N*K,N*K),bytes(s.get_data()),'raw','BGRX',s.get_stride(),1).convert('L').resize((N,N),Image.BOX)
cov=[[G.getpixel((k,r))/255 for k in range(N)] for r in range(N)]
m=(N-1)/2;D=[[math.hypot(r-m,k-m) for k in range(N)] for r in range(N)];R=m*2**.5
def ease(v): v=max(0,min(1,v));return v*v*(3-2*v)
def frame(show,phase,amb):
    s=c.ImageSurface(c.FORMAT_RGB24,S,S);x=c.Context(s);x.set_source_rgb(0,0,0);x.paint()
    for r in range(N):
        for k in range(N):
            d=D[r][k];v=cov[r][k];w=max(0,math.cos(2*math.pi*(d/R-phase)))**6
            on=ease((show*(R+7)-d)/7)
            base=(.10+.22*w)*amb*ease((amb*(R+4)-d)/4)
            b=base+(v*(.80+.20*w)-base)*on if v>.12 else base*(1-.35*on)
            if b<.015: continue
            x.set_source_rgb(b,b,b)
            x.arc(P/2+k*P,P/2+r*P,2.2+6.6*(v*on if v>.12 else 0)+1.2*w*(1-on),0,7);x.fill()
    return Image.frombuffer('RGB',(S,S),bytes(s.get_data()),'raw','BGRX',s.get_stride(),1).convert('L').convert('RGB')
L=60;I=60
intro=[frame(ease((i-18)/40),(i-I)/L,ease((i+1)/24)) for i in range(I)]
loop=[frame(1,i/L,1) for i in range(L)]
with zipfile.ZipFile('bootanimation.zip','w',zipfile.ZIP_STORED) as z:
    z.writestr('desc.txt',f'{S} {S} 30\nc 1 0 part0\np 0 0 part1\n')
    for p,fs in(('part0',intro),('part1',loop)):
        for i,f in enumerate(fs):
            b=io.BytesIO();f.save(b,'PNG');z.writestr(f'{p}/{i:03}.png',b.getvalue())
q=intro+loop*2;sm=[f.resize((400,400),Image.LANCZOS) for f in q[::2]]
sm[0].save('Osmium-boot-preview.gif',save_all=True,append_images=sm[1:],duration=67,loop=0)
sh=Image.new('RGB',(1600,400))
for i,f in enumerate((14,32,46,80)): sh.paste(q[f].resize((400,400),Image.LANCZOS),(i*400,0))
sh.save('sheet.png')

from PIL import Image,ImageDraw,ImageFont,ImageFilter,ImageEnhance
from pathlib import Path
from functools import lru_cache
import subprocess as sp, math as m, random, numpy as np, wave, json
W,H,F=1280,720,20
out=Path("out")
rng=random.Random(16)
data=Path("reels")
events={}
results=[]
pairs=[(0,1),(2,3),(6,4),(7,5),(8,9)]
phase=['ELIMINATÓRIA  01','ELIMINATÓRIA  02','SEMIFINAL  01','SEMIFINAL  02','GRANDE FINAL']
for line in (data/'run.log').read_text(errors='ignore').splitlines():
    if 'CUP DRAW [' in line: draw=line.split('CUP DRAW [')[1].split(']')[0].split(', ')
    if 'FA-FRAME ' in line:
        n,t,s,a,h,w,e,f,p,u=line.split('FA-FRAME ')[1].split()
        events[int(n),int(t),s]=a,float(h),w=='true',int(e),f=='true',p=='true',u=='true'
    if 'CUP RESULT ' in line:
        n,t,s,l,r=line.split('CUP RESULT ')[1].split()
        results.append((int(t),s,float(l),float(r)))
assert len(set(draw))==6 and len(results)==5
slots=draw+[r[1] for r in results]
for i,(a,b) in enumerate(pairs): assert slots[i+6] in [slots[a],slots[b]]
names=dict(SANTORYU='SANTORYU',ESGRIMA='ESGRIMA',HIGHWOOD='HIGHWOOD',KUNGFU='KUNG FU',ENXADA='ENXADA',MATERIA='MATÉRIA')
colors=dict(SANTORYU='#63efab',ESGRIMA='#b5adff',HIGHWOOD='#ffe06c',KUNGFU='#54dcff',ENXADA='#ff9263',MATERIA='#ff90d0')
ink='#0a101d'
dim='#8fa4be'
gold='#ffcf65'
white='#f5f9ff'
red='#ff6067'
def ease(x):
    x=max(0,min(x,1))
    return x*x*(3-2*x)
def mix(a,b,p): return round(a+(b-a)*p)
@lru_cache(None)
def font(size,kind):
    return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans'+['-Bold','Mono',''][kind]+'.ttf',size)
def txt(x,y,s,z=20,c=white,anchor='mm',kind=0):
    d.text((round(x),round(y)),s,font=font(round(z),kind),anchor=anchor,fill=c)
def line(points,c,w=2):
    d.line(points,fill=c,width=w,joint="curve")
def panel(x,y,w,h,c,r=10,border=None):
    d.polygon([(x+r,y),(x+w,y),(x+w,y+h-r),(x+w-r,y+h),(x,y+h),(x,y+r)],fill=c,outline=border,width=2)
def mark(x,y,s,c,r=18):
    def path(*points):
        line([(x+round(i*r/16),y+round(j*r/16)) for i,j in points],c,max(2,int(r*.145)))
    if s=='SANTORYU':
        for i in (-9,0,9): path((i-6,12),(i+4,-6),(i+5,-13))
    if s=='KUNGFU':
        for i in (-6,2,10): path((-15,i),(-9,i+2),(1,i-4),(9,i-1),(15,i-3))
    if s=='MATERIA':
        path((0,-15),(13,0),(0,15),(-13,0),(0,-15)); path((-13,0),(13,0));path((0,-14),(0,14))
    if s=='ENXADA':
        path((-10,14),(6,-12));path((-3,-13),(13,-4),(7,5))
    if s=='ESGRIMA':
        path((-12,13),(13,-14));path((-13,-2),(1,12));path((6,-6),(13,-14),(10,-5))
    if s=='HIGHWOOD':
        path((-14,-11),(-1,-10),(8,-4),(12,14),(-14,-11));path((-7,7),(14,-14));path((5,-14),(14,-14),(14,-5))
def cup(x,y,r,c):
    def q(*points): return [(x+round(i*r/20),y+round(j*r/20)) for i,j in points]
    for k in [-1,1]: line(q((k*11,-12),(k*19,-12),(k*16,-3),(k*6,2)),c,max(2,r//7))
    d.polygon(q((-12,-16),(12,-16),(9,-1),(3,6),(1,6),(1,12),(9,15),(9,18),(-9,18),(-9,15),(-1,12),(-1,6),(-3,6),(-9,-1)),fill=c)
    d.polygon(q((-8,-12),(-5,-12),(-4,-3)),fill=ink)
def canvas(im):
    global d
    d=ImageDraw.Draw(im,'RGBA')
    return im
stars=[(rng.randrange(W),rng.randrange(H),rng.uniform(.2,2)) for _ in range(100)]
yy,xx=np.ogrid[:720,:1280]
v=np.exp(-((xx-910)**2+(yy-285)**2)/220000)
bg=Image.fromarray(np.stack([8+10*v,14+23*v,25+38*v],axis=-1).astype('uint8'))
canvas(bg)
for j in range(-600,1450,48): line([(j,720),(j+420,0)],(165,198,255,12),1)
for r in [238,248,320,440]: d.ellipse((930-r,310-r,930+r,310+r),outline=(174,211,255,15),width=2)
def backdrop(t):
    im=canvas(bg.copy())
    for x,y,r in stars:
        j=(y-t*r*24)%720
        d.rectangle((x,j,x+int(r),j+int(r)),fill=(255,210,139,int(42*r)))
    return im
def burst(x,y,t,c):
    for j in range(52):
        a=j*2.4
        r=(40+(j*19)%110)*(1+t*2)
        X=x+r*m.cos(a)
        Y=y+r*m.sin(a)+110*t*t
        line([(X,Y),(X+7*m.cos(a+t),Y+7*m.sin(a+t))],c if j%3 else white,3)
positions=[(52,217),(52,295),(52,447),(52,525),(365,295),(365,525),(365,217),(365,447),(678,256),(678,486),(991,371)]
def card(x,y,s,mode='',accent=False):
    c=colors[s] if s else dim
    if mode=='out': c='#647387'
    panel(x,y-30,236,60,'#172638' if s else '#0d1725',10,gold if accent else '#334761')
    if not s:
        txt(x+118,y,'A DEFINIR',15,'#657f9b',kind=1)
        return
    mark(x+30,y,s,c,15)
    txt(x+59,y,names[s],20,c if mode=='out' else white,'lm')
    if mode=='out':
        line([(x+54,y),(x+195,y)],red,3)
        for k in [-1,1]:line([(x+206,y+k*6),(x+218,y-k*6)],red,3)
    if mode=='win':line([(x+201,y),(x+207,y+6),(x+220,y-7)],gold,3)
def bracket(n,t):
    im=backdrop(t)
    cup(78,70,28,gold)
    txt(130,50,'F I G H T I N G   A R T S     /     0 1',15,gold,'lm',1)
    txt(128,91,'Copa dos Seis',42,white,'lm')
    txt(1228,72,'CHAVE   /   '+str(n)+' DE 5',20,dim,'rm',1)
    line([(52,132),(1228,132)],'#3b5068')
    for j,name in enumerate(['ELIMINATÓRIAS','SEMIFINAIS','FINAL','CAMPEÃO']):
        txt(52+j*313,161,name,16,gold if j==3 else dim,'lm')
    modes={}
    for j,(a,b) in enumerate(pairs):
        X,Y=positions[j+6]
        for h in [a,b]:
            x,y=positions[h]
            pts=[(x+236,y),(X-39,y),(X-39,Y),(X,Y)]
            line(pts,'#40526b',3)
            if j<n and (j<n-1 or t>.46):
                win=slots[h]==slots[j+6]
                modes[h]='win' if win else 'out'
                if win:
                    p=1 if j<n-1 else ease((t-.46)/1.1)
                    for idx in range(3):
                        u=max(0,min(1,p*3-idx))
                        if u==0: break
                        x1,y1=pts[idx];x2,y2=pts[idx+1]
                        line([(x1,y1),(mix(x1,x2,u),mix(y1,y2,u))],gold,4)
    p=ease((t-.65)/1.18)
    for h,(x,y) in enumerate(positions):
        known=h<6+n and (h<5+n or n==0 or p>=1)
        card(x,y,slots[h] if known else None,modes.get(h,''),n<5 and h in pairs[n] and (not n or t>2.2) or h==10 and known)
    if n:
        s=slots[n+5]
        a,b=pairs[n-1]; winner=a if slots[a]==s else b
        X,Y=positions[n+5]; x,y=positions[winner]
        if 0<p<1: card(mix(x,X,p),mix(y,Y,p)-int(24*m.sin(p*m.pi)),s,'',True)
        if 1.8<t<2.45: burst(X+116,Y,(t-1.8)*1.4,gold)
    line([(52,600),(1228,600)],'#3b5068')
    if n and t<2.25:
        txt(640,650,names[slots[n+5]]+(' AVANÇA' if n<5 else ' CONQUISTA A COPA'),26,gold)
    elif n<5:
        a,b=pairs[n]
        txt(55,649,'A SEGUIR    /    '+phase[n],18,gold,'lm')
        txt(1226,649,names[slots[a]]+'    ×    '+names[slots[b]],26,white,'rm')
    else:
        txt(640,649,'CAMPEÃO    /    '+names[slots[-1]],32,gold)
    return im
def title(t):
    im=backdrop(t)
    cup(640,170,66,gold)
    txt(640,279,'F I G H T I N G    A R T S',23,gold)
    txt(640,365,'COPA DOS SEIS',mix(74,96,ease(t/.55)))
    for j,s in enumerate(draw):
        if t>.38+j*.08:mark(365+110*j,474,s,colors[s],26)
    if t>1:
        txt(640,587,'5 LUTAS     /     110 DE VIDA     /     60 S POR DUELO',19,white,kind=1)
        txt(640,632,'No limite, vence quem tiver mais vida. Em caso de empate, vale a energia.',18,dim,kind=2)
    return im
def victory(img,s,n,t):
    im=canvas(img.copy())
    d.rectangle((0,0,W,H),fill=(4,10,22,round(172*ease(t/.5))))
    c=colors[s] if n<4 else gold
    p=ease(t/.4)
    y=430 if n<4 else 348
    if p>0:
        panel(640-500*p,y-92,1000*p,184,ink,12)
        line([(640-480*p,y-92),(640+480*p,y-92)],c,4)
        line([(640-480*p,y+92),(640+480*p,y+92)],c,4)
    if t>.32:
        txt(640,y-53,'V E N C E D O R' if n<4 else 'C A M P E Ã O    D A    C O P A',20,c)
        txt(640,y+19,names[s],mix(44,82,ease((t-.32)/.25)))
        mark(237,y+6,s,c,42);mark(1043,y+6,s,c,42)
        if t<1.6 or n==4:burst(640,y,(t-.32)%1.6,c)
        if n==4: cup(640,162,64,gold)
    if t>.7:
        _,_,l,r=results[n]
        how='NOCAUTE' if min(l,r)<=0 else ('POR VIDA' if l!=r else 'POR ENERGIA')
        txt(640,y+136,how+'    /    '+('%.1f'%(max(l,r))).replace('.',',')+' DE VIDA RESTANTE',20,white)
    return im
labels = dict(idle='Em guarda',move='Reposicionando',guard='Defesa',dash='Esquiva',parry='Parry',
              block='Bloqueio',basic='Ataque básico',awaken='Despertar',fists='Troca para punhos',
              kicks='Troca para chutes',disarmed='Desarmado',acrobacia='Acrobacia',chave='Chave',
              chuva_punhos='Chuva de punhos',dragoes='Dragões',poca='Poça',tres_mares='Três Mares',
              garca='Garça',presas='Presas',tempestade='Tempestade')
labels.update(bow="Disparo",silencio="Silêncio",materia="Matéria",onda="Onda",chao="Chão",circulo="Círculo",bencao="Bênção",vendaval="Vendaval",espirito="Espírito",cancao="Canção",dragao="Dragão")
def hud(img,n,tick,current):
    im=canvas(img)
    for side,h in enumerate(pairs[n]):
        s=slots[h]
        a,hp,awake,e,f,prep,active=current[side]
        x=24+820*side
        c=colors[s]
        panel(x,20,412,105,(7,15,28,228),12,gold if awake else None)
        mark(x+28,43,s,c,15)
        txt(x+55,43,names[s],21,c,'lm')
        txt(x+394,43,('%.1f'%hp).replace('.',',')+' PV',17,white,'rm',1)
        for y,length,col,r in [(64,10,c,hp/110),(80,4,gold,e/200)]:
            d.rectangle((x+18,y,x+394,y+length),fill='#344256')
            if r>0:d.rectangle((x+18,y,x+18+round(376*r),y+length),fill=col)
        desc=labels.get(a,a.replace('_',' ').capitalize()) if active else 'Em guarda'
        if prep:desc+=' …'
        if s=='KUNGFU':desc+=(' · punhos' if f else ' · chutes')
        if hp<=0:desc='Nocaute'
        txt(x+18,104,desc,15,white,'lm')
        txt(x+395,104,('DESPERTO   ' if awake else '')+str(e)+' EN',14,gold,'rm',1)
    panel(502,20,276,76,(7,15,28,227))
    txt(640,42,phase[n],16,gold)
    txt(640,72,'%02d:%02d'%(max(0,tick)//1200,max(0,tick)//20%60),24,white,kind=1)
    return im
frames=0
cues=[]
chapters=[]
def cue(name,v=1): cues.append((frames,name,v))
def chapter(name):
    chapters.append('%02d:%02d  %s'%(frames//1200,frames//20%60,name))
def emit(im):
    global frames,last
    writer.stdin.write(im.tobytes())
    frames+=1
    last=im
def seq(count,fn,save=None):
    old=last
    for j in range(count):
        im=fn(j/F)
        if old is not None and j<7:
            z=mix(0,1280,ease((j+1)/7))
            im.paste(old.crop((z,0,1280,720)),(z,0))
            if z<1280:ImageDraw.Draw(im).rectangle((z,0,z+6,720),fill=gold)
        if save and j==count-6:im.save(out/(save+'.png'))
        emit(im)
        if j==8:cue('bell',.5)
def film(n):
    global last
    ticks=[int(Path(path).stem.split('-')[-1])-10000 for path in (data/f'frames{n}.txt').read_text().splitlines()]
    proc=sp.Popen(['ffmpeg','-v','error','-i',str(data/f'fight{n}.mp4'),'-f','rawvideo','-pix_fmt','rgb24','-'],stdout=sp.PIPE)
    end,w,l,r=results[n]
    assert max(ticks)>=end-3 and min(ticks)<10,(min(ticks),max(ticks),end)
    a,b=pairs[n]
    chapter(phase[n]+'  •  '+names[slots[a]]+' x '+names[slots[b]])
    cue('bell')
    cur=[('idle',110,False,200,False,False,False)]*2
    prev=-1
    for j,tick in enumerate(ticks):
        raw=proc.stdout.read(1280*720*3)
        img=Image.frombytes('RGB',(1280,720),raw)
        if tick<0 or tick>end+12:continue
        assert tick>prev
        for side,h in enumerate((a,b)):
            old=cur[side]
            for k in range(prev+1,tick+1):
                cur[side]=events.get((n,k,slots[h]),cur[side])
            if tick>=end:
                cur[side]=('idle',[l,r][side],cur[side][2],cur[side][3],False,False,False)
            delta=old[1]-cur[side][1]
            if delta>0:cue('hit',min(.9,.28+delta*.042))
            if old[0]!=cur[side][0] and cur[side][-1]:
                cue('rise' if cur[side][0]=='awaken' else 'whoosh',.56)
        prev=tick
        bare=img.copy()
        pic=hud(img,n,tick,cur)
        if j==52:pic.save(out/f'bout{n}.jpg',quality=92)
        emit(pic)
    assert proc.wait()==0
    cue('hit')
    seq(53,lambda t:victory(bare,w,n,t),f'win{n}')
    cue('whoosh')
    seq(96,lambda t:bracket(n+1,t),f'grade{n+1}')
    return bare
last=None
writer=sp.Popen(['ffmpeg','-v','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s','1280x720','-r','20','-i','-','-c:v','libx264','-preset','veryfast','-crf','18','-maxrate','3500k','-bufsize','5400k','-pix_fmt','yuv420p','silent.mp4'],stdin=sp.PIPE)
chapter('Copa dos Seis')
seq(74,title,'capa')
cue('whoosh')
seq(114,lambda t:bracket(0,t),'grade0')
for n in range(5):
    print('Luta',n+1,frames,flush=True)
    bare=film(n)
cue('bell')
seq(77,lambda t:victory(bare,slots[-1],4,t))
writer.stdin.close()
assert writer.wait()==0
(out/'capitulos.txt').write_text('\n'.join(chapters))
# Foley synced to combat events and bracket movement.
sr=24000
snd=np.zeros(round((frames/F+1)*sr),dtype='float32')
gen=np.random.default_rng(8)
for frame,kind,vol in cues:
    start=int(frame*sr/F)
    t=np.arange(sr)/sr
    noise=gen.standard_normal(sr)
    low=np.convolve(noise,np.ones(23)/5,mode='same')
    if kind=='bell':
        sig=sum(np.sin(t*2*m.pi*f)*a for f,a in [(728,.26),(1470,.11),(1935,.058),(2541,.04)])*np.exp(-5*t)
    if kind=='hit':
        sig=(np.sin(2*m.pi*(60*t-2*np.exp(-t*41)))*.74+low*.35)*np.exp(-17*t)+noise*.24*np.exp(-78*t)
    if kind=='rise':
        sig=(.20*low+.21*np.sin(2*m.pi*(69*t+66*t*t)))*np.sin(t*m.pi)**2
    if kind=='whoosh':
        sig=low*.14*np.exp(-((t-.105)/.068)**2)
    snd[start:start+sr]+=vol*sig
with wave.open('arena.wav','wb') as file:
    file.setparams((1,2,sr,0,'NONE',''))
    file.writeframes((np.tanh(snd)*30000).astype('<i2').tobytes())
args=['ffmpeg','-y','-v','error','-i','silent.mp4','-i','arena.wav','-shortest','-c:a','aac','-b:a','96k','-movflags','+faststart']
dest=out/'copa.mp4'
sp.run(args+['-c:v','copy',str(dest)],check=True)
if dest.stat().st_size>94000000:
    rate=int(90000*8*F/frames-125)
    sp.run(args+['-c:v','libx264','-preset','fast','-b:v',f'{rate}k',str(dest)],check=True)
assert dest.stat().st_size<100000000
sp.run(['ffmpeg','-v','error','-xerror','-i',str(dest),'-f','null','-'],check=True)
(out/'stats.txt').write_text(str((frames/F,dest.stat().st_size,results)))

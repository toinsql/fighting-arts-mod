"""Compile a school's poses using the shared IK rig and its server score."""
import sys,json,subprocess,io
from pathlib import Path
from PIL import Image
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/'estilos'))
import animar
root=animar.RAIZ/'src/main/resources/assets/fightingarts'
def compile_school(i):
    card=json.loads(Path(__file__).with_name('atlas.json').read_text())[str(i)]
    # Keep the locomotion rig, replace the choreography and use one contact clock for both cameras.
    base=Path(__file__).with_name('viela_poses.py').read_text().split('school = "viela"')[0]
    motion=Path(__file__).with_name('school_motion.py').read_text().split('def signature')[0]
    space=dict(__file__=str(animar.MOTOR),__name__='motor',school='atlas'+str(i),card=card)
    program=animar.fonte('viela').replace('exec((Path(__file__).with_name("viela_poses.py")).read_text(encoding="utf-8"))','exec(choreography)')
    space['choreography']=base+motion.replace('}[school]','}["viela"]')+"""
poses=dict(zip("abcdefghijklmno", [low,high,cross,openarms,parry,bash,south,drawn,freeleft,leftend,weight,lift,roll,ABOVE,PULLED]))
rest,crest,land,run,ready,close=[poses[x] for x in card['stance']]
def grip(q):
    return q.but(junto=card['grip']) if card['grip'] else q
def play(name,length,frames,loop=False):
    both(name,length,[(t,grip(q),*e) for t,q,*e in frames],loop)
for name,seq in notes.items():
    length=int(seq[0]['length'])/20
    frames=[(0,rest)]
    for j,row in enumerate(seq):
        t=int(row['tick'])/20
        pre,hit,end=gesture(row['motion'])
        if row['motion']=='E': pre,hit,end=crest,land,after(land)
        if j==0 and name=='skill7':
            frames.extend([(t*.21,ready,'s'),(t*.45,close,'o'),(t*.72,crest,'s')])
        elif j==0 and t>.32: frames.append((t*.38,ready if 'awake' in name else run,'s'))
        shift=card['lean']
        if '_awake' in name:
            pre=after(pre,-1.1,-8)
            end=after(end,1.12,4)
        if name=='skill7':
            # Hold a distinct silhouette on each beat of the player's interaction window.
            if t>3:
                frames.extend([(t*.79,run,'i'),(t*.88,ready,'s')])
            end=after(end,1.3,9)
        if name=='skill6': pre=close
        if name=='skill5': pre=ready
        frames.extend([(t-min(.12,t*.23),after(pre,-.7,shift),'s'),(t,hit,'i'),(t+.085,after(end,.7,-shift),'o')])
    frames.extend([(t+.2,close,'s'),(length,rest,'s')])
    assert all(x[0]<y[0] for x,y in zip(frames,frames[1:])),name
    play(name,length,frames)
play('idle',3.2,[(0,rest),(1.6,after(rest,.23,1)),(3.2,rest)],True)
play('leap',1,[(0,rest),(.14,run.but(**legs(45,-35,10))),(.41,crest.but(**legs(-32,41,12))),(1,run)])
play('dive',.55,[(0,run),(.15,land,'i'),(.55,close)])
play('dive_land',.5,[(0,land),(.5,rest)])
play('enter_mode_full',4.4,[(0,rest),(.52,ready),(1.27,close),(1.95,run),(2.81,crest),(3,land,'i'),(3.3,after(land)),(4.4,rest)])
"""
    exec(program,space)
    clips={k:v for k,v in space['CLIPS'].items() if k[3:].removeprefix('fp_').startswith(('skill','hit','leap','dive','enter_mode_full','idle'))}
    assert len(clips)>35,len(clips)
    (root/f'animations/atlas{i}.json').write_text(json.dumps(dict(animations=clips),separators=(',',':')))
    canvas=Image.new('RGBA',(128,64))
    for j,path in enumerate(card['icons']):
        art=subprocess.check_output(['convert','-size','64x64','xc:none','-fill','none','-strokewidth','5','-stroke',card['color'],'-draw',"path '"+path+"'","-stroke","white","-strokewidth","1.4","-draw","path '"+path+"'","-resize","32x32","png:-"])
        glyph=Image.open(io.BytesIO(art)).convert("RGBA")
        if j==7:
            tile=glyph
        else:
            # Rank glyphs. Rotate the crest around the cut and set a dedicated movement chevron.
            tile=Image.new("RGBA",(32,32))
            tile.alpha_composite(glyph.resize((24,24),Image.Resampling.LANCZOS),(4,4))
            from PIL import ImageDraw
            pen=ImageDraw.Draw(tile)
            if j==3: pen.line([(5,14),(16,3),(27,14)],fill="white",width=2)
            if j==6: pen.polygon([(4,7),(11,11),(16,3),(21,11),(28,7),(25,15),(7,15)],outline="#fff2bd",width=2)
            if j==1: pen.arc((2,2,30,30),160,340,card["color"],2)
            if j==4: pen.line([(3,8),(3,23),(11,28)],fill=card["color"],width=2)
            if j==5: pen.line([(6,6),(16,3),(26,6)],fill="white",width=2)
            if j==2: pen.polygon([(2,14),(6,9),(6,20)],fill="white")
        canvas.paste(tile,(j%4*32,j//4*32))
    canvas.save(root/f'textures/gui/atlas{i}_seals.png')
if __name__=='__main__':
    for arg in sys.argv[1:]: compile_school(int(arg))

"""Caption the actual captured ticks. Missing renders don't shift later cues."""
import os
from pathlib import Path

events = {}
for line in Path('out/run.log').read_text(errors='replace').splitlines():
    if 'FA-FRAME ' in line:
        tick, style, action, hp, awake, energy, fist, prep, active = line.split('FA-FRAME ')[-1].split()
        events[int(tick),style] = action,float(hp),awake,int(energy),fist,prep,active

def stamp(frame):
    return '0:%02d:%02d.%02d' % (frame//1200,frame//20%60,frame%20*5)

labels = dict(idle='Em guarda',move='Reposicionando',guard='Defesa',dash='Esquiva',parry='Parry',
              block='Bloqueio',basic='Ataque básico',awaken='Despertar',fists='Troca para punhos',
              kicks='Troca para chutes',disarmed='Desarmado',acrobacia='Acrobacia',chave='Chave',
              chuva_punhos='Chuva de punhos',dragoes='Dragões',poca='Poça',tres_mares='Três Mares',
              garca='Garça',presas='Presas',tempestade='Tempestade',
              iai='Saque relâmpago',recuo='Recuo',pisada='Pisada',viagem='Viagem',ziguezague='Zigue-zague',
              boca='Boca do chão',corte_rubro='Corte rubro')
RIGHT = os.environ.get('FA_STYLE','santoryu').upper()
TITLES = dict(SAQUE='SAQUE RUBRO')
ARMS = dict(SANTORYU='TRÊS ESPADAS',SAQUE='KATANA NA BAINHA',ESGRIMA='BENGALA',ENXADA='ENXADA',MATERIA='LÂMINAS',HIGHWOOD='ARCO')

header = """[Script Info]
ScriptType: v4.00+
PlayResX: 1280
PlayResY: 720
ScaledBorderAndShadow: yes
[V4+ Styles]
Format: Name,Fontname,Fontsize,PrimaryColour,SecondaryColour,OutlineColour,BackColour,Bold,Italic,Underline,StrikeOut,ScaleX,ScaleY,Spacing,Angle,BorderStyle,Outline,Shadow,Alignment,MarginL,MarginR,MarginV,Encoding
Style: Main,DejaVu Sans,22,&H00FFFFFF,&H00FFFFFF,&H0019120D,&H0019120D,-1,0,0,0,100,100,0,0,1,0,0,7,0,0,0,1
[Events]
Format: Layer,Start,End,Style,Name,MarginL,MarginR,MarginV,Effect,Text"""
frames = sorted(Path('run/qa/screenshots').glob('duel-*.png'))
if not frames or not events:
    raise RuntimeError('No duel captured')
with open('duel.ass','w',encoding='utf-8') as out:
    print(header,file=out)
    for i,path in enumerate(frames):
        tick = int(path.stem.split('-')[1])-10000
        def draw(layer,text):
            print(f'Dialogue: {layer},{stamp(i)},{stamp(i+1)},Main,,0,0,0,,{text}',file=out)
        for side,style in enumerate(('KUNGFU',RIGHT)):
            record=events.get((tick,style))
            if record is None:
                continue
            action,hp,awake,energy,fist,prep,active=record
            color = '76CBFF' if awake=='true' else ('FFDC5E' if not side else 'FFACD6')
            name = TITLES.get(RIGHT,RIGHT) if side else 'KUNG-FU'
            stance = ('PUNHOS' if fist=='true' else 'CHUTES') if not side else ARMS.get(RIGHT,'')
            if awake=='true':
                stance+='   •   DESPERTO'
            action = action if active=='true' else 'move'
            desc=labels.get(action,action.replace('_',' ').capitalize())
            if prep=='true':
                desc+='   /   preparando'
            x = 844 if side else 24
            def box(dx,dy,w,h,c,alpha='00'):
                draw(0,rf'{{\pos({x+dx},{dy})\p1\1c&H{c}&\alpha&H{alpha}&}}m 0 0 l {w} 0 {w} {h} 0 {h}')
            def label(dx,dy,size,c,title):
                draw(1,rf'{{\pos({x+dx},{dy})\fs{size}\1c&H{c}&}}{title}')
            box(0,20,412,94,'21170F','21')
            box(0,20,4,94,color)
            box(16,55,380,6,'534843')
            box(16,55,max(1,round(380*hp/120)),6,color)
            label(16,27,21,color,name)
            label(30+len(name)*15.4,30,15,'FFFFFF',stance)
            label(16,68,21,'FFFFFF',desc)
            label(16,92,14,'D6D2CE',f'VIDA  {hp:.1f}     ENERGIA  {energy}/200')

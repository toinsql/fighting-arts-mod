"""Compile the same authored motion into world and camera space. Executed inside the pose rig."""
import csv
from collections import defaultdict

notes = defaultdict(list)
with (ROOT / "styles" / (school + "_score.csv")).open(encoding="utf8") as sheet:
    for note in csv.DictReader(sheet):
        notes[note["clip"]].append(note)

# World positions in sixteenths. Camera hands use a narrower lateral travel and
# keep the guard below the crosshair. Both views preserve the blade vector.
def camera(q):
    # Foreshorten blades that point back toward the eye while keeping both hands in frame.
    back = q["sword"][0] if isinstance(q["sword"][0],(tuple,list,np.ndarray)) else q["sword"]
    relief = max(0,back[2]) * {"neve":6,"quilha":7}.get(school,2)
    def hand(v):
        x,y,z = v[-3:]
        return (.82*x + (3 if x>=0 else -3), .58*(y-27)-relief*.38, max(6,8-z*.57)+relief)
    def point(v):
        axis = v[0] if isinstance(v[0],(tuple,list,np.ndarray)) else v
        return axis[0],axis[1],-axis[2]
    return F(hand(q["r"]),point(q["sword"]),hand(q.get("l",HIP)),
             point(q["sheath"]) if "sheath" in q else None, q.get("junto",0))

def both(name,length,keys,loop=False):
    clip(name,length,keys,loop)
    fp(name,length,[(t,camera(q),*ease) for t,q,*ease in keys],loop)
    if not loop:
        TIMING[name] = dict(length=length)

def form(yaw,lean,tilt,r,tip,l=(-10,16,3),second=(-.5,.15,-1)):
    q = GUARD.but(body=((lean,yaw,tilt),(0,0,-lean*.06)), head=((-lean*.75,-yaw*.82,-tilt*.6),(0,0,0)),
                  r=r,sword=tip,l=l,stretch=6)
    if school == "seda":
        q["sheath"] = second
    if school == "farol" and l == (-10,16,3):
        q["l"] = (-8,17,-6)
    if school == "neve":
        q["l"] = (-6,14,-4)
    return q

# Distinct weight transfer, weapon height and offhand for each school.
low = form(-38,15,9,(9,12,-3),(.34,-.42,-1))
high = form(20,-13,-6,(4,27,-7),(-.1,.92,-.4))
cross = form(5,12,-4,(3,18,-12),(-.55,.42,-1),(-3,18,-12),(.55,.42,-1))
openarms = form(0,-9,0,(13,21,-2),(.92,.45,-.36),(-13,21,-2),(-.92,.45,-.36))
parry = form(-31,9,5,(8,18,1),(.54,.67,-.3),(-4,19,-11))
bash = form(-40,17,-4,(9,15,4),(.5,-.1,-1),(-1,19,-16))
south = form(-34,8,8,(-3,14,-5),(-.55,-.15,.8))
drawn = form(-12,16,5,(4,15,-12),(.1,.14,-1))
freeleft = form(-28,12,5,(11,15,3),(.38,-.25,-1),(-2,20,-14),(.16,-.06,-1))
leftend = form(-47,16,8,(10,16,2),(.58,-.1,-1),(3,15,-10),(.92,-.23,-.4))
weight = form(-12,-18,7,(4,26,-4),(.1,.85,.65))
lift = form(35,-7,-6,(4,25,-12),(-.12,.65,-.7))
roll = form(-18,14,14,(10,14,-5),(.78,.12,-.55))
PULL = PULLED if school != "neve" else south
if school == "sonda":
    low = low.but(r=(5,14,0))
    lift = lift.but(r=(2,23,-7))
    THRUST = THRUST.but(r=(2,18,-11),stretch=7)
rest,crest,land = {
    "sonda":(PULLED,THRUST,BELOW),
    "quilha":(weight,ABOVE,BELOW),
    "farol":(parry,bash,parry),
    "seda":(cross,openarms,cross),
    "neve":(south,TO_RIGHT,south),
    "viela":(roll,lift,low)
}[school]

def gesture(c):
    return {
        "P":(PULL,MIDDLE,THRUST),
        "T":(PULL,THRUST,after(THRUST,1.2)),
        "L":(RIGHT,MIDDLE,TO_LEFT),
        "R":(LEFT,MIDDLE,TO_RIGHT),
        "I":(south,drawn,TO_RIGHT),
        "B":(parry,bash,after(bash)),
        "D":(weight if school=="quilha" else ABOVE,BELOW,after(BELOW)),
        "E":(crest,land,after(land)),
        "A":(openarms,freeleft,leftend),
        "U":(low,MIDDLE,lift),
        "H":(THRUST,MIDDLE,PULL),
        "X":(openarms,cross,after(cross))
    }[c]

def signature(name, index, c):
    # Keep the silhouette through the whole release, including FP. Avoid changing
    # hands mid-stroke, especially when a shield or a second katana is visible.
    pre, hit, end = gesture(c)
    if school == "sonda":
        if c in "PT":
            hit = form(33,17,-5,(2,18,-11),(.02,.03,-1))
            end = form(39,23,-8,(1,18,-14),(-.04,.06,-1))
        if c == "H":
            hit = form(12,2,5,(4,19,-5),(-.21,.21,-1))
            end = form(-21,-11,10,(8,22,2),(-.34,.38,-1))
        if name == "skill7":
            pre = form(11,-22,-4,(3,29,-3),(.09,.89,-.55))
            hit = form(18,26,4,(1,14,-9),(-.07,-.67,-1))
            end = form(21,29,6,(1,12,-7),(-.07,-.89,-1))
    elif school == "quilha":
        if c == "D" or c == "E":
            pre = weight
            hit = form(28,28,-6,(4,12,-11),(-.18,-.46,-1))
            end = form(39,31,-8,(2,11,-10),(-.24,-.64,-1))
        if name=="skill6":
            # Three hammering beats trace a fault from right to left.
            hit = hit.but(r=(6-index*3,13-index,-10),sword=(.28-index*.26,-.51,-1))
            pre = pre.but(r=(7-index*3,26+index,-4))
    elif school == "farol":
        if c in "PT":
            pre = form(-21,-4,6,(11,19,1),(-.24,.10,-1),(-4,19,-9))
            hit = form(31,13,-5,(5,20,-14),(-.11,.04,-1),(-7,19,-8))
            end = form(36,16,-8,(4,19,-15),(-.12,-.05,-1),(-8,17,-6))
        if c == "R":
            pre = form(22,-4,-4,(1,23,-9),(-.86,.36,-.46),(-9,18,-5))
            hit = form(21,11,0,(4,19,-13),(.1,.04,-1),(-8,18,-7))
            end = form(-38,12,7,(12,17,-5),(.89,-.19,-.25),(-5,20,-10))
    elif school == "seda":
        if c == "L":
            pre = form(-33,-5,10,(14,22,-1),(.86,.21,-.35),(-6,16,-5),(-.2,-.54,-1))
            hit = form(22,14,-5,(3,20,-14),(-.21,-.1,-1),(-10,14,-1),(-.88,-.11,-.4))
            end = form(48,14,-9,(-5,16,-8),(-.85,-.25,-.29),(-9,15,3),(-.9,.2,-.48))
        if name=="skill7" and c=="X":
            hit = form(0,22,0,(2,19,-15),(-.68,.36,-1),(-2,19,-15),(.68,.36,-1))
            end = form(0,28,0,(-3,15,-11),(-1,-.11,-.46),(3,15,-11),(1,-.11,-.46))
    elif school == "neve":
        if c == "I":
            # The thumb remains at the hip while the right arm draws and returns.
            hit = form(26,12,-9,(2,16,-13),(.17,.08,-1),(-7,14,-3))
            end = form(-31,9,6,(12,19,-6),(.94,.24,-.34),(-7,14,-3))
            if name=="skill7":
                pre = south.but(body=((24,46,9),(0,-1,-1)))
                hit = form(8,22,1,(5,18,-15),(.14,.23,-1))
                end = form(-48,14,12,(14,23,-4),(.88,.42,-.34))
        if c == "H":
            hit = drawn
            end = south
    elif school == "viela":
        if c in "PT":
            hit = form(39,8,-12,(4,19,-14),(-.14,.07,-1),(-11,17,2))
            end = form(24,-8,-3,(8,25,-6),(-.19,.51,-1),(-9,16,-1))
        if c == "E":
            # The free hand lights the powder. Three detonations, three recoils.
            offset = (index-1)*3 if name=="skill7" else 0
            pre = form(-25,19,-8,(8,16,-5),(-.2,-.6,-1),(-6,16,-8))
            hit = form(-36,12,8,(11,21,1),(.71,.34,-.3),(-5+offset,20,-14))
            end = form(-24,-15,11,(12,24,3),(.61,.76,-.21),(-8,23,-6))
    return pre, hit, end

# Individual footwork, guards and recoveries. All contacts still come from the server score.
def choreograph(name,index,pre,hit,end):
    if name.startswith("hit"):
        if school=="sonda" and name=="hit2": return THRUST, PULLED, low
        if school=="quilha" and name=="hit3": return ABOVE, land, low
        if school=="viela" and name=="hit3": return RIGHT, drawn, roll
        return pre,hit,end
    n=int(name[5])
    wake=name.endswith("awake")
    if school=="sonda":
        if n==2 and index==0: pre,hit,end=THRUST,PULLED,RIGHT
        if n==5 and index==1: pre,hit,end=THRUST,low,after(low,1)
        if n==6: pre,hit,end=(RIGHT,MIDDLE,TO_LEFT) if index==0 else (TO_LEFT,lift,RIGHT)
        if n==7: pre,hit,end=ABOVE,BELOW,after(BELOW,2)
    elif school=="quilha":
        if n==2: pre,hit,end=BELOW,lift,weight
        if n==3: pre=TO_LEFT if index else RIGHT
        if n==5: pre,hit,end=weight,low,after(low,2)
        if n==7: pre=ABOVE.but(r=(2,29,-2))
    elif school=="farol":
        if n==1 and not index: pre,hit,end=parry,bash,parry
        if n==3: pre=bash
        if n==5: pre,hit,end=(parry,bash,openarms) if not index else (openarms,drawn,parry)
        if n==6: pre,hit,end=low,bash,after(bash,.45)
        if n==7: pre=cross
    elif school=="seda":
        if n==2: pre=leftend if not index else openarms
        if n==3 and not index: pre,hit,end=openarms,cross,after(cross,1)
        if n==5: pre=(cross,TO_LEFT,freeleft,openarms)[index]
        if n==6: pre=freeleft if index==0 else leftend
        if n==7 and index==0: pre=openarms
    elif school=="neve":
        if n==1: pre=south
        if n==2: pre=low
        if n==3: pre=parry
        if n==5: pre,end=after(south,1.6),TO_RIGHT
        if n==6: pre,hit,end=TO_RIGHT,south,after(south,1)
    else:
        if n==1 and not index: pre,end=roll,low
        if n==2 and not index: pre=RIGHT
        if n==3: pre=low
        if n==5 and not index: pre,hit,end=low,lift,high
        if n==6: pre=(parry,roll,high)[index]
    if wake and index==0: pre=after(pre,1.4,-7)
    return pre,hit,end

for name,seq in notes.items():
    keys = [(0,GUARD)]
    duration = int(seq[0]["length"])/20
    for index,row in enumerate(seq):
        tick = int(row["tick"])
        pre,contact,follow = signature(name,index,row["motion"])
        pre,contact,follow=choreograph(name,index,pre,contact,follow)
        wake = "_awake" in name
        # Use a deeper windup for a committed release, shorten it on follow-ups.
        if index==0 and name=="skill7":
            opening={
              "sonda":[(.22,BELOW),(.61,PULLED),(1.13,THRUST),(1.61,lift)],
              "quilha":[(.31,weight),(.81,BELOW),(1.52,low),(2.19,ABOVE)],
              "farol":[(.24,parry),(.64,bash),(1.28,high),(1.91,cross)],
              "seda":[(.21,freeleft),(.67,cross),(1.02,openarms)],
              "neve":[(.4,south),(.88,drawn),(1.4,TO_LEFT),(1.92,TO_RIGHT),(2.42,south)],
              "viela":[(.22,low),(.52,roll),(.89,high)]
            }
            keys.extend((t,pose,"s") for t,pose in opening[school])
        elif index==0 and tick>=13:
            keys.append((tick*.022,rest,"s"))
        if wake or name in ("skill5","skill6","skill7"):
            pre = after(pre,-1.2,6)
        keys.extend([((tick-min(3 if school=="quilha" else 2, tick*.55))/20,pre,"s"),
                     (tick/20,contact,"i"),((tick+1.7)/20,follow,"o")])
    keys.extend([((tick+4)/20,after(follow,.48),"s"),(duration,GUARD,"s")])
    assert all(x[0]<y[0] for x,y in zip(keys,keys[1:]))
    both(name,duration,keys)

if school=="sonda":
    vault=BELOW.but(**legs(64,-38,10))
    air=THRUST.but(**legs(35,-47,12))
    flight=[(0,low),(.1,vault,"i"),(.37,air,"o"),(.72,ABOVE),(1.4,vault)]
    follow=[(0,air),(.09,ABOVE),(.19,vault,"i"),(.6,vault)]
    ritual=[(.54,BELOW),(1.1,THRUST),(1.68,PULLED),(2.3,ABOVE),(2.86,high)]
elif school=="quilha":
    plough=low.but(**legs(-39,45,8),r=(6,12,-10),sword=(.15,-.67,-1))
    flight=[(0,weight),(.12,plough),(.45,after(plough,1.4)),(.8,plough)]
    follow=[(0,plough),(.1,BELOW),(.15,lift,"i"),(.6,weight)]
    ritual=[(.38,low),(1.35,BELOW),(1.86,weight),(2.64,ABOVE),(2.86,weight)]
elif school=="farol":
    ram=bash.but(**legs(38,-32,7))
    flight=[(0,parry),(.09,ram),(.42,ram.but(**legs(-35,32))),(.76,ram),(1,parry)]
    follow=[(0,ram),(.08,parry),(.15,THRUST,"i"),(.6,parry)]
    ritual=[(.4,parry),(.95,bash),(1.54,high),(2,openarms),(2.75,bash)]
elif school=="seda":
    stride=openarms.but(**legs(29,-41,13,21))
    flight=[(0,cross),(.15,stride),(.38,freeleft.but(**legs(-36,28,12,-20))),(.61,stride),(.75,cross)]
    follow=[(0,stride),(.09,openarms),(.15,cross,"i"),(.6,cross)]
    ritual=[(.33,cross),(.86,freeleft),(1.27,leftend),(1.92,openarms),(2.75,after(openarms,-1))]
elif school=="neve":
    glide=south.but(**legs(-41,27,5))
    flight=[(0,south),(.1,glide),(.27,south),(.86,after(south,.35)),(1,south)]
    follow=[(0,south),(.12,drawn),(.15,TO_RIGHT,"i"),(.6,south)]
    ritual=[(.72,south),(1.45,after(south,1)),(2.29,drawn),(2.44,TO_RIGHT),(2.85,south)]
else:
    kick=roll.but(**legs(53,-63,13))
    flight=[(0,low),(.11,kick),(.31,high),(.61,openarms.but(**legs(-33,46))),(1.3,roll)]
    follow=[(0,high),(.08,kick),(.15,drawn,"i"),(.5,roll)]
    ritual=[(.26,roll),(.57,lift),(1.11,low),(1.6,TO_RIGHT),(2.37,high),(2.78,roll)]
both("leap",flight[-1][0],flight)
both("dive",follow[-1][0],follow)
both("dive_land",.5,[(0,land),(.11,after(land,1.4)),(.5,GUARD)])
both("enter_mode_common2",1.5,[(0,GUARD),(.35,rest),(.58,crest,"i"),(.8,after(crest)),(1.5,GUARD)])
both("enter_mode_full",4.4,[(0,GUARD),*ritual,(3,land,"i"),(3.15,after(land,1.3)),(3.62,crest),(4.4,GUARD)])
TIMING["enter_mode_full"]["impact"] = 3.
FI = camera(GUARD)
fp("idle",3.2,[(0,FI),(1.6,camera(breathe(GUARD))),(3.2,FI)],True)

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

for name,seq in notes.items():
    keys = [(0,GUARD)]
    duration = int(seq[0]["length"])/20
    for index,row in enumerate(seq):
        tick = int(row["tick"])
        pre,contact,follow = gesture(row["motion"])
        wake = "_awake" in name
        # Use a deeper windup for a committed release, shorten it on follow-ups.
        if index == 0 and tick >= 13:
            keys.append((tick*.022,rest,"s"))
        if index == 0 and name == "skill7":
            keys.append(((tick-6)/20,crest,"o"))
        if wake or name in ("skill5","skill6","skill7"):
            pre = after(pre,-1.2,6)
        keys.extend([((tick-min(3 if school=="quilha" else 2, tick*.55))/20,pre,"s"),
                     (tick/20,contact,"i"),((tick+1.7)/20,follow,"o")])
    keys.extend([((tick+4)/20,after(follow,.48),"s"),(duration,GUARD,"s")])
    assert all(x[0]<y[0] for x,y in zip(keys,keys[1:]))
    both(name,duration,keys)

air = crest.but(**legs(47,-37,9,10))
drop = land.but(**legs(-25,28,7,-15))
both("leap",1.4,[(0,LOW),(.12,rest,"i"),(.32,air,"o"),(.82,after(air,-.8)),(1.4,drop)])
both("dive",.6,[(0,air),(.14,drop,"i"),(.6,drop)])
both("dive_land",.7,[(0,land),(.1,after(land,1.6)),(.7,GUARD)])
both("enter_mode_common2",1.5,[(0,GUARD),(.35,rest),(.58,crest,"i"),(.8,after(crest)),(1.5,GUARD)])
both("enter_mode_full",4.4,[(0,GUARD),(.65,rest),(1.5,after(rest,-1)),(2.1,crest),(2.65,rest),
                              (3,land,"i"),(3.15,after(land,1.3)),(3.62,crest),(4.4,GUARD)])
TIMING["enter_mode_full"]["impact"] = 3.
FI = camera(GUARD)
fp("idle",3.2,[(0,FI),(1.6,camera(breathe(GUARD))),(3.2,FI)],True)


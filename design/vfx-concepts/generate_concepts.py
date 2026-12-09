# KIMETSU pre-skill VFX texture generator. Pixel art, 5-colour palette per element, no AA.
import math, random, os, json, sys
from PIL import Image, ImageDraw, ImageFont

OUT = sys.argv[1]
H = lambda s: tuple(int(s[i:i+2],16) for i in (1,3,5))

E = {  # id: (group, title_th, palette W L M D O)
 'thunder':  ('breath','ปราณสายฟ้า',      ['#FFFFF4','#FFF59A','#FFD91A','#6EC8FF','#18203A']),
 'wind':     ('breath','ปราณวายุ',        ['#FFFFFF','#E2FFF2','#8CF0C4','#2FB884','#06140E']),
 'stone':    ('breath','ปราณศิลา',        ['#F4EFE6','#D6CBB8','#A89478','#6E5A44','#241A12']),
 'mist':     ('breath','ปราณหมอก',        ['#FFFFFF','#E0FBFF','#9CEAF0','#3CB8C8','#0C2E36']),
 'serpent':  ('breath','ปราณอสรพิษ',      ['#FFFFFF','#E6E0F4','#A898D0','#6A5A9A','#1A142E']),
 'sound':    ('breath','ปราณเสียง',       ['#FFFFFF','#FFE6A0','#FFB43C','#2EC8C0','#2A1A08']),
 'insect':   ('breath','ปราณแมลง',        ['#FFFFFF','#E8F0FF','#A8B8FF','#6858E0','#140E3C']),
 'flower':   ('breath','ปราณบุปผา',       ['#FFFFFF','#FFE6F0','#F7A8C8','#C8608E','#33102A']),
 'love':     ('breath','ปราณรัก',         ['#FFFFFF','#FFD6F0','#FF7AD0','#D02E9A','#3A0A2A']),
 'beast':    ('breath','ปราณสัตว์',       ['#FFFFFF','#DDF2FF','#9CCFF0','#5A8AB8','#0A0E14']),
 'sun':      ('breath','ปราณสุริยัน',      ['#FFFFFF','#FFF0A0','#FFB43C','#E0300E','#3A0800']),
 'moon':     ('breath','ปราณจันทรา',       ['#FFFFFF','#F0D9FF','#C08CFF','#7A3ACC','#1E0A36']),
 'compass':  ('bda','Destructive Death',  ['#FFFFFF','#CFE8FF','#4FA8FF','#E0304A','#0A1430']),
 'cryo':     ('bda','Cryokinesis',        ['#FFFFFF','#EAF8FF','#A8DCF4','#5AA0D0','#102838']),
 'sickle':   ('bda','Blood Sickles',      ['#FFEEEE','#F07A6A','#C81414','#6E0606','#1A0202']),
 'obi':      ('bda','Obi Manipulation',   ['#FFF4F8','#E6A6C6','#B8689A','#6A2A5A','#1E0A1E']),
 'emotion':  ('bda','Emotion Manifestation',['#FFF6E0','#F4D27A','#C08A3A','#6E4A1E','#1E1208']),
 'spatial':  ('bda','Spatial Manipulation',['#FFFDF4','#F2E6C8','#C89A5A','#7A4A22','#1C0E06']),
 'bloodfire':('bda','Exploding Blood',    ['#FFF0F6','#FFB4D8','#FF4FA0','#C8102E','#2E0410']),
 'vector':   ('bda','Projectile / Vector',['#FFFFFF','#FFD0DA','#FF3C64','#A8123A','#24020E']),
 'dream':    ('bda','Dream Manipulation', ['#FFFFFF','#FFE0F8','#F09CE0','#A040A8','#2A0A2E']),
}
KEYS='WLMDOA'
ACC={'love':'#9BE07A','obi':'#E8C050','sound':'#FF6BC8','dream':'#5CF0E0'}

class S:
    def __init__(s,w,h): s.w,s.h=w,h; s.p=[['.']*w for _ in range(h)]
    def put(s,x,y,c):
        x,y=int(round(x)),int(round(y))
        if 0<=x<s.w and 0<=y<s.h: s.p[y][x]=c
    def get(s,x,y): return s.p[y][x] if 0<=x<s.w and 0<=y<s.h else '.'
    def outline(s,wrapx=False):
        add=[]
        for y in range(s.h):
            for x in range(s.w):
                if s.p[y][x]!='.': continue
                for a,b in ((1,0),(-1,0),(0,1),(0,-1)):
                    xx=(x+a)%s.w if wrapx else x+a
                    c=s.get(xx,y+b)
                    if c not in '.O': add.append((x,y)); break
        for x,y in add: s.p[y][x]='O'
    def disc(s,cx,cy,r,c='W',shade='L'):
        for y in range(s.h):
            for x in range(s.w):
                dx,dy=x+.5-cx,y+.5-cy
                if dx*dx+dy*dy<=r*r: s.p[y][x]= shade if (shade and dx+dy*1.4>r*.75) else c
    def line(s,x0,y0,x1,y1,c,th=1):
        n=int(max(abs(x1-x0),abs(y1-y0))*2)+1
        for i in range(n+1):
            t=i/n; x=x0+(x1-x0)*t; y=y0+(y1-y0)*t
            for a in range(th):
                for b in range(th): s.put(x+a-th//2,y+b-th//2,c)
    def poly(s,pts,c):
        for y in range(s.h):
            for x in range(s.w):
                px,py=x+.5,y+.5; inside=False; j=len(pts)-1
                for i in range(len(pts)):
                    xi,yi=pts[i]; xj,yj=pts[j]
                    if (yi>py)!=(yj>py) and px<(xj-xi)*(py-yi)/(yj-yi+1e-9)+xi: inside=not inside
                    j=i
                if inside: s.p[y][x]=c
    def img(s,pal,glow=False):
        pal=list(pal)+[ACC.get(CUR[0],pal[2])]
        im=Image.new('RGBA',(s.w,s.h),(0,0,0,0)); px=im.load()
        for y in range(s.h):
            for x in range(s.w):
                c=s.p[y][x]
                if c!='.': px[x,y]=H(pal[KEYS.index(c)])+(255,)
        return im

def rot(x,y,a,cx=8,cy=8):
    dx,dy=x-cx,y-cy; return cx+dx*math.cos(a)-dy*math.sin(a), cy+dx*math.sin(a)+dy*math.cos(a)

# ---------- shared pieces ----------
def band_base(kind):
    """32x8 core strip: O rim, D/M edge, L, W core. kind tweaks the core pattern."""
    s=S(32,8)
    rows='ODLWWLMO'
    for y in range(8):
        for x in range(32): s.p[y][x]=rows[y]
    return s

def band_glow():
    s=S(32,8)
    for y in range(8):
        for x in range(32):
            if y in (0,7): s.p[y][x]='D' if x%4==0 else '.'
            elif y in (1,6): s.p[y][x]='M'
            else: s.p[y][x]='L'
    return s

def shard(f,style):
    s=S(16,16); a=f*0.6+0.3; L=6-f*1.0; w=2 if f<2 else 1
    if style=='round':
        for i in range(3-f//2): s.disc(5+i*3,8+(i%2)*2,2.2-f*0.4,'W','L')
    else:
        x0,y0=8-math.cos(a)*L,8-math.sin(a)*L; x1,y1=8+math.cos(a)*L,8+math.sin(a)*L
        s.line(x0,y0,x1,y1,'M',w+1); s.line(x0,y0,(x0+x1)/2,(y0+y1)/2,'L',w); s.put(x1,y1,'W'); s.put(x0,y0,'W')
    s.outline(); return s

def spark(acc=False):
    s=S(8,8)
    for x,y in [(3,1),(4,1),(3,2),(4,2),(1,3),(2,3),(3,3),(4,3),(5,3),(6,3),(1,4),(2,4),(3,4),(4,4),(5,4),(6,4),(3,5),(4,5)]:
        s.put(x,y,'W' if 2<x<5 and 2<y<5 else ('A' if acc else 'L'))
    s.put(3,6,'M'); s.put(4,6,'M'); return s

# ---------- signature motifs (4 frames, 16x16) ----------
def m_thunder(f):
    s=S(16,16); pts=[(8,0),(6,4),(9,6),(5,10),(8,11),(6,15)]
    n=[3,6,6,4][f]
    for i in range(min(n,len(pts))-1):
        s.line(pts[i][0]+1,pts[i][1],pts[i+1][0]+1,pts[i+1][1],'L'); s.line(*pts[i],*pts[i+1],'W')
    if f>=1: s.line(9,6,13,8,'L',1); s.line(13,8,12,11,'L')
    if f>=2: s.line(5,10,2,12,'L'); s.line(6,4,3,3,'M')
    if f==3:
        s.p=[[c if (x+y)%3 else '.' for x,c in enumerate(r)] for y,r in enumerate(s.p)]
    s.outline(); return s

def m_wind(f):
    s=S(16,16); a0=f*math.pi/2
    for i in range(40):
        t=i/39; a=a0+t*2.6; r=6-t*1.5
        x,y=8+math.cos(a)*r,8+math.sin(a)*r
        s.put(x,y,'W' if t>.5 else 'L'); s.put(8+math.cos(a)*(r-1),8+math.sin(a)*(r-1),'M' if t<.7 else 'L')
    if f%2: s.line(2,13,6,13,'L'); s.line(10,3,14,3,'L')
    s.outline(); return s

def m_stone(f):
    s=S(16,16)
    if f==0: s.poly([(3,4),(12,3),(14,11),(4,13)],'M'); s.poly([(4,4),(11,4),(10,7),(5,7)],'L')
    elif f==1:
        s.poly([(3,4),(12,3),(14,11),(4,13)],'M'); s.poly([(4,4),(11,4),(10,7),(5,7)],'L')
        s.line(8,3,7,8,'D'); s.line(7,8,10,13,'D'); s.line(7,8,3,9,'D')
    elif f==2:
        s.poly([(1,3),(7,2),(7,8),(2,10)],'M'); s.poly([(9,4),(15,5),(14,12),(9,11)],'D'); s.poly([(4,11),(8,11),(7,15),(3,14)],'M')
        s.put(3,4,'L');s.put(4,4,'L');s.put(10,5,'L')
    else:
        for x,y in [(2,3),(12,2),(13,10),(3,12),(8,7),(7,14)]:
            s.put(x,y,'M');s.put(x+1,y,'L');s.put(x,y+1,'D');s.put(x+1,y+1,'M')
    s.outline(); return s

def m_mist(f):  # crisp stair-step cloud blocks, NOT soft fog
    s=S(16,16); off=f
    blocks=[(3,7,4,3),(6,5,5,4),(10,7,4,3)]
    for i,(x,y,w,h) in enumerate(blocks):
        if f==3 and i==1: continue
        for yy in range(h):
            for xx in range(w):
                s.put(x+xx+off-1,y+yy,'W' if yy<h-1 else 'L')
    if f>=2:
        for x in range(2,15,3): s.put(x,13,'L')
    s.outline(); return s

def m_serpent(f):
    s=S(16,16); ph=f*math.pi/2
    for i in range(30):
        t=i/29; x=1.5+t*12; y=8+math.sin(t*math.pi*2+ph)*3.5
        s.put(x,y,'M'); s.put(x,y-1,'L' if i%3 else 'W')
    hx=13.5; hy=8+math.sin(math.pi*2+ph)*3.5
    s.disc(hx,hy,1.8,'W','L'); s.put(hx+1,hy-1,'O'); s.put(hx+2,hy,'D')
    s.outline(); return s

def m_sound(f):
    s=S(16,16)
    if f==0: s.disc(8,8,2,'W',None)
    if f==1:
        for k in range(8):
            a=k*math.pi/4; s.line(8,8,8+math.cos(a)*(6 if k%2==0 else 4),8+math.sin(a)*(6 if k%2==0 else 4),'W' if k%2 else 'L',2)
        s.disc(8,8,2.2,'W',None)
    if f==2:
        for k in range(16):
            a=k*math.pi/8; s.put(8+math.cos(a)*5.5,8+math.sin(a)*5.5,'M' if k%2 else 'W')
            s.put(8+math.cos(a)*4.5,8+math.sin(a)*4.5,'L')
    if f==3:
        for k in range(6):
            a=k*math.pi/3+.3; x,y=8+math.cos(a)*6,8+math.sin(a)*6; s.put(x,y,'W'); s.put(x+1,y,'M')
    s.outline(); return s

def m_insect(f):
    s=S(16,16); op=[1.0,.6,.25,.6][f]
    for side in (-1,1):
        w=int(5*op)+1
        s.poly([(8,7),(8+side*w,2),(8+side*(w+1),7)],'M'); s.poly([(8,8),(8+side*w,13),(8+side*(w*.7),9)],'D')
        s.put(8+side*max(1,w-1),4,'W')
    for y in range(5,12): s.put(8,y,'O')
    s.put(7,4,'L'); s.put(9,4,'L'); s.put(6,3,'O'); s.put(10,3,'O')
    s.outline(); return s

def petal(s,cx,cy,a,ln=5,c='L'):
    for i in range(ln):
        r=i; w=[0,1,1,1,0][min(i,4)]
        x,y=cx+math.cos(a)*r,cy+math.sin(a)*r
        s.put(x,y,c if i<ln-1 else 'W')
        if w: s.put(x+math.cos(a+1.57),y+math.sin(a+1.57),'M'); s.put(x-math.cos(a+1.57),y-math.sin(a+1.57),'L')

def m_flower(f):
    s=S(16,16); a0=f*0.32; ln=[3,5,6,4][f]
    for k in range(5): petal(s,8,8,a0+k*2*math.pi/5,ln)
    s.put(8,8,'D' if f<3 else 'M')
    s.outline(); return s

HEART=['.WW.WW.','WWLWWLW','WLLLLLW','.LLMML.','..LMM..','...M...']
def m_love(f):
    s=S(16,16)
    sc=[1,2,2,1][f]
    if f<3:
        for y,r in enumerate(HEART):
            for x,c in enumerate(r):
                if c=='.': continue
                for a in range(sc):
                    for b in range(sc):
                        ox=8-len(r)*sc/2; oy=8-len(HEART)*sc/2
                        if f==2 and x>=3: ox+=2
                        if f==2 and x<3: ox-=1
                        s.put(ox+x*sc+a,oy+y*sc+b,c)
    else:
        for x,y in [(3,4),(11,3),(5,11),(12,11),(8,7)]:
            s.put(x,y,'L'); s.put(x+1,y,'W'); s.put(x,y+1,'M')
    s.outline(); return s

def m_beast(f):
    s=S(16,16)
    for k in range(min(f+1,3)):
        x0=3+k*4
        s.line(x0,2,x0+4,14,'W',1); s.line(x0+1,2,x0+5,14,'L',1)
        if f==3: s.line(x0+1,6,x0+3,10,'D')
    s.outline(); return s

def m_sun(f):
    s=S(16,16); a0=f*math.pi/12
    for k in range(12):
        a=a0+k*math.pi/6; L=7 if k%2==0 else 5.5
        s.line(8+math.cos(a)*3.5,8+math.sin(a)*3.5,8+math.cos(a)*L,8+math.sin(a)*L,'M' if k%2 else 'L')
    s.disc(8,8,3.6,'W','L')
    s.outline(); return s

def crescent(s,cx,cy,r,a,c='W',c2='L'):
    ox,oy=math.cos(a)*r*.55,math.sin(a)*r*.55
    for y in range(s.h):
        for x in range(s.w):
            dx,dy=x+.5-cx,y+.5-cy
            if dx*dx+dy*dy<=r*r and (dx-ox)**2+(dy-oy)**2>(r*.85)**2:
                s.p[y][x]=c if (dx*-ox+dy*-oy)>0 else c2

def m_moon(f):
    s=S(16,16); a=f*math.pi/2
    crescent(s,8,8,6,a)
    for i,(x,y,r) in enumerate([(2.5,3,2.2),(13.5,13,2),(13,3,1.6)]):
        if (i+f)%2==0: crescent(s,x,y,r+.3,a+i,'L','M')
    s.outline(); return s

# BDA
def m_compass(f):
    s=S(16,16); R=[3,5,7,7][f]
    for k in range(8):
        a=k*math.pi/4; L=R if k%2==0 else R*.6
        s.line(8,8,8+math.cos(a)*L,8+math.sin(a)*L,'W' if k%2==0 else 'L', 1)
        if k%2==0 and f>=1: s.put(8+math.cos(a)*L,8+math.sin(a)*L,'D')
        if k%2==0 and f>=1:
            ex,ey=8+math.cos(a)*L*.7,8+math.sin(a)*L*.7
            s.put(ex+math.cos(a+1.57),ey+math.sin(a+1.57),'M'); s.put(ex-math.cos(a+1.57),ey-math.sin(a+1.57),'M')
    s.put(8,8,'W')
    if f==3:
        for k in range(16): s.put(8+math.cos(k*math.pi/8)*7,8+math.sin(k*math.pi/8)*7,'M' if k%4 else 'D')
    s.outline(); return s

def m_cryo(f):
    s=S(16,16); n=[2,4,5,5][f]
    for k in range(6):
        a=-math.pi/2+(k-2.5)*0.42; ln=n+(1 if k in(2,3) else 0)
        petal(s,8,13,a,ln,'L')
    if f>=2: s.line(4,13,12,13,'D')
    if f==3:
        for x,y in [(2,2),(13,4),(4,6)]: s.put(x,y,'W'); s.put(x+1,y,'L')
    s.outline(); return s

def m_sickle(f):
    s=S(16,16); a0=f*math.pi/2
    for i in range(36):
        t=i/35; a=a0+t*3.6; r=6-t*2
        x,y=8+math.cos(a)*r,8+math.sin(a)*r
        s.put(x,y,'W' if t>.6 else 'L'); s.put(8+math.cos(a)*(r-1),8+math.sin(a)*(r-1),'M')
    hx,hy=8+math.cos(a0+3.6)*4,8+math.sin(a0+3.6)*4
    s.line(8,8,hx,hy,'D'); s.put(8,8,'D')
    s.outline(); return s

def m_obi(f):
    s=S(16,16); ph=f*math.pi/2
    for i in range(14):
        x=1+i; y=7+math.sin(i*.55+ph)*3
        for d in range(-2,3):
            c='A' if abs(d)==2 else ('L' if d==-1 else 'M')
            if d==0 and i%5==2: c='D'
            if d==1 and i%3==0: c='D'
            s.put(x,y+d,c)
    s.outline(); return s

FACES=[['O...O','.O.O.','.....','OOOOO','O...O'],  # anger
       ['.....','O...O','.....','O...O','.OOO.'],  # joy
       ['.O.O.','O...O','.....','.OOO.','O...O'],  # sorrow
       ['OO.OO','.....','..O..','.OOO.','O.O.O']]  # pleasure/scream
def m_emotion(f):
    s=S(16,16); s.disc(8,8,6.5,'L','M')
    for y,r in enumerate(FACES[f]):
        for x,c in enumerate(r):
            if c=='O':
                s.put(3+x*2,3+y*2,'O'); s.put(4+x*2,3+y*2,'O')
    s.put(7,1,'W'); s.put(8,1,'W')
    s.outline(); return s

def m_spatial(f):
    s=S(16,16); gap=[0,2,4,6][f]
    for side in (-1,1):
        x0=8+side*gap//2
        for y in range(2,14):
            for xx in range(6):
                x=x0+(xx if side>0 else -xx-1)
                if 0<=x<16: s.p[y][x]='O' if (y in (2,13) or xx in(0,5) or y==8 or xx==3) else 'W'
    if gap: 
        for y in range(3,13): 
            for x in range(8-gap//2,8+gap//2): s.p[y][x]='D'
    return s

def m_bloodfire(f):
    s=S(16,16)
    if f==0:
        s.poly([(8,3),(11,9),(8,12),(5,9)],'M'); s.put(7,7,'W'); s.put(7,8,'L')
    elif f==1:
        s.poly([(8,1),(12,9),(8,14),(4,9)],'M'); s.poly([(8,5),(10,10),(8,12),(6,10)],'W')
    elif f==2:
        for k,(x,y) in enumerate([(3,4),(8,1),(13,4),(13,11),(8,15),(3,11)]):
            s.line(8,8,x,y,'L' if k%2 else 'M',2)
        s.disc(8,8,2.5,'W',None)
    else:
        for x,y in [(3,3),(12,2),(13,12),(4,12),(8,6)]: s.put(x,y,'W'); s.put(x,y+1,'M')
    s.outline(); return s

def m_vector(f):
    s=S(16,16); a=[0,-math.pi/4,-math.pi/2,math.pi][f]
    pts=[(2,7),(9,7),(9,4),(14,8),(9,12),(9,9),(2,9)]
    s.poly([rot(x,y,a) for x,y in pts],'M')
    s.poly([rot(x,y,a) for x,y in [(3,7.5),(10,7.5),(10,5.5),(13,8)]],'W')
    s.outline(); return s

def m_dream(f):
    s=S(16,16); op=[0,1,2,1][f]
    for x in range(2,14):
        dy=int(round(math.sin((x-2)/11*math.pi)*(1+op*1.5)))
        s.put(x,8-dy,'O'); s.put(x,8+dy,'O')
        for y in range(8-dy+1,8+dy): s.put(x,y,'W')
    if op: 
        s.disc(8,8,1.5+op*.6,'A',None); s.put(8,8,'O'); s.put(7,7,'W')
    for x in range(2,14,3): s.put(x,8-(1+op*2)-1,'D')
    return s

MOTIF={'thunder':(m_thunder,'bolt'),'wind':(m_wind,'blade'),'stone':(m_stone,'rock'),'mist':(m_mist,'cloud'),
 'serpent':(m_serpent,'coil'),'sound':(m_sound,'blast'),'insect':(m_insect,'butterfly'),'flower':(m_flower,'blossom'),
 'love':(m_love,'heart'),'beast':(m_beast,'claw'),'sun':(m_sun,'disc'),'moon':(m_moon,'crescent'),
 'compass':(m_compass,'needle'),'cryo':(m_cryo,'lotus'),'sickle':(m_sickle,'sickle'),'obi':(m_obi,'sash'),
 'emotion':(m_emotion,'mask'),'spatial':(m_spatial,'door'),'bloodfire':(m_bloodfire,'burst'),'vector':(m_vector,'arrow'),
 'dream':(m_dream,'eye')}

# ---------- band variants ----------
def band(eid):
    s=band_base(eid)
    if eid=='obi':
        rows='OALWLMAO'
        for y in range(8):
            for x in range(32): s.p[y][x]=rows[y]
        for x in range(32):
            if x%7==3: s.put(x,2,'D'); s.put(x,4,'D')
            if x%7==4: s.put(x,3,'D'); s.put(x,5,'D')
            if x%9==0: s.put(x,3,'M'); s.put(x,4,'M')
        return s
    for x in range(32):
        if eid=='thunder':
            y=3+[0,1,1,0,-1,-1][x%6]
            s.put(x,y,'D') if x%6 in(1,4) else None
        elif eid=='wind' and x%8 in(0,1): s.put(x+ (1 if x%8 else 0),3-(x%8),'M'); s.put(x,4,'L')
        elif eid=='stone' and x%11==0:
            for y in range(1,7): s.put(x,y,'D')
        elif eid=='mist' and x%8 in(6,7): s.put(x,3,'L'); s.put(x,4,'L'); s.put(x,2,'M'); s.put(x,5,'M')
        elif eid=='serpent' and (x//2)%2==0: s.put(x,2,'M'); s.put(x+1,5,'M')
        elif eid=='sound' and x%8==0:
            for y in range(1,7): s.put(x,y,'M')
        elif eid=='insect' and x%6==3: s.put(x,3,'M'); s.put(x,4,'D')
        elif eid=='flower' and x%8 in(2,3,4): s.put(x,3 if x%8!=3 else 2,'M'); s.put(x,4,'L')
        elif eid=='love' and x%8<4: s.put(x,3+(x%4)//2,'M')
        elif eid=='beast': 
            if x%4==0: s.put(x,3,'D'); s.put(x+1,4,'D')
        elif eid=='sun' and x%5==0: s.put(x,3,'L'); s.put(x,1,'L')
        elif eid=='moon' and x%10 in(3,4,5): s.put(x,3 if x%10==4 else 4,'M')
        elif eid=='compass' and x%4==0: s.put(x,3,'M'); s.put(x,4,'M')
        elif eid=='cryo' and x%5 in(0,1): s.put(x,2+(x%5),'W'); s.put(x+2,5,'M')
        elif eid=='sickle':
            if x%5==0: s.put(x,2,'D'); s.put(x,5,'D')
            if x%5 in(1,2): s.put(x,2 if x%5==1 else 3,'D')
            if x%5==3: s.put(x,4,'D')
        elif eid=='emotion' and x%9 in(0,4): s.put(x,3,'M')
        elif eid=='spatial':
            if x%8==0:
                for y in range(1,7): s.put(x,y,'D')
            s.put(x,4,'M') if x%2==0 else None
        elif eid=='bloodfire' and x%6==1: s.put(x,4,'M'); s.put(x,5,'D'); s.put(x+1,3,'L')
        elif eid=='vector' and x%8 in(2,3,4): s.put(x,3+(x%8-3)*0,'M'); s.put(x-1,2,'M') if x%8==3 else None; s.put(x-1,5,'M') if x%8==3 else None
        elif eid=='dream' and x%8==4: s.put(x,3,'D'); s.put(x,4,'D'); s.put(x-1,3,'M'); s.put(x+1,4,'M')
    return s

def spikes(eid):
    s=S(32,16)
    def col(x,top,c='M'):
        for y in range(top,16): s.put(x,y,'L' if y>13 else c)
    for x in range(32):
        p=x
        if eid=='thunder': top=[12,8,4,9,6,2,10,7][p%8]
        elif eid=='wind': top=15-((p%8)*1.6)
        elif eid=='stone': top=[6,6,6,10,10,3,3,3,8,8,8,12][p%12] if p<32 else 8
        elif eid=='mist': top=[9,8,8,9,11,12,12,11][p%8]
        elif eid=='serpent': top=9+math.sin(p/32*math.pi*4)*4
        elif eid=='sound': top=[14,4,14,8,14,2,14,10][p%8]
        elif eid=='insect': top=1 if p%8==3 else (13 if p%8 in(2,4) else 15)
        elif eid=='flower': top=7+abs((p%8)-3.5)*1.4
        elif eid=='love': top=6+abs(math.sin(p/32*math.pi*6))*7
        elif eid=='beast': top=15-(p%6)*2.2
        elif eid=='sun': top=[10,6,2,5,9,12,7,4][p%8]
        elif eid=='moon': top=15 if p%11 in(0,1,2,3,4) else 9
        elif eid=='compass': top=12-(4 if p%16 in(7,8) else 0)-(6 if p%16==8 else 0)
        elif eid=='cryo': top=[13,10,3,10,13,14,8,14][p%8]
        elif eid=='sickle': top=15-((p%10)**1.3)*.9
        elif eid=='obi': top=11 if p%4 else 6
        elif eid=='emotion': top=[12,9,7,10,13,8,5,11][p%8]
        elif eid=='spatial': top=6 if p%8 in(0,1,2) else 14
        elif eid=='bloodfire': top=[9,5,8,3,7,11,4,10][p%8]
        elif eid=='vector': top=4+abs((p%8)-4)*2.5
        elif eid=='dream': top=10+math.sin(p/32*math.pi*6)*3-(4 if p%11==5 else 0)
        col(x,int(round(top)))
        s.put(x,int(round(top)),'W')
    if eid=='moon':  # crescent tips floating
        for cx in (7,18,28): crescent(s,cx,7,3.2,0.6,'W','L')
    if eid=='insect':
        for x in range(32): 
            if x%8==3: s.put(x,0,'W')
    s.outline(wrapx=True)
    return s

def bit(eid):
    s=S(8,8)
    if eid=='vector':  # temari ball
        s.disc(4,4,3.4,'W','L')
        for x in range(1,8): s.put(x,4,'M')
        for y in range(1,8): s.put(4,y,'D')
    elif eid in('flower','insect'): petal(s,2,6,-0.8,5)
    elif eid=='moon': crescent(s,4,4,3.4,0.8)
    elif eid=='love': 
        for x,y in [(1,1),(2,1),(4,1),(5,1),(1,2),(2,2),(3,2),(4,2),(5,2),(2,3),(3,3),(4,3),(3,4)]: s.put(x+1,y+1,'L' if y>2 else 'W')
    elif eid=='stone': s.poly([(1,2),(6,1),(7,6),(2,7)],'M'); s.put(2,2,'L'); s.put(3,2,'L')
    elif eid=='cryo': 
        for k in range(6): s.line(4,4,4+math.cos(k*math.pi/3)*3,4+math.sin(k*math.pi/3)*3,'W')
    else: s.disc(4,4,2.4,'W','L')
    if eid!='cryo': s.outline()
    return s

def save(sp,pal,path,scale=1):
    im=sp.img(pal)
    if scale>1: im=im.resize((im.width*scale,im.height*scale),Image.NEAREST)
    im.save(path)
    return im

def font(sz):
    for p in ['/usr/share/fonts/truetype/noto/NotoSansThai-Regular.ttf','/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf']:
        if os.path.exists(p): return ImageFont.truetype(p,sz)
    return ImageFont.load_default()

EN={'thunder':'Thunder Breathing','wind':'Wind Breathing','stone':'Stone Breathing','mist':'Mist Breathing','serpent':'Serpent Breathing','sound':'Sound Breathing','insect':'Insect Breathing','flower':'Flower Breathing','love':'Love Breathing','beast':'Beast Breathing','sun':'Sun Breathing','moon':'Moon Breathing'}
manifest={}
CUR=['']
sheets={}
for eid,(grp,title,pal) in E.items():
    CUR[0]=eid
    d=os.path.join(OUT,grp,eid,'textures'); os.makedirs(d,exist_ok=True)
    fn,mname=MOTIF[eid]
    files={}
    files[f'{eid}_band.png']=band(eid)
    files[f'{eid}_band_glow.png']=band_glow()
    files[f'{eid}_band_spikes.png']=spikes(eid)
    for f in range(4): files[f'{eid}_{mname}_{f}.png']=fn(f)
    for f in range(4): files[f'{eid}_shard_{f}.png']=shard(f,'round' if eid in('mist','dream') else 'line')
    files[f'{eid}_spark.png']=spark(eid in ACC)
    files[f'{eid}_bit.png']=bit(eid)
    if eid=='thunder':
        c=S(16,16)
        for k in range(4):
            a=k*math.pi/2; c.line(8,8,8+math.cos(a)*6,8+math.sin(a)*6,'L')
        for k in range(4):
            a=k*math.pi/2+math.pi/4; c.line(8,8,8+math.cos(a)*3,8+math.sin(a)*3,'M')
        c.disc(8,8,1.6,'W',None); c.outline(); files['thunder_flare.png']=c
    if eid=='beast':
        c=S(16,16)
        for i in range(70):
            t=i/69; a=t*math.pi*3.2; r=1+t*5.5
            c.put(8+math.cos(a)*r,8+math.sin(a)*r,'W' if t>.4 else 'L')
            c.put(8+math.cos(a)*(r+1),8+math.sin(a)*(r+1),'M')
        c.outline(); files['beast_swirl.png']=c
    if eid=='stone':
        c=S(16,16)
        for a in (0.3,1.9,3.4,4.6,5.6):
            x,y=8,8
            for st in range(6):
                nx,ny=x+math.cos(a+((st*37)%5-2)*0.15)*1.4,y+math.sin(a+((st*37)%5-2)*0.15)*1.4
                c.line(x,y,nx,ny,'O'); x,y=nx,ny
        c.put(8,8,'D'); files['stone_crack.png']=c
    for name,sp in files.items(): save(sp,pal,os.path.join(d,name))
    manifest[eid]={'group':grp,'title':title,'palette':dict(zip(['core','light','mid','dark','outline'],pal)),'motif':mname,'files':list(files)}
    # contact sheet
    SC=8; W=1100; Hh=560
    bgN=(18,20,28); bgS=(236,240,244)
    sh=Image.new('RGB',(W,Hh),(40,44,52)); dr=ImageDraw.Draw(sh)
    dr.text((16,10),f'{eid}  ·  {EN.get(eid,title)}  ·  motif: {mname}',fill=(255,255,255),font=font(22))
    for i,c in enumerate(pal):
        dr.rectangle([16+i*90,44,96+i*90,84],fill=H(c),outline=(0,0,0)); dr.text((18+i*90,88),c,fill=(220,220,220),font=font(13))
        dr.text((18+i*90,104),'WLMDO'[i]+' '+['core','light','mid','dark','outline'][i],fill=(160,160,160),font=font(12))
    # band tiled on night + snow
    for k,bg in enumerate((bgN,bgS)):
        y0=130+k*110
        dr.rectangle([16,y0,16+3*32*4+12,y0+100],fill=bg)
        sp=files[f'{eid}_band_spikes.png'].img(pal).resize((128,64),Image.NEAREST)
        bd=files[f'{eid}_band.png'].img(pal).resize((128,32),Image.NEAREST)
        gl=files[f'{eid}_band_glow.png'].img(pal).resize((128,32),Image.NEAREST)
        for t in range(3):
            x=22+t*128
            sh.paste(sp,(x,y0+4),sp); sh.paste(gl,(x,y0+58),gl); sh.paste(bd,(x,y0+62),bd)
    dr.text((420,135),'band + spikes + glow (tiled, night / snow)',fill=(200,200,200),font=font(13))
    # motif frames + shards on both bgs
    x=16; y=360
    seq=[f'{eid}_{mname}_{f}.png' for f in range(4)]+[f'{eid}_shard_{f}.png' for f in range(4)]
    for j,name in enumerate(seq):
        for k,bg in enumerate((bgN,bgS)):
            xx=16+j*134; yy=360+k*98 if False else 360
        im=files[name].img(pal).resize((128,128),Image.NEAREST)
        bx=16+j*134
        half=Image.new('RGB',(128,128),bgN); half.paste(Image.new('RGB',(64,128),bgS),(64,0))
        half.paste(im,(0,0),im); sh.paste(half,(bx,360))
        dr.text((bx,492),name.replace(eid+'_',''),fill=(200,200,200),font=font(12))
    for j,name in enumerate([f'{eid}_spark.png',f'{eid}_bit.png']):
        im=files[name].img(pal).resize((64,64),Image.NEAREST)
        bx=560+j*80; bg=Image.new('RGB',(64,64),bgN); bg.paste(im,(0,0),im); sh.paste(bg,(bx,140+0)) if False else None
        bg2=Image.new('RGB',(72,72),bgN); bg2.paste(im,(4,4),im); sh.paste(bg2,(980,140+j*110))
        dr.text((980,216+j*110),name.replace(eid+'_',''),fill=(200,200,200),font=font(12))
    sp_path=os.path.join(OUT,grp,eid,f'{eid}_sheet.png'); sh.save(sp_path); sheets[eid]=sh

json.dump(manifest,open(os.path.join(OUT,'manifest.json'),'w',encoding='utf-8'),ensure_ascii=False,indent=1)
# master overview: one row per element: palette + motif frames
rows=list(E)
M=Image.new('RGB',(1300,70*len(rows)+60),(30,32,40)); dr=ImageDraw.Draw(M)
dr.text((12,14),'KIMETSU pre-skill VFX concepts — 12 Breathing + 9 Blood Demon Art',fill=(255,255,255),font=font(22))
for i,eid in enumerate(rows):
    grp,title,pal=E[eid]; y=60+i*70; m=manifest[eid]
    dr.text((12,y+20),EN.get(eid,title),fill=(240,240,240),font=font(16))
    for k,c in enumerate(pal): dr.rectangle([230+k*26,y+14,252+k*26,y+50],fill=H(c))
    d=os.path.join(OUT,grp,eid,'textures')
    for f in range(4):
        im=Image.open(os.path.join(d,f"{eid}_{m['motif']}_{f}.png")).resize((64,64),Image.NEAREST)
        bg=Image.new('RGB',(64,64),(14,16,22)); bg.paste(im,(0,0),im); M.paste(bg,(380+f*68,y+2))
    sp=Image.open(os.path.join(d,f'{eid}_band_spikes.png')).resize((128,64),Image.NEAREST)
    bd=Image.open(os.path.join(d,f'{eid}_band.png')).resize((128,32),Image.NEAREST)
    for t in range(3):
        bg=Image.new('RGB',(128,66),(14,16,22)); bg.paste(sp,(0,0),sp); bg.paste(bd,(0,34),bd); M.paste(bg,(670+t*128,y+2))
    sh=Image.open(os.path.join(d,f'{eid}_shard_0.png')).resize((64,64),Image.NEAREST)
    bg=Image.new('RGB',(64,64),(14,16,22)); bg.paste(sh,(0,0),sh); M.paste(bg,(1060,y+2))
    bt=Image.open(os.path.join(d,f'{eid}_bit.png')).resize((48,48),Image.NEAREST)
    bg=Image.new('RGB',(64,64),(14,16,22)); bg.paste(bt,(8,8),bt); M.paste(bg,(1140,y+2))
M.save(os.path.join(OUT,'00_overview.png'))
print('ok',sum(len(m['files']) for m in manifest.values()))

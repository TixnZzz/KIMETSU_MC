from __future__ import annotations

import csv
import math
import textwrap
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).parent
PAGES = ROOT / "pages"
PAGES.mkdir(parents=True, exist_ok=True)
W, H = 2400, 1700
BG = "#071726"
PANEL = "#0b2132"
GRID = "#10283a"
GRID_MAJOR = "#17364a"
INK = "#d8e8ef"
MUTED = "#7595a6"
CYAN = "#79d9eb"
GOLD = "#edb764"
SILVER = "#c3d3dc"
STEEL = "#35566a"
GRIP = "#25394a"

FONT_DIR = Path("C:/Windows/Fonts")
FONT = ImageFont.truetype(str(FONT_DIR / "consola.ttf"), 24)
SMALL = ImageFont.truetype(str(FONT_DIR / "consola.ttf"), 19)
TINY = ImageFont.truetype(str(FONT_DIR / "consola.ttf"), 16)
TITLE = ImageFont.truetype(str(FONT_DIR / "bahnschrift.ttf"), 43)
SUBTITLE = ImageFont.truetype(str(FONT_DIR / "bahnschrift.ttf"), 23)


WEAPONS = [
    dict(id="01", file="01_standard_nichirin_katana.png", name="STANDARD NICHIRIN KATANA", owner="KYOJURO RENGOKU • STANDARD CLASS", accent="#efa85c", style="katana", overall=950, blade=700, grip=225, guard=8, fittings=17, width=58, thickness=6, guard_w=76, saya=745, saya_w=48, saya_t=38, note="Flame-guard reference; neutral silver blade for the baseline Nichirin form.", canon="Rengoku PROPLICA overall length reference: approx. 950 mm."),
    dict(id="02", file="02_stinger_katana_shinobu.png", name="STINGER KATANA", owner="SHINOBU KOCHO • INSECT HASHIRA", accent="#c2a8ff", style="stinger", overall=1130, blade=880, grip=226, guard=10, fittings=14, width=32, thickness=4, guard_w=90, saya=920, saya_w=48, saya_t=36, note="Needle-like point, narrow blade, butterfly tsuba and decorated white saya.", canon="Official PROPLICA reference describes an approx. 880 mm blade; overall here adds hilt and fittings."),
    dict(id="03", file="03_dual_serrated_inosuke.png", name="DUAL SERRATED NICHIRIN BLADES", owner="INOSUKE HASHIBIRA • PAIR", accent="#9fc7d7", style="serrated", overall=935, blade=675, grip=235, guard=0, fittings=25, width=62, thickness=7, guard_w=0, saya=680, saya_w=54, saya_t=40, note="Matched pair with hand-notched outer edges; no conventional tsuba. Optional paired carry sleeves.", canon="Official Inosuke PROPLICA pair reference: approx. 935 mm overall."),
    dict(id="04", file="04_dual_cleavers_tengen.png", name="DUAL CLEAVERS + CONNECTING CHAIN", owner="TENGEN UZUI • SOUND HASHIRA", accent="#f2bb68", style="cleavers", overall=1110, blade=625, grip=425, guard=35, fittings=25, width=205, thickness=15, guard_w=115, saya=790, saya_w=230, saya_t=65, chain=1420, note="Broad, notched blades, ring guards and individually linked chain; pair mirrored.", canon="Official Tengen PROPLICA set lists approx. 1,110 mm product size and separately sculpted chain links."),
    dict(id="05", file="05_whip_katana_mitsuri.png", name="FLEXIBLE WHIP KATANA", owner="MITSURI KANROJI • LOVE HASHIRA", accent="#f18ab5", style="whip", overall=1610, blade=1350, grip=240, guard=10, fittings=10, width=18, thickness=3, guard_w=72, saya=720, saya_w=60, saya_t=46, note="Blade length measured along its centerline; deployed arc span 920 mm. Saya shows a folded storage layout.", canon="Flexible Nichirin blade form based on Mitsuri's anime weapon; exact canon dimensions unavailable."),
    dict(id="06", file="06_twisted_katana_iguro.png", name="SERPENT / TWISTED KATANA", owner="OBANAI IGURO • SERPENT HASHIRA", accent="#a5d98e", style="twisted", overall=960, blade=700, grip=235, guard=10, fittings=15, width=42, thickness=5, guard_w=78, saya=742, saya_w=50, saya_t=38, note="Repeated S-curve silhouette with matching curved saya channel; rigid low-poly interpretation.", canon="Shape follows Iguro's serpentine Nichirin blade; exact canon dimensions unavailable."),
    dict(id="07", file="07_axe_flail_gyomei.png", name="AXE + SPIKED FLAIL", owner="GYOMEI HIMEJIMA • STONE HASHIRA", accent="#b9c8d1", style="flail", overall=2670, blade=290, grip=800, guard=0, fittings=0, width=290, thickness=22, guard_w=0, saya=0, saya_w=0, saya_t=0, chain=1650, ball=220, note="Separate axe and spiked ball joined by chain; no saya. Extended set span: approx. 2,670 mm.", canon="Anime weapon form; dimensions are Minecraft-friendly model targets, not published canon measurements."),
]


def text(draw, xy, value, font=FONT, fill=INK, anchor=None):
    draw.text(xy, value, font=font, fill=fill, anchor=anchor)


def centered(draw, xy, value, font=FONT, fill=INK):
    draw.text(xy, value, font=font, fill=fill, anchor="mm")


def line(draw, pts, fill=CYAN, width=3):
    draw.line(pts, fill=fill, width=width, joint="curve")


def poly(draw, pts, fill=STEEL, outline=CYAN, width=3):
    draw.polygon(pts, fill=fill)
    draw.line(pts + [pts[0]], fill=outline, width=width, joint="curve")


def arrow(draw, x, y, direction, color=CYAN, size=10):
    if direction == "up":
        pts = [(x, y), (x-size, y+size*1.6), (x+size, y+size*1.6)]
    elif direction == "down":
        pts = [(x, y), (x-size, y-size*1.6), (x+size, y-size*1.6)]
    elif direction == "left":
        pts = [(x, y), (x+size*1.6, y-size), (x+size*1.6, y+size)]
    else:
        pts = [(x, y), (x-size*1.6, y-size), (x-size*1.6, y+size)]
    draw.polygon(pts, fill=color)


def dim_v(draw, x, y1, y2, label, ext1=None, ext2=None, color=CYAN):
    if y1 > y2:
        y1, y2 = y2, y1
    line(draw, [(x, y1), (x, y2)], color, 2)
    arrow(draw, x, y1, "down", color, 7)
    arrow(draw, x, y2, "up", color, 7)
    if ext1 is not None:
        line(draw, [(ext1, y1), (x + 10, y1)], color, 1)
    if ext2 is not None:
        line(draw, [(ext2, y2), (x + 10, y2)], color, 1)
    centered(draw, (x, (y1+y2)/2), label, SMALL, INK)


def dim_h(draw, x1, x2, y, label, ext_y=None, color=CYAN):
    if x1 > x2:
        x1, x2 = x2, x1
    line(draw, [(x1, y), (x2, y)], color, 2)
    arrow(draw, x1, y, "right", color, 7)
    arrow(draw, x2, y, "left", color, 7)
    if ext_y is not None:
        line(draw, [(x1, ext_y), (x1, y + 10)], color, 1)
        line(draw, [(x2, ext_y), (x2, y + 10)], color, 1)
    centered(draw, ((x1+x2)/2, y-18), label, SMALL, INK)


def panel(draw, rect, heading, accent=CYAN):
    x0,y0,x1,y1=rect
    draw.rounded_rectangle(rect, radius=8, fill=PANEL, outline=GRID_MAJOR, width=2)
    line(draw, [(x0+18,y0+54),(x1-18,y0+54)], accent, 2)
    text(draw,(x0+22,y0+14),heading,SUBTITLE,accent)


def grid(draw):
    for x in range(0,W,40):
        col=GRID_MAJOR if x%200==0 else GRID
        line(draw,[(x,0),(x,H)],col,1)
    for y in range(0,H,40):
        col=GRID_MAJOR if y%200==0 else GRID
        line(draw,[(0,y),(W,y)],col,1)
    draw.rectangle((24,24,W-24,H-24),outline=GRID_MAJOR,width=3)


def diamond_wrap(draw, cx, y0, y1, width, step=28, color=GOLD):
    y=y0+8
    while y<y1-8:
        line(draw,[(cx-width/2,y),(cx,y+step/2),(cx+width/2,y+step)],color,3)
        line(draw,[(cx+width/2,y),(cx,y+step/2),(cx-width/2,y+step)],MUTED,2)
        y+=step


def draw_guard(draw, style, cx, y, s, width_mm, accent):
    w=max(38,width_mm*s)
    h=max(12,18*s)
    if style=="stinger":
        # Butterfly-shaped tsuba, intentionally geometric for low-poly translation.
        lobe=max(14,w*.22)
        poly(draw,[(cx,y),(cx-w*.48,y-h*.4),(cx-w*.48,y-h*1.4),(cx-lobe,y-h*1.7),(cx,y-h*.45),(cx+lobe,y-h*1.7),(cx+w*.48,y-h*1.4),(cx+w*.48,y-h*.4)],PANEL,accent,3)
        poly(draw,[(cx,y),(cx-w*.48,y+h*.4),(cx-w*.48,y+h*1.4),(cx-lobe,y+h*1.7),(cx,y+h*.45),(cx+lobe,y+h*1.7),(cx+w*.48,y+h*1.4),(cx+w*.48,y+h*.4)],PANEL,accent,3)
    elif style=="cleavers":
        draw.ellipse((cx-w*.38,y-h*1.4,cx+w*.38,y+h*1.4),outline=GOLD,width=5)
        draw.ellipse((cx-w*.18,y-h*.65,cx+w*.18,y+h*.65),outline=accent,width=3)
    elif style=="serrated":
        draw.rectangle((cx-w*.35,y-h/2,cx+w*.35,y+h/2),fill=GRIP,outline=accent,width=3)
    elif style=="whip":
        draw.ellipse((cx-w*.45,y-h,cx+w*.45,y+h),fill=PANEL,outline=accent,width=4)
        draw.ellipse((cx-w*.18,y-h*.42,cx+w*.18,y+h*.42),outline=GOLD,width=2)
    elif style=="twisted":
        pts=[(cx-w*.5,y-h),(cx-w*.28,y-h*1.8),(cx+w*.15,y-h*1.15),(cx+w*.5,y),(cx+w*.2,y+h*1.4),(cx-w*.22,y+h*1.7),(cx-w*.5,y+h)]
        poly(draw,pts,PANEL,accent,3)
    else:
        draw.ellipse((cx-w/2,y-h,cx+w/2,y+h),fill=GOLD,outline=accent,width=3)
        draw.ellipse((cx-w*.22,y-h*.4,cx+w*.22,y+h*.4),fill=PANEL,outline=accent,width=2)


def bezier(p0,p1,p2,p3,n=50):
    out=[]
    for i in range(n+1):
        t=i/n; u=1-t
        x=u**3*p0[0]+3*u*u*t*p1[0]+3*u*t*t*p2[0]+t**3*p3[0]
        y=u**3*p0[1]+3*u*u*t*p1[1]+3*u*t*t*p2[1]+t**3*p3[1]
        out.append((x,y))
    return out


def draw_sword_front(draw, d, rect):
    x0,y0,x1,y1=rect
    # Fixed scale across the series: 0.4 px/mm, matching 1 m per Minecraft block.
    s=.4
    bottom=y1-70
    cx=(x0+x1)/2-10
    scale=s
    style=d["style"]
    if style=="whip":
        # Grip, guard, then a ribbon blade whose arc length is called out separately.
        handle_len=d["grip"]
        gy=bottom-(d["fittings"]+handle_len)*scale
        draw.rounded_rectangle((cx-13,gy,cx+13,bottom-d["fittings"]*scale),radius=9,fill=GRIP,outline=d["accent"],width=3)
        diamond_wrap(draw,cx,gy+10,bottom-d["fittings"]*scale-4,22,20,d["accent"])
        draw_guard(draw,style,cx,bottom-(d["fittings"])*scale,scale,d["guard_w"],d["accent"])
        base_y=bottom-(d["grip"]+d["guard"]+d["fittings"])*scale
        path=bezier((cx,base_y),(cx+210*scale,base_y-120*scale),(cx+190*scale,base_y-360*scale),(cx-25*scale,base_y-430*scale),30)
        path+=bezier((cx-25*scale,base_y-430*scale),(cx-235*scale,base_y-510*scale),(cx-210*scale,base_y-790*scale),(cx+20*scale,base_y-950*scale),30)[1:]
        path+=bezier((cx+20*scale,base_y-950*scale),(cx+200*scale,base_y-1090*scale),(cx+180*scale,base_y-1250*scale),(cx+12*scale,base_y-d["overall"]*scale),30)[1:]
        line(draw,path,GRIP,max(12,int(d["width"]*scale)))
        line(draw,path,d["accent"],max(5,int(d["width"]*scale*.52)))
        line(draw,path,SILVER,2)
        top=bottom-d["overall"]*scale
        return bottom,top,s,cx
    if style=="flail":
        # Axe haft upright; chain leads to a separate spiked ball at the right.
        ax=cx-100
        top=bottom-d["grip"]*scale
        line(draw,[(ax,top),(ax,bottom)],GRIP,22)
        line(draw,[(ax-6,top),(ax-6,bottom)],accent_color(d),3)
        diamond_wrap(draw,ax,(top+bottom)/2-90,(top+bottom)/2+90,17,24,d["accent"])
        hy=top+20
        poly(draw,[(ax,hy),(ax-200*scale,hy+18*scale),(ax-245*scale,hy+90*scale),(ax-220*scale,hy+210*scale),(ax-165*scale,hy+240*scale),(ax-70*scale,hy+150*scale),(ax,hy+155*scale)],STEEL,SILVER,4)
        line(draw,[(ax-226*scale,hy+92*scale),(ax-80*scale,hy+150*scale)],d["accent"],4)
        # hanging chain with consistent links
        link_count=15
        p0=(ax+8,top+45); p1=(ax+170,bottom+25)
        pts=bezier((p0[0],p0[1]),(ax+210,top+200),(ax+170,bottom-80),(p1[0],p1[1]),40)
        line(draw,pts,STEEL,5)
        for i in range(0,len(pts),3):
            px,py=pts[i]
            draw.ellipse((px-9,py-15,px+9,py+15),outline=SILVER,width=3)
        bx,by=ax+260,bottom-36
        ball_r=max(40,d["ball"]*scale*.45)
        draw.ellipse((bx-ball_r,by-ball_r,bx+ball_r,by+ball_r),fill=STEEL,outline=SILVER,width=4)
        for a in range(0,360,45):
            r=math.radians(a); p=(bx+math.cos(r)*ball_r*.72,by+math.sin(r)*ball_r*.72)
            q=(bx+math.cos(r)*ball_r*1.45,by+math.sin(r)*ball_r*1.45)
            line(draw,[p,q],SILVER,6)
            draw.ellipse((q[0]-4,q[1]-4,q[0]+4,q[1]+4),fill=INK)
        dim_v(draw,x0+85,top,bottom,f"HAFT {d['grip']} mm",ax-20,ax-20)
        return bottom,top,scale,ax
    if style in ("serrated","cleavers"):
        spacing=190 if style=="serrated" else 230
        centers=[cx-spacing*.54,cx+spacing*.54]
        top=bottom-d["overall"]*scale
        for j,sc in enumerate(centers):
            blade_bottom=bottom-(d["fittings"]+d["grip"]+d["guard"])*scale
            bt=top
            basew=(d["width"] if style=="serrated" else d["width"]*.78)*scale
            if style=="serrated":
                pts=[(sc,bt),(sc+basew*.32,bt+30*scale)]
                y=bt+55*scale
                while y<blade_bottom-22*scale:
                    pts.append((sc+basew*.5,y)); pts.append((sc+basew*.5-16*scale,y+14*scale)); y+=54*scale
                pts += [(sc+basew*.48,blade_bottom),(sc-basew*.48,blade_bottom)]
                y=blade_bottom-30*scale
                while y>bt+50*scale:
                    pts.extend([(sc-basew*.5,y),(sc-basew*.5+16*scale,y-14*scale)]); y-=54*scale
                pts.append((sc-basew*.32,bt+30*scale))
                poly(draw,pts,STEEL,d["accent"],3)
                line(draw,[(sc,bt+14*scale),(sc,blade_bottom-4)],SILVER,3)
            else:
                poly(draw,[(sc-basew*.42,bt+40*scale),(sc+basew*.42,bt+40*scale),(sc+basew*.5,blade_bottom),(sc-basew*.5,blade_bottom)],STEEL,SILVER,4)
                # broad cleaver scallop at tip and central fuller
                draw.ellipse((sc-basew*.2,bt+75*scale,sc+basew*.2,bt+145*scale),fill=PANEL,outline=d["accent"],width=3)
                line(draw,[(sc,bt+150*scale),(sc,blade_bottom-5)],d["accent"],3)
            gy=bottom-d["fittings"]*scale
            if d["guard"]:
                draw_guard(draw,style,sc,gy,scale,d["guard_w"],d["accent"])
            gh=bottom-(d["fittings"]+d["grip"])*scale
            draw.rectangle((sc-14,gh,sc+14,gy),fill=GRIP,outline=d["accent"],width=2)
            diamond_wrap(draw,sc,gh+5,gy-4,23,24,d["accent"])
            draw.rectangle((sc-18,bottom-d["fittings"]*scale,sc+18,bottom),fill=GRIP,outline=SILVER,width=2)
        if style=="cleavers":
            y=bottom-70*scale
            path=bezier((centers[0],y),(cx-80,y+100),(cx+80,y+100),(centers[1],y),30)
            line(draw,path,SILVER,5)
            for i in range(0,len(path),3):
                px,py=path[i]; draw.ellipse((px-8,py-13,px+8,py+13),outline=GOLD,width=2)
        dim_v(draw,x0+72,top,bottom,f"{d['overall']} mm",cx-spacing*.7,cx-spacing*.7)
        return bottom,top,scale,cx
    # Single rigid katana family (standard, stinger, serpent)
    top=bottom-d["overall"]*scale
    blade_bottom=bottom-(d["fittings"]+d["grip"]+d["guard"])*scale
    blade_top=top
    basew=max(18,d["width"]*scale)
    if style=="twisted":
        center_points=[]
        for i in range(55):
            t=i/54; yy=blade_top+(blade_bottom-blade_top)*t
            xx=cx+math.sin(t*math.pi*5)*17*scale
            center_points.append((xx,yy))
        poly(draw,[(px-basew/2,py) for px,py in center_points]+[(px+basew/2,py) for px,py in reversed(center_points)],STEEL,d["accent"],4)
        line(draw,center_points,SILVER,4)
        line(draw,[(px+basew*.3,py) for px,py in center_points],d["accent"],3)
    elif style=="stinger":
        tip_len=100*scale
        poly(draw,[(cx,blade_top),(cx+basew*.45,blade_top+tip_len),(cx+basew*.46,blade_bottom),(cx-basew*.46,blade_bottom),(cx-basew*.45,blade_top+tip_len)],STEEL,d["accent"],4)
        line(draw,[(cx,blade_top+8),(cx,blade_bottom)],SILVER,3)
        line(draw,[(cx-basew*.2,blade_top+tip_len+12),(cx-basew*.2,blade_bottom-8)],d["accent"],2)
    else:
        p=[(cx,blade_top),(cx+basew*.36,blade_top+40*scale),(cx+basew*.53,blade_bottom-12*scale),(cx+basew*.48,blade_bottom),(cx-basew*.48,blade_bottom),(cx-basew*.53,blade_bottom-12*scale),(cx-basew*.36,blade_top+40*scale)]
        poly(draw,p,STEEL,SILVER,4)
        line(draw,[(cx,blade_top+10),(cx,blade_bottom-8)],d["accent"],3)
        line(draw,[(cx+basew*.29,blade_top+50*scale),(cx+basew*.42,blade_bottom-10)],INK,2)
    guard_y=bottom-(d["fittings"]+d["grip"])*scale
    if d["guard"]:
        draw_guard(draw,style,cx,guard_y,scale,d["guard_w"],d["accent"])
    gy=bottom-d["fittings"]*scale
    handle_top=bottom-(d["fittings"]+d["grip"])*scale
    handle_w=max(21,34*scale)
    draw.rounded_rectangle((cx-handle_w/2,handle_top,cx+handle_w/2,gy),radius=max(3,int(5*scale)),fill=GRIP,outline=d["accent"],width=3)
    diamond_wrap(draw,cx,handle_top+5,gy-5,handle_w-4,max(13,int(27*scale)),d["accent"])
    draw.rectangle((cx-handle_w*.58,gy,cx+handle_w*.58,bottom),fill=STEEL,outline=SILVER,width=2)
    dim_v(draw,x0+72,top,bottom,f"{d['overall']} mm",cx-basew*.55,cx-basew*.55)
    # Call out major blade width without cluttering the silhouette.
    if d["width"]>0:
        wid=min(basew,180)
        dim_h(draw,cx-wid/2,cx+wid/2,blade_bottom-42*scale,f"{d['width']} mm",blade_bottom-42*scale)
    return bottom,top,scale,cx


def accent_color(d):
    return d["accent"]


def draw_side(draw,d,rect,bottom,top,s,cx):
    x0,y0,x1,y1=rect
    center=(x0+x1)/2
    style=d["style"]
    if style=="flail":
        ht=d["grip"]*s
        ytop=bottom-ht
        line(draw,[(center,ytop),(center,bottom)],GRIP,16)
        line(draw,[(center-4,ytop),(center-4,bottom)],accent_color(d),2)
        poly(draw,[(center,ytop+10),(center-45,ytop+24),(center-55,ytop+76),(center-10,ytop+90),(center+10,ytop+80)],STEEL,SILVER,3)
        dim_v(draw,x0+60,ytop,bottom,f"{d['grip']} mm",center+14,center+14)
        return
    total=d["overall"]
    top=bottom-total*s
    blade_bottom=bottom-(d["fittings"]+d["grip"]+d["guard"])*s
    thick=max(5,d["thickness"]*s)
    if style=="whip":
        base=bottom-(d["grip"]+d["fittings"]+d["guard"])*s
        path=bezier((center,base),(center+18,base-100*s),(center+23,base-350*s),(center-8,base-500*s),25)
        path+=bezier((center-8,base-500*s),(center-30,base-700*s),(center+35,base-900*s),(center+8,top),25)[1:]
        line(draw,path,d["accent"],6)
        line(draw,path,SILVER,2)
        handle_top=bottom-d["grip"]*s
        line(draw,[(center,handle_top),(center,bottom)],GRIP,17)
        draw.ellipse((center-14,handle_top-18,center+14,handle_top+18),outline=GOLD,width=3)
    else:
        line(draw,[(center,top+5),(center,blade_bottom)],STEEL,max(5,int(thick)))
        line(draw,[(center,top+5),(center,blade_bottom)],SILVER,2)
        if style=="twisted":
            for i in range(9):
                yy=top+30+i*(blade_bottom-top-50)/8
                line(draw,[(center-4,yy),(center+4,yy+18)],d["accent"],2)
        if d["guard"]:
            guard_y=bottom-(d["fittings"]+d["grip"])*s
            draw.rectangle((center-8,guard_y-13,center+8,guard_y+13),fill=GOLD,outline=INK,width=2)
        handle_top=bottom-(d["fittings"]+d["grip"])*s
        line(draw,[(center,handle_top),(center,bottom)],GRIP,16)
        for yy in range(int(handle_top+8),int(bottom-5),max(16,int(24*s))):
            line(draw,[(center-7,yy),(center+7,yy+7)],d["accent"],2)
    # Thickness key / scale bar
    y=bottom+28
    text(draw,(x0+20,y),f"BLADE EDGE: {d['thickness']} mm",SMALL,MUTED)
    dim_v(draw,x1-50,top,bottom,f"{d['overall']} mm",center+20,center+20)


def draw_top_sections(draw,d,rect):
    x0,y0,x1,y1=rect
    style=d["style"]
    cx=(x0+x1)/2
    if style=="flail":
        # Plan view of the axe-head thickness, haft, chain link and flail ball.
        y=y0+205
        draw.rectangle((cx-220,y-26,cx-15,y+26),fill=GRIP,outline=CYAN,width=3)
        poly(draw,[(cx-18,y-68),(cx+150,y-92),(cx+188,y-35),(cx+188,y+35),(cx+150,y+92),(cx-18,y+68)],STEEL,SILVER,4)
        centered(draw,(cx+78,y),f"AXE HEAD {d['width']} × 260 mm",SMALL,INK)
        y2=y+180
        draw.ellipse((cx+130,y2-64,cx+258,y2+64),fill=STEEL,outline=SILVER,width=4)
        for a in range(0,360,45):
            r=math.radians(a); line(draw,[(cx+194+55*math.cos(r),y2+55*math.sin(r)),(cx+194+78*math.cos(r),y2+78*math.sin(r))],SILVER,4)
        centered(draw,(cx+205,y2+92),f"SPIKED BALL Ø{d['ball']} mm",SMALL,INK)
        line(draw,[(cx+180,y+35),(cx+180,y2-68)],d["accent"],4)
        text(draw,(x0+32,y1-130),f"CHAIN LINK PITCH 42 mm   •   LINK WIRE Ø6 mm",SMALL,MUTED)
        text(draw,(x0+32,y1-96),f"CHAIN EYE-TO-EYE {d['chain']} mm  |  NO SAYA",SMALL,MUTED)
        return
    center_y=y0+265
    gap=(x1-x0)/4
    infos=[("BLADE",d["width"],d["thickness"]),
           ("TSUBA",max(12,d["guard_w"]),max(8,d["guard"])),
           ("TSUKA",34,30),
           ("SAYA",max(20,d["saya_w"]),max(12,d["saya_t"]))]
    for i,(label,w,t) in enumerate(infos):
        cx=x0+gap*(i+.5)
        if label=="TSUBA" and style=="serrated":
            draw.rectangle((cx-32,center_y-24,cx+32,center_y+24),fill=GRIP,outline=d["accent"],width=3)
            line(draw,[(cx-28,center_y-18),(cx+28,center_y+18)],SILVER,3)
            value="NO TSUBA"
        elif label=="TSUBA" and style=="stinger":
            draw.ellipse((cx-34,center_y-23,cx+34,center_y+23),outline=d["accent"],width=4)
            draw.ellipse((cx-14,center_y-13,cx+14,center_y+13),outline=GOLD,width=3)
            value=f"{w} × 10"
        else:
            # True section silhouette. Blade uses a diamond; wrapped grip is octagonal.
            if label=="BLADE":
                poly(draw,[(cx-w*.38,center_y),(cx,center_y-30),(cx+w*.38,center_y),(cx,center_y+30)],STEEL,SILVER,3)
                value=f"{w} × {t}"
            elif label=="TSUBA":
                draw.ellipse((cx-w*.42,center_y-30,cx+w*.42,center_y+30),outline=GOLD,width=5)
                draw.ellipse((cx-13,center_y-16,cx+13,center_y+16),outline=d["accent"],width=3)
                value=f"Ø{w} × {t}"
            elif label=="TSUKA":
                r=27; pts=[]
                for a in range(8):
                    ang=math.pi/8+a*math.pi/4
                    pts.append((cx+math.cos(ang)*r,center_y+math.sin(ang)*r))
                poly(draw,pts,GRIP,d["accent"],3)
                value=f"{w} × {t}"
            else:
                draw.rounded_rectangle((cx-w*.45,center_y-35,cx+w*.45,center_y+35),radius=10,outline=INK,width=3)
                draw.rounded_rectangle((cx-w*.30,center_y-22,cx+w*.30,center_y+22),radius=6,outline=d["accent"],width=2)
                value=f"{w} × {t}"
        centered(draw,(cx,center_y+70),label,SMALL,d["accent"])
        centered(draw,(cx,center_y+99),value+" mm",TINY,INK)
    notes=["CROSS-SECTIONS ENLARGED FOR LEGIBILITY; USE DIMENSION VALUES FOR EXACT SIZE.",
           "SAYA IS A STORAGE FIT; FLEXIBLE / PAIR WEAPONS USE THEIR OWN CARRY CONFIGURATION."]
    for n,note in enumerate(notes):
        for j,chunk in enumerate(textwrap.wrap(note,62)):
            text(draw,(x0+30,y1-150+n*47+j*22),chunk,TINY,MUTED)


def draw_detail_cards(draw,d):
    cards=[(60,1080,795,1608),(815,1080,1550,1608),(1570,1080,2340,1608)]
    for idx,(rect,title) in enumerate(zip(cards,["01  BLADE GEOMETRY","02  TSUKA + TSUBA","03  SAYA / LINK ASSEMBLY"])):
        panel(draw,rect,title,d["accent"])
    x0,y0,x1,y1=cards[0]
    style=d["style"]
    # Blade edge close-up and cross-section.
    if style=="serrated":
        pts=[(x0+75,y0+330),(x0+110,y0+220)]
        x=x0+110; y=y0+220
        for _ in range(6):
            pts.extend([(x+56,y+20),(x+88,y+48),(x+52,y+63),(x+110,y+105)])
            x+=110; y+=105
        line(draw,pts,d["accent"],5)
        text(draw,(x0+45,y0+410),"NOTCH DEPTH 18 mm   •   PITCH 54 mm",SMALL,INK)
        text(draw,(x0+45,y0+450),f"EDGE WIDTH {d['width']} mm   •   EDGE THK {d['thickness']} mm",SMALL,MUTED)
    elif style=="whip":
        pts=bezier((x0+55,y0+300),(x0+210,y0+200),(x0+250,y0+420),(x0+380,y0+310),35)
        pts+=bezier((x0+380,y0+310),(x0+500,y0+220),(x0+560,y0+425),(x0+720,y0+320),35)[1:]
        line(draw,pts,d["accent"],13); line(draw,pts,SILVER,3)
        text(draw,(x0+45,y0+420),f"RIBBON WIDTH {d['width']} mm   •   THK {d['thickness']} mm",SMALL,INK)
        text(draw,(x0+45,y0+458),f"FLEXIBLE CENTERLINE LENGTH {d['blade']} mm",SMALL,MUTED)
    elif style=="flail":
        poly(draw,[(x0+90,y0+345),(x0+230,y0+235),(x0+360,y0+275),(x0+360,y0+390),(x0+230,y0+435)],STEEL,SILVER,4)
        line(draw,[(x0+115,y0+340),(x0+330,y0+300)],d["accent"],4)
        dim_h(draw,x0+90,x0+360,y0+470,f"AXE HEAD {d['width']} mm",y0+300)
        text(draw,(x0+45,y0+505),f"HAFT {d['grip']} × 34 × 22 mm  •  BEVEL 12 mm",TINY,MUTED)
    else:
        bcx=x0+385; by=y0+245
        poly(draw,[(bcx,by-125),(bcx+48,by-20),(bcx+55,by+88),(bcx,by+125),(bcx-55,by+88),(bcx-48,by-20)],STEEL,SILVER,4)
        line(draw,[(bcx,by-105),(bcx,by+90)],d["accent"],4)
        draw.polygon([(bcx-18,by+125),(bcx,by+178),(bcx+18,by+125)],fill=STEEL)
        dim_h(draw,bcx-55,bcx+55,by+208,f"MAX WIDTH {d['width']} mm",by+120)
        text(draw,(x0+45,y0+475),f"EDGE THICKNESS {d['thickness']} mm   •   SPINE {max(d['thickness']+2,8)} mm",SMALL,MUTED)
    # Tsuba and grip card.
    x0,y0,x1,y1=cards[1]
    if style=="stinger":
        draw.ellipse((x0+85,y0+150,x0+320,y0+385),outline=d["accent"],width=8)
        draw.ellipse((x0+140,y0+178,x0+265,y0+350),outline=GOLD,width=4)
        centered(draw,(x0+202,y0+410),f"BUTTERFLY TSUBA {d['guard_w']} × 105 × {d['guard']} mm",TINY,INK)
    elif style=="serrated":
        draw.rectangle((x0+90,y0+190,x0+315,y0+340),fill=GRIP,outline=d["accent"],width=4)
        line(draw,[(x0+100,y0+205),(x0+295,y0+325)],SILVER,5)
        centered(draw,(x0+202,y0+382),"NO GUARD • WRAPPED COLLAR",SMALL,INK)
    elif style=="cleavers":
        draw.ellipse((x0+105,y0+175,x0+315,y0+385),outline=GOLD,width=8)
        draw.ellipse((x0+155,y0+225,x0+265,y0+335),outline=d["accent"],width=4)
        centered(draw,(x0+210,y0+412),f"RING GUARD Ø{d['guard_w']} mm",SMALL,INK)
    elif style=="whip":
        for r in (105,60):
            draw.ellipse((x0+200-r,y0+280-r,x0+200+r,y0+280+r),outline=d["accent"] if r==105 else GOLD,width=5)
        centered(draw,(x0+205,y0+405),f"TSUBA Ø{d['guard_w']} mm",SMALL,INK)
    elif style=="flail":
        draw.rectangle((x0+95,y0+205,x0+310,y0+350),fill=GRIP,outline=GOLD,width=4)
        line(draw,[(x0+110,y0+214),(x0+290,y0+340)],d["accent"],5)
        centered(draw,(x0+205,y0+410),"REINFORCED HAFT COLLAR",SMALL,INK)
    elif style=="twisted":
        poly(draw,[(x0+90,y0+290),(x0+150,y0+155),(x0+245,y0+155),(x0+305,y0+290),(x0+245,y0+425),(x0+150,y0+425)],PANEL,d["accent"],5)
        line(draw,[(x0+135,y0+280),(x0+260,y0+280)],GOLD,4)
        centered(draw,(x0+200,y0+457),"SERPENT-FANG PROFILE",SMALL,INK)
    else:
        draw.polygon([(x0+90,y0+255),(x0+185,y0+165),(x0+290,y0+255),(x0+185,y0+345)],fill=GRIP,outline=d["accent"])
        centered(draw,(x0+190,y0+390),f"TSUBA Ø{d['guard_w']} mm",SMALL,INK)
    # Standard wrapped grip visualization.
    gx=x0+425; gy=y0+150; gw=120; gh=285
    draw.rounded_rectangle((gx,gy,gx+gw,gy+gh),radius=30,fill=GRIP,outline=d["accent"],width=4)
    for yy in range(gy+18,gy+gh-18,42):
        line(draw,[(gx+12,yy),(gx+gw-12,yy+38)],INK,4)
        line(draw,[(gx+gw-12,yy),(gx+12,yy+38)],d["accent"],3)
    text(draw,(gx-10,gy+gh+22),f"TSUKA {d['grip']} mm",SMALL,INK)
    text(draw,(gx-10,gy+gh+58),"DIAMOND WRAP • 28 mm PITCH",TINY,MUTED)
    # saya / assembly card.
    x0,y0,x1,y1=cards[2]
    if style=="flail":
        centered(draw,(x0+385,y0+155),"NO SAYA • TWO-PART CHAIN WEAPON",SMALL,d["accent"])
        # chain links + end attachment close-up
        pts=bezier((x0+85,y0+320),(x0+220,y0+190),(x0+520,y0+190),(x0+670,y0+320),40)
        line(draw,pts,STEEL,8)
        for i in range(0,len(pts),3):
            px,py=pts[i]; draw.ellipse((px-10,py-16,px+10,py+16),outline=SILVER,width=3)
        text(draw,(x0+60,y0+420),f"CHAIN {d['chain']} mm EYE-TO-EYE  •  42 mm LINK PITCH",SMALL,INK)
        text(draw,(x0+60,y0+463),f"FLAIL HEAD Ø{d['ball']} mm  •  8 SPIKES",SMALL,MUTED)
        return
    saya_len=d["saya"]
    sx=x0+80; sy=y0+315; end=sx+min(600,saya_len*.68)
    if style=="whip":
        # compact sheath with folded ribbon path, as described for the unusual flexible blade.
        draw.rounded_rectangle((sx,sy-52,end,sy+52),radius=30,fill="#182d3b",outline=INK,width=4)
        inner=bezier((sx+34,sy),(sx+100,sy-38),(sx+160,sy+38),(sx+225,sy),20)
        inner+=bezier((sx+225,sy),(sx+290,sy-38),(sx+350,sy+38),(end-35,sy),20)[1:]
        line(draw,inner,d["accent"],5)
        text(draw,(sx,sy+85),f"FOLDED STORAGE SAYA {saya_len} × {d['saya_w']} mm",SMALL,INK)
    else:
        draw.polygon([(sx,sy-20),(end-38,sy-20),(end,sy),(end-38,sy+20),(sx,sy+20)],fill="#182d3b",outline=INK)
        line(draw,[(sx+25,sy),(end-45,sy)],d["accent"],3)
        draw.rectangle((sx-10,sy-27,sx+34,sy+27),outline=GOLD,width=4)
        dim_h(draw,sx,end,sy+70,f"{saya_len} mm",sy+18)
        text(draw,(sx,sy+110),f"SECTION {d['saya_w']} W × {d['saya_t']} T mm",SMALL,MUTED)
    # Fitting / throat details
    fx=x0+612; fy=y0+305
    draw.rectangle((fx,fy-75,fx+62,fy+75),outline=GOLD,width=5)
    draw.rectangle((fx+17,fy-52,fx+45,fy+52),outline=INK,width=3)
    centered(draw,(fx+30,fy+112),"KOIGUCHI",TINY,INK)
    text(draw,(x0+55,y0+475),"SHEATH / CARRY FIT IS A MODELING PROPOSAL WHERE SOURCE ART DOES NOT SHOW CANON SAYA DETAILS.",TINY,MUTED)


def add_header(img,draw,d):
    text(draw,(60,42),"KIMETSU : ETERNAL NIGHT   /   WEAPON BLUEPRINT",SUBTITLE,CYAN)
    text(draw,(60,82),d["name"],TITLE,INK)
    text(draw,(60,140),d["owner"]+"     •     SHEET "+d["id"]+" / 07",SMALL,d["accent"])
    text(draw,(W-60,48),"MM / ORTHOGRAPHIC",SMALL,INK,anchor="ra")
    text(draw,(W-60,84),"1 BLOCK = 1000 mm  •  AVATAR = 1800 mm",TINY,MUTED,anchor="ra")
    text(draw,(W-60,116),"1 BLOCKBENCH UNIT = 62.5 mm",TINY,MUTED,anchor="ra")


def make_page(d):
    img=Image.new("RGB",(W,H),BG); draw=ImageDraw.Draw(img)
    grid(draw); add_header(img,draw,d)
    front=(60,210,1155,1060); side=(1175,210,1650,1060); top=(1670,210,2340,1060)
    panel(draw,front,"FRONT / ELEVATION",d["accent"])
    panel(draw,side,"SIDE / EDGE",d["accent"])
    panel(draw,top,"TOP / CROSS-SECTIONS",d["accent"])
    # avatar-height datum to enforce Minecraft proportions.
    datum_x=front[0]+130; datum_bottom=front[3]-70; datum_top=datum_bottom-1800*.4
    line(draw,[(datum_x,datum_top),(datum_x,datum_bottom)],MUTED,2)
    for i in range(0,1801,200):
        yy=datum_bottom-i*.4
        line(draw,[(datum_x-7,yy),(datum_x+7,yy)],MUTED,2)
    text(draw,(front[0]+36,front[3]-54),"1.8 m PLAYER DATUM",TINY,MUTED)
    bot,top_y,s,cx=draw_sword_front(draw,d,front)
    # Simple block-avatar silhouette shares the exact same scale as every weapon.
    avatar_cx=front[0]+900; u=.4; ay=datum_bottom
    avatar_color="#355063"; avatar_edge="#7192a3"
    head_w=180*u; body_w=370*u; arm_w=135*u
    head_top=ay-1800*u; head_bottom=ay-1350*u
    torso_bottom=ay-675*u; leg_top=torso_bottom
    draw.rectangle((avatar_cx-head_w/2,head_top,avatar_cx+head_w/2,head_bottom),fill=avatar_color,outline=avatar_edge,width=3)
    draw.rectangle((avatar_cx-body_w/2,head_bottom,avatar_cx+body_w/2,torso_bottom),fill=avatar_color,outline=avatar_edge,width=3)
    draw.rectangle((avatar_cx-body_w/2-arm_w,head_bottom+12,avatar_cx-body_w/2,torso_bottom),fill=avatar_color,outline=avatar_edge,width=3)
    draw.rectangle((avatar_cx+body_w/2,head_bottom+12,avatar_cx+body_w/2+arm_w,torso_bottom),fill=avatar_color,outline=avatar_edge,width=3)
    draw.rectangle((avatar_cx-body_w/2,leg_top,avatar_cx-4,ay),fill=avatar_color,outline=avatar_edge,width=3)
    draw.rectangle((avatar_cx+4,leg_top,avatar_cx+body_w/2,ay),fill=avatar_color,outline=avatar_edge,width=3)
    text(draw,(avatar_cx,datum_top-25),"MINECRAFT AVATAR",TINY,MUTED,anchor="mm")
    draw_side(draw,d,side,bot,top_y,s,cx)
    draw_top_sections(draw,d,top)
    draw_detail_cards(draw,d)
    # Footer with dimensional status/provenance caveat.
    line(draw,[(60,1640),(2340,1640)],d["accent"],2)
    foot=f"MODEL TARGET: {d['overall']} mm overall / {d['overall']/1000:.3f} blocks  •  {d['canon']}"
    text(draw,(60,1654),foot,TINY,INK)
    image_path=PAGES/d["file"]
    img.save(image_path,optimize=True)
    return image_path


def create_docs():
    readme = """KIMETSU: ETERNAL NIGHT — NICHIRIN WEAPON BLUEPRINT PACK

ทุกแผ่นเป็นภาพ orthographic สำหรับขึ้นโมเดล Minecraft / Blockbench ประกอบด้วย Front, Side,
Top/Cross-sections และรายละเอียดใบดาบ, Tsuka, Tsuba/Collar, Saya หรือ Chain ตามชนิดอาวุธ

สเกลร่วม
- 1 Minecraft block = 1,000 mm
- ตัวละครมาตรฐานสูง 1,800 mm (1.8 blocks)
- 1 Blockbench model unit = 62.5 mm (16 units = 1 block)
- เส้นมิติและค่าตัวเลขเป็นมิลลิเมตร; ภาพไม่ใช่พิมพ์เขียวสำหรับผลิตอาวุธจริง

สถานะของขนาด
ขนาดที่ Bandai/TAMASHII เผยแพร่เป็นขนาดสินค้าจำลองที่ระบุในแหล่งอ้างอิงเท่านั้น ไม่ใช่แบบเขียน
ของสตูดิโออนิเมะทุกชิ้น ขนาดส่วนประกอบที่แยก blade / grip / tsuba / saya เป็นสเปกโมเดลที่จัดให้
รวมความยาวตามสเกล Minecraft และสัดส่วนที่อ่านจากภาพอ้างอิง โดยคงค่ารวมบางชิ้นให้ใกล้ตัวเลข
สินค้า official ที่มีข้อมูล ส่วนรูปทรงที่ไม่มี official orthographic หรือขนาดจริงจะระบุเป็น
“model target / estimate” ไม่อ้างว่าเป็น canon dimension.

ภาพใน ZIP
01_standard_nichirin_katana.png — Rengoku / Standard Nichirin Katana
02_stinger_katana_shinobu.png — Shinobu / narrow stinger blade + butterfly guard + white saya
03_dual_serrated_inosuke.png — Inosuke / paired serrated blades, no conventional tsuba
04_dual_cleavers_tengen.png — Tengen / broad paired cleavers + chain
05_whip_katana_mitsuri.png — Mitsuri / flexible blade (centerline length) + folded saya
06_twisted_katana_iguro.png — Iguro / serpentine blade + curved saya concept
07_axe_flail_gyomei.png — Gyomei / axe + chain + spiked flail; no saya

สเปกตัวเลขสรุปอยู่ใน dimensions.csv และมี generator_blueprints.py สำหรับสร้างภาพชุดนี้ซ้ำ

แหล่งอ้างอิง
- TAMASHII WEB / Rengoku PROPLICA, overall length approx. 950 mm:
  https://tamashiiweb.com/special/demon_slayer/proplica/rengoku/
- TAMASHII WEB / Shinobu PROPLICA, approx. 880 mm blade and distinctive slenderness / white saya:
  https://tamashiiweb.com/topics/detail/tn_blog_213.html?wovn=en
- TAMASHII WEB / Inosuke PROPLICA, pair of swords, overall product length approx. 935 mm:
  https://tamashiiweb.com/special/demon_slayer/proplica/inosuke/?wovn=en
- TAMASHII WEB / Tengen PROPLICA, approx. 1,110 mm set size and individually sculpted connecting chain:
  https://tamashiiweb.com/special/demon_slayer/proplica/
- Official Kimetsu Hashira exhibit (characters and Nichirin-hilt reference display):
  https://kimetsu.com/hashiraten/highlight.html

ลิขสิทธิ์และการใช้
ภาพ PNG ในชุดนี้วาดขึ้นใหม่เป็นเส้นและสเปกมิติจากภาพอ้างอิงที่ผู้ใช้ให้กับข้อมูลสาธารณะข้างต้น
ไม่ได้ฝังภาพหน้าจอ/ภาพสินค้าของบุคคลอื่น และไม่ใช่เอกสาร official ของ Demon Slayer.
ใช้เป็น design target สำหรับโปรเจกต์ KIMETSU: ETERNAL NIGHT.
"""
    (ROOT / "README_TH.txt").write_text(readme, encoding="utf-8")
    with (ROOT / "dimensions.csv").open("w", newline="", encoding="utf-8-sig") as f:
        w=csv.writer(f)
        w.writerow(["Sheet","Weapon","Overall mm","Blade mm","Grip mm","Guard mm","Saya mm","Other / notes"])
        for d in WEAPONS:
            other=(f"Chain {d['chain']} mm; flail Ø{d['ball']} mm" if d["style"]=="flail" else f"Chain {d['chain']} mm" if d.get("chain") else d["note"])
            w.writerow([d["id"],d["name"],d["overall"],d["blade"],d["grip"],d["guard"],d["saya"],other])


def main():
    for d in WEAPONS:
        make_page(d)
    create_docs()
    archive=ROOT/"KIMETSU_Nichirin_Weapon_Blueprints.zip"
    with zipfile.ZipFile(archive,"w",compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for p in sorted(PAGES.glob("*.png")):
            z.write(p,p.name)
        z.write(ROOT/"README_TH.txt","README_TH.txt")
        z.write(ROOT/"dimensions.csv","dimensions.csv")
        z.write(Path(__file__),"generator_blueprints.py")
    print(f"Created {len(WEAPONS)} blueprint pages and {archive}")


if __name__=="__main__":
    main()

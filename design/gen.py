import re, os, sys, math
OUT_SVG = sys.argv[1]; OUT_XML = sys.argv[2]
os.makedirs(OUT_SVG, exist_ok=True); os.makedirs(OUT_XML, exist_ok=True)

NAVY="#0B1F4D"; BLUE="#2563EB"; BLUED="#1E3A8A"; SKY="#0EA5E9"; ICE="#DBEAFE"; SOFT="#EEF4FF"
MINT="#10B981"; MINTL="#6EE7B7"; AMBER="#F59E0B"; SUN="#FCD34D"; ROSE="#F43F5E"; WHITE="#FFFFFF"; SKIN="#F2C7A5"; GRAY="#94A3B8"

def f(x): return ("%.2f" % x).rstrip('0').rstrip('.')
def C(cx,cy,r): return f"M{f(cx-r)},{f(cy)}a{f(r)},{f(r)} 0 1,0 {f(2*r)},0a{f(r)},{f(r)} 0 1,0 {f(-2*r)},0Z"
def E(cx,cy,rx,ry): return f"M{f(cx-rx)},{f(cy)}a{f(rx)},{f(ry)} 0 1,0 {f(2*rx)},0a{f(rx)},{f(ry)} 0 1,0 {f(-2*rx)},0Z"
def RR(x,y,w,h,r):
    r=min(r,w/2,h/2)
    return (f"M{f(x+r)},{f(y)}h{f(w-2*r)}a{f(r)},{f(r)} 0 0 1 {f(r)},{f(r)}v{f(h-2*r)}a{f(r)},{f(r)} 0 0 1 {f(-r)},{f(r)}"
            f"h{f(-(w-2*r))}a{f(r)},{f(r)} 0 0 1 {f(-r)},{f(-r)}v{f(-(h-2*r))}a{f(r)},{f(r)} 0 0 1 {f(r)},{f(-r)}Z")
def tf(d, s, dx, dy, sy=None):
    sy = s if sy is None else sy
    toks = re.findall(r'[MLCQZ]|-?\d*\.?\d+', d); out=[]; i=0; xy=0
    for t in toks:
        if t in 'MLCQZ': out.append(t); xy=0; continue
        v=float(t)
        out.append(f(v*s+dx) if xy%2==0 else f(v*sy+dy)); xy+=1
    s2=''
    for t in out: s2 += (t if t in 'MLCQZ' else (' ' if s2 and s2[-1] not in 'MLCQZ' else '') + t)
    return s2
def G(x1,y1,x2,y2,*stops): return ('lin',x1,y1,x2,y2,stops)
def P(d, fill=None, alpha=1, stroke=None, sw=0, evenodd=False): return dict(d=d, fill=fill, alpha=alpha, stroke=stroke, sw=sw, eo=evenodd)

# shield (unit: centred at 0,0, half-height 1)
SHIELD = "M0,-1 C0.28,-0.82 0.56,-0.75 0.81,-0.75 L0.81,-0.09 C0.81,0.44 0.46,0.79 0,1 C-0.46,0.79 -0.81,0.44 -0.81,-0.09 L-0.81,-0.75 C-0.56,-0.75 -0.28,-0.82 0,-1 Z"
LEAF_L = "M0,0.14 C-0.28,0.14 -0.46,-0.04 -0.49,-0.32 C-0.21,-0.32 -0.03,-0.14 0,0.14 Z"
LEAF_R = "M0,0 C0.03,-0.32 0.25,-0.49 0.53,-0.49 C0.49,-0.21 0.28,0 0,0 Z"
def shield(cx,cy,h,fill): return P(tf(SHIELD,h,cx,cy),fill)
def sprout(cx,cy,h,fill,stem=None):
    s=h
    return [P(RR(cx-0.055*s, cy-0.06*s, 0.11*s, 0.62*s, 0.05*s), stem or fill),
            P(tf(LEAF_L,s,cx,cy),fill), P(tf(LEAF_R,s,cx,cy),fill)]

def svg(name, vw, vh, shapes, w=None):
    defs=[]; body=[]
    for i,sh in enumerate(shapes):
        fl=sh['fill']
        if isinstance(fl,tuple):
            gid=f"g{i}"; _,x1,y1,x2,y2,stops=fl
            defs.append(f'<linearGradient id="{gid}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">'+''.join(f'<stop offset="{o}" stop-color="{c}"/>' for o,c in stops)+'</linearGradient>')
            fa=f'url(#{gid})'
        else: fa = fl or 'none'
        st = f' stroke="{sh["stroke"]}" stroke-width="{sh["sw"]}" stroke-linecap="round" stroke-linejoin="round"' if sh['stroke'] else ''
        op = f' opacity="{sh["alpha"]}"' if sh['alpha']!=1 else ''
        ev = ' fill-rule="evenodd"' if sh['eo'] else ''
        body.append(f'<path d="{sh["d"]}" fill="{fa}"{st}{op}{ev}/>')
    s=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {vw} {vh}" width="{w or vw}" height="{(w or vw)*vh/vw}"><defs>{"".join(defs)}</defs>{"".join(body)}</svg>'
    open(os.path.join(OUT_SVG,name+'.svg'),'w').write(s)

def vxml(name, vw, vh, wdp, hdp, shapes):
    out=[f'<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"\n    android:width="{wdp}dp" android:height="{hdp}dp" android:viewportWidth="{vw}" android:viewportHeight="{vh}">']
    for sh in shapes:
        a=[f'android:pathData="{sh["d"]}"']
        fl=sh['fill']; grad=None
        if isinstance(fl,tuple): grad=fl
        elif fl: a.append(f'android:fillColor="{fl}"')
        if sh['alpha']!=1:
            a.append(f'android:fillAlpha="{sh["alpha"]}"')
            if sh['stroke']: a.append(f'android:strokeAlpha="{sh["alpha"]}"')
        if sh['stroke']: a += [f'android:strokeColor="{sh["stroke"]}"', f'android:strokeWidth="{sh["sw"]}"', 'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
        if sh['eo']: a.append('android:fillType="evenOdd"')
        if grad:
            _,x1,y1,x2,y2,stops=grad
            out.append('    <path '+' '.join(a)+'>\n        <aapt:attr name="android:fillColor">\n            <gradient android:type="linear" '
                       f'android:startX="{x1}" android:startY="{y1}" android:endX="{x2}" android:endY="{y2}">'
                       + ''.join(f'\n                <item android:offset="{o}" android:color="{c}"/>' for o,c in stops)
                       + '\n            </gradient>\n        </aapt:attr>\n    </path>')
        else: out.append('    <path '+' '.join(a)+'/>')
    out.append('</vector>\n')
    open(os.path.join(OUT_XML,name+'.xml'),'w').write('\n'.join(out))

def both(name, vw, vh, wdp, hdp, shapes): svg(name,vw,vh,shapes,w=vw*3 if vw<=120 else vw*2); vxml(name,vw,vh,wdp,hdp,shapes)

# ================= LOGO =================
BGG = G(0,0,108,108,(0,NAVY),(0.55,BLUE),(1,SKY))
def logo_fg(white_bg=False):
    return [P(tf(SHIELD,30,54,56), G(30,26,80,86,(0,WHITE),(1,ICE))),
            P(C(54,56,19.5), None, 1, SKY, 1.6),
            *sprout(54,63,21,G(40,40,70,76,(0,MINTL),(1,MINT)), MINT),
            P(C(71.5,36.5,3.2), SUN)]
both('ic_launcher_bg',108,108,108,108,[P("M0,0h108v108h-108Z",BGG), P(C(86,18,30),WHITE,0.08), P(C(14,98,26),WHITE,0.06)])
both('ic_launcher_fg',108,108,108,108,logo_fg())
both('ic_logo',108,108,108,108,[P(RR(4,4,100,100,28),BGG), P(C(88,20,24),WHITE,0.09), *logo_fg()])
# monochrome notification icon (white silhouette, sprout cut out)
mono = tf(SHIELD,30,54,56)+" "+RR(54-0.055*21,63-0.06*21,0.11*21,0.62*21,0.05*21)+" "+tf(LEAF_L,21,54,63)+" "+tf(LEAF_R,21,54,63)
vxml('ic_stat',108,108,24,24,[P(mono,WHITE,evenodd=True)])
svg('ic_stat',108,108,[P(mono,NAVY,evenodd=True)],w=96)

# ================= NAV ICONS (line) =================
def line_icon(name, ds, fills=()):
    sh=[P(d,None,1,NAVY,2) for d in ds]+[P(d,NAVY) for d in fills]
    both('nav_'+name,24,24,24,24,sh)
line_icon('home',["M3.5,10.5 L12,3.5 L20.5,10.5 L20.5,19.5 C20.5,20.1 20.1,20.5 19.5,20.5 L14.5,20.5 L14.5,14.5 L9.5,14.5 L9.5,20.5 L4.5,20.5 C3.9,20.5 3.5,20.1 3.5,19.5 Z"])
line_icon('plan',[RR(4,3.5,16,17,3),"M8,9.5 L10.2,11.7 L15.5,6.6","M8,16 L16,16"])
line_icon('calm',["M12,20 C7.5,20 3.5,16.5 3,12 C6.5,12 9.5,13.5 12,16.5 C14.5,13.5 17.5,12 21,12 C20.5,16.5 16.5,20 12,20 Z","M12,16.5 C10,13.5 10,8 12,4 C14,8 14,13.5 12,16.5 Z"])
line_icon('insights',[RR(4,12,3.5,8,1.2),RR(10.25,5,3.5,15,1.2),RR(16.5,9,3.5,11,1.2)])
line_icon('quest',["M12,3.2 L14.6,8.6 L20.5,9.4 L16.2,13.5 L17.3,19.4 L12,16.6 L6.7,19.4 L7.8,13.5 L3.5,9.4 L9.4,8.6 Z"])
line_icon('profile',[C(12,8.5,4),"M4.5,20.5 C4.5,16.6 7.9,14 12,14 C16.1,14 19.5,16.6 19.5,20.5"])

# ================= ILLUSTRATIONS 320x220 =================
W,H=320,220
def blob(cx,cy,s,color,alpha=1):
    d="M0,-1 C0.55,-1.05 1.05,-0.6 1,0 C0.98,0.6 0.5,1.02 -0.05,1 C-0.65,0.98 -1.05,0.55 -1,-0.05 C-0.96,-0.6 -0.55,-0.97 0,-1 Z"
    return P(tf(d,s,cx,cy,s*0.82),color,alpha)
def spark(cx,cy,r,color):
    d=f"M{f(cx)},{f(cy-r)} C{f(cx+r*0.15)},{f(cy-r*0.15)} {f(cx+r*0.15)},{f(cy-r*0.15)} {f(cx+r)},{f(cy)} C{f(cx+r*0.15)},{f(cy+r*0.15)} {f(cx+r*0.15)},{f(cy+r*0.15)} {f(cx)},{f(cy+r)} C{f(cx-r*0.15)},{f(cy+r*0.15)} {f(cx-r*0.15)},{f(cy+r*0.15)} {f(cx-r)},{f(cy)} C{f(cx-r*0.15)},{f(cy-r*0.15)} {f(cx-r*0.15)},{f(cy-r*0.15)} {f(cx)},{f(cy-r)} Z"
    return P(d,color)
def base_bg(): return [blob(160,112,108,SOFT), blob(160,116,84,ICE,0.55), P(C(52,44,5),SKY,0.35), P(C(274,182,7),MINT,0.3), spark(282,46,8,SUN), spark(40,170,6,SKY)]
def phone(x,y,w,h, screen=ICE):
    return [P(RR(x+4,y+6,w,h,16),NAVY,0.18), P(RR(x,y,w,h,16),G(x,y,x+w,y+h,(0,BLUED),(1,NAVY))), P(RR(x+6,y+12,w-12,h-24,10),screen), P(RR(x+w/2-10,y+4,20,4,2),WHITE,0.35)]

ill={}
# welcome
s=base_bg()
s+=[P(E(160,112,112,38),None,0.45,SKY,2)]
s+=[P(tf(SHIELD,62,163,118),NAVY,0.15), P(tf(SHIELD,62,160,112),G(110,50,210,175,(0,BLUE),(1,BLUED))), P(tf(SHIELD,52,160,112),G(120,60,200,165,(0,WHITE),(1,ICE)))]
s+=sprout(160,124,38,G(140,80,180,140,(0,MINTL),(1,MINT)),MINT)
s+=[P(C(194,74,6),SUN)]
for cx,cy,col,glyph in [(62,98,AMBER,'book'),(258,92,NAVY,'moon'),(236,168,MINT,'leaf'),(86,166,ROSE,'heart')]:
    s+=[P(C(cx+2,cy+3,19),NAVY,0.12),P(C(cx,cy,19),col)]
    if glyph=='book': s+=[P(f"M{cx-10},{cy-6} C{cx-5},{cy-8} {cx-2},{cy-7} {cx},{cy-5} L{cx},{cy+8} C{cx-2},{cy+6} {cx-5},{cy+5} {cx-10},{cy+7} Z",WHITE),P(f"M{cx+10},{cy-6} C{cx+5},{cy-8} {cx+2},{cy-7} {cx},{cy-5} L{cx},{cy+8} C{cx+2},{cy+6} {cx+5},{cy+5} {cx+10},{cy+7} Z",WHITE,0.85)]
    if glyph=='moon': s+=[P(f"M{cx+3},{cy-10} C{cx-6},{cy-9} {cx-10},{cy-1} {cx-8},{cy+5} C{cx-5},{cy+11} {cx+5},{cy+12} {cx+10},{cy+5} C{cx+2},{cy+6} {cx-3},{cy-2} {cx+3},{cy-10} Z",SUN)]
    if glyph=='leaf': s+=[P(f"M{cx-9},{cy+9} C{cx-9},{cy-3} {cx-1},{cy-9} {cx+10},{cy-9} C{cx+10},{cy+2} {cx+2},{cy+9} {cx-9},{cy+9} Z",WHITE),P(f"M{cx-6},{cy+6} L{cx+5},{cy-5}",None,1,MINT,2)]
    if glyph=='heart': s+=[P(f"M{cx},{cy+9} C{cx-12},{cy+1} {cx-11},{cy-9} {cx-5},{cy-9} C{cx-2},{cy-9} {cx},{cy-6} {cx},{cy-5} C{cx},{cy-6} {cx+2},{cy-9} {cx+5},{cy-9} C{cx+11},{cy-9} {cx+12},{cy+1} {cx},{cy+9} Z",WHITE)]
ill['il_welcome']=s
# hello (kenalan)
s=base_bg()
s+=[P(RR(64,52,132,74,22),NAVY,0.12),P(RR(60,46,132,74,22),G(60,46,192,120,(0,BLUE),(1,BLUED))),P("M88,116 L80,140 L108,118 Z",BLUED)]
s+=[P(C(100,83,7),WHITE),P(C(126,83,7),WHITE,0.8),P(C(152,83,7),WHITE,0.6)]
s+=[P(RR(150,104,116,66,22),NAVY,0.1),P(RR(146,98,116,66,22),WHITE),P("M236,158 L248,180 L220,162 Z",WHITE)]
cx,cy=204,131
s+=[P(f"M{cx},{cy+16} C{cx-22},{cy+2} {cx-20},{cy-16} {cx-9},{cy-16} C{cx-4},{cy-16} {cx},{cy-11} {cx},{cy-9} C{cx},{cy-11} {cx+4},{cy-16} {cx+9},{cy-16} C{cx+20},{cy-16} {cx+22},{cy+2} {cx},{cy+16} Z",ROSE)]
s+=[spark(232,56,10,SUN),spark(252,80,6,SKY)]
ill['il_hello']=s
# mindful: orang duduk bersila (lotus) bermeditasi di atas bunga teratai, dengan cahaya tenang & musik
PINK="#F9A8D4"; PINKL="#FBCFE8"; LAV="#C4B5FD"
s=[blob(160,112,108,SOFT), blob(160,116,84,ICE,0.55), spark(282,46,8,SUN), spark(40,170,6,SKY), P(C(52,44,5),SKY,0.35)]
s+=[P(C(160,96,88),SKY,0.07),P(C(160,96,68),SKY,0.10),P(C(160,96,48),WHITE,0.55),P(C(160,96,88),None,0.35,SKY,1.6)]
FIG0=len(s)
# teratai
def rot(d, sx, sy, ang, dx, dy):
    toks=re.findall(r'[MLCQZ]|-?\d*\.?\d+', d); nums=[]; out=''; buf=[]
    ca,sa=math.cos(math.radians(ang)),math.sin(math.radians(ang))
    res=[]; pend=[]
    for t in toks:
        if t in 'MLCQZ': res.append(t); continue
        pend.append(float(t))
        if len(pend)==2:
            x,y=pend[0]*sx,pend[1]*sy; pend=[]
            res.append(f(x*ca-y*sa+dx)+','+f(x*sa+y*ca+dy))
    return ' '.join(res).replace('M ','M').replace('C ','C').replace(' Z','Z')
PET="M0,0 C-0.5,-0.3 -0.4,-0.82 0,-1 C0.4,-0.82 0.5,-0.3 0,0 Z"
for ang,col,h,dx in [(-72,PINKL,46,-74),(72,PINKL,46,74),(-46,PINK,60,-58),(46,PINK,60,58),(-22,PINKL,62,-34),(22,PINKL,62,34)]:
    s+=[P(rot(PET,32,h,ang,160+dx,194),col)]
s+=[P(E(160,192,84,11),MINT,0.9),P(E(160,189,72,8),MINTL)]
# kaki bersila
s+=[P("M90,170 C90,150 122,142 160,147 C198,142 230,150 230,170 C230,181 200,185 160,183 C120,185 90,181 90,170 Z",G(90,142,230,185,(0,BLUED),(1,NAVY)))]
s+=[P("M118,166 C134,158 152,160 166,168",None,1,BLUE,3,),P(E(136,160,10,5.5),SKIN),P(E(186,160,10,5.5),SKIN)]
# badan
s+=[P("M136,94 C136,86 184,86 184,94 L193,150 C177,157 143,157 127,150 Z",G(127,86,193,156,(0,"#3B82F6"),(1,BLUED)))]
s+=[P("M150,88 L160,104 L170,88 Z",SKIN)]
# lengan ke lutut + tangan mudra
s+=[P("M139,98 C128,114 116,132 106,150",None,1,"#3B82F6",12),P("M181,98 C192,114 204,132 214,150",None,1,"#3B82F6",12)]
s+=[P(C(104,153,8),SKIN),P(C(216,153,8),SKIN),P(C(100,149,3.2),None,1,"#D4A27F",1.6),P(C(220,149,3.2),None,1,"#D4A27F",1.6)]
# kepala
s+=[P(RR(153,74,14,16,6),SKIN),P(C(160,60,20),SKIN),P(C(160,34,8.5),NAVY),P("M140,58 C139,40 181,38 180,58 C175,48 165,45 160,46 C153,45 145,48 140,58 Z",NAVY)]
s+=[P("M149,61 C151,64 155,64 157,61",None,1,NAVY,1.8),P("M163,61 C165,64 169,64 171,61",None,1,NAVY,1.8),P("M155,70 C158,72.5 162,72.5 165,70",None,1,ROSE,1.8),P(C(149,67,3.2),ROSE,0.25),P(C(171,67,3.2),ROSE,0.25)]
FIG1=len(s)
# not musik melayang
def note(x,y,sc,col):
    return [P(E(x,y,5.5*sc,4.2*sc),col),P(RR(x+4.2*sc,y-20*sc,2.2*sc,20*sc,1),col),P(f"M{f(x+6.4*sc)},{f(y-20*sc)} C{f(x+14*sc)},{f(y-17*sc)} {f(x+15*sc)},{f(y-11*sc)} {f(x+11*sc)},{f(y-7*sc)} C{f(x+12*sc)},{f(y-12*sc)} {f(x+10*sc)},{f(y-14*sc)} {f(x+6.4*sc)},{f(y-14*sc)} Z",col)]
s+=note(236,74,1.1,BLUED)+note(258,98,0.8,SKY)+note(82,84,0.9,LAV)
s+=[P(tf("M0,8 C0,-2 7,-8 16,-8 C16,1 9,8 0,8 Z",1,62,128,1),MINT,0.85),P(tf("M0,8 C0,-2 7,-8 16,-8 C16,1 9,8 0,8 Z",-1,262,140,1),MINT,0.85)]
ill['il_mindful']=s
ill['il_meditator']=[P(E(160,150,118,70),WHITE,0.06),P(E(160,150,92,56),WHITE,0.06)]+s[FIG0:FIG1]
# journal (sunrise + notebook)
s=base_bg()
s+=[P("M96,120 A64,64 0 0 1 224,120 Z",G(96,56,224,120,(0,SUN),(1,AMBER)),0.9)]
for i,a in enumerate(range(200,341,28)):
    r=math.radians(a); x1=160+math.cos(r)*76; y1=120+math.sin(r)*76; x2=160+math.cos(r)*94; y2=120+math.sin(r)*94
    s+=[P(f"M{f(x1)},{f(y1)} L{f(x2)},{f(y2)}",None,1,AMBER,5)]
s+=[P(RR(78,116,168,72,10),NAVY,0.14)]
s+=[P("M80,110 C110,104 140,106 160,116 L160,186 C140,176 110,174 80,180 Z",WHITE),P("M240,110 C210,104 180,106 160,116 L160,186 C180,176 210,174 240,180 Z",ICE)]
for k in range(4):
    y=128+k*12
    s+=[P(f"M94,{y-2+k} C112,{y-5+k} 130,{y-4+k} 148,{y+1+k}",None,1,GRAY,2.2),P(f"M174,{y+1+k} C190,{y-4+k} 208,{y-5+k} 226,{y-2+k}",None,1,BLUE,2.2,)]
s+=[P("M226,92 L246,72 L254,80 L234,100 Z",AMBER),P("M226,92 L234,100 L222,104 Z",SKIN),P("M246,72 L250,68 C252,66 255,66 257,68 L258,69 C260,71 260,74 258,76 L254,80 Z",ROSE)]
ill['il_journal']=s
# privacy
s=base_bg()
s+=phone(118,34,84,152)
s+=[P(tf(SHIELD,34,160,104),G(126,70,194,138,(0,BLUE),(1,BLUED)))]
s+=[P(RR(146,100,28,22,5),WHITE),P("M152,100 L152,93 C152,84 168,84 168,93 L168,100",None,1,WHITE,4.5),P(C(160,110,3.2),BLUED),P(RR(158.6,110,2.8,7,1.2),BLUED)]
s+=[P(C(222,70,18),MINT),P("M213,70 L219,76 L231,64",None,1,WHITE,4),P(C(96,150,15),ROSE,0.9),P("M90,144 L102,156 M102,144 L90,156",None,1,WHITE,3.5)]
ill['il_privacy']=s
# tasks (Eisenhower)
s=base_bg()
s+=[P(RR(98,38,128,156,16),NAVY,0.14),P(RR(94,32,128,156,16),WHITE),P(RR(132,24,52,18,8),BLUED),P(C(158,26,4),WHITE)]
cols=[ROSE,BLUE,AMBER,GRAY]
for i in range(4):
    x=106+(i%2)*56; y=54+(i//2)*62
    s+=[P(RR(x,y,48,52,10),cols[i],0.16),P(RR(x+8,y+10,14,14,4),cols[i])]
    if i<2: s+=[P(f"M{x+11},{y+17} L{x+14},{y+20} L{x+19},{y+14}",None,1,WHITE,2.4)]
    s+=[P(f"M{x+8},{y+34} L{x+40},{y+34}",None,1,cols[i],3),P(f"M{x+8},{y+42} L{x+30},{y+42}",None,0.6,cols[i],3)]
s+=[P(C(242,150,24),WHITE),P(C(242,150,24),None,1,BLUE,4),P("M242,136 L242,150 L252,156",None,1,NAVY,3.5)]
ill['il_tasks']=s
# habit (sprout pot + streak)
s=base_bg()
s+=[P("M132,120 L188,120 L180,172 C179,177 175,180 170,180 L150,180 C145,180 141,177 140,172 Z",G(132,120,188,180,(0,BLUE),(1,BLUED))),P(RR(126,112,68,14,6),NAVY)]
s+=[P(RR(157,62,6,52,3),MINT)]
s+=[P(tf(LEAF_L,70,158,80),G(110,40,160,90,(0,MINTL),(1,MINT))),P(tf(LEAF_R,64,162,70),G(160,30,200,80,(0,MINTL),(1,MINT))),P(tf(LEAF_R,40,160,100),MINTL)]
for i in range(7):
    x=86+i*25
    on=i<5
    s+=[P(C(x,200,8.5),MINT if on else WHITE),P(C(x,200,8.5),None,1,MINT if on else GRAY,2)]
    if on: s+=[P(f"M{x-3.5},{200} L{x-1},{202.8} L{x+4},{197}",None,1,WHITE,2)]
s+=[P("M236,96 C226,84 238,74 236,60 C250,70 256,86 248,98 C246,92 242,90 240,88 C242,94 240,98 236,96 Z",G(236,60,254,98,(0,SUN),(1,ROSE)))]
ill['il_habit']=s
# walk
s=base_bg()
s+=[P("M40,200 C110,170 150,170 170,140 C190,110 230,104 290,96",None,0.9,WHITE,26)]
s+=[P(C(250,58,20),SUN),P(RR(78,104,8,40,3),"#92400E"),P(C(82,98,22),MINT),P(C(70,108,14),MINTL),P(RR(246,130,7,34,3),"#92400E"),P(C(250,124,17),MINT)]
s+=[P(C(160,56,13),SKIN),P("M150,52 C150,40 172,40 172,52 C166,47 156,47 150,52 Z",NAVY)]
s+=[P("M160,72 L156,112",None,1,BLUE,14),P("M158,80 L140,98",None,1,BLUE,8),P("M158,80 L176,94",None,1,BLUE,8),P("M156,110 L144,144",None,1,NAVY,9),P("M156,110 L174,140",None,1,NAVY,9)]
s+=[P(RR(132,142,20,8,4),ROSE),P(RR(168,138,20,8,4),ROSE)]
for x,y in [(110,186),(124,178),(206,128),(220,122)]: s+=[P(E(x,y,4,6),NAVY,0.35)]
ill['il_walk']=s
# block (phone pause)
s=base_bg()
s+=phone(112,30,96,164,G(118,42,202,182,(0,ICE),(1,SOFT)))
s+=[P(C(160,108,30),G(130,78,190,138,(0,BLUE),(1,BLUED))),P(RR(149,94,7,28,3),WHITE),P(RR(164,94,7,28,3),WHITE)]
s+=[P(RR(128,150,64,7,3.5),GRAY,0.5),P(RR(136,162,48,7,3.5),GRAY,0.35)]
s+=[P(C(226,66,20),AMBER),P("M218,56 L234,56 L218,76 L234,76",None,1,WHITE,3),P(tf("M0,8 C0,-2 7,-8 16,-8 C16,1 9,8 0,8 Z",1.6,72,150),MINT)]
ill['il_block']=s
# doomscroll
s=base_bg()
s+=phone(112,30,96,164)
sp="M160,108 m0,0 a4,4 0 0 1 8,0 a8,8 0 0 1 -16,0 a12,12 0 0 1 24,0 a16,16 0 0 1 -32,0 a20,20 0 0 1 40,0 a24,24 0 0 1 -48,0"
s+=[P(sp,None,1,BLUE,4)]
s+=[P(C(222,150,24),ROSE),P(RR(212,146,20,8,4),WHITE),P(C(98,72,6),SKY,0.5),P(C(84,150,10),AMBER,0.5)]
ill['il_doom']=s
# trophy
s=base_bg()
s+=[P("M120,52 L200,52 L196,104 C194,124 178,136 160,136 C142,136 126,124 124,104 Z",G(120,52,200,136,(0,SUN),(1,AMBER)))]
s+=[P("M122,62 C100,62 98,96 126,102",None,1,AMBER,8),P("M198,62 C220,62 222,96 194,102",None,1,AMBER,8)]
s+=[P(RR(152,134,16,20,3),AMBER),P(RR(132,152,56,12,5),BLUED),P(RR(124,162,72,16,6),NAVY)]
s+=[P("M160,72 L165,84 L178,85 L168,93 L171,106 L160,99 L149,106 L152,93 L142,85 L155,84 Z",WHITE)]
s+=[spark(90,58,12,SUN),spark(236,74,9,SKY),spark(228,150,7,MINT),spark(84,140,7,ROSE)]
ill['il_trophy']=s
# insights
s=base_bg()
s+=[P(RR(76,40,172,140,18),NAVY,0.12),P(RR(72,34,172,140,18),WHITE)]
for i,(h,c) in enumerate([(40,SKY),(70,BLUE),(52,MINT),(92,BLUED)]):
    x=96+i*34; s+=[P(RR(x,150-h,22,h,6),c)]
s+=[P("M98,98 L138,74 L170,90 L222,52",None,1,AMBER,4),P(C(222,52,6),AMBER)]
s+=[P(C(236,152,22),WHITE),P(C(236,152,22),None,1,BLUED,6),P("M252,168 L268,184",None,1,BLUED,9)]
ill['il_insights']=s

for k,v in ill.items(): both(k,W,H,320,220,v)
print("ok", len(ill))

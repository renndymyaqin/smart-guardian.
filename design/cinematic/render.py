"""Adegan sinematik Smart Guardian (dirender prosedural, bebas hak cipta)."""
import numpy as np, sys, os
from PIL import Image, ImageDraw, ImageFilter
from scipy.ndimage import gaussian_filter
OUT = sys.argv[1]; os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(11)

def hexc(h): h=h.lstrip('#'); return np.array([int(h[i:i+2],16) for i in (0,2,4)],float)/255
def vgrad(H,W,stops):
    y=np.linspace(0,1,H)[:,None]; img=np.zeros((H,W,3))
    for i in range(len(stops)-1):
        a,ca=stops[i]; b,cb=stops[i+1]
        m=((y>=a)&(y<=b)).astype(float); k=np.clip((y-a)/max(b-a,1e-6),0,1)
        img+=m[...,None]*(hexc(ca)*(1-k[...,None])+hexc(cb)*k[...,None])
    return np.clip(img,0,1)
def ridge(W, base, amp, rough, seed):
    r=np.random.default_rng(seed); n=1
    pts=np.array([0.0,0.0])
    while len(pts)<W:
        new=np.zeros(len(pts)*2-1); new[::2]=pts
        new[1::2]=(pts[:-1]+pts[1:])/2+r.normal(0,amp/n,len(pts)-1)
        pts=new; n*=rough
    xs=np.linspace(0,len(pts)-1,W); return base+np.interp(xs,np.arange(len(pts)),pts)
def layer(img, top, color, alpha=1.0, blur=0):
    H,W,_=img.shape; y=np.arange(H)[:,None]
    m=(y>=top[None,:]).astype(float)
    if blur: m=gaussian_filter(m,blur)
    m*=alpha; img[:]=img*(1-m[...,None])+hexc(color)*m[...,None]
def glow(img,cx,cy,r,color,strength=1.0):
    H,W,_=img.shape; y,x=np.mgrid[0:H,0:W]; d=np.sqrt((x-cx)**2+(y-cy)**2)
    g=np.exp(-(d/r)**2)*strength; img[:]=1-(1-img)*(1-g[...,None]*hexc(color))
def rays(img,cx,cy,color,n=14,strength=0.35,seed=3,spread=(0,3.1416)):
    H,W,_=img.shape; y,x=np.mgrid[0:H,0:W]; ang=np.arctan2(y-cy,x-cx); d=np.sqrt((x-cx)**2+(y-cy)**2)
    r=np.random.default_rng(seed); m=np.zeros((H,W))
    for _ in range(n):
        a=r.uniform(*spread); w=r.uniform(0.02,0.06)
        m+=np.exp(-((np.angle(np.exp(1j*(ang-a))))/w)**2)*r.uniform(.4,1)
    m=gaussian_filter(m,6)*np.exp(-d/(W*0.9))*strength
    img[:]=1-(1-img)*(1-np.clip(m,0,1)[...,None]*hexc(color))
def fog(img,y0,y1,color,alpha):
    H,W,_=img.shape; y=np.arange(H)[:,None]; k=np.clip(1-np.abs(y-(y0+y1)/2)/((y1-y0)/2),0,1)**1.5*alpha
    img[:]=img*(1-k[...,None])+hexc(color)*k[...,None]
def finish(img,name,size,vig=0.45,grain=0.025):
    H,W,_=img.shape; y,x=np.mgrid[0:H,0:W]; d=np.sqrt(((x-W/2)/(W/2))**2+((y-H/2)/(H/2))**2)
    img*= (1-vig*np.clip(d-0.55,0,1)**1.6)[...,None]
    img+=rng.normal(0,grain,img.shape)
    im=Image.fromarray((np.clip(img,0,1)*255).astype(np.uint8)).resize(size,Image.LANCZOS)
    im.save(os.path.join(OUT,name+'.webp'),quality=82,method=6); im.save(os.path.join(OUT,name+'.jpg'),quality=86)
def sil(img, draw_fn, color, scale=4):
    """Gambar siluet dengan antialias (render 4x lalu kecilkan)."""
    H,W,_=img.shape; big=Image.new('L',(W*scale,H*scale),0); d=ImageDraw.Draw(big); draw_fn(d,scale)
    m=np.asarray(big.resize((W,H),Image.LANCZOS),float)/255
    img[:]=img*(1-m[...,None])+hexc(color)*m[...,None]
def particles(img,n,color,rmin,rmax,ymin=0,ymax=1,alpha=.5,seed=5,blur=1.5):
    H,W,_=img.shape; r=np.random.default_rng(seed); m=Image.new('L',(W,H),0); d=ImageDraw.Draw(m)
    for _ in range(n):
        x=r.uniform(0,W); y=r.uniform(ymin*H,ymax*H); s=r.uniform(rmin,rmax); a=int(255*r.uniform(.3,1)*alpha)
        d.ellipse([x-s,y-s,x+s,y+s],fill=a)
    m=np.asarray(m.filter(ImageFilter.GaussianBlur(blur)),float)/255
    img[:]=1-(1-img)*(1-m[...,None]*hexc(color))
import subprocess, io
def svg_rgba(svg, w, h):
    r=subprocess.run(["rsvg-convert","-w",str(int(w)),"-h",str(int(h))],input=svg.encode(),capture_output=True,check=True)
    return np.asarray(Image.open(io.BytesIO(r.stdout)).convert('RGBA'),float)/255
def put_svg(img, body, vb, x, y, w, h, color=None):
    """Tempel SVG (vb='0 0 W H') di kotak x,y,w,h. color=None → pakai warna SVG sendiri."""
    fill = f' fill="{color}"' if color else ''
    svg=f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{vb}" width="{int(w)}" height="{int(h)}"><g{fill}>{body}</g></svg>'
    a=svg_rgba(svg,w,h); H,W,_=img.shape
    x0,y0=int(x),int(y); x1,y1=min(W,x0+a.shape[1]),min(H,y0+a.shape[0])
    sub=a[:y1-y0,:x1-x0]; al=sub[...,3:4]
    img[y0:y1,x0:x1]=img[y0:y1,x0:x1]*(1-al)+sub[...,:3]*al
P_RAISE='<circle cx="50" cy="20" r="11"/><path d="M44,33 C40,35 36,36 33,34 L19,8 C17,3 11,5 13,10 L26,42 C28,47 32,50 36,52 L36,95 C36,100 35,105 35,110 L33,194 C33,200 41,200 42,194 L48,122 L52,122 L58,194 C59,200 67,200 67,194 L65,110 C65,105 64,100 64,95 L64,52 C68,50 72,47 74,42 L87,10 C89,5 83,3 81,8 L67,34 C64,36 60,35 56,33 Z"/>'
P_MEDIT='<circle cx="60" cy="19" r="13"/><rect x="55" y="28" width="10" height="10"/><path d="M48,35 C40,37 34,44 33,54 L30,80 C22,84 10,92 8,104 C6,112 14,117 24,117 L96,117 C106,117 114,112 112,104 C110,92 98,84 90,80 L87,54 C86,44 80,37 72,35 C67,39 53,39 48,35 Z"/>'
P_HUG='<circle cx="38" cy="18" r="13"/><path d="M31,26 L45,28 L44,40 L28,38 Z"/><path d="M30,32 C21,40 18,58 20,78 C21,94 26,108 32,118 L98,118 C103,118 105,113 101,109 L86,96 C92,82 91,62 82,52 C76,45 64,45 57,51 L52,44 C48,38 40,32 30,32 Z"/>'
P_CLIMB='<circle cx="60" cy="22" r="11"/><path d="M27,47 C27,41 31,38 37,38 L49,40 L47,100 L33,100 C29,100 27,96 27,92 Z"/><path d="M51,36 C61,36 69,42 71,52 L75,92 C76,98 73,104 69,106 L85,140 L97,170 C99,176 93,180 89,174 L73,141 L61,119 L49,150 L35,192 C33,198 25,196 27,190 L39,140 L47,104 C43,98 43,90 45,84 L47,52 C47,44 47,38 51,36 Z"/><path d="M78,74 L84,72 L99,197 L95,198 Z"/>'
P_LIE='<circle cx="20" cy="42" r="11"/><path d="M30,38 C44,34 72,35 96,39 C106,41 113,39 120,32 L139,14 C143,10 150,12 150,17 L146,37 L180,50 C186,53 186,60 180,60 L30,60 C23,60 21,50 30,38 Z"/><path d="M14,33 C10,22 22,16 30,22 L42,35 L37,38 L28,28 C24,25 20,28 22,33 Z"/>'
P_SPROUT='<defs><linearGradient id="l" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#D9F99D"/><stop offset="0.6" stop-color="#4ADE80"/><stop offset="1" stop-color="#15803D"/></linearGradient></defs><path d="M50,200 C51,165 46,135 50,104" fill="none" stroke="#4ADE80" stroke-width="5" stroke-linecap="round"/><path d="M50,106 C34,106 14,96 7,72 C30,69 47,82 50,106 Z" fill="url(#l)"/><path d="M51,98 C56,71 77,54 103,53 C101,80 80,97 51,98 Z" fill="url(#l)"/><path d="M50,106 C38,98 22,86 12,74" fill="none" stroke="#166534" stroke-width="1.2" opacity="0.6"/><path d="M52,97 C66,86 82,70 98,57" fill="none" stroke="#166534" stroke-width="1.2" opacity="0.6"/>'
def pine(d,x,yb,h,s):
    w=h*0.42
    for k in range(4):
        t=yb-h*k*0.22; ww=w*(1-k*0.2)
        d.polygon([(x*s,(t-h*0.42)*s),((x-ww/2)*s,t*s),((x+ww/2)*s,t*s)],fill=255)
    d.rectangle([(x-h*0.03)*s,(yb-h*0.05)*s,(x+h*0.03)*s,(yb+h*0.05)*s],fill=255)

# ---------- manusia (siluet) ----------
def standing(d,x,yb,h,s,arms_up=False):
    hr=h*0.065; hy=yb-h+hr
    d.ellipse([(x-hr)*s,(hy-hr)*s,(x+hr)*s,(hy+hr)*s],fill=255)
    sh=hy+hr*1.4
    d.polygon([((x-h*0.11)*s,(sh+h*0.03)*s),((x+h*0.11)*s,(sh+h*0.03)*s),((x+h*0.085)*s,(yb-h*0.45)*s),((x-h*0.085)*s,(yb-h*0.45)*s)],fill=255)
    d.ellipse([(x-h*0.11)*s,(sh)*s,(x+h*0.11)*s,(sh+h*0.08)*s],fill=255)
    for sx in (-1,1):
        d.line([((x+sx*0.05*h)*s,(yb-h*0.46)*s),((x+sx*0.07*h)*s,yb*s)],fill=255,width=int(h*0.075*s))
        if arms_up: d.line([((x+sx*0.1*h)*s,(sh+h*0.05)*s),((x+sx*0.26*h)*s,(hy-h*0.12)*s)],fill=255,width=int(h*0.055*s))
        else: d.line([((x+sx*0.11*h)*s,(sh+h*0.05)*s),((x+sx*0.13*h)*s,(yb-h*0.48)*s)],fill=255,width=int(h*0.05*s))
def sitting(d,x,yb,h,s,lean=0):
    hr=h*0.11; hy=yb-h+hr
    d.ellipse([(x-hr+lean)*s,(hy-hr)*s,(x+hr+lean)*s,(hy+hr)*s],fill=255)
    d.polygon([((x-h*0.17+lean)*s,(hy+hr*1.3)*s),((x+h*0.17+lean)*s,(hy+hr*1.3)*s),((x+h*0.2)*s,(yb-h*0.18)*s),((x-h*0.2)*s,(yb-h*0.18)*s)],fill=255)
    d.ellipse([(x-h*0.4)*s,(yb-h*0.26)*s,(x+h*0.4)*s,(yb+h*0.02)*s],fill=255)
def climber(d,x,yb,h,s):
    hr=h*0.07; hy=yb-h+hr; lx=x-h*0.08
    d.ellipse([(lx-hr)*s,(hy-hr)*s,(lx+hr)*s,(hy+hr)*s],fill=255)
    d.polygon([((lx-h*0.1)*s,(hy+hr*1.4)*s),((lx+h*0.12)*s,(hy+hr*1.4)*s),((x+h*0.06)*s,(yb-h*0.42)*s),((x-h*0.1)*s,(yb-h*0.42)*s)],fill=255)
    d.rounded_rectangle([(lx-h*0.2)*s,(hy+hr*1.3)*s,(lx-h*0.05)*s,(yb-h*0.5)*s],radius=int(h*0.04*s),fill=255)  # ransel
    d.line([((x-h*0.04)*s,(yb-h*0.44)*s),((x+h*0.16)*s,(yb-h*0.18)*s),((x+h*0.2)*s,yb*s)],fill=255,width=int(h*0.07*s),joint='curve')
    d.line([((x-h*0.06)*s,(yb-h*0.44)*s),((x-h*0.14)*s,yb*s)],fill=255,width=int(h*0.07*s))
    d.line([((lx+h*0.08)*s,(hy+hr*2)*s),((x+h*0.28)*s,(yb-h*0.62)*s)],fill=255,width=int(h*0.05*s))
    d.line([((x+h*0.28)*s,(yb-h*0.66)*s),((x+h*0.32)*s,yb*s)],fill=255,width=int(h*0.025*s))  # tongkat

W,H=1600,1000
# 1. FAJAR — harapan baru: orang berdiri di puncak menyambut matahari (figur di kanan atas, area bawah untuk teks)
img=vgrad(H,W,[(0,'#1E1B4B'),(0.3,'#7C3AED'),(0.5,'#F472B6'),(0.62,'#FDBA74'),(1,'#FDE68A')])
sx,sy=W*0.42,H*0.5
glow(img,sx,sy,W*0.45,'#FDBA74',0.55); glow(img,sx,sy,W*0.12,'#FFF7ED',1.0); glow(img,sx,sy,W*0.04,'#FFFFFF',1)
rays(img,sx,sy,'#FFEDD5',16,0.18,spread=(3.3,6.1))
for i,(base,amp,col,al) in enumerate([(0.5,80,'#C084FC',0.55),(0.58,100,'#9D4EDD',0.75),(0.68,110,'#5B21B6',0.9)]):
    layer(img,ridge(W,base*H,amp,1.7,10+i),col,al,1.2); fog(img,base*H-20,base*H+120,'#FBCFE8',0.18)
xs=np.arange(W); cliff=H*0.5+((xs-W*0.76)/(W*0.16))**2*55+ridge(W,0,8,1.9,77)
layer(img,cliff,'#1E1035',1,1)
layer(img,ridge(W,0.86*H,40,1.8,40),'#140B26',1,1)
fx=int(W*0.76); put_svg(img,P_RAISE,'0 0 100 200',fx-50,cliff[fx]-196,100,200,'#1E1035')
particles(img,70,'#FFE4E6',1,3,0.1,0.6,0.6,7)
finish(img,'cine_fajar',(1080,675))

# 1b. versi potret untuk splash
Hp,Wp=1920,1080
img=vgrad(Hp,Wp,[(0,'#0B1F4D'),(0.3,'#3730A3'),(0.55,'#C026D3'),(0.72,'#F472B6'),(0.85,'#FDBA74'),(1,'#FDE68A')])
sx,sy=Wp*0.5,Hp*0.7
glow(img,sx,sy,Wp*0.6,'#FDBA74',0.55); glow(img,sx,sy,Wp*0.15,'#FFF7ED',1); glow(img,sx,sy,Wp*0.05,'#FFFFFF',1)
rays(img,sx,sy,'#FFEDD5',18,0.2,spread=(3.2,6.2),seed=8)
for i,(base,amp,col,al) in enumerate([(0.7,80,'#C084FC',0.55),(0.76,90,'#7E22CE',0.8),(0.84,90,'#4C1D95',0.95)]):
    layer(img,ridge(Wp,base*Hp,amp,1.7,20+i),col,al,1.2); fog(img,base*Hp-20,base*Hp+140,'#FBCFE8',0.18)
xs=np.arange(Wp); top=Hp*0.9+np.abs(xs-Wp*0.5)*0.18+np.sin(xs/30)*4
layer(img,top,'#1A0B2E',1,1)
put_svg(img,P_MEDIT,'0 0 120 120',Wp*0.5-80,Hp*0.9-152,160,160,'#1A0B2E')
particles(img,140,'#FFFFFF',0.8,2.4,0,0.45,0.7,9,0.8)
finish(img,'cine_splash',(1080,1920),vig=0.5)

# 2. TUNAS — growth mindset: tunas menembus tanah retak di bawah cahaya
img=vgrad(H,W,[(0,'#052E16'),(0.45,'#065F46'),(0.75,'#0F766E'),(1,'#022C22')])
glow(img,W*0.5,-H*0.05,W*0.6,'#FEF3C7',0.6)
rays(img,W*0.5,-H*0.1,'#FEF9C3',12,0.32,seed=4,spread=(0.9,2.25))
ground=H*0.72+np.sin(np.arange(W)/90)*10+ridge(W,0,14,1.9,5)
layer(img,ground,'#1C1917',1,1.5)
fog(img,H*0.66,H*0.8,'#A7F3D0',0.12)
put_svg(img,P_SPROUT,'0 0 110 200',W*0.5-130,H*0.73-470,260,473)
glow(img,W*0.5,H*0.47,W*0.16,'#D9F99D',0.3)
for k in range(9):
    x=W*0.5+rng.normal(0,160); y=H*0.73+rng.uniform(4,40); r=rng.uniform(6,22)
    sil(img,lambda d,s,x=x,y=y,r=r: d.ellipse([(x-r)*s,(y-r*0.6)*s,(x+r)*s,(y+r*0.6)*s],fill=255),'#292524')
particles(img,120,'#FEF9C3',1,3.5,0.05,0.7,0.7,12)
finish(img,'cine_tunas',(1080,675))

# 3. PENDAKI — ketekunan: mendaki menuju puncak berbendera saat senja berbintang
img=vgrad(H,W,[(0,'#020617'),(0.4,'#1E3A8A'),(0.7,'#6366F1'),(0.88,'#F9A8D4'),(1,'#FDBA74')])
particles(img,260,'#FFFFFF',0.6,1.8,0,0.45,0.9,21,0.6)
glow(img,W*0.78,H*0.2,W*0.05,'#FFFFFF',0.9); glow(img,W*0.78,H*0.2,W*0.2,'#C7D2FE',0.3)
layer(img,ridge(W,0.62*H,120,1.7,31),'#4338CA',0.6,1); fog(img,H*0.6,H*0.8,'#F9A8D4',0.2)
xs=np.arange(W); peak=H*0.3+np.abs(xs-W*0.7)**1.08*0.55+np.abs(ridge(W,0,70,1.55,33))
layer(img,peak,'#1E1B4B',1,1)
fog(img,H*0.75,H*1.0,'#A5B4FC',0.18)
def flag(d,s):
    x=int(np.argmin(peak)); y=peak[x]+2
    d.line([(x*s,y*s),(x*s,(y-90)*s)],fill=255,width=int(5*s)); d.polygon([(x*s,(y-90)*s),((x+60)*s,(y-75)*s),(x*s,(y-60)*s)],fill=255)
sil(img,flag,'#FDE68A')
path_y=lambda x: peak[int(x)]
cx=W*0.5
put_svg(img,P_CLIMB,'0 0 100 200',cx-40,path_y(cx)-150,80,160,'#0F0A2E')
for k in range(9):
    x=W*0.5-30-k*38; y=path_y(x)+6
    sil(img,lambda d,s,x=x,y=y: d.ellipse([(x-5)*s,(y-3)*s,(x+5)*s,(y+3)*s],fill=255),'#A5B4FC')
finish(img,'cine_pendaki',(1080,675))

# 4. SENJA — jeda: duduk di bawah pohon tepi danau, HP diletakkan
img=vgrad(H,W,[(0,'#1E3A8A'),(0.35,'#F97316'),(0.55,'#FDBA74'),(0.58,'#FDE68A')])
glow(img,W*0.4,H*0.5,W*0.35,'#FB923C',0.5); glow(img,W*0.4,H*0.53,W*0.06,'#FFF7ED',1)
layer(img,ridge(W,0.52*H,40,1.7,41),'#7C2D12',0.75,1)
hor=int(H*0.56)
sky=img[:hor].copy()
refl=sky[::-1][:H-hor]; refl=np.vstack([refl,np.repeat(refl[-1:],max(0,H-hor-len(refl)),0)])[:H-hor]
yy=np.arange(H-hor)[:,None]; shift=(np.sin(yy/3.0+np.arange(W)[None,:]/60)*4*(yy/(H-hor))).astype(int)
idx=np.clip(np.arange(W)[None,:]+shift,0,W-1); refl=refl[np.arange(H-hor)[:,None],idx]
img[hor:]=refl*0.55+hexc('#1E3A8A')*0.2
for i in range(40):
    y=hor+int(rng.uniform(5,H-hor-5)); x0=rng.uniform(W*0.25,W*0.55); L=rng.uniform(30,140)
    img[y:y+2,int(x0):int(x0+L)]=np.minimum(1,img[y:y+2,int(x0):int(x0+L)]+0.25)
xs=np.arange(W); shore=H*0.6+np.maximum(0,W*0.64-xs)**1.6*0.012+ridge(W,0,5,1.9,9)
layer(img,shore,'#1C1308',1,1)
def tree(d,s):
    x=W*0.86; yb=H*0.6
    d.line([(x*s,yb*s),((x-10)*s,(yb-260)*s)],fill=255,width=int(26*s))
    d.line([((x-8)*s,(yb-180)*s),((x-90)*s,(yb-260)*s)],fill=255,width=int(10*s))
    for cx,cy,r in [(x-20,yb-330,120),(x-140,yb-280,90),(x+70,yb-290,95),(x-60,yb-400,90),(x+20,yb-420,80),(x-200,yb-250,60)]:
        d.ellipse([(cx-r)*s,(cy-r*0.8)*s,(cx+r)*s,(cy+r*0.8)*s],fill=255)
sil(img,tree,'#1C1308')
put_svg(img,P_HUG,'0 0 120 120',W*0.68-60,H*0.6-112,120,120,'#1C1308')
def phone(d,s):
    x=W*0.75; y=H*0.6-2
    d.rounded_rectangle([(x-14)*s,(y-6)*s,(x+14)*s,(y)*s],radius=int(2*s),fill=255)
sil(img,phone,'#38BDF8')
particles(img,50,'#FFEDD5',1,2.5,0.3,0.65,0.6,44)
finish(img,'cine_senja',(1080,675))

# 5. HUTAN CAHAYA — tenang: hutan pinus dengan berkas cahaya
img=vgrad(H,W,[(0,'#ECFCCB'),(0.4,'#86EFAC'),(0.75,'#166534'),(1,'#052E16')])
glow(img,W*0.6,H*0.05,W*0.5,'#FEF9C3',0.7)
for depth,(n,hmin,hmax,col,base) in enumerate([(26,260,420,'#4D7C0F',0.62),(18,380,560,'#365314',0.72),(12,520,760,'#1A2E05',0.85),(7,750,1000,'#0C1A02',1.02)]):
    r=np.random.default_rng(60+depth)
    def forest(d,s,n=n,hmin=hmin,hmax=hmax,base=base,r=r):
        for _ in range(n): pine(d,r.uniform(-50,W+50),H*base,r.uniform(hmin,hmax),s)
    sil(img,forest,col)
    fog(img,H*(base-0.25),H*base,'#D9F99D',0.18)
rays(img,W*0.6,-H*0.2,'#FEF9C3',10,0.65,seed=6,spread=(1.1,2.2))
particles(img,160,'#FEF9C3',1,3,0.1,0.95,0.8,66)
finish(img,'cine_hutan',(1080,675))

# 6. BINTANG — malam: berbaring di rumput menatap bintang, HP disimpan
img=vgrad(H,W,[(0,'#020617'),(0.5,'#0B1F4D'),(0.8,'#1E3A8A'),(1,'#312E81')])
particles(img,520,'#FFFFFF',0.5,1.6,0,0.8,0.95,77,0.5)
m=np.zeros((H,W)); y,x=np.mgrid[0:H,0:W]
band=np.exp(-((y-(H*0.9-x*0.5))/90.0)**2); m=gaussian_filter(band*rng.random((H,W)),3)*1.6
img[:]=1-(1-img)*(1-np.clip(m,0,1)[...,None]*hexc('#C7D2FE')*0.6)
glow(img,W*0.2,H*0.18,W*0.04,'#FFFFFF',1); glow(img,W*0.2,H*0.18,W*0.15,'#93C5FD',0.25)
hill=H*0.8+ridge(W,0,12,1.9,80)-np.sin(np.arange(W)/W*3.14)*40
layer(img,hill,'#0A1024',1,1)
def lying(d,s):
    x=W*0.55; y=H*0.8-50-6
    d.ellipse([(x-26)*s,(y-24)*s,(x+26)*s,(y+24)*s],fill=255)
    d.rounded_rectangle([(x+18)*s,(y-14)*s,(x+180)*s,(y+22)*s],radius=int(16*s),fill=255)
    d.line([((x+170)*s,(y+10)*s),((x+290)*s,(y-10)*s)],fill=255,width=int(26*s))
    d.line([((x+170)*s,(y+14)*s),((x+300)*s,(y+18)*s)],fill=255,width=int(26*s))
    d.line([((x+40)*s,(y-6)*s),((x-30)*s,(y-60)*s)],fill=255,width=int(16*s))
hx=int(W*0.55); put_svg(img,P_HUG,'0 0 120 120',hx-80,hill[hx]-152,160,160,'#0A1024')
glow(img,W*0.62,hill[int(W*0.62)]-4,16,'#38BDF8',0.4)
for _ in range(10):
    xx,yy=rng.uniform(0,W),rng.uniform(H*0.55,H*0.78); glow(img,xx,yy,6,'#FDE68A',0.9)
finish(img,'cine_bintang',(1080,675))
print('done')

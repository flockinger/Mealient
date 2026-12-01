import sys, numpy as np
from PIL import Image, ImageDraw
src, out = sys.argv[1], sys.argv[2]
im = np.asarray(Image.open(src).convert('RGB')).astype(float)
dist = (255 - im).max(axis=2)            # 0 = white
mask = dist > 40
ys, xs = np.where(mask)
y0,y1,x0,x1 = ys.min(), ys.max(), xs.min(), xs.max()
print('bbox', x0,y0,x1,y1)
crop = im[y0:y1+1, x0:x1+1]; d = dist[y0:y1+1, x0:x1+1]
alpha = np.clip(d*3, 0, 255)
rgba = np.dstack([crop, alpha]).astype(np.uint8)
logo = Image.fromarray(rgba, 'RGBA')
# monochrome: orange (hat) opaque, red + white transparent
r,g,b = crop[...,0],crop[...,1],crop[...,2]
orange = (r>200)&(g>100)&(b<120)&(g-b>60)
mono = np.zeros(crop.shape[:2]+(4,), np.uint8); mono[...,:3]=255; mono[...,3]=np.where(orange,255,0)
mono = Image.fromarray(mono,'RGBA')
N=432; frac=float(sys.argv[3]) if len(sys.argv)>3 else 0.5
def place(img):
    w,h=img.size; s=frac*N/max(w,h); img=img.resize((round(w*s),round(h*s)), Image.LANCZOS)
    c=Image.new('RGBA',(N,N),(0,0,0,0)); c.paste(img,((N-img.width)//2,(N-img.height)//2),img); return c
fg=place(logo); fg.save(out+'/ic_launcher_foreground_logo.png')
place(mono).save(out+'/ic_launcher_monochrome_logo.png')
# previews: circle and squircle-ish with white bg
for name,shape in (('circle',lambda dr:dr.ellipse((0,0,N-1,N-1),fill=255)),('square',lambda dr:dr.rounded_rectangle((0,0,N-1,N-1),radius=90,fill=255))):
    bg=Image.new('RGBA',(N,N),(255,255,255,255)); bg.alpha_composite(fg)
    m=Image.new('L',(N,N),0); shape(ImageDraw.Draw(m))
    prev=Image.new('RGBA',(N,N),(60,60,60,255)); prev.paste(bg,(0,0),m)
    # crop to visible 72/108 area
    k=int(N*18/108); prev.crop((k,k,N-k,N-k)).save(out+f'/preview_{name}.png')

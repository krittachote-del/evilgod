# Generates the 3D Sogetsu model and its palette texture
import json, struct, zlib, math
cols=[(232,240,255),(120,150,230),(30,30,60),(150,12,24),(225,170,50),(255,60,60),(14,10,18),(80,90,160)]
def png(path):
    rows=b''
    for y in range(16):
        rows+=b'\0'+b''.join(bytes(int(c*(1 if y%4 else .82)) for c in cols[x//2])+b'\xff' for x in range(16))
    chunk=lambda t,d:struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d))
    open(path,'wb').write(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',16,16,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(rows))+chunk(b'IEND',b''))
els=[]
def box(x,y,z,w,h,d,c):
    uv=[c*2+.2,0,c*2+1.8,16]
    els.append({"from":[round(x,2),round(y,2),round(z,2)],"to":[round(x+w,2),round(y+h,2),round(z+d,2)],
      "faces":{f:{"uv":uv,"texture":"#t"} for f in ("north","south","east","west","up","down")}})
for i in range(9): box(7.3,-1+i,7.3,1.4,1,1.4,3 if i%2 else 6)          # wrapped grip
box(7,-2.2,7,2,1.2,2,4)                                                  # pommel
for i in range(-8,9):                                                     # crescent guard
    box(7.75+i*.5,8+(i*i)*.035,7.2,.5,1.1-abs(i)*.07,1.6,4)
box(7.4,8.4,7,1.2,1.2,2,5)                                               # gem
n=44
for i in range(n):                                                        # curved blade
    k=i/n; off=math.sin(k*math.pi*.6)*-2.6*k; w=2.2*(1-k**4)+.25; y=9.2+i*.5
    x=8-w/2+off
    box(x,y,7.75,w*.3,.52,.5,0); box(x+w*.3,y,7.65,w*.5,.52,.7,1); box(x+w*.8,y,7.75,w*.2,.52,.5,2)
    if i%5==2 and k<.8: box(x+w*.45,y,7.6,.35,1,.8,5)                     # runes
def t(r,tr,s): return {"rotation":r,"translation":tr,"scale":[s]*3}
m={"textures":{"t":"evilgod:item/sogetsu","particle":"evilgod:item/sogetsu"},"elements":els,"display":{
 "thirdperson_righthand":t([0,-90,0],[0,5,1],.9),"thirdperson_lefthand":t([0,90,0],[0,5,1],.9),
 "firstperson_righthand":t([0,-90,15],[1,4,1],.65),"firstperson_lefthand":t([0,90,-15],[1,4,1],.65),
 "gui":t([0,0,-45],[0,-2,0],.55),"ground":t([0,0,0],[0,3,0],.5),"fixed":t([0,0,-45],[0,0,0],.6)}}
json.dump(m,open('src/main/resources/assets/evilgod/models/item/sogetsu.json','w'),separators=(',',':'))
png('src/main/resources/assets/evilgod/textures/item/sogetsu.png')
print(len(els))

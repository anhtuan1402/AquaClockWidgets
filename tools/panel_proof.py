"""Render design proofs and a bilingual index of actual panel specs, without a phone.
The labels, layout weights and vector sketches are review aids. No forecast is live.
Run with a private output folder. No image is used as a clock or in the APK.
"""
from pathlib import Path
import sys, re, calendar
import xml.etree.ElementTree as ET
from html import escape

root = Path(__file__).resolve().parents[1]
out = Path(sys.argv[1])
out.mkdir(exist_ok=True, parents=True)
source = (root/'app/src/main/java/com/aqua/clockwidgets/PanelCatalog.kt').read_text()
specs = re.findall(r'LayoutSpec\("(\w+)", R.string.(\w+), Collection.(\w+), Pattern.(\w+), listOf\(([^)]*)\)', source)
assert len(specs) == len({x[0] for x in specs}) == 64
def names(suffix):
    return {x.attrib["name"]:x.text for x in ET.parse(root/f'app/src/main/res/values{suffix}/strings.xml').getroot()}
en,vi=names(''),names('-vi')
index=['# Weather, calendar and smart panels','',
       'The 76 earlier faces retain their IDs. These 64 additions use the same editor and rendering entry point. Rows may collapse on compact hosts. Weather data is optional.','',
       '| ID | English | Tiếng Việt | Layout | Default order |','|---|---|---|---|---|']
for key,res,group,style,parts in specs:
    index.append(f"| {key} | {en[res]} | {vi[res]} | {style.lower()} | {parts.replace('Module.', '').lower()} |")
(out/'panels.md').write_text('\n'.join(index)+'\n')
colors=re.findall(r'listOf\(0xff(\w{6}),0xff(\w{6}),0xff(\w{6})\)',source)
assert len(colors)==5

def title(x,y,value,z,fill='#fff',weight=600):
    return f'<text text-anchor="middle" x="{x}" y="{y+z*.34}" font-family="DejaVu Sans" font-size="{z}" font-weight="{weight}" fill="{fill}">{escape(str(value))}</text>'
def rect(x,y,w,h,fill,r=14):
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}"/>'
def icon(x,y,size,code=2,family=0,night=False):
    def color(t):
        if family==1: return 'fill="none" stroke="#f4faff" stroke-width="4.5"'
        return 'fill="'+(('#f8faff' if family==3 else '#'+t) if family else 'url(#p'+t+')')+'"'
    s=f'<g transform="translate({x-size/2} {y-size/2}) scale({size/100})" stroke-linecap="round" stroke-linejoin="round">'
    if code<3 or night:
        s+= '<g transform="'+('translate(50 50)' if not code else 'translate(35 35) scale(.73)')+'">'
        if night:
            s+='<path d="M9 -34 C-46 -31 -39 54 29 24 C4 23 -12 -11 9 -34Z" '+color('989bf5')+'/><path d="M21 -19V-7 M15 -13H27" stroke="white" stroke-width="4"/>'
        else:
            s+='<circle r="25" '+color('ff9718')+'/>'
            s+=''.join(f'<path transform="rotate({a})" d="M0 34V42" stroke="'+('#ffb42a' if family in (0,2) else 'white')+'" stroke-width="5"/>' for a in range(0,360,45))
        s+='</g>'
    if code:
        s+='<path transform="translate(0 '+('-10' if code>=45 else '0')+')" d="M24 75 C2 75 0 44 26 42 C30 13 73 11 76 45 C100 45 99 75 77 75Z" '+color('7996bd' if code>=51 else '9ccbea')+'/>'
        if code>=95: s+='<path d="M48 48L34 74H48L43 96L69 63H55L64 48Z" '+color('ffba25')+'/>'
        elif code>=45:
            line='M14 76H72 M34 87H85' if code<51 else ('M18 81h14 M25 74v14 M42 86h14 M49 79v14 M66 81h14 M73 74v14' if code==71 else ' '.join(f'M{i} 74l-5 15' for i in range(29,78,12 if code==65 else 24)))
            s+=f'<path d="{line}" stroke="'+('#66d0ff' if family in (0,2) else 'white')+'" stroke-width="5"/>'
    return s+'</g>'

def sheet(name,w,h):
    s=f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}"><defs>'
    for a,b,n in [(a,b,str(i)) for i,(a,b,_) in enumerate(colors)]+[('ffee8a' if t.startswith('ff') else 'faffff',t,'p'+t) for t in ['ff9718','989bf5','7996bd','9ccbea','ffba25']]:
        s+=f'<linearGradient id="{n}" x2="75%" y2="100%"><stop stop-color="#{a}"/><stop offset="1" stop-color="#{b}"/></linearGradient>'
    return s+'</defs>'+rect(0,0,w,h,'#0b1322',0)+title(w/2,42,name,32)+title(w/2,83,'BẢN MINH HỌA   /   DỮ LIỆU GIẢ LẬP   /   KHÔNG PHẢI ẢNH CHỤP ANDROID',14,'#8caacc')

s=sheet('Aqua   /   Biểu tượng thời tiết',1220,1010)
for i in range(8):
    s+=title(96,166+104*i,['Kính','Nét mảnh','Màu phẳng','Đơn sắc'][i//2],18)
    s+=title(96,194+104*i,'Đêm' if i%2 else 'Ngày',14,'#9fc2e6')
    for j,k in enumerate([0,2,3,45,61,65,71,95]):
        s+=icon(240+128*j,180+104*i,92,k,i//2,bool(i%2))
(out/'icons.svg').write_text(s+'</svg>')
def cell(part,x,y,w,h,style,accent,key):
    cx,cy=x+w/2,y+h/2
    def txt(v):return title(cx,cy,v,min(h*.59,w/(len(v)*.74)),accent if part in ['LUNAR','CITY'] else '#ffffff')
    if part=='WEATHER':
        if style=='HERO': return txt('24°')
        z=min(w*.39,h*.84)
        return icon(cx-w*.22,cy,z)+title(cx+w*.19,cy,'24°',min(h*.62,w*.26))
    if part in ['HOURLY','DAILY','RANGE','RAIN']:
        n=6 if part in ['HOURLY','RAIN'] else 5
        bits=''
        for i in range(n):
            xx=x+(i+.5)*w/n
            z=min(h*.19,w/n*.24)
            bits+=title(xx,y+.15*h,(str(12+i)+'h' if n==6 else ['CN','T2','T3','T4','T5'][i]),z,accent)
            if part in ['RAIN','RANGE']:
                height=h*[.15,.34,.28,.41,.22,.11][i]
                bits+=rect(xx-4,y+.7*h-height,8,height,accent,4)
            elif style=='CURVE':
                cy2=y+h*[.64,.56,.42,.34,.42,.59][i]
                if i:bits+=f'<path d="M{xx-w/n} {prev} L{xx} {cy2}" stroke="{accent}" stroke-width="3"/>'
                prev=cy2
            else:bits+=icon(xx,cy,min(w/n*.86,h*.52),[2,0,2,61,3,0][i])
            bits+=title(xx,y+.85*h,(['18%','52%','30%','70%','28%','5%'][i] if part=='RAIN' else ['24°','26°','27°','29°','26°','24°'][i]),z)
        return bits
    if part in ['MONTH','WEEK']:
        weeks=calendar.monthcalendar(2026,12) if part=='MONTH' else [[21,22,23,24,25,26,27]]
        ch=h/(len(weeks)+1)
        bits=''
        for r,week in enumerate([['T2','T3','T4','T5','T6','T7','CN']]+weeks):
            for j,v in enumerate(week):
                if not v:continue
                xx=x+(j+.5)*w/7
                yy=y+(r+.5)*ch
                if v==27:bits+=rect(xx-15,yy-15,30,30,'#197289',13)
                dual=key!='dates_month' and r and ch>28
                bits+=title(xx,yy-(6 if dual else 0),v,min(14,ch*.52),accent if not r else '#fff')
                if dual:bits+=title(xx,yy+8, (v-8 if v>=9 else v+22),10,accent)
        return bits
    value=dict(TIME='12:25',DATE='CN, 27 tháng 12',LUNAR='Âm 19/11',CITY='Hà Nội',SUN='06:29  ·  17:22',AIR='AQI 54',WIND='120°  ·  8 km/h',HUMIDITY='Độ ẩm 74%',UV='UV 4',DETAILS='1011 hPa',EVENTS='Đông chí',MOON='Trăng tròn  22/1',HOLIDAY='Tết  ·  41 ngày',BATTERY='Pin  84%')
    return txt(value[part])
for group,name in [('SKY','Thời tiết'),('DATES','Lịch Việt'),('SMART','Đồng hồ kết hợp')]:
    items=[(i,t) for i,t in enumerate(specs) if t[2]==group]
    s=sheet('Aqua   /   '+name,1440,124+(len(items)//4)*338)
    for i,(n,(key,res,_,style,parts)) in enumerate(items):
        parts=parts.replace('Module.','').split(', ')
        x=24+i%4*354
        y=128+i//4*338
        s+=rect(x,y,330,268,'#020305' if style=='DARK' else 'url(#'+str(n%5)+')',32)
        s+=title(x+165,y+295,vi[res],17,'#cee6ff')
        accent='#'+colors[n%5][2]
        if style=='GRID' and len(parts)>2:
            for j,p in enumerate(parts):
                ch=236/((len(parts)+1)//2)
                s+=cell(p,x+14+154*(j%2),y+14+ch*(j//2),146,ch-4,style,accent,key)
        else:
            weights=[dict(TIME=2.6,MONTH=5,HOURLY=2.4,DAILY=2.4,WEEK=2.4,WEATHER=1.8).get(p,1) for p in parts]
            yy=y+14
            for part,weight in zip(parts,weights):
                h=240*weight/sum(weights)
                s+=cell(part,x+16,yy,298,h-4,style,accent,key)
                yy+=h
    (out/(group+'.svg')).write_text(s+'</svg>')

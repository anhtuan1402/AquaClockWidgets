"""Generate original clocks' display glyphs. Requires fontTools 4.69.1."""
from pathlib import Path
from math import pi, sin, cos
import unicodedata
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen
from fontTools.feaLib.builder import addOpenTypeFeaturesFromString

OUT = Path(__file__).resolve().parents[1] / "app/src/main/res/font"
OUT.mkdir(parents=True, exist_ok=True)

# Five bit rows, top to bottom, drawn for this project.
GRID = {
    '0':[14,17,19,21,25,17,14], '1':[4,12,4,4,4,4,14],
    '2':[14,17,1,2,4,8,31], '3':[30,1,1,14,1,1,30],
    '4':[2,6,10,18,31,2,2], '5':[31,16,16,30,1,1,30],
    '6':[6,8,16,30,17,17,14], '7':[31,1,2,4,8,8,8],
    '8':[14,17,17,14,17,17,14], '9':[14,17,17,15,1,2,12],
    'A':[14,17,17,31,17,17,17], 'B':[30,17,17,30,17,17,30],
    'C':[15,16,16,16,16,16,15], 'D':[30,17,17,17,17,17,30],
    'E':[31,16,16,30,16,16,31], 'F':[31,16,16,30,16,16,16],
    'G':[15,16,16,19,17,17,15], 'H':[17,17,17,31,17,17,17],
    'I':[14,4,4,4,4,4,14], 'J':[7,2,2,2,2,18,12],
    'K':[17,18,20,24,20,18,17], 'L':[16,16,16,16,16,16,31],
    'M':[17,27,21,21,17,17,17], 'N':[17,25,21,21,19,17,17],
    'O':[14,17,17,17,17,17,14], 'P':[30,17,17,30,16,16,16],
    'Q':[14,17,17,17,21,18,13], 'R':[30,17,17,30,20,18,17],
    'S':[15,16,16,14,1,1,30], 'T':[31,4,4,4,4,4,4],
    'U':[17,17,17,17,17,17,14], 'V':[17,17,17,17,17,10,4],
    'W':[17,17,17,21,21,21,10], 'X':[17,17,10,4,10,17,17],
    'Y':[17,17,10,4,4,4,4], 'Z':[31,1,2,4,8,16,31]
}
def words(n, vi):
    if vi:
        names = "KHÔNG MỘT HAI BA BỐN NĂM SÁU BẢY TÁM CHÍN".split()
        if n < 10: return names[n]
        tens = "MƯỜI" if n<20 else names[n//10]+" MƯƠI"
        return tens if not n%10 else tens+" "+("LĂM" if n%10==5 else "MỐT" if n>20 and n%10==1 else names[n%10])
    names = "ZERO ONE TWO THREE FOUR FIVE SIX SEVEN EIGHT NINE TEN ELEVEN TWELVE THIRTEEN FOURTEEN FIFTEEN SIXTEEN SEVENTEEN EIGHTEEN NINETEEN".split()
    if n<20: return names[n]
    return "ZERO TEN TWENTY THIRTY FORTY FIFTY".split()[n//10]+(" "+names[n%10] if n%10 else "")

def polygon(points):
    points = [(round(x),round(y)) for x,y in points]
    pen.moveTo(points[0])
    for pt in points[1:]: pen.lineTo(pt)
    pen.closePath()

def rect(x,y,w,h):
    polygon([(x,y),(x,y+h),(x+w,y+h),(x+w,y)])

def dot(x,y,r,outline=False):
    for rad,sign in [(r,-1)]+([(r*.73,1)] if outline else []):
        polygon([(x+rad*cos(t*pi/10),y+rad*sin(sign*t*pi/10)) for t in range(20)])

def grid(ch,x,y,unit,round_dots=False):
    letter,*accents=unicodedata.normalize("NFD",ch)
    def pixel(a,b):
        if round_dots: dot(x+(a+.5)*unit,y+(b+.5)*unit,unit*.39)
        else: rect(x+a*unit,y+b*unit,unit,unit)
    for row,bits in enumerate(GRID.get(letter,[])):
        for col in range(5):
            if bits & (16>>col): pixel(col,6-row)
    level=8
    for accent in accents:
        for a,b in {
            '̂':[(1,0),(2,1),(3,0)], '̆':[(1,1),(2,0),(3,1)], '̛':[(5,0),(5,1)],
            '́':[(2,0),(3,1)], '̀':[(2,0),(1,1)], '̉':[(2,0),(3,1),(2,2)],
            '̣':[(2,-10)]
        }.get(accent,[]): pixel(a,level+b if b>=0 else -2)
        if accent!='̣': level+=2

def segment(n,thin):
    t=14 if thin else 46
    bars=['abcdef','bc','abged','abgcd','fgbc','afgcd','afgcde','abc','abcdefg','abcdfg'][n]
    for key,x,y,vertical in [('a',300,750,0),('b',520,570,1),('c',520,210,1),('d',300,30,0),('e',80,210,1),('f',80,570,1),('g',300,390,0)]:
        if key not in bars: continue
        l=168 if vertical else 208
        pts=[(-l,0),(-l+t,t),(l-t,t),(l,0),(l-t,-t),(-l+t,-t)]
        polygon([(x+b,y-a) if vertical else (x+a,y+b) for a,b in pts])

for kind in ['drift','arcade','bits','segments','lcd','filament','halo','words','words_vi','pulse']:
    builder=FontBuilder(1000,isTTF=True)
    glyphs, metrics, cmap = {}, {}, {}
    rules=[]
    def finish(name,width):
        glyph=pen.glyph()
        glyph.recalcBounds(None)
        glyphs[name]=glyph
        metrics[name]=(width,glyph.xMin)
    pen=TTGlyphPen(None)
    finish('.notdef',600)
    for n in range(11):
        pen=TTGlyphPen(None)
        width=600
        if n==10:
            width=260
            for y in [200,550]: dot(130,y,50)
        elif kind=='bits':
            for bit in range(4): dot(180,bit*205+70,78,not (n>>bit)&1)
            width=360
        elif kind in ('segments','lcd','filament','halo'):
            segment(n,kind in ('filament','halo'))
        else: grid(str(n),50,25,100,kind=='drift')
        name='d'+str(n)
        finish(name,width)
        cmap[ord(str(n) if n<10 else ':')]=name
    if kind in ('words','words_vi','pulse'):
        for n in range(60):
            pen=TTGlyphPen(None)
            if kind=='pulse':
                for i in range(60):
                    theta=2*pi*i/60
                    dot(500+430*sin(theta),380+430*cos(theta),19 if i<n else 6)
                for i,d in enumerate('%02d'%n): grid(d,185+i*340,180,58)
                width=1000
            else:
                word=words(n,kind=='words_vi')
                for i,ch in enumerate(word): grid(ch,40+i*480,0,80)
                width=len(word)*480
            name='pair'+str(n)
            finish(name,width)
            rules.append(f"sub d{n//10} d{n%10} by {name};")
    builder.setupGlyphOrder(list(glyphs))
    builder.setupCharacterMap(cmap)
    builder.setupGlyf(glyphs)
    builder.setupHorizontalMetrics(metrics)
    builder.setupHorizontalHeader(ascent=1000,descent=-200)
    family="Aqua "+kind.title().replace('_',' ')
    builder.setupNameTable({'familyName':family,'styleName':'Regular','psName':family.replace(' ','')})
    builder.setupOS2(sTypoAscender=1000,sTypoDescender=-200,usWinAscent=1000,usWinDescent=200)
    builder.setupPost()
    if rules: addOpenTypeFeaturesFromString(builder.font,'feature ccmp {'+' '.join(rules)+'} ccmp;')
    builder.font['head'].created=builder.font['head'].modified=3800000000
    builder.save(OUT/(kind+'.ttf'))

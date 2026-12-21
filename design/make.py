"""Rebuild the two example packages. Only the resulting JSON is needed on Android."""
import json,random
from pathlib import Path
random.seed(44)
L=[]
def mark(shape,c,pts,when=None,repeat=None,width=None):
 a=dict(shape=shape,color=c,points=list(pts))
 if when:a['when']=when
 if repeat:a['repeat']=repeat
 if width:a['width']=width
 L.append(a)
def rect(c,*pt,**opts):mark('rect',c,pt,**opts)
def circ(c,*pt,**opts):mark('circle',c,pt,**opts)
def poly(c,*pt,**opts):mark('polygon',c,pt,**opts)
def line(c,w,*pt,**opts):mark('line',c,pt,width=w,**opts)
def rep(n,dx,dy=0,cols=None,cap=None):
 return dict(count=n,dx=dx,dy=dy,columns=cols or cap or n,max=cap or n)
def cond(k,v,op='eq'):return [dict(field=k,op=op,value=v)]
night=cond('_night',True)
day=cond('_night',False)
def save(name,title,status,footer,accent,bg,field,key,data,body,season=False):
 scene=dict(kind='layers',layers=L)
 if season:scene['season_field']=field
 w=dict(version=1,id=name,template='scene_card',title=title,status=status,footer=footer,scene=scene,background=bg,accent=accent,cycle=dict(target_field=field,items_key=key))
 html="""<!doctype html><html lang="zh-Hant"><meta charset=utf-8><meta name="viewport" content="width=device-width,initial-scale=1"><style>
 *{box-sizing:border-box}body{background:BG;color:#f3f7ff;font:17px/1.65 system-ui;margin:0}main{max-width:580px;margin:auto;padding:40px 24px}small,h2,b{color:ACC}small{letter-spacing:3px}h1{margin:5px 0 24px}section,details{padding:20px;border-radius:20px;background:#ffffff0c;border:1px solid #ffffff20;margin:16px 0}h2{font-size:32px;margin:0 0 8px}p{color:#cad4d9;font-size:15px}button{font:inherit;border:0;border-radius:12px;margin:4px 5px 4px 0;padding:8px 16px;color:white;background:#ffffff17}button[aria-pressed=true]{background:ACC;color:BG}input{width:100%;accent-color:ACC}summary{cursor:pointer}#grid{display:grid;grid-template-columns:repeat(6,1fr);gap:9px;margin:20px 0}i{height:24px;background:#050e18;border-radius:3px}i.on{background:#ffd576;box-shadow:0 0 12px #ffc34c60}
 </style><main><small>SPACE　 /　 04</small><h1>TITLE</h1>""".replace('TITLE',title).replace('ACC',accent).replace('BG',bg)+body+'</main></html>'
 print(name,len(L),sum(a.get('repeat',{}).get('max',1) for a in L))
 Path('examples/'+name+'.json').write_text(json.dumps(dict(widget=w,data=data,html=html),ensure_ascii=False,indent=1))
 L.clear()
# Factory at the harbour
def sky():
 rect('#80BBD2',22,30,676,385)
 rect('#B7DDE2',22,171,676,244)
 rect('#202D56',22,30,676,385,when=night)
 rect('#43436D',22,181,676,234,when=night)
 circ('#FFF1BC',579,105,52)
 circ('#202D56',558,91,44,when=night)
 for i in range(12):circ('#FFF7D2',random.randrange(52,681),random.randrange(45,173),random.randint(2,4),when=night)
sky()
poly('#475C79',22,256,93,156,190,230,299,124,405,241,560,186,698,275,698,411,22,411)
rect('#243E58',22,384,676,44)
rect('#3D5264',16,414,688,36)
rect('#172636',16,450,688,11)
rect('#F1D591',38,431,42,4,repeat=rep(9,73))
# towers and steam
for x,y in [(123,106),(208,140)]:
 rect('#B65748',x,y,41,163)
 rect('#E8BE96',x,y+14,41,22)
 rect('#E8BE96',x,y+62,41,19)
 rect('#460E353E',x+25,y,16,150)
 rect('#652F3C',x-5,y-5,51,10)
 for i in range(3):circ('#A4F7EEE1',x+22+i*32,y-22-i*17,14+i*5,when=cond('running',True))
# warehouse, roller door and rooftop
rect('#527080',397,236,247,174)
rect('#A5C1C0',415,241,220,9)
rect('#233C52',466,276,152,134)
rect('#506B7C',478,290,128,120)
rect('#283951',481,298,122,5,repeat=rep(8,0,14,1))
rect('#E69343',437,256,13,145)
rect('#EDD5A2',401,225,249,14)
line('#9FBABC',6,530,224,530,170)
circ('#502E41',530,167,13)
for r,c in [(34,'#43FF3B32'),(18,'#D0FD4C30'),(9,'#FFF3BA')]:circ(c,530,167,r,when=cond('urgent',True))
# sawtooth light hall
rect('#CB6749',70,214,354,196)
for i in range(3):
 x=70+118*i
 poly('#CB6749',x,216,x+118,154,x+118,216)
 poly('#30445C',x+36,210,x+108,173,x+108,210)
 line('#F7BF84',7,x-2,214,x+118,153)
rect('#853838',70,215,354,9)
rect('#FBA573',70,398,354,9)
rect('#782D38',82,231,44,165,repeat=rep(6,57))
rect('#142D43',87,238,34,29,repeat=rep(24,57,41,6))
for mode,n in [('跟著資料','lights'),('全亮試看',24)]:
 grid=rep(n,57,41,6,24)
 rect('#44FFCF53',82,233,44,39,when=cond('mode',mode),repeat=grid)
 rect('#FFDA72',87,238,34,29,when=cond('mode',mode),repeat=grid)
 rect('#FFEDAD',87,238,34,6,when=cond('mode',mode),repeat=grid)
rect('#5C1E343D',102,238,4,29,repeat=rep(24,57,41,6))
truck=cond('shipments',0,'gt')
rect('#FFF0C5',454,338,115,63,when=truck)
rect('#149E9B',454,355,115,13,when=truck)
poly('#37C6B7',572,352,612,352,643,380,643,402,572,402,when=truck)
poly('#18374C',588,359,610,359,630,378,588,378,when=truck)
rect('#152B3A',450,398,199,10,when=truck)
for x in (488,611):
 circ('#0B1B30',x,409,18,when=truck)
 circ('#E8D7B4',x,409,8,when=truck)
save('spark_lamp_works','港邊工廠','資料 {{lights}} / 24','{{mode}}  ·  出貨 {{shipments}} 趟','#FFD98C','#112437','mode','modes',dict(lights=13,urgent=True,running=True,shipments=2,mode='跟著資料',modes=['跟著資料','全亮試看','熄燈試看']),"""
<section><b>廠房燈號 · 24 扇窗</b><h2 id=num></h2><div id=grid></div><input id=slider type=range min=0 max=24 aria-label="試點燈數"><button id=reset>回到資料值</button><p>拖動試點燈，只在此頁預覽。桌面點底部可切換全亮與熄燈試看。</p></section>
<section id=state></section><details><summary>如何交給 Spark 更新？</summary><p>請只改 data。lights 是亮燈數，urgent 控制紅燈，running 控制煙囪，shipments 大於零會出現貨車。這份作品使用示範數字，不會讀取訂單。</p></details>
<script>const d=window.SPACE_DATA,el=id=>document.getElementById(id),bar=el('slider');
function paint(){el('num').textContent=bar.value+' 盞亮燈';el('grid').replaceChildren(...Array.from({length:24},(_,i)=>{let v=document.createElement('i');if(i<+bar.value)v.className='on';return v}))}
bar.oninput=paint;el('reset').onclick=()=>{bar.value=d.lights;paint()};el('reset').click();el('state').textContent=[d.urgent?'紅燈亮起':'無警示',d.running?'生產中':'休息中','出貨 '+d.shipments+' 趟'].join(' · ')</script>""")
# Four seasons at a mountain lake
sky()
distant=['#9CA4BC','#78A2AB','#C57B56','#859DBE']
ridge=['#558B87','#287575','#984D3D','#516A89']
pine=['#21675D','#0F514F','#793937','#2C485D']
tips=['#EFADB8','#54AF75','#F89440','#E4F1F4']
bank=['#6FAB73','#278763','#D58536','#BCCEDC']
poly(distant,22,280,22,198,113,92,213,197,319,74,438,186,532,154,698,221,698,310)
poly('#FFF7E0',262,140,319,74,376,132,344,119,330,132,305,115)
poly('#FFF7E0',78,134,113,92,144,125,112,114,102,126)
poly(ridge,22,174,155,226,233,192,400,244,565,184,698,143,698,339,22,339)
rect('#5FAAB2',22,267,676,140)
rect('#26445C',22,267,676,140,when=night)
for i in range(10):
 x=395+random.randint(-85,56); y=275+i*9
 line('#88FFE6B5',3,x,y,x+random.randint(25,100),y)
for i in range(2):
 x=320+44*i
 line('#333751',5,x,132+i*15,x+9,131+i*15,x+15,143+i*15)
 line('#333751',5,x+15,143+i*15,x+19,131+i*15,x+32,130+i*15)
poly(bank,22,289,178,310,355,387,510,359,698,309,698,454,22,454)
poly(pine,22,378,142,359,359,424,552,400,698,350,698,454,22,454)
poly('#FFE5AE',354,376,450,395,420,416,515,454,358,454,382,424,414,395)
def tree(x,y,h):
 rect('#503A35',x-6,y-h+35,12,h-35)
 for i in range(3):
  b=int(y-h*.51+i*h*.19); r=int(h*(.19+i*.055)); a=b-int(h*.47)
  poly(pine,x-r,b,x,a,x+r,b)
  poly(ridge,x-r,b,x,a,x,b-10)
  poly(tips,x-r*.73,b-h*.127,x,a,x+r*.73,b-h*.127,x+4,b-h*.2,x-9,b-h*.15)
for t in [(175,315,172),(576,320,165),(106,349,256),(619,366,229),(54,395,174)]:tree(*t)
# branches
for x,y in [(200,373),(220,391),(552,387),(592,403),(305,428)]:
 circ(tips,x,y,10)
 circ(bank,x+9,y+8,6)
# doe silhouette
deer='#D58A51'
poly(deer,244,321,258,306,317,309,340,266,360,272,341,334,310,350,259,347)
poly('#FFF1CD',242,323,225,303,256,315)
for x in (259,275,313,327):line(deer,7,x,334,x-4,377)
poly(deer,332,266,324,241,345,253,365,248,382,266,378,275,341,279)
poly(deer,348,253,370,227,367,255)
circ('#22213A',359,260,4)
circ('#352332',380,267,4)
for x,y in [(277,321),(289,329),(303,320)]:circ('#FFF1CF',x,y,4)
rect('#56112646',22,30,676,424,when=night)
for i in range(10):
 x=random.randint(42,668);y=random.randint(245,438)
 circ('#55FFE37F',x,y,11,when=night)
 circ('#FFF69B',x,y,4,when=night)
for i in range(5):
 x=random.randint(22,110);y=51+i*73
 line('#99D5EFFF',3,x,y,x-7,y+20,repeat=rep(10,64),when=cond('rain',0,'gt'))
rect('#40EAF0EA',22,30,676,424,when=cond('humidity',85,'gte'))
for i in range(9):
 circ('#E6FCFFFF',random.randint(34,94),52+i*44,4,repeat=rep(8,83),when=cond('_season','冬'))
save('muse_lake','鹿眠湖','{{_season}} · {{temp}}°','{{mode}}  ·  斗六濕度 {{humidity}}%','#A5ECD6','#132E35','mode','modes',dict(mode='跟著月份',modes=['跟著月份','春','夏','秋','冬'],rain=0,humidity='—',temp='—'),"""
<section><small>DOULIU　／　四季觀察</small><h2 id=season></h2><div id=switch></div><p id=note></p></section><section><b>斗六的天氣</b><p id=weather></p>雨量大於零，湖面出現雨絲。濕度達 85%，森林起霧。入夜後林間會出現螢火蟲。<p>資料來源 Open-Meteo · 每小時更新</p></section>
<details><summary>在桌面試看四季</summary><p>點底部文字或 › 切換季節。「跟著月份」依裝置月份自動選色。本頁的試看不改變桌面。</p></details>
<script>const d=window.SPACE_DATA,el=id=>document.getElementById(id);
const names=['春','夏','秋','冬'],notes=['春天，花色一路爬上樹梢。','夏天，到水邊等螢火蟲亮起。','秋天，樹梢轉橘，鹿也藏進暖色裡。','冬天，雪花落在湖邊的松林。'];
names.forEach((s,i)=>{const b=document.createElement('button');b.textContent=s;b.onclick=()=>{el('season').textContent=s+' · 鹿眠湖';el('note').textContent=notes[i];for(let v of el('switch').children)v.setAttribute('aria-pressed',String(v===b))};el('switch').append(b)});
el('switch').children[Math.floor(((new Date().getMonth()+10)%12)/3)].click();el('weather').textContent=d.temp+'°C · 濕度 '+d.humidity+'% · 雨量 '+d.rain+' mm'</script>""",True)
p=Path('examples/muse_lake.json');d=json.loads(p.read_text())
d['widget']['refresh']=dict(minutes=60,url='https://api.open-meteo.com/v1/forecast?latitude=23.7094&longitude=120.5433&current=temperature_2m,relative_humidity_2m,precipitation&timezone=Asia%2FTaipei',fields=dict(rain='current.precipitation',humidity='current.relative_humidity_2m',temp='current.temperature_2m'))
p.write_text(json.dumps(d,ensure_ascii=False,indent=1))

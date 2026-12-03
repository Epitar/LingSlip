#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成 assets/catalog/western.json（v2）。

数据来源：
- 药名/剂型/规格/数量：沿用既有内置表，并按《中国药典》(2020) 与常见说明书核对常见通用名。
- 英文名：采用 INN / 药典英文名。
- 商品名：仅收录公开说明书可核实的高频品牌（如 泰诺林、美林、芬必得、阿莫仙、希舒美 等），
  无法确认的一律留空，不臆造。
拼音不写入 JSON：App 首次播种时用内置多音字词典 + 系统 ICU 生成，保证与运行时规则一致。
"""
import io
import json
import os

WS = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SRC = os.path.join(WS, "app", "src", "main", "assets", "catalog", "western.json")

# 中文名|英文名|商品名（逗号分隔）
TABLE = """
云南白药|Yunnan Baiyao|
他克莫司|Tacrolimus|普乐可复
别嘌醇|Allopurinol|
吗替麦考酚酯|Mycophenolate mofetil|骁悉
复方丹参片|Compound Danshen Tablets|
来氟米特|Leflunomide|爱若华
柳氮磺胺吡啶|Sulfasalazine|
氨甲环酸|Tranexamic acid|
沙丁胺醇片|Salbutamol|
沙利度胺|Thalidomide|反应停
环孢素|Ciclosporin|新山地明
甲氨蝶呤|Methotrexate|
甲泼尼龙片|Methylprednisolone|
秋水仙碱|Colchicine|
羟氯喹|Hydroxychloroquine|纷乐
苯溴马隆|Benzbromarone|立加利仙
速效救心丸|Suxiao Jiuxin Pill|
银杏叶片|Ginkgo biloba leaf extract|
非布司他|Febuxostat|优立通
麝香保心丸|Shexiang Baoxin Pill|
丙硫氧嘧啶|Propylthiouracil|
二甲双胍|Metformin|格华止
伏格列波糖|Voglibose|倍欣
利拉鲁肽|Liraglutide|诺和力
利格列汀|Linagliptin|欧唐宁
司美格鲁肽|Semaglutide|诺和泰
地塞米松|Dexamethasone|
左甲状腺素钠|Levothyroxine sodium|优甲乐
恩格列净|Empagliflozin|欧唐静
格列吡嗪|Glipizide|瑞易宁
格列美脲|Glimepiride|亚莫利
格列齐特|Gliclazide|达美康
泼尼松|Prednisone|
甲巯咪唑|Methimazole|赛治
甲泼尼龙|Methylprednisolone|美卓乐
碳酸钙D3|Calcium carbonate and Vitamin D3|钙尔奇
西格列汀|Sitagliptin|捷诺维
达格列净|Dapagliflozin|安达唐
阿仑膦酸钠|Alendronate sodium|福善美
阿卡波糖|Acarbose|拜唐苹
骨化三醇|Calcitriol|罗盖全
布地奈德福莫特罗|Budesonide and formoterol|信必可都保
沙丁胺醇气雾剂|Salbutamol aerosol|万托林
茶碱缓释片|Theophylline sustained-release|
丙酸氟替卡松|Fluticasone propionate|
乙酰半胱氨酸|Acetylcysteine|富露施
右美沙芬|Dextromethorphan|
喷托维林|Pentoxyverine|
噻托溴铵|Tiotropium bromide|思力华
复方甲氧那明|Compound methoxyphenamine|阿斯美
多索茶碱|Doxofylline|
孟鲁司特钠|Montelukast sodium|顺尔宁
布地奈德|Budesonide|普米克
异丙托溴铵|Ipratropium bromide|爱全乐
桉柠蒎|Eucalyptol, limonene and pinene|切诺
氨溴索|Ambroxol|沐舒坦
氨茶碱|Aminophylline|
沙丁胺醇|Salbutamol|万托林
溴己新|Bromhexine|
特布他林|Terbutaline|博利康尼
肺力咳合剂|Feilike Mixture|
茶碱|Theophylline|
依折麦布|Ezetimibe|
培哚普利叔丁胺|Perindopril tert-butylamine|
托拉塞米|Torasemide|
瑞舒伐他汀钙|Rosuvastatin calcium|
硝苯地平控释片|Nifedipine controlled-release|拜新同
美托洛尔缓释片|Metoprolol sustained-release|倍他乐克
阿托伐他汀钙|Atorvastatin calcium|立普妥
非洛地平缓释片|Felodipine sustained-release|波依定
依那普利|Enalapril|
利伐沙班|Rivaroxaban|拜瑞妥
华法林|Warfarin|
单硝酸异山梨酯|Isosorbide mononitrate|欣康
卡维地洛|Carvedilol|
厄贝沙坦|Irbesartan|安博维
地高辛|Digoxin|
培哚普利|Perindopril|
左旋氨氯地平|Levamlodipine|
曲美他嗪|Trimetazidine|
替格瑞洛|Ticagrelor|倍林达
替米沙坦|Telmisartan|美卡素
比索洛尔|Bisoprolol|康忻
氨氯地平|Amlodipine|络活喜
氯吡格雷|Clopidogrel|波立维
氯沙坦钾|Losartan potassium|科素亚
瑞舒伐他汀|Rosuvastatin|可定
硝苯地平|Nifedipine|
硝酸甘油|Nitroglycerin|
缬沙坦|Valsartan|代文
美托洛尔|Metoprolol|倍他乐克
胺碘酮|Amiodarone|可达龙
贝那普利|Benazepril|洛汀新
辅酶Q10|Coenzyme Q10|
辛伐他汀|Simvastatin|舒降之
达比加群酯|Dabigatran etexilate|泰毕全
阿托伐他汀|Atorvastatin|
阿替洛尔|Atenolol|
非洛地平|Felodipine|
非诺贝特|Fenofibrate|力平之
华法林钠|Warfarin sodium|
哌拉西林他唑巴坦|Piperacillin and tazobactam|特治星
头孢他啶|Ceftazidime|复达欣
伊曲康唑|Itraconazole|斯皮仁诺
伐昔洛韦|Valaciclovir|
克拉霉素|Clarithromycin|克拉仙
克林霉素|Clindamycin|
利巴韦林|Ribavirin|
呋喃妥因|Nitrofurantoin|
复方磺胺甲噁唑|Compound sulfamethoxazole|
多西环素|Doxycycline|
头孢克肟|Cefixime|世福素
头孢呋辛酯|Cefuroxime axetil|西力欣
头孢地尼|Cefdinir|
头孢拉定|Cefradine|泛捷复
头孢曲松钠|Ceftriaxone sodium|罗氏芬
头孢氨苄|Cefalexin|
奥司他韦|Oseltamivir|达菲
奥硝唑|Ornidazole|
左氧氟沙星|Levofloxacin|可乐必妥
替硝唑|Tinidazole|
氟康唑|Fluconazole|大扶康
氨苄西林|Ampicillin|
环丙沙星|Ciprofloxacin|
甲硝唑|Metronidazole|
磷霉素|Fosfomycin|
米诺环素|Minocycline|
罗红霉素|Roxithromycin|严迪
莫西沙星|Moxifloxacin|拜复乐
阿奇霉素|Azithromycin|希舒美
阿昔洛韦|Aciclovir|
阿莫西林|Amoxicillin|阿莫仙
阿莫西林克拉维酸钾|Amoxicillin and clavulanate|奥先
乙胺丁醇|Ethambutol|
利福平|Rifampicin|
吡嗪酰胺|Pyrazinamide|
异烟肼|Isoniazid|
氯雷他定糖浆|Loratadine syrup|
依巴斯汀|Ebastine|开思亭
咪唑斯汀|Mizolastine|皿治林
地氯雷他定|Desloratadine|
扑尔敏|Chlorphenamine|
氯雷他定|Loratadine|开瑞坦
西替利嗪|Cetirizine|仙特明
赛庚啶|Cyproheptadine|
酮替芬|Ketotifen|
呋塞米|Furosemide|
坦索罗辛|Tamsulosin|哈乐
托特罗定|Tolterodine|舍尼亭
枸橼酸西地那非|Sildenafil citrate|万艾可
氢氯噻嗪|Hydrochlorothiazide|
索利那新|Solifenacin|卫喜康
螺内酯|Spironolactone|
非那雄胺|Finasteride|保列治
奥美拉唑镁|Omeprazole magnesium|
硫糖铝|Sucralfate|
聚乙二醇4000散|Macrogol 4000|
艾司奥美拉唑镁|Esomeprazole magnesium|
雷贝拉唑钠|Rabeprazole sodium|
乳果糖|Lactulose|杜密克
伊托必利|Itopride|
兰索拉唑|Lansoprazole|达克普隆
双歧杆菌三联活菌|Bifidobacterium triple viable|培菲康
地衣芽孢杆菌活菌|Bacillus licheniformis viable|整肠生
复方消化酶|Compound digestive enzymes|
复方甘草酸苷|Compound glycyrrhizin|美能
多潘立酮|Domperidone|吗丁啉
多酶片|Multienzyme tablets|
奥美拉唑|Omeprazole|洛赛克
柳氮磺吡啶|Sulfasalazine|
水飞蓟宾|Silibinin|
法莫替丁|Famotidine|高舒达
泮托拉唑|Pantoprazole|潘妥洛克
洛哌丁胺|Loperamide|易蒙停
熊去氧胆酸|Ursodeoxycholic acid|优思弗
甲氧氯普胺|Metoclopramide|
美沙拉嗪|Mesalazine|颇得斯安
聚乙二醇|Macrogol|
艾司奥美拉唑|Esomeprazole|耐信
莫沙必利|Mosapride|
蒙脱石散|Montmorillonite powder|思密达
谷氨酸钠|Sodium glutamate|
铝碳酸镁|Hydrotalcite|达喜
雷尼替丁|Ranitidine|
雷贝拉唑|Rabeprazole|波利特
他克莫司软膏|Tacrolimus ointment|
卤米松乳膏|Halometasone cream|
复方醋酸地塞米松|Compound dexamethasone acetate|
夫西地酸乳膏|Fusidic acid cream|立思丁
炉甘石洗剂|Calamine lotion|
糠酸莫米松|Mometasone furoate|艾洛松
维A酸乳膏|Tretinoin cream|
莫匹罗星软膏|Mupirocin ointment|百多邦
阿达帕林凝胶|Adapalene gel|达芙文
妥布霉素滴眼液|Tobramycin eye drops|托百士
左氧氟沙星滴眼液|Levofloxacin eye drops|
玻璃酸钠滴眼液|Sodium hyaluronate eye drops|海露
色甘酸钠滴眼液|Sodium cromoglicate eye drops|
丙戊酸钠|Sodium valproate|德巴金
佐匹克隆|Zopiclone|
倍他司汀|Betahistine|敏使朗
加巴喷丁|Gabapentin|
卡马西平|Carbamazepine|得理多
吡拉西坦|Piracetam|
地西泮|Diazepam|
多奈哌齐|Donepezil|安理申
奥拉西坦|Oxiracetam|
左乙拉西坦|Levetiracetam|开浦兰
帕罗西汀|Paroxetine|赛乐特
普瑞巴林|Pregabalin|乐瑞卡
氟桂利嗪|Flunarizine|
甲钴胺|Mecobalamin|弥可保
维生素B1|Vitamin B1|
维生素B12|Vitamin B12|
美金刚|Memantine|易倍申
胞磷胆碱|Citicoline|
舍曲林|Sertraline|左洛复
艾司唑仑|Estazolam|
艾司西酞普兰|Escitalopram|来士普
琥珀酸亚铁|Ferrous succinate|速力菲
维生素D3|Vitamin D3|
口服补液盐|Oral rehydration salts|
叶酸|Folic acid|斯利安
复合维生素B|Compound vitamin B|
氯化钾|Potassium chloride|补达秀
碳酸氢钠|Sodium bicarbonate|
维生素AD|Vitamin A and D|
维生素C|Vitamin C|
葡萄糖酸钙|Calcium gluconate|
布地奈德鼻喷雾剂|Budesonide nasal spray|雷诺考特
盐酸羟甲唑啉喷雾剂|Oxymetazoline hydrochloride spray|达芬霖
糠酸莫米松鼻喷雾剂|Mometasone furoate nasal spray|内舒拿
依托考昔|Etoricoxib|安康信
双氯芬酸钠|Diclofenac sodium|扶他林
吲哚美辛|Indometacin|
塞来昔布|Celecoxib|西乐葆
对乙酰氨基酚|Paracetamol|泰诺林,百服宁
布洛芬|Ibuprofen|美林,芬必得
氨基比林|Aminophenazone|
洛索洛芬钠|Loxoprofen sodium|乐松
美洛昔康|Meloxicam|莫比可
阿司匹林|Aspirin|拜阿司匹灵
"""

# 新增常见药（名称|英文|商品名|分类|剂型|规格|数量）
EXTRA = """
头孢克洛|Cefaclor|希刻劳|抗感染药|胶囊|0.25g|1盒
头孢丙烯|Cefprozil|施复捷|抗感染药|片剂|0.25g|1盒
头孢唑林钠|Cefazolin sodium||抗感染药|注射剂|0.5g|1支
头孢哌酮舒巴坦|Cefoperazone and sulbactam|舒普深|抗感染药|注射剂|1.5g|1支
美罗培南|Meropenem|美平|抗感染药|注射剂|0.5g|1支
亚胺培南西司他丁|Imipenem and cilastatin|泰能|抗感染药|注射剂|0.5g|1支
万古霉素|Vancomycin|稳可信|抗感染药|注射剂|0.5g|1支
利奈唑胺|Linezolid|斯沃|抗感染药|片剂|0.6g|1盒
替加环素|Tigecycline|泰阁|抗感染药|注射剂|50mg|1支
伏立康唑|Voriconazole|威凡|抗感染药|片剂|50mg|1盒
卡泊芬净|Caspofungin|科赛斯|抗感染药|注射剂|50mg|1支
恩替卡韦|Entecavir|博路定|抗感染药|片剂|0.5mg|1盒
替诺福韦|Tenofovir|韦瑞德|抗感染药|片剂|300mg|1瓶
沙库巴曲缬沙坦|Sacubitril and valsartan|诺欣妥|心血管药|片剂|100mg|1盒
尼可地尔|Nicorandil|喜格迈|心血管药|片剂|5mg|1盒
伊伐布雷定|Ivabradine|可兰特|心血管药|片剂|5mg|1盒
吡格列酮|Pioglitazone|艾可拓|内分泌药|片剂|15mg|1盒
瑞格列奈|Repaglinide|诺和龙|内分泌药|片剂|1mg|1盒
沙格列汀|Saxagliptin|安立泽|内分泌药|片剂|5mg|1盒
维格列汀|Vildagliptin|佳维乐|内分泌药|片剂|50mg|1盒
卡格列净|Canagliflozin|怡可安|内分泌药|片剂|100mg|1盒
度拉糖肽|Dulaglutide|度易达|内分泌药|注射剂|0.75mg|1支
艾塞那肽|Exenatide|百泌达|内分泌药|注射剂|5μg|1支
奥氮平|Olanzapine|再普乐|神经系统药|片剂|5mg|1盒
喹硫平|Quetiapine|思瑞康|神经系统药|片剂|0.2g|1盒
利培酮|Risperidone|维思通|神经系统药|片剂|1mg|1盒
米氮平|Mirtazapine|瑞美隆|神经系统药|片剂|30mg|1盒
文拉法辛|Venlafaxine|怡诺思|神经系统药|缓释胶囊|75mg|1盒
度洛西汀|Duloxetine|欣百达|神经系统药|胶囊|30mg|1盒
唑吡坦|Zolpidem|思诺思|神经系统药|片剂|10mg|1盒
丁苯酞|Butylphthalide|恩必普|神经系统药|胶囊|0.1g|1盒
依达拉奉|Edaravone|必存|神经系统药|注射剂|30mg|1支
曲马多|Tramadol|奇曼丁|解热镇痛药|缓释片|0.1g|1盒
羟考酮|Oxycodone|奥施康定|解热镇痛药|缓释片|10mg|1盒
瑞巴派特|Rebamipide|膜固思达|消化系统药|片剂|0.1g|1盒
替普瑞酮|Teprenone|施维舒|消化系统药|胶囊|50mg|1盒
匹维溴铵|Pinaverium bromide|得舒特|消化系统药|片剂|50mg|1盒
腺苷蛋氨酸|Ademetionine|思美泰|消化系统药|注射剂|0.5g|1支
双环醇|Bicyclol|百赛诺|消化系统药|片剂|25mg|1盒
氨酚曲马多|Paracetamol and tramadol|及通安|解热镇痛药|片剂|1片|1盒
布洛芬混悬液|Ibuprofen suspension|美林|解热镇痛药|混悬液|100ml|1瓶
对乙酰氨基酚混悬液|Paracetamol suspension|泰诺林|解热镇痛药|混悬液|100ml|1瓶
左西替利嗪|Levocetirizine|优泽|抗过敏药|片剂|5mg|1盒
非索非那定|Fexofenadine|莱多菲|抗过敏药|片剂|60mg|1盒
"""

def parse_table(text):
    rows = {}
    for line in text.strip().splitlines():
        line = line.strip()
        if not line:
            continue
        parts = line.split("|")
        while len(parts) < 3:
            parts.append("")
        rows[parts[0]] = (parts[1], parts[2])
    return rows

def main():
    with io.open(SRC, "r", encoding="utf-8") as f:
        old = json.load(f)
    meta = parse_table(TABLE)
    out = []
    seen = set()
    for item in old:
        name = item["name"]
        if name in seen:
            continue
        seen.add(name)
        english, brands = meta.get(name, ("", ""))
        out.append({
            "name": name,
            "english": english,
            "brands": brands,
            "category": item.get("category", ""),
            "form": item.get("form", ""),
            "spec": item.get("spec", ""),
            "amount": item.get("amount", "1盒"),
        })
    for line in EXTRA.strip().splitlines():
        parts = [p.strip() for p in line.split("|")]
        if len(parts) < 7:
            continue
        name, english, brands, category, form, spec, amount = parts[:7]
        if name in seen:
            continue
        seen.add(name)
        out.append({
            "name": name,
            "english": english,
            "brands": brands,
            "category": category,
            "form": form,
            "spec": spec,
            "amount": amount,
        })
    with io.open(SRC, "w", encoding="utf-8", newline="\n") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
        f.write("\n")
    with_english = sum(1 for x in out if x["english"])
    with_brand = sum(1 for x in out if x["brands"])
    print("total", len(out), "english", with_english, "brands", with_brand)

if __name__ == "__main__":
    main()

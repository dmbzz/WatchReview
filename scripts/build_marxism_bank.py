import json
import os
import re
from html import unescape

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT_PATH = os.path.join(ROOT_DIR, "app", "src", "main", "assets", "banks", "marxism_exam.json")
FONT_PATH = os.path.join(ROOT_DIR, "app", "src", "main", "assets", "fonts", "math_symbols.ttf")

CHINESE_PUNCT = set("，。、；：？！（）【】《》“”‘’—…·")


def strip_html(html: str) -> str:
    if not html:
        return ""
    s = re.sub(r"<br\s*/?>", " ", html, flags=re.IGNORECASE)
    s = re.sub(r"<[^>]+>", "", s)
    s = unescape(s)
    s = re.sub(r"\s+", " ", s).strip()
    return s


def make_question(
    qid: str,
    number: int,
    display_number: str,
    category: str,
    original_type: str,
    section: str,
    stem_html: str,
    reference_answer: str,
    options=None,
    reference_steps: str = "",
):
    opts = options or []
    plain_preview = strip_html(stem_html)
    opt_text = " ".join(f"{o['key']}. {strip_html(o['html'])}" for o in opts)
    plain_parts = [
        qid,
        display_number,
        str(number),
        plain_preview,
        opt_text,
        strip_html(reference_answer),
        strip_html(reference_steps),
        section,
    ]
    plain_search = " ".join(p for p in plain_parts if p).lower()
    return {
        "id": qid,
        "number": number,
        "displayNumber": display_number,
        "category": category,
        "originalType": original_type,
        "section": section,
        "blanksCount": 0,
        "stemHtml": stem_html,
        "plainPreview": plain_preview,
        "plainSearchText": plain_search,
        "options": opts,
        "referenceAnswer": reference_answer,
        "referenceSteps": reference_steps,
        "knowledgePoints": [],
        "diagramAsset": None,
    }


def opts_abcd(a: str, b: str, c: str, d: str):
    return [
        {"key": "A", "html": a},
        {"key": "B", "html": b},
        {"key": "C", "html": c},
        {"key": "D", "html": d},
    ]


SINGLE_CHOICE = [
    (
        "马克思一生的两个伟大发现是（ ）。",
        "辩证唯物主义和历史唯物主义",
        "阶级斗争和无产阶级专政学说",
        "唯物史观和剩余价值学说",
        "社会主义和共产主义",
        "C",
    ),
    (
        "马克思主义公开问世的标志性著作是（ ）。",
        "《共产党宣言》",
        "《德意志意识形态》",
        "《资本论》",
        "《神圣家族》",
        "A",
    ),
    (
        "“动中有静，静中有动”这句话说明了（ ）。",
        "物质和运动的统一",
        "绝对运动和相对静止的统一",
        "有限和无限的统一",
        "唯物主义和辩证法的统一",
        "B",
    ),
    (
        "马克思主义哲学认为，物质的唯一特性是（ ）。",
        "运动性",
        "客观实在性",
        "可知性",
        "永恒性",
        "B",
    ),
    (
        "区分量变和质变的根本标志是（ ）。",
        "事物变化是否显著",
        "事物变化持续时间的长短",
        "事物的变化是否超出度的范围",
        "事物的变化是否引起新的量变",
        "C",
    ),
    (
        "唯物辩证法的实质和核心是（ ）。",
        "质量互变规律",
        "否定之否定规律",
        "对立统一规律",
        "普遍联系规律",
        "C",
    ),
    (
        "（ ）是关于人们应该做什么和不应该做什么的基本观点，是区分好与坏、对与错、善与恶、美与丑等的总观念。",
        "价值观",
        "人生观",
        "世界观",
        "方法论",
        "A",
    ),
    (
        "下列选项中，体现矛盾特殊性原理的是（ ）。",
        "千里之堤，溃于蚁穴",
        "一把钥匙开一把锁",
        "金无足赤，人无完人",
        "居安思危，思则有备",
        "B",
    ),
    (
        "以下属于辩证唯物主义认识论的是（ ）。",
        "人的认识是主观自生的，是生而知之的",
        "人的认识是上帝的启示或某种客观精神的产物",
        "人的认识是对外在世界消极的、被动的反映",
        "认识是主体在实践基础上对客体的能动的反映",
        "D",
    ),
    (
        "一个正确的认识往往需要经过（ ）。",
        "由实践到认识、由认识到实践的过程",
        "由感性认识到理性认识，由理性认识到实践的过程",
        "由实践到认识、由认识到实践的多次反复才能完成",
        "由物质到精神，由精神到物质的过程",
        "C",
    ),
    (
        "人类社会赖以存在和发展的基础是物质资料的生产方式，在构成社会存在的诸多要素中，对社会发展起着最终决定作用的是（ ）。",
        "自然地理环境",
        "物质生产方式",
        "人口因素",
        "精神文化条件",
        "B",
    ),
    (
        "在阶级社会里，社会基本矛盾往往会通过利益根本对立的阶级之间的斗争表现出来，因此，对于阶级社会而言，推动社会发展的直接动力是（ ）。",
        "社会基本矛盾",
        "阶级斗争",
        "社会革命",
        "科学技术",
        "B",
    ),
    (
        "生产商品的劳动分具体劳动和抽象劳动，其中具体劳动的作用是（ ）。",
        "创造新价值",
        "创造剩余价值",
        "创造必要价值",
        "创造使用价值",
        "D",
    ),
    (
        "真理的本质属性是（ ）。",
        "客观性",
        "绝对性",
        "相对性",
        "一元性",
        "A",
    ),
    (
        "资本集中的方式是（ ）。",
        "竞争和信用",
        "竞争和剩余价值的资本化",
        "资本积聚和资本积累",
        "简单再生产和扩大再生产",
        "A",
    ),
    (
        "在马克思主义社会历史理论中，贯穿于社会历史观各个重大问题并决定其回答方向的根本问题是（ ）。",
        "思维与存在的关系问题",
        "社会存在与社会意识的关系问题",
        "主体与客体的关系问题",
        "自由与必然的关系问题",
        "B",
    ),
    (
        "垄断资本主义国家事实上的主宰者是（ ）。",
        "金融寡头",
        "工业资本家",
        "银行资本家",
        "商业资本家",
        "A",
    ),
    (
        "社会主义从空想到科学的飞跃，最关键的理论基石是（ ）。",
        "唯物史观和剩余价值学说",
        "辩证法和认识论",
        "阶级斗争学说",
        "群众史观",
        "A",
    ),
    (
        "社会主义和共产主义具有根本性质上的一致性，这一一致性的集中体现是（ ）。",
        "生产力发展水平相同",
        "分配方式相同",
        "都以生产资料公有制为基础",
        "都消灭了阶级差别",
        "C",
    ),
    (
        "人类从必然王国向自由王国飞跃的根本标志是（ ）。",
        "社会主义社会的建立",
        "资本主义制度的灭亡",
        "共产主义社会的实现",
        "无产阶级革命的胜利",
        "C",
    ),
]

MULTI_CHOICE = [
    (
        "现代无产阶级作为独立的政治力量登上历史舞台的标志性事件有（ ）。",
        "法国里昂工人起义",
        "英国宪章运动",
        "法国巴黎公社革命",
        "德国西里西亚纺织工人起义",
        "ABD",
    ),
    (
        "马克思主义是一个博大精深的理论体系，它的主体内容包括（ ）。",
        "马克思主义哲学",
        "马克思主义政治经济学",
        "科学社会主义",
        "马克思主义人类学",
        "ABC",
    ),
    (
        "马克思主义的物质范畴具有重要的理论意义，表现在它（ ）。",
        "坚持了唯物主义一元论，同唯心主义和二元论划清了界限",
        "坚持了能动的反映论和可知论，批判了不可知论",
        "体现了唯物论和辩证法的统一，克服了形而上学唯物主义的缺陷",
        "体现了唯物主义自然观和历史观的统一，为彻底的唯物主义奠定了理论基础",
        "ABCD",
    ),
    (
        "新时代仍然要学习马克思，学习和实践马克思主义，因为马克思主义是（ ）。",
        "观察当代世界变化的认识工具",
        "指引当代中国发展的行动指南",
        "引领人类社会进步的科学真理",
        "解决世界金融危机的行动纲领",
        "ABC",
    ),
    (
        "矛盾的同一性在事物发展中的作用表现为（ ）。",
        "同一性是事物存在和发展的前提",
        "同一性使矛盾双方相互吸取有利于自身的因素，在相互作用中各自得到发展",
        "同一性规定着事物转化的可能和发展的趋势",
        "同一性促使旧的矛盾统一体破裂，新的矛盾统一体产生",
        "ABC",
    ),
    (
        "下列属于实践的基本特征的有（ ）。",
        "人民性",
        "客观实在性",
        "自觉能动性",
        "社会历史性",
        "BCD",
    ),
    (
        "学习唯物辩证法，要求我们不断增强思维能力，特别是（ ）。",
        "辩证思维能力和历史思维能力",
        "系统思维能力和战略思维能力",
        "底线思维能力和创新思维能力",
        "经验思维能力和惯性思维能力",
        "ABC",
    ),
    (
        "价值评价的特点（ ）。",
        "评价以主客体之间的价值关系为认识对象",
        "评价结果与评价主体直接相关",
        "评价结果的正确与否依赖于对客体状况和主体需要的认识",
        "价值评价有科学与非科学之别",
        "ABCD",
    ),
    (
        "真理具有绝对性，真理的绝对性是指（ ）。",
        "任何真理都标志着主观与客观相符合，包含不依赖人和人的意识的客观内容",
        "真理是对事物某些方面的正确反映，需要扩展",
        "就人类认识的本性来说，能够正确认识无限发展着的物质世界",
        "真理是对事物一定程度近似正确的反映，需要深化",
        "AC",
    ),
    (
        "任性不是自由，无知不能获得自由，自由是有条件的，包括（ ）。",
        "认识条件",
        "实践条件",
        "物质水平",
        "精神境界",
        "AB",
    ),
    (
        "人民群众是历史的创造者，这种创造作用通过多方面的活动表现出来。人民群众在创造历史过程中的决定作用主要表现在（ ）。",
        "人民群众是社会物质财富的创造者",
        "人民群众是社会精神财富的创造者",
        "人民群众是社会变革的决定力量",
        "人民群众决定社会制度的性质",
        "ABC",
    ),
    (
        "社会意识在反映社会存在的同时，还具有自身特有的发展规律，即相对独立性。社会意识相对独立性的表现包括（ ）。",
        "社会意识与社会存在发展变化的不完全同步性",
        "社会意识与社会经济发展水平的不平衡性",
        "社会意识的发展具有历史继承性",
        "社会意识各种形式之间相互影响、相互作用，并对社会存在具有能动的反作用",
        "ABCD",
    ),
    (
        "价值规律的内容和要求是（ ）。",
        "商品的价值量由生产商品的社会必要劳动时间决定",
        "商品交换以商品的价值量为基础",
        "按照等价交换的原则进行交换",
        "商品的价值围绕市场上下波动",
        "ABC",
    ),
    (
        "生产商品的劳动二重性是指（ ）。",
        "个别劳动",
        "社会劳动",
        "具体劳动",
        "抽象劳动",
        "CD",
    ),
    (
        "经济全球化表现为（ ）。",
        "生产全球化",
        "贸易全球化",
        "金融全球化",
        "企业经营全球化",
        "ABC",
    ),
    (
        "资本家获取剩余价值的两种基本方法分别是（ ）。",
        "绝对剩余价值生产",
        "海外掠夺",
        "计时工资",
        "相对剩余价值生产",
        "AD",
    ),
    (
        "社会主义实现模式多样化的原因在于（ ）。",
        "生产力发展状况和社会发展阶段不同",
        "历史文化传统不同",
        "时代和实践的不断发展",
        "指导思想不同",
        "ABC",
    ),
    (
        "实现共产主义是历史发展的必然，其理论依据有（ ）。",
        "是由人类社会的发展规律所决定的",
        "是人类社会基本矛盾运动的必然结果",
        "是实现全人类解放和自由发展的根本要求和体现",
        "与人民群众对理想社会的向往和追求无关",
        "ABC",
    ),
    (
        "马克思主义经典作家揭示的共产主义社会的基本特征包括（ ）。",
        "物质财富极大丰富，消费资料按需分配",
        "社会关系高度和谐，人们精神境界极大提高",
        "每个人自由而全面的发展",
        "阶级和国家依然长期存在",
        "ABC",
    ),
    (
        "共产主义社会物质财富极大丰富，其具体表现有（ ）。",
        "社会生产力高度发展，产品极大丰富",
        "实行普遍的生产资料公有制",
        "个人消费品实行按需分配",
        "脑力劳动与体力劳动的差别依然长期存在",
        "ABC",
    ),
]

JUDGE = [
    ("坚持马克思主义就是要完全、彻底地把马克思主义经典作家的理论贯彻下去，不允许一丝一毫的修改。", "✗"),
    ("马克思主义是 19 世纪的产物，现在是 21 世纪了，时代变了，马克思主义已经过时了。", "✗"),
    ("时间和空间是运动着的物质的基本存在形式。", "✓"),
    ("世界观是对世界的总体看法和把握，而哲学是系统化、理论化的世界观。", "✓"),
    ("发展的实质是新事物的产生和旧事物的灭亡。", "✓"),
    ("任何成功的实践都是真理尺度和价值尺度的统一，是合规律性和合目的性的统一。", "✓"),
    ("列宁说：“没有革命的理论，就不会有革命的行动”，这一命题说明革命理论比革命行动更重要。", "✗"),
    ("社会基本矛盾的运动决定着社会形态的依次更替。", "✓"),
    ("逻辑证明能够取代实践作为检验真理的标准。", "✗"),
    ("经济基础决定上层建筑，因此上层建筑是消极被动、毫无作用的。", "✗"),
    ("马克思指出，人的本质不是单个人所固有的抽象物，在其现实性上，它是一切社会关系的总和。", "✓"),
    ("社会劳动生产率与商品价值量成正比例。", "✗"),
    ("人民群众创造历史的活动并不是不受任何限制的，它总是受到一定社会历史条件的制约。", "✓"),
    ("有两种劳动，一种是具体劳动，一种是抽象劳动。", "✗"),
    ("资本家发给工人的工资是工人的“劳动所得”。", "✗"),
    ("在共产主义社会，劳动不再仅仅是谋生的手段，而成为生活的第一需要。", "✓"),
    ("苏联模式是在特定历史条件下的产物，它并不是社会主义唯一的发展模式。", "✓"),
    ("社会主义的发展是前进性和曲折性统一的过程。", "✓"),
    ("在共产主义社会，劳动不再仅仅是谋生的手段，而成为生活的第一需要。", "✓"),
    ("共产主义仅指共产主义制度这一种含义。", "✗"),
]

SHORT_ANSWER = [
    (
        "请阐述什么是马克思主义。",
        "\n".join([
            "马克思主义是什么包括以下五个方面：",
            "（1）马克思主义是由马克思和恩格斯创立并为后继者所不断发展的科学理论体系。",
            "（2）是关于自然、社会和人类思维发展的一般规律的学说。",
            "（3）是关于社会主义必然代替资本主义、最终实现共产主义的学说。",
            "（4）是关于无产阶级解放、全人类解放和每个人自由而全面发展的学说。",
            "（5）是无产阶级政党和社会主义国家的指导思想，是指引人民创造美好生活的行动指南。",
        ]),
    ),
    (
        "请简述如何自觉学习和运用马克思主义。",
        "\n".join([
            "自觉学习和运用马克思主义有以下四个方面：",
            "（1）努力学习和掌握马克思主义的基本立场、基本观点和基本方法。",
            "（2）努力学习和掌握马克思主义中国化时代化的理论成果。",
            "（3）坚持理论联系实际的马克思主义学风。",
            "（4）自觉将马克思主义内化于心、外化于行。",
        ]),
    ),
    (
        "请简述物质和意识的辩证关系。",
        "\n".join([
            "物质和意识的辩证关系包括以下两个方面：",
            "（1）物质决定意识。意识是自然界长期发展的产物；意识是社会历史发展的产物；意识是人脑的机能；意识是客观世界的主观印象，人脑对客观存在的反映。",
            "（2）意识对物质具有能动的反作用。意识具有目的性和计划性；意识具有创造性；意识具有指导实践改造客观世界的作用；意识具有调控人的行为和生理活动的作用。",
        ]),
    ),
    (
        "请简述马克思科学实践观的意义。",
        "\n".join([
            "马克思科学实践观的意义有以下四个方面：",
            "（1）克服了旧唯物主义的根本缺陷，为辩证唯物主义的创立奠定了科学的理论基础。",
            "（2）揭示了实践对认识的决定作用，为能动的、革命的反映论的创立奠定了科学的理论基础。",
            "（3）在人类思想史上第一次揭示了社会生活的实践本质，为唯物史观的创立奠定了科学的理论基础。",
            "（4）为人们能动地认识世界和改造世界提供了基本的思想方法和工作方法。",
        ]),
    ),
    (
        "请简述真理与谬误的辩证关系。",
        "\n".join([
            "真理与谬误的辩证关系有以下方面：",
            "（1）真理与谬误相互对立。",
            "（2）真理与谬误的对立又是相对的，它们在一定条件下能够相互转化。",
            "（3）真理和谬误的对立统一关系表明，真理总是同谬误相比较而存在、相斗争而发展的。",
        ]),
    ),
    (
        "请简述为什么人工智能不能取代或超越人类智能。",
        "\n".join([
            "人工智能无法取代人类智能是因为以下四个方面：",
            "（1）人类意识是知情意的统一体。",
            "（2）社会性是人的意识所固有的本质属性，而人工智能不可能真正具备人的社会属性。",
            "（3）人类的自然语言是思维的物质外壳和意识的现实形式，而人工智能难以完全具备理解自然语言真实意义的能力。",
            "（4）人工智能能够获得人类意识中可以化约为数字信号的内容，但人脑中有许多东西是无法被化约的。",
        ]),
    ),
    (
        "请简述社会意识具有相对独立性的主要表现。",
        "\n".join([
            "社会意识具有相对独立性的主要表现为以下三个方面：",
            "（1）社会意识与社会存在发展具有不完全同步性和不平衡性。",
            "（2）社会意识内部各种形式之间存在相互影响且各自具有历史继承性。",
            "（3）社会意识对社会存在具有能动的反作用，这是相对独立性最突出的表现。",
        ]),
    ),
    (
        "请简述科学技术在社会发展中的双重社会效应。",
        "\n".join([
            "科学技术具有积极和消极双重效应：",
            "（1）积极效应：科学技术是第一生产力。推动生产力快速发展，改变生产方式、生活方式；推动社会经济发展，改善人们生活，促进思想观念变革，推动社会进步。",
            "（2）消极效应：如果科技使用不当，会带来负面后果。例如资源过度消耗、环境污染；也可能被错误利用，带来社会风险。科技本身不是问题，负面影响根源于人类不当的社会制度、价值观念和使用方式。",
        ]),
    ),
]

CALC = [
    (
        "比亚迪深圳厂区一条新能源整车生产线，该生产线预付资本总额 4800 万元，资本有机构成 3:1，利润率为 25%。请列式计算（作答须附上公式）：<br>(1) 该生产线创造的剩余价值是多少？<br>(2) 该生产线的剩余价值率是多少？",
        "(1) 求剩余价值：\n已知：c+v = 4800 万元，c:v = 3:1，p' = 25%\nm = (c+v) × p' = 4800 × 25% = 1200 万元\n(2) 求剩余价值率：\nv = (c+v) × 1/(3+1) = 4800 × 1/4 = 1200 万元\nm' = m / v × 100% = 1200 / 1200 × 100% = 100%",
        "(1) 求剩余价值：\n已知：c+v = 4800 万元，c:v = 3:1，p' = 25%\nm = (c+v) × p' = 4800 × 25% = 1200 万元\n(2) 求剩余价值率：\nv = (c+v) × 1/(3+1) = 4800 × 1/4 = 1200 万元\nm' = m / v × 100% = 1200 / 1200 × 100% = 100%",
    ),
    (
        "宁德时代福建基地一条动力电池生产线，该生产线预付资本总额 5000 万元，其中购买生产资料花费 4000 万元，购买劳动力花费 1000 万元，在多轮生产后资本总额变为 8000 万元。请列式计算（作答须附上公式）：<br>(1) 该生产线创造的剩余价值率是多少？<br>(2) 该生产线的利润率是多少？",
        "(1) 求剩余价值率：\nm = W - (c+v) = 8000 - 5000 = 3000 万元\nm' = m / v × 100% = 3000 / 1000 × 100% = 300%\n(2) 求利润率：\np' = m / (c+v) × 100% = 3000 / 5000 × 100% = 60%",
        "(1) 求剩余价值率：\nm = W - (c+v) = 8000 - 5000 = 3000 万元\nm' = m / v × 100% = 3000 / 1000 × 100% = 300%\n(2) 求利润率：\np' = m / (c+v) × 100% = 3000 / 5000 × 100% = 60%",
    ),
]

ANALYSIS = [
    (
        "请运用科学技术社会作用二重性原理，分析人工智能发展带来的机遇与挑战，说明我们应当怎样引导科技向善。",
        "\n".join([
            "（1）科学技术是先进生产力的集中体现，是推动社会历史发展的有力杠杆。",
            "（2）科学技术的社会作用具有二重性。",
            "（3）我们要树立正确科技观，坚持趋利避害。",
        ]),
    ),
    (
        "请运用对立统一规律，评析“人工智能越强，人类就会被人工智能取代”这一观点。",
        "\n".join([
            "（1）矛盾即对立统一，斗争性与同一性是矛盾的两个基本属性。",
            "（2）矛盾具有同一性，矛盾双方相互依存、相互贯通，在一定条件下相互转化。",
            "（3）这一观点只看到矛盾的斗争性，忽略矛盾的同一性，是片面的形而上学看法。",
        ]),
    ),
    (
        "运用“人民群众在历史发展中的作用”的原理，说明为什么必须始终坚持人民主体地位、紧紧依靠人民推进中国式现代化。",
        "\n".join([
            "（1）人民群众是社会物质财富的创造者。",
            "（2）人民群众是社会精神财富的创造者。",
            "（3）人民群众是社会变革的决定力量。",
            "（4）同时要看到人民群众创造历史的活动受社会历史条件制约。",
        ]),
    ),
    (
        "说明党的群众路线的基本内容，并分析新时代治国理政实践是如何贯彻群众路线的。",
        "\n".join([
            "（1）党的群众路线的基本内容是：一切为了群众，一切依靠群众，从群众中来，到群众中去。",
            "（2）一切为了群众、一切依靠群众。",
            "（3）从群众中来、到群众中去。",
            "（4）坚持人民监督与自我革命相统一。",
        ]),
    ),
]


def needs_math_font(ch: str) -> bool:
    code = ord(ch)
    if code <= 0x7E or ch in "\n\t\r":
        return False
    if 0x4E00 <= code <= 0x9FFF:
        return False
    if ch in CHINESE_PUNCT:
        return False
    return True


def build_bank():
    questions = []

    for i, (stem, a, b, c, d, ans) in enumerate(SINGLE_CHOICE, start=1):
        questions.append(
            make_question(
                qid=f"m_sc{i}",
                number=i,
                display_number=f"单{i}",
                category="choice",
                original_type="single_choice",
                section="一、单项选择题",
                stem_html=stem,
                reference_answer=ans,
                options=opts_abcd(a, b, c, d),
            )
        )

    for i, (stem, a, b, c, d, ans) in enumerate(MULTI_CHOICE, start=1):
        questions.append(
            make_question(
                qid=f"m_mc{i}",
                number=i,
                display_number=f"多{i}",
                category="multi_choice",
                original_type="multi_choice",
                section="二、多项选择题",
                stem_html=stem,
                reference_answer=ans,
                options=opts_abcd(a, b, c, d),
            )
        )

    for i, (stem, ans) in enumerate(JUDGE, start=1):
        questions.append(
            make_question(
                qid=f"m_j{i}",
                number=i,
                display_number=f"判{i}",
                category="judge",
                original_type="judge",
                section="三、判断题",
                stem_html=stem,
                reference_answer=ans,
            )
        )

    for i, (stem, ans) in enumerate(SHORT_ANSWER, start=1):
        questions.append(
            make_question(
                qid=f"m_s{i}",
                number=i,
                display_number=f"简{i}",
                category="short",
                original_type="short",
                section="四、简答题",
                stem_html=stem,
                reference_answer=ans,
            )
        )

    for i, (stem, ans, steps) in enumerate(CALC, start=1):
        questions.append(
            make_question(
                qid=f"m_c{i}",
                number=i,
                display_number=f"计{i}",
                category="calc",
                original_type="calc",
                section="五、计算题",
                stem_html=stem,
                reference_answer=ans,
                reference_steps=steps,
            )
        )

    for i, (stem, ans) in enumerate(ANALYSIS, start=1):
        questions.append(
            make_question(
                qid=f"m_a{i}",
                number=i,
                display_number=f"综{i}",
                category="analysis",
                original_type="analysis",
                section="六、综合分析题",
                stem_html=stem,
                reference_answer=ans,
            )
        )

    counts = {
        "choice": len(SINGLE_CHOICE),
        "multi_choice": len(MULTI_CHOICE),
        "judge": len(JUDGE),
        "short": len(SHORT_ANSWER),
        "calc": len(CALC),
        "analysis": len(ANALYSIS),
    }

    assert len(questions) == 74, f"Expected 74 questions, got {len(questions)}"
    assert [counts["choice"], counts["multi_choice"], counts["judge"], counts["short"], counts["calc"], counts["analysis"]] == [20, 20, 20, 8, 2, 4]
    ids = [q["id"] for q in questions]
    assert len(ids) == len(set(ids)), "Duplicate question IDs found!"

    bank = {
        "subjectId": "marxism",
        "subjectName": "马克思主义",
        "description": "马克思主义基本原理期末复习题纲",
        "categories": [
            {"id": "choice", "name": "单项选择题", "count": counts["choice"]},
            {"id": "multi_choice", "name": "多项选择题", "count": counts["multi_choice"]},
            {"id": "judge", "name": "判断题", "count": counts["judge"]},
            {"id": "short", "name": "简答题", "count": counts["short"]},
            {"id": "calc", "name": "计算题", "count": counts["calc"]},
            {"id": "analysis", "name": "综合分析题", "count": counts["analysis"]},
        ],
        "questions": questions,
    }

    json_str = json.dumps(bank, ensure_ascii=False, separators=(",", ":"))
    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "w", encoding="utf-8") as f:
        f.write(json_str)

    # Check special characters against math_symbols.ttf
    specials = sorted({ch for ch in json_str if needs_math_font(ch)})
    missing = []
    try:
        from fontTools.ttLib import TTFont

        font = TTFont(FONT_PATH)
        cmap = font.getBestCmap() or {}
        missing = [ch for ch in specials if ord(ch) not in cmap]
        font_status = f"checked with fontTools, missing={missing}"
    except ImportError:
        allowed = set("✓✗×")
        missing = [ch for ch in specials if ch not in allowed]
        font_status = f"fontTools not installed, checked against {sorted(allowed)}, unexpected={missing}"

    print(
        f"Wrote {OUT_PATH} ({os.path.getsize(OUT_PATH) // 1024} KB), "
        f"total={len(questions)}, counts={counts}, specials={specials}, {font_status}"
    )
    if missing:
        raise RuntimeError(f"Missing glyphs in math_symbols.ttf: {missing}")


if __name__ == "__main__":
    build_bank()

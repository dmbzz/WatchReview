# 腕上复习（WatchReview）使用与开发文档

专为圆形 AMOLED Android 智能手表（实测适配 **OPPO Watch `OWW251`**，ColorOS Watch Android 11）打造的纯离线复习题应用。

- **包名**：`com.watchreview.app`
- **当前版本**：`2.0.0`（Release R8 压缩混淆 + 单 Activity 零 IPC 架构）
- **安装包体积**：约 **1.23 MB**（含电子电工 90 题 + 10 张电路图、马克思主义 74 题，合计 **164 题**，及 60 KB 数学符号子集字库）
- **冷启动耗时**：约 **436 ms**（实测 OPPO Watch `OWW251`）

---

## 一、软件功能与使用说明

### 1. 页面层级

```
首页（学科列表）
  ├─ 电子电工（90 题 · 4 类题型）
  │    ├─ 快捷搜全部 (90)  →  全库搜索结果列表
  │    ├─ 选择题 (28)      →  题型列表 + 内嵌搜索栏
  │    ├─ 填空题 (34)      →  题型列表 + 内嵌搜索栏
  │    ├─ 判断正误题 (14)  →  题型列表 + 内嵌搜索栏
  │    └─ 简答题 (14)      →  题型列表 + 内嵌搜索栏
  │         └─ 题目详情页（支持左右滑按顺序切换）
  │              └─ 电路图全屏缩放查看器（带图题）
  └─ 马克思主义（74 题 · 6 类题型）
       ├─ 快捷搜全部 (74)  →  全库搜索结果列表
       ├─ 单项选择题 (20)  →  题型列表 + 内嵌搜索栏
       ├─ 多项选择题 (20)  →  题型列表 + 内嵌搜索栏
       ├─ 判断题 (20)      →  题型列表 + 内嵌搜索栏
       ├─ 简答题 (8)       →  题型列表 + 内嵌搜索栏
       ├─ 计算题 (2)       →  题型列表 + 内嵌搜索栏
       └─ 综合分析题 (4)   →  题型列表 + 内嵌搜索栏
            └─ 题目详情页（支持左右滑按顺序切换）
```

> 提示：从搜索结果点进题目后，左右滑动只会在**当前搜索命中的题目列表**内按顺序切换。

### 2. 分题型展示规则

| 题型分类 | 题目概览列表页（点击前） | 题目详情页（点击后） | 是否显示解析要点/步骤 |
| :--- | :--- | :--- | :--- |
| **单选 / 选择题** (`choice`) | **答案置顶**（如 `答案：B · 120°`）<br>下方为题目预览 | **答案卡置顶**（无需下滑）<br>下方：题干 → 配图(如有) → 选项高亮 | **否**（已精简去掉） |
| **多项选择题** (`multi_choice`) | **答案置顶**（如 `答案：ABD · ...`）<br>下方为题目预览 | **答案卡置顶**（展示全部正确项字母与内容）<br>下方：题干 → 所有正确选项绿框高亮 | **否**（已精简去掉） |
| **填空题** (`fill`) | **答案置顶**（如 `答案：电源；负载；...`）<br>下方为题目预览 | **答案卡置顶**（多空自动编号 `①②③`）<br>下方：完整题干 | **否**（已精简去掉） |
| **判断 / 判断正误题** (`judge`) | **答案置顶**（绿色 `✓ 正确` / 红色 `✗ 错误`）<br>下方为题目预览 | **答案卡置顶**（绿/红高亮 `✓`/`✗`）<br>下方：完整题干 | **否**（已精简去掉） |
| **简答题** (`short`) | **先显示题目预览**<br>（带图题标注蓝色「`图`」标记） | **先显示题目 + 电路图(如有)**<br>下方：标准答案卡 + 详细步骤 | **是**（保留完整步骤） |
| **计算题** (`calc`) | **先显示题目预览** | **先显示题目**<br>下方：标准答案卡 + 详细步骤 | **是**（保留完整步骤） |
| **综合分析题** (`analysis`) | **先显示题目预览** | **先显示题目**<br>下方：标准答案卡 + 详细步骤 | **是**（保留完整步骤） |

### 3. 操作手势与表冠说明

| 操作 | 位置 | 效果 |
| :--- | :--- | :--- |
| **点击顶部整个胶囊**（`‹ ...`） | 分类页 / 概览页 / 详情页 | **立即返回上一页**（整条胶囊任意位置都可点） |
| **左右滑动屏幕** | 题目详情页 | 按顺序切换 **上一题 / 下一题**（`ViewPager2`） |
| **旋转表冠 / 上下滑动屏幕** | 分类页 / 概览页 / 详情页 | **上下滚动当前内容**（1:1 复刻系统设置表冠手感，轻震反馈） |
| **往下滑浏览列表** | 题目概览页 | 「关键词搜题」栏跟随列表**平滑上滑并淡出隐藏**，腾出更多视野 |
| **上滑回到列表顶部** | 题目概览页 | 「关键词搜题」栏**自动带回弹动画重新弹出** |
| **点击搜索框** | 题目概览页 | 拉起手表输入法（如搜狗手表输入法），支持**多词空格分词 AND 匹配**，命中词琥珀色高亮 |
| **点击电路图** | 题目详情页（带图题） | 打开全屏白底电路图；支持**双击放大/还原**（`1× ↔ 2.4×`）、**双指缩放**、**拖动查看** |
| **点击底部「字号：中」** | 题目详情页底部 | 循环切换 **小 / 中 / 大** 三档字号，自动记忆偏好 |

---

## 二、安装、编译与性能加速方法

### 1. 环境准备

- 电脑端：Windows + `adb`（Android SDK Platform-Tools）
- 手表端：打开 **设置 → 关于手表 → 连续点击版本号** 开启开发者选项 → 打开 **ADB 调试 / USB 调试**，用充电底座/数据线连接电脑并在手表上点击「允许调试」。

### 2. 直接安装现成 Release APK（推荐）

现成安装包路径：
```
app\build\outputs\apk\release\app-release.apk
```

在 PowerShell 中依次执行：

```powershell
# 1. 确认手表已连接（输出中应显示 device）
adb devices

# 2. 覆盖安装（如果同时连着多台设备，请加上 -s <设备序列号>）
adb install -r "app\build\outputs\apk\release\app-release.apk"

# 3. （强烈推荐）触发手表端 ART speed AOT 预编译，提前编译为原生 ARM 机器码
adb shell cmd package compile -m speed -f com.watchreview.app

# 4. 启动应用
adb shell am start -S -n com.watchreview.app/.ui.MainActivity
```

> 说明：步骤 3 只需在每次覆盖安装新版 APK 后执行一次，可显著降低手表初次点击与滑动的抖动。

### 3. 从源码重新编译 Release 包

本项目依赖环境：
- **JDK 17**：配置 `JAVA_HOME` 指向本机 JDK 17 目录
- **Android SDK 34**：在根目录 `local.properties` 中设置 `sdk.dir=<你的 Android SDK 路径>`
- **Gradle 8.4**（AGP `8.3.2`，Kotlin `1.9.24`）
- **国内镜像**：已在 `settings.gradle.kts` 配置阿里云 Maven 镜像（`maven.aliyun.com`）

编译命令：

```powershell
$env:JAVA_HOME = "<你的 JDK 17 路径>"
gradle --project-dir "<项目根目录>" assembleRelease --no-daemon
```

编译产物位于 `app\build\outputs\apk\release\app-release.apk`（已开启 R8 代码压缩与资源裁剪，并使用 debug 签名方便直接 ADB 安装）。

### 4. 常见问题排查

- **`more than one device/emulator`**：先 `adb devices` 查看手表序列号，所有 `adb` 命令前加 `-s <序列号>`。
- **`INSTALL_FAILED_USER_RESTRICTED` 或安装卡住**：查看手表屏幕是否弹出了安全确认框，手动点击「允许/继续安装」。
- **`cmd package compile` 报错或无权限**：部分 ROM 限制此命令，不影响正常使用，Release 包仍会正常走 JIT/ART。
- **中文路径提示警告**：`gradle.properties` 中已配置 `android.overridePathCheck=true`，可正常编译。

---

## 三、导入新题目的要求与方法

### 1. 两种导入方式

#### 方式 A：免重装热导入（适合纯文字新科目题库）

应用启动时会同时读取内置 `assets/banks/*.json` 和外部目录中的 `*.json`，按 `subjectId` 合并（**外部同名 `subjectId` 会覆盖内置，不同 `subjectId` 会追加到首页学科列表**，「电子电工」`ee` 始终排第一）：

```powershell
adb push ".\my_physics.json" "/sdcard/Android/data/com.watchreview.app/files/banks/my_physics.json"
# 重启应用生效
adb shell am start -S -n com.watchreview.app/.ui.MainActivity
```

> 注意：方式 A 仅热加载 JSON 文字题库；**带电路图/插图的新题目**请使用下方方式 B 内置打包。

#### 方式 B：内置打包（适合含配图或新增特殊数学符号）

1. 将转换好的题库 JSON 放到 `app\src\main\assets\banks\<科目>.json`（可参考 [scripts/prepare_assets.py](scripts/prepare_assets.py) 与 [scripts/build_marxism_bank.py](scripts/build_marxism_bank.py)）。
2. 若有配图，将 PNG 放到 `app\src\main\assets\diagrams\<文件名>.png`（JSON 中 `diagramAsset` 填 `"diagrams/<文件名>.png"`）。
3. 若新题库包含**内置字库未收录的特殊符号**，先更新/运行 `scripts/prepare_assets.py` 重建 `app\src\main\assets\fonts\math_symbols.ttf`（详见第 4 小节）。
4. 重新执行 `assembleRelease` 编译并 `adb install -r` 安装。

### 2. 标准 JSON 格式规范

#### 顶层字段

| 字段 | 类型 | 必填 | 说明 |
| :--- | :--- | :---: | :--- |
| `subjectId` | `string` | 是 | 学科唯一 ID（如 `"ee"`、`"physics"`） |
| `subjectName` | `string` | 是 | 首页与分类页显示的学科名称（如 `"电子电工"`） |
| `description` | `string` | 否 | 题库说明 |
| `categories` | `array` | 是 | 分类按钮列表，每项为 `{"id": "...", "name": "...", "count": 数量}` |
| `questions` | `array` | 是 | 题目数组（见下表） |

`category` 支持的 **7 个标准值**：
- **客观题（概览与详情答案置顶，无解析要点）**：
  - `"choice"` — 单选/选择题（若 `originalType` 为 `"single_choice"`，标签显示「单选」，否则显示「选择」）
  - `"multi_choice"` — 多项选择题（`referenceAnswer` 填写拼接的大写字母，如 `"ABD"`，详情页所有正确选项同时绿框高亮）
  - `"fill"` — 填空题
  - `"judge"` — 判断题 / 判断正误题
- **主观题（概览先显示题目，详情先题后答案 + 详细步骤）**：
  - `"short"` — 简答题（含原卷计算、化简、作图题）
  - `"calc"` — 计算题
  - `"analysis"` — 综合分析题

#### 单题字段 (`questions[i]`)

| 字段 | 类型 | 必填 | 说明 |
| :--- | :--- | :---: | :--- |
| `id` | `string` | 是 | 题库内唯一 ID（如 `"q01"`），用于缓存键，**不可重复** |
| `number` | `int` | 是 | 原卷题号 |
| `displayNumber` | `string` | 是 | 界面展示题号（如 `"Q35"`、重号可写 `"Q44(1)"`） |
| `category` | `string` | 是 | `"choice"` / `"multi_choice"` / `"fill"` / `"judge"` / `"short"` / `"calc"` / `"analysis"` |
| `originalType` | `string` | 否 | 原始题型标签（如 `"single_choice"`、`"draw"`、`"calc"`） |
| `stemHtml` | `string` | 是 | 题干内容（支持下方 HTML/公式标记） |
| `plainPreview` | `string` | 是 | 列表页纯文本预览（不含 HTML 标签，用于关键词高亮） |
| `plainSearchText` | `string` | 是 | **全小写**检索索引文本（建议拼接：题号 + 纯文本题干 + 选项 + 知识点 + 答案） |
| `options` | `array` | 选择题必填 | 选项数组 `[{"key":"A","html":"90°"}, ...]`，**最多 4 项（A–D）** |
| `referenceAnswer` | `string` | 是 | 标准答案。单选题填选项字母（如 `"B"`）；多选题填拼接字母（如 `"ABD"`）；判断题填 `"✓"` 或 `"✗"`；多空填空题用中文分号 `；` 分隔 |
| `referenceSteps` | `string` | 简答题建议填 | 详细步骤，换行 `\n` 会自动渲染为独立分段 |
| `knowledgePoints` | `array` | 否 | 知识点标签数组（详情页题干标题最多显示前 2 个） |
| `diagramAsset` | `string\|null` | 否 | 相对 `assets/` 的图片路径（如 `"diagrams/q76.png"`），无图填 `null` |

### 3. 最小完整 JSON 示例（含多选题示范）

```json
{
  "subjectId": "demo",
  "subjectName": "示例科目",
  "description": "示范题库",
  "categories": [
    { "id": "choice", "name": "选择题", "count": 1 },
    { "id": "multi_choice", "name": "多项选择题", "count": 1 },
    { "id": "fill", "name": "填空题", "count": 1 },
    { "id": "judge", "name": "判断正误题", "count": 1 },
    { "id": "short", "name": "简答题", "count": 1 }
  ],
  "questions": [
    {
      "id": "d01",
      "number": 1,
      "displayNumber": "Q1",
      "category": "choice",
      "stemHtml": "正弦电流有效值为 10A，最大值为（ ）。",
      "plainPreview": "正弦电流有效值为 10A，最大值为（ ）。",
      "plainSearchText": "d01 q1 1 正弦电流有效值为 10a 最大值 10√2a",
      "options": [
        { "key": "A", "html": "10A" },
        { "key": "B", "html": "10√2A" },
        { "key": "C", "html": "20A" },
        { "key": "D", "html": "5A" }
      ],
      "referenceAnswer": "B",
      "referenceSteps": "",
      "knowledgePoints": ["正弦交流电"],
      "diagramAsset": null
    },
    {
      "id": "d02",
      "number": 2,
      "displayNumber": "Q2",
      "category": "multi_choice",
      "originalType": "multi_choice",
      "stemHtml": "以下属于马克思主义基本组成部分的有（ ）。",
      "plainPreview": "以下属于马克思主义基本组成部分的有（ ）。",
      "plainSearchText": "d02 q2 2 马克思主义 基本组成部分 哲学 政治经济学 科学社会主义",
      "options": [
        { "key": "A", "html": "马克思主义哲学" },
        { "key": "B", "html": "马克思主义政治经济学" },
        { "key": "C", "html": "空想社会主义" },
        { "key": "D", "html": "科学社会主义" }
      ],
      "referenceAnswer": "ABD",
      "referenceSteps": "",
      "knowledgePoints": ["马克思主义导论"],
      "diagramAsset": null
    },
    {
      "id": "d03",
      "number": 3,
      "displayNumber": "Q3",
      "category": "fill",
      "stemHtml": "反演定律：<span class=\"ov\">A</span> + <span class=\"ov\">B</span> = <u>&nbsp;&nbsp;&nbsp;</u>。",
      "plainPreview": "反演定律：A + B = ___。",
      "plainSearchText": "d03 q3 3 反演定律 a b 逻辑代数",
      "options": [],
      "referenceAnswer": "<span class=\"ov\">A·B</span>",
      "referenceSteps": "",
      "knowledgePoints": ["反演定律"],
      "diagramAsset": null
    },
    {
      "id": "d04",
      "number": 4,
      "displayNumber": "Q4",
      "category": "judge",
      "stemHtml": "电容在直流稳态下相当于开路。",
      "plainPreview": "电容在直流稳态下相当于开路。",
      "plainSearchText": "d04 q4 4 电容 直流稳态 开路",
      "options": [],
      "referenceAnswer": "✓",
      "referenceSteps": "",
      "knowledgePoints": ["电容特性"],
      "diagramAsset": null
    },
    {
      "id": "d05",
      "number": 5,
      "displayNumber": "Q5",
      "category": "short",
      "stemHtml": "写出感抗与容抗公式。",
      "plainPreview": "写出感抗与容抗公式。",
      "plainSearchText": "d05 q5 5 感抗 容抗 公式",
      "options": [],
      "referenceAnswer": "X_L = ωL；X_C = 1/(ωC)",
      "referenceSteps": "1. 感抗：X_L = ωL = 2πfL（Ω）。\n2. 容抗：X_C = 1/(ωC) = 1/(2πfC)（Ω）。",
      "knowledgePoints": ["感抗", "容抗"],
      "diagramAsset": null
    }
  ]
}
```

### 4. 公式、HTML 与特殊符号字库规范

应用通过 [RichMathFormatter.kt](app/src/main/java/com/watchreview/app/ui/RichMathFormatter.kt) 在本地原生渲染富文本公式（**无需 WebView 或 LaTeX 引擎**）：

| 写法 | 渲染效果 | 适用位置 |
| :--- | :--- | :--- |
| `<span class="ov">A·B</span>` 或 `B̅`（组合顶线 `\u0305`） | 自定义绘制水平逻辑非顶线 | 题干 / 答案 / 选项 / 步骤 |
| `<sub>B</sub>` 或纯文本 `I_S`、`R_B1`、`U_AB` | 自动缩小的下标排版 | 答案 / 选项 / 步骤自动识别 `字母_1~3位字母数字`；题干请用 `<sub>` |
| `<u>&nbsp;&nbsp;&nbsp;</u>` | 规范填空下划线 | 题干 |
| `<br>` | 换行 | 题干 |
| `① ② ③`（填空题 `referenceAnswer` 中用 `；` 分隔） | 详情页自动拆分为多行 `① ...` `② ...` | 填空题答案 |
| `✓` / `✗`（也兼容 `√` / `对` / `正确`） | 绿色 `✓ 正确` / 红色 `✗ 错误` | 判断题答案 |

**数学符号字库**：
- OPPO Watch 系统内置符号字体为裁剪版，直接显示容易出现方块 `□`。
- 本应用内置了从 `arialuni.ttf` 子集化提取的 [math_symbols.ttf](app/src/main/assets/fonts/math_symbols.ttf)（仅 **60 KB**，189 字形），已完整覆盖全部常见电工/数学符号：
  `° ² ³ × · ± ÷ ≤ ≥ ≠ ≈ ≡ ∞ ∑ ∏ √ ∠ ∥ ⊥ ⇒ ⇔ ∈ ∉ Δ Σ Ω α β γ δ ε θ λ μ π ρ σ φ ω ′ ″ ⁰ ¹ ² ³ ⁴ ⁵ ⁶ ⁷ ⁸ ⁹ ⁺ ⁻ ₀ ₁ ₂ ₃ ₄ ₅ ₆ ₇ ₈ ₉ ①–⑩ △ ✓ ✗ ／ ～ İ −` 及组合顶线/点 `\u0305`、`\u0307`。
- 如果后续导入的新学科需要更多特殊符号，修改 [scripts/prepare_assets.py](scripts/prepare_assets.py) 中的 `extra_symbols` 后运行 `py scripts\prepare_assets.py --src-json <题库JSON> --src-diagrams <配图目录>` 即可重新生成并校验字形零缺失。

---

## 四、手表屏幕适配与交互架构说明

### 1. 目标设备实测参数

| 项目 | 实测值（ADB 读取） |
| :--- | :--- |
| **型号 / 系统** | OPPO Watch (`OWW251`) / ColorOS Watch `OWW251_11_A.319` / **Android 11 (API 30)** |
| **CPU 架构 / 存储** | `armeabi-v7a`（32 位 ARM） / 可用约 21 GB |
| **物理屏幕** | **正圆形 (`FLAG_ROUND`)**，约 1.46 英寸，60Hz AMOLED（500 nit） |
| **分辨率 / 密度** | **`466 × 466 px`**，`320 dpi`（`density = 2.0`, xhdpi） |
| **逻辑尺寸** | **`233 × 233 dp`**（绝对内切正方形安全区约 `165 × 165 dp`） |
| **物理输入** | 旋转表冠 `oplus_crown`（`SOURCE_MOUSE` / `AXIS_VSCROLL`）+ 搜狗手表输入法 |

### 2. 圆屏安全区与排版适配规范

正圆屏在不同垂直高度 $y$（单位 `dp`，半径 $R = 116.5$）处的水平可用弦宽为：

$$w(y) = 2\sqrt{R^2 - (R - y)^2}$$

- $y = 14\,\text{dp}$ 时可用宽约 `111 dp` → 因此**顶部返回胶囊**高度限制为 `30 dp`、文字精简居中（如 `‹ 1/14 Q76`），避免两侧圆角裁切。
- $y = 50\,\text{dp}$ 时可用宽约 `194 dp` → 因此**详情页与列表页内容起点**设在 `paddingTop = 48~50 dp`（含搜索栏的列表页为 `104 dp`），首屏主卡片稳稳落在最宽腰部。
- **底部留白**：所有可滚动容器设置 `clipToPadding="false"` 和 `paddingBottom = 56~60 dp`，滑到最后一行时文字可上移至圆屏腰部完整显示，不会被底部圆弧切角。
- **顶部黑色渐变遮罩 (`bg_top_scrim.xml`)**：在悬浮胶囊下方叠加 `50 dp` 高的 `#FF000000 → #00000000` 线性渐变，滚动时文字平滑淡出，不会从胶囊背后透字干扰阅读。
- **纯黑 AMOLED 高对比配色**：背景 `#000000`（省电且对比度最高）、卡片 `#16181F`、边框 `#282D3B`、正文 `#F3F5F8`、答案亮绿 `#4ADE80`、错误红 `#F87171`、搜题高亮琥珀 `#FBBF24`。
- **三档字号参数**（[Prefs.kt](app/src/main/java/com/watchreview/app/ui/Prefs.kt)）：

| 档位 | 题干字号 (`bodySp`) | 置顶答案 (`answerHeroSp`) | 步骤/选项 (`stepsSp`) |
| :---: | :---: | :---: | :---: |
| 小 | `13.0 sp` | `15.5 sp` | `12.5 sp` |
| 中（默认） | `14.5 sp` | `17.5 sp` | `13.8 sp` |
| 大 | `16.5 sp` | `19.5 sp` | `15.5 sp` |

### 3. 表冠适配与性能架构

- **原生表冠算法**：[HeyTapCrownScroller.kt](app/src/main/java/com/watchreview/app/ui/HeyTapCrownScroller.kt) 复刻自手表系统「设置」(`Settings.apk`) 的 `crownSmoothScrolled`，读取系统 `ViewConfigurationCompat.getScaledVerticalScrollFactor`，按 `dy = round(vDelta * 0.5f)` 直跟滚动，停手 `32 ms` 后基于最近 `120 ms` 滑动时间窗计算速度并触发单次 `fling`（限幅 `[-2000, 2000]`），每 `48 px` 轻震一次。
- **单 Activity 5 层架构**：[MainActivity.kt](app/src/main/java/com/watchreview/app/ui/MainActivity.kt) 将 5 个页面整合为同一窗口内的常驻视图层，切换分类/打开题目/查看电路图零 IPC、零重建窗口；配合 [WatchReviewApp.kt](app/src/main/java/com/watchreview/app/WatchReviewApp.kt) 启动后台预热与 [DiagramCache.kt](app/src/main/java/com/watchreview/app/data/DiagramCache.kt) 缩略图缓存，实测 GPU 帧耗时 `50th = 7 ms` / `99th = 16 ms`（稳在 60Hz `16.6 ms` 预算内）。

### 4. 适配其他尺寸或形状手表的调整建议

- **其他正圆表**（如 `454×454`、`480×480`）：当前全部布局均使用 `dp` 与弹性宽度 `match_parent` + 百分比式安全内边距，基本可直接安装运行；若屏幕更小（如 `390×390`），可在 `Prefs.kt` 中微调字号，并在 `item_question_page.xml` 中适当加大 `paddingStart/End`。
- **方形手表**：可将 `activity_category_menu.xml`、`activity_question_list.xml`、`item_question_page.xml` 中的 `paddingTop`（如 `50dp → 40dp`）与 `paddingBottom`（`60dp → 24dp`）适当收窄以提升屏幕利用率；顶部渐变遮罩可保留或减小高度。
- **非 OPPO 品牌手表表冠**：`HeyTapCrownScroller` 已同时兼容 `AXIS_VSCROLL`（`SOURCE_MOUSE`）与 `AXIS_SCROLL`（`SOURCE_ROTARY_ENCODER`）；若其他品牌手表滚轮偏快或偏慢，直接微调 `HeyTapCrownScroller.kt` 中的 `0.5f` 阻尼系数即可。

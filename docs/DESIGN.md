# Blockmate 技术设计

本文保留原型设计与算法说明，部分规划功能未实现。当前功能见 [README](../README.md)。

## 1. 定位与范围

- **目标用户**：合租学生公寓的学生，常见情况是一人用自己账户代付水电网（下称"付款人"），事后要从聊天和转账记录里重建谁欠谁；以及管理这栋楼的房东或楼管。

- **硬约束：完全离线**。Manifest 不申请 INTERNET 权限；演示数据写在
  DemoSeed 类里随 APK 打包；单台设备上用"Viewing as"切换身份演示多用户。

- **技术栈**：Java · Android Studio · 模板选 *Empty Views
  Activity*，Language 选 **Java** · minSdk 26（用 java.time.LocalDate）·
  Room（SQLite）· XML 布局 · JUnit 4。

- **金额**：一律用 long 存"分"（cents），禁止用 double 存钱。

| 刻意不做             | 原因                                                           |
|----------------------|----------------------------------------------------------------|
| 应用内支付或收款     | 涉及资金与合规；app 只记账，钱在 app 外转                      |
| 登录注册、多设备同步 | 需要服务器，违反离线约束；用角色切换演示                       |
| 实时群聊             | 同上                                                           |
| 在线翻译 API         | 外部依赖；用本地字典渲染结构化字段                             |
| 真实地图             | 外部依赖；范围只有一栋楼                                       |

## 2. 角色与可见性

只有两种角色：住户和房东/楼管。"付款人"是住户的一个属性，不是单独的角色。

| 角色               | 能做什么                                                                                         | 能看到什么                                                                       |
|--------------------|--------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------|
| 住户 Resident      | 录入账单和共同开销；登记自己的离开时段；登记转给室友或房东的款；确认收到室友转账；发布和预定二手 | 本单元账单、账本、结算；本单元室友的离开时段；**自己的**房租状态；全楼公告和二手 |
| 房东/楼管 Landlord | 录入和修改住户入住、搬出日期与租约；发布公告和活动；确认或驳回房租登记                           | 所有租客的房租状态（欠租排在前面）；全楼公告和二手。**看不到**单元内部的室友账本 |

可见性规则：

- 房租状态只有本人和房东可见。每人与房东的合同独立，室友欠不欠租与你无关。

- 单元账本对本单元所有住户可见，包括**已搬走但余额不为 0** 的人。

- 顶部"Viewing as"下拉列出所有住户和房东，切换后整个 app
  按该身份渲染。它是演示工具，不是安全机制。

## 3. 费用规则

室友之间的费用分三类，各自按一条规则分摊；房租交给房东，不进室友账本（见第
4 节）。

**日期约定**（全部含首尾）：

- **居住期**：入住日（第一晚）到搬出日（最后一晚）；搬出日为空表示仍在住。

- **离开时段**：住户自己登记的不在宿舍的日子，如寒假回国
  12/1–1/15。必须在居住期内，同一人的时段不重叠，室友可见。不登记就默认在住。

- **在住**：某天在居住期内，且不在离开时段内。

| 类型（Java 类）        | 例子           | 每天谁分                                                     | 那天没人时                                     | 提前搬走的人           |
|------------------------|----------------|--------------------------------------------------------------|------------------------------------------------|------------------------|
| 按居住 TenancyBill     | 网费           | 当天在居住期内的人，忽略离开时段                             | 付款人承担                                     | 搬出后不付             |
| 按在住 UsageBill       | 电、水、燃气   | 当天在住的人                                                 | 改由当天在居住期内的人均分；仍无人则付款人承担 | 搬出后和离开的日子不付 |
| 共同开销 SharedExpense | 买菜、请客吃饭 | 付款人勾选的参与者均分（可手动改个别金额，合计必须等于总额） | 不适用（只有一个日期）                         | 没参与就不付           |

**精确计算**：按天分摊不用浮点。每天把 840 个权重单位（840 是 1–8
的最小公倍数）平均分给当天该分的 k 个人，每人得 840/k。每人份额 = 金额 ×
个人权重 ÷
总权重，取整到分后用**最大余数法**补齐，保证合计不差一分；余数相同时按
personId 小的优先。同一天居住期内最多 8
人（已搬走但有余额的人不计）。余数用整数 amount·w mod W
比较，不用浮点；UnitTimeline 返回的列表按 id 排序；账期最长 92
天，录入时校验。测试数据里固定 A \< B \< C 的 id 顺序。

**例 1（用量账单 + 离开时段）**：电费 \$90，11/1–11/30，每天
\$3。A、B、C 都在住，C 登记 11/11–11/20 离开。

| 时段                 | 在住  | A    | B    | C    |
|----------------------|-------|------|------|------|
| 11/1–11/10（10 天）  | A B C | \$10 | \$10 | \$10 |
| 11/11–11/20（10 天） | A B   | \$15 | \$15 | \$0  |
| 11/21–11/30（10 天） | A B C | \$10 | \$10 | \$10 |
| 合计                 |       | \$35 | \$35 | \$20 |

**例 2（居住账单 + 提前搬走 + 取整）**：网费 \$60，11/1–11/30，C
的搬出日是 11/20。前 20 天三人各 \$13.333，后 10 天两人各 \$10。取整后 A
\$23.34、B \$23.33、C \$13.33，合计 \$60.00。这两个例子直接写成 JUnit
测试。

**入账**：保存账单时，为付款人以外的每个人追加一条 CHARGE（欠款人 →
付款人，金额 = 份额）。付款人自己的份额不记账。

**追溯重算（一个机制处理所有情况）**：只要时间线变了，比如新增或修改离开时段、房东修改入住或搬出日期，就对本单元**所有
ACTIVE
的居住账单和用量账单**重算。账单数很少，不必先算重叠范围。每张账单：

- 比较对象 = 目标份额里的人 ∪ 已入账里的人（新入住的人也会被算进来）。

- 已入账份额 = CHARGE + ADJUSTMENT（此人记向付款人）−
  ADJUSTMENT（付款人记向此人）− REVERSAL − WAIVER。

- 被免除的人目标份额强制为 0。

- 差额追加为 ADJUSTMENT，备注写明原因（如"Mia 登记 12/1–1/15 离开，电费
  −\$12.30"）。已确认的付款不动。

- 房东缩短搬出日期时，超出居住期的离开时段自动裁剪到居住期内。

**迟到账单不是特例**：它就是一张账期在过去的普通账单，按当时的时间线计算。已搬走的人照样分到他住过那几天的份额，并保留在结算里，直到余额归零。

**账本只追加，不删不改**：

- **免除**：付款人可以免除某人在某张账单上的份额。记一个免除标记（billId,
  personId），并追加 WAIVER
  冲掉此人当前已入账的份额。之后重算时此人目标份额恒为
  0，不会被重新收费。

- **录错了**："更正" =
  对原账单逐个欠款人算出**仍未抵消的净额**，正数追加一条
  REVERSAL，负数追加一条方向相反的 ADJUSTMENT。原账单标为
  REVERSED，不再参与重算；再新建一张正确的。测试：先免除、再更正，原账单净额为
  0。

- 金额恒为正，方向由 from/to 表示；负差额就是方向反过来的一条。

**付款确认**：欠款人登记"我转了 \$X 给 Y" → PENDING → Y 确认后变
CONFIRMED，才追加一条 PAYMENT 入账；Y
也可以驳回（REJECTED）。收款人自己登记的直接算 CONFIRMED。

## 4. 房租追踪

房租直接交给房东，app 只记账：租客登记付款，房东确认，app
算出"已付到哪天、下次何时交、欠多少"。房租不进入室友账本，也不参与债务简化。

**租约 RentAgreement**：租客、房东、每期租金（分）、周期（每周 / 每两周
/
每月，默认每周）、开始日、租约结束日。房租**预付**：每期在它开始那天到期。租约长度按整期计。

**流程**：租客登记一笔付款（金额、日期、转账备注）→ PENDING → 房东确认
CONFIRMED 或驳回 REJECTED。只有 CONFIRMED 计入；PENDING
单独显示为"待房东确认 \$X"。

**计算**（设每期租金 R，已确认总额 C，第 i 期开始日 S(i)，i 从 0 起）：

- S(i)：每周 start.plusWeeks(i)；每两周 start.plusWeeks(2 \* i)；每月
  start.plusMonths(i)。**每次从开始日算，不链式累加**，否则 1/31
  起租会漂成每月 28 号。

- 总期数 N = 满足 S(i) ≤ endDate 的 i 的个数；endDate 必填。

- 已开始期数 = 满足 S(i) ≤ 今天的 i 的个数（不超过 N）。先用 ChronoUnit
  估算，再 ±1 校正：按月的租约里 MONTHS.between(1/31, 2/28) = 0，但 S(1)
  = 2/28 已经开始。

- 应付 = 已开始期数 × R

- 已付满 k = ⌊C ÷ R⌋ 期；已付到 = S(k) 前一天（k ≥ N
  时为租约结束日）；余数 C mod R 显示为部分预付

- 欠租 = max(0, 应付 − C)；欠租时逾期天数 = 今天 − S(k)

- 下次到期 = S(k)；k ≥ N 时显示"租约已付清"，超出 N·R 的部分显示为"多付
  \$X"

- RentCalculator 只用参数 today，不直接读系统时间，方便测试和 demo

**例**（今天 10/17 周六）：每周 \$350，10/5 周一起租。已开始 2 期，应付
\$700。

| 已确认  | 已付到 | 状态                    |
|---------|--------|-------------------------|
| \$350   | 10/11  | 欠租 \$350，已逾期 5 天 |
| \$700   | 10/18  | 2 天后到期（10/19）     |
| \$1,050 | 10/25  | 已预付，下次 10/26      |

**提前搬走**：租约结束日不变，房租照算到合同结束；不付就累计欠租。**转租**：房东把原租约结束日设为交接所在那一期的最后一天，新租约从下一期开始，避免同几天被两人重复计租。MVP
不做按天折算的最后一期。

**提醒**：首页房租卡片在到期前 3
天高亮，欠租时变红。本地通知（WorkManager）列为加分项。

## 5. 结算

结算以每人净额为准：账本算出净额，贪心算法把净额变成最多 n−1 笔转账。

**账本 LedgerEntry**：类型（CHARGE / ADJUSTMENT / REVERSAL / WAIVER /
PAYMENT）、from（欠款方或付钱方）、to、金额（分，恒正）、关联账单或付款、日期、备注。

- CHARGE / ADJUSTMENT：from 欠 to → from 净额 −金额，to 净额
  +金额。负的调整就是 from/to 对调的一条 ADJUSTMENT。

- REVERSAL / WAIVER / PAYMENT：from/to 与被抵消的债务相同，效果相反 →
  from 净额 +金额，to 净额 −金额。PAYMENT 的 from
  是付钱的人。这是上次原型出过符号 bug 的地方，必须有测试覆盖。

**净额对账**：每人净额 = 别人欠他的 − 他欠别人的，正数 = 应收，负数 =
应付，全单元合计恒为 0（写成 JUnit
断言）。另提供两两净债视图，用来解释"为什么我欠你"。

**债务简化 DebtSimplifier**：

1.  应收的人放进一个最大堆
    PriorityQueue，应付的人放进另一个，都按金额从大到小。

2.  取出应收最多的 c 和应付最多的 d，d 转给 c min(c, d)。

3.  谁还有余额就放回队列；重复直到两个队列都空。

每轮至少清零一个人，所以**最多 n−1
笔**。它**不保证是最少笔数**：求最少笔数是 NP-hard。

**结算的用法**：简化结果只是建议。用户点"我已转"后生成 PENDING
付款，对方确认后入账。简化后 A 可能要付钱给从没直接欠过的
C，这是正常的，因为只看净额。

**演示数据**：种子数据要设计成有一人净额恰好为 0，让 4
个人的一堆账单最终只需 2 笔转账，与最初定下的 demo 高潮"only 2 transfers
needed"一致。

## 6. 公告、二手与建筑视图

**公告板**：房东发布，住户只读。字段为标题、正文、地点（如"Level 12
rooftop"）、日期、类型（NOTICE /
EVENT）。按日期排序，即将发生的活动在前；每个住户有已读状态，首页显示未读数。

**二手市场**：只限本楼。

- 结构化字段全是
  enum：品类、成色、可取时间、状态；另有价格（分）、卖家（带楼层和房号）、可选备注及备注语言。

- **状态机**：AVAILABLE → RESERVED；RESERVED → AVAILABLE 或 SOLD；SOLD
  是终态。只有卖家或预定者能把 RESERVED 改回 AVAILABLE，只有卖家能标记
  SOLD。非法转换抛自定义异常 InvalidStateTransitionException，UI
  捕获后显示提示。规则存在 EnumMap\<Status, Set\<Status\>\> 里。

- **多语言**：整个界面用 Android
  资源文件（values/strings.xml、values-zh/strings.xml），enum
  也在里面有对应词条，按当前用户的语言渲染，不联网。MVP 为英文 +
  简体中文。

- 自由文本备注不翻译，语言不同时标注"Written in Chinese"。

- 默认按**楼层距离**排序：\|卖家楼层 −
  我的楼层\|，同层优先；可按品类筛选。

**等距建筑视图**（app 入口）：

- 自定义 View，在 onDraw 里用 Canvas 画多边形。投影公式自己写：screenX =
  (x − y)·cos30°·s，screenY = (x + y)·sin30°·s − z·s。

- 画家算法：按深度从后往前绘制。点击用点在多边形内的判断（射线法）找到窗户。

- 自己的单元亮灯，点击进入首页；点别人的单元只提示房号。

- 一栋楼约 120 个多边形，模拟器上没有性能压力。建议直接做 Canvas
  版；万一卡住，再用"预渲染图 + 点击热区"兜底。放大动画列为加分项。

## 7. 架构与类层次

| 层次 | 主要职责 |
| --- | --- |
| 界面 | `MainActivity` 和各个 Fragment 展示数据，调用业务服务和仓库接口。 |
| 业务逻辑 | `SettlementService` 处理账单与结算，`RentService` 处理租金。计算逻辑可用 JUnit 单独测试。 |
| 数据访问 | `BlockmateRepository` 定义读写接口，应用使用 `RoomRepository`，JVM 测试使用 `FakeRepository`。 |
| 本地存储 | `RoomRepository` 通过 DAO 访问 SQLite 数据库。 |

`BillFactory` 根据账单类型创建 `Bill` 的子类。三个子类分别实现
`computeShares()`，其中 `TenancyBill` 按居住期分摊，`UsageBill`
考虑离开时段，`SharedExpense` 按参与人平分或使用指定金额。

## 8. 数据模型

共 13 张 Room 表、8 个 DAO。日期用 TypeConverter 存成 long
epochDay，金额存成 long 分，enum 存成字符串。

| 表              | 主要字段                                                                                                                                           | 说明                                                                                             |
|-----------------|----------------------------------------------------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------------------------------|
| Building        | id, name, floors, unitsPerFloor                                                                                                                    | 只有一条                                                                                         |
| Unit            | id, buildingId, number（"508"）, level                                                                                                             | 房号和楼层供建筑视图定位                                                                         |
| Person          | id, name, role（RESIDENT / LANDLORD）, unitId?, moveIn?, moveOut?, isAccountHolder, language                                                       | 房东的 unitId 为空；入住和搬出日期由房东录入                                                     |
| Absence         | id, personId, fromDate, toDate                                                                                                                     | 含首尾，不重叠                                                                                   |
| Bill            | id, unitId, kind（TENANCY / USAGE / SHARED）, category, periodStart, periodEnd, amountCents, payerId, enteredOn, status（ACTIVE / REVERSED）, note | 三种账单共用一张表，读取时由 BillFactory 按 kind 创建对应子类；SHARED 的 periodStart = periodEnd |
| BillParticipant | billId, personId, customAmountCents?, waived                                                                                                       | 共同开销的参与者；其他账单只在有人被免除时才有行                                                 |
| LedgerEntry     | id, unitId, type, fromId, toId, amountCents, billId?, paymentId?, createdOn, memo                                                                  | 只插入，DAO 里不提供 update 和 delete                                                            |
| Payment         | id, unitId, fromId, toId, amountCents, paidOn, memo, status（PENDING / CONFIRMED / REJECTED）                                                      | 室友之间的转账                                                                                   |
| RentAgreement   | id, tenantId, landlordId, amountCents, frequency, startDate, endDate                                                                               |                                                                                                  |
| RentPayment     | id, agreementId, amountCents, paidOn, reference, status                                                                                            | 与 Payment 同一套状态                                                                            |
| Notice          | id, authorId, title, body, location, date, kind                                                                                                    | 已读状态另存一张小表 NoticeRead（noticeId, personId）                                            |
| Listing         | id, sellerId, title, category, condition, availability, priceCents, note?, noteLanguage?, status, reservedById?, createdOn                         | 卖家楼层从 Person→Unit 取                                                                        |

**种子数据**：DemoSeed.java
只放事实：楼、单元、人、离开时段、账单、付款、租约、房租付款、公告、二手。用
Java 写而不是
JSON：不需要解析库，还能像普通代码一样做单元测试。**账本不写进种子**，导入时由
LedgerBootstrap 调用 LedgerService.post()
生成，保证与引擎一致。所有日期写成相对导入日的偏移（如 −45
天），演示时的房租和账单状态随导入日期变化。

**演示场景**：508 单元 4
人，一人提前搬走、一人中途入住、一段离开时段。Demo
现场录入迟到的燃气费，再切换成 Mia 确认 Luca 转来的 \$29.36，结算后只需
2 笔（完整数字见数据层 README）。首页菜单提供"重置演示数据"。

**一人一段居住期**：演示数据中每人只属于一个单元，租约来自种子数据。

## 9. 页面、包结构与接口约定

**页面**（一个 MainActivity + 多个 Fragment，底部导航栏）：

| 页面      | 内容                                                                       | 谁用 |
|-----------|----------------------------------------------------------------------------|------|
| Building  | 等距建筑视图，app 入口                                                     | 住户 |
| Home      | 净额卡片、房租卡片、未读公告、同层二手                                     | 住户 |
| Bills     | 账单列表；新建账单（先选三种类型之一）；账单详情显示按天拆分表、更正、免除 | 住户 |
| Settle up | 净额、两两债务 ↔ 简化转账切换、"我已转"、待我确认的付款、账本历史          | 住户 |
| Away      | 我和室友的离开时段，新增或修改                                             | 住户 |
| Rent      | 租客：已付到、下次到期、登记付款；房东：租客列表（欠租在前）、待确认       | 两者 |
| Residents | 录入和修改入住、搬出、租约                                                 | 房东 |
| Notices   | 列表和详情；房东可发布                                                     | 两者 |
| Market    | 列表、筛选、详情、发布、状态操作                                           | 两者 |

住户的底部导航：Home · Bills · Notices · Market。Settle up、Rent、Away
从 Home 的卡片进入，顶部栏的楼宇图标回到 Building。房东的底部导航：Rent
· Residents · Notices · Market。

顶部栏放"Viewing as"下拉和语言开关。切换身份时套用该人的
Person.language，语言开关可以临时覆盖。当前身份存在 SharedPreferences
里，切换语言、重建 Activity 后不会丢。

**Java 包**（com.team24.blockmate）：

- ui.\*：每个页面一个子包，只负责显示和交互，不写计算

- engine：纯 Java，不引用任何 Android 类，全部有 JUnit 测试

- model：领域对象（Bill 及子类、Transfer、RentStatus、各
  enum、UnitTimeline 接口）。UnitTimeline 放在 model，避免 model 与
  engine 互相依赖

- data：Room 实体、DAO、AppDatabase、SeedLoader、BlockmateRepository

- util：Money（分 ↔ "\$12.30"）、Dates

**接口约定**：页面通过 BlockmateRepository 接口访问数据，RoomRepository 和 FakeRepository 复用同一套契约测试。

public interface UnitTimeline { // 一个单元的居住与离开记录  
List\<Long\> inResidencyOn(LocalDate day); // 居住期内的人  
List\<Long\> presentOn(LocalDate day); // 在住的人（扣除离开时段）  
}  
  
public abstract class Bill {  
protected long id, amountCents, payerId;  
protected LocalDate periodStart, periodEnd;  
/\*\* personId -\> 份额（分），合计恰好等于 amountCents \*/  
public abstract Map\<Long, Long\> computeShares(UnitTimeline
timeline);  
}  
// TenancyBill / UsageBill / SharedExpense extends Bill  
  
public final class LedgerService {  
List\<LedgerEntry\> post(Bill bill, UnitTimeline t); // 新账单入账  
List\<LedgerEntry\> reconcile(Bill bill, UnitTimeline t,
List\<LedgerEntry\> posted); // 追溯差额  
List\<LedgerEntry\> reverse(Bill bill, List\<LedgerEntry\> posted); //
更正  
Map\<Long, Long\> netBalances(List\<LedgerEntry\> all);  
}  
  
public final class DebtSimplifier {  
List\<Transfer\> simplify(Map\<Long, Long\> netBalances); // 最多 n-1
笔  
}  
  
public final class RentCalculator {  
RentStatus statusOn(RentAgreement a, List\<RentPayment\> confirmed,
LocalDate today);  
}  
  
public enum ListingStatus {  
AVAILABLE, RESERVED, SOLD;  
public ListingStatus transitionTo(ListingStatus next) throws
InvalidStateTransitionException;  
}

## 10. 算法与复杂度

所有算法都是多项式时间，而且规模很小：一个单元 ≤ 8 人、一张账单 ≤ 92
天。性能不是风险，开发时间才是。

符号：D = 账期天数，R = 单元人数，A = 离开时段数，E = 账本条数，B =
受影响的账单数，P = 付款条数，L = 二手条数，W = 窗户数（约 120）。

| 算法           | 所在类                    | 做法                                                | 时间复杂度                                     |
|----------------|---------------------------|-----------------------------------------------------|------------------------------------------------|
| 按天分摊       | TenancyBill / UsageBill   | 逐日求该分的人，累加 840/k 权重                     | O(D·(R + A))                                   |
| 最大余数取整   | Money.allocate            | 先向下取整，剩下的分按余数从大到小补                | O(R log R)                                     |
| 共同开销       | SharedExpense             | 均分后取整，或校验自定义金额之和                    | O(R log R)                                     |
| 追溯重算       | LedgerService.reconcile   | 对受影响账单重算份额，与已入账逐人做差              | O(B·D·(R + A) + E)，前提是账本已按 billId 分组 |
| 净额对账       | LedgerService.netBalances | 扫一遍账本                                          | O(E)                                           |
| 两两净债       | LedgerService             | 扫一遍账本，累加到 R×R 表                           | O(E + R²)                                      |
| 债务简化       | DebtSimplifier            | 两个 PriorityQueue 贪心匹配                         | O(R log R)，结果 ≤ R−1 笔                      |
| 房租状态       | RentCalculator            | 已确认金额求和；已开始期数用 ChronoUnit 直接算      | O(P)                                           |
| 二手状态转换   | ListingStatus             | EnumMap 查表                                        | O(1)                                           |
| 二手排序       | Market                    | 按楼层距离排序                                      | O(L log L)                                     |
| 建筑绘制与点击 | BuildingView              | 投影 + 按深度排序绘制；点击逐个判断点是否在多边形内 | 绘制 O(W log W)，点击 O(W)                     |

**复杂度取舍**：按天分摊也可以改成"按区间边界扫描"，把入住、搬出、离开的日期排序后一段一段算，复杂度降到
O((R + A) log(R + A))，与天数无关。我们选逐日版本，因为 D ≤ 92
时差别可以忽略，而逐日写法更容易读懂和测试。

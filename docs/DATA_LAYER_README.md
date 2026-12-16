# Blockmate 数据层

应用使用 Room 持久化数据，JVM 测试使用 FakeRepository。两种实现共享同一套契约测试。初始数据层使用了 AI 辅助开发。

## 目录

```
app/src/
  main/java/com/team24/blockmate/
    model/            枚举、ListingStatus 状态机、UnitTimeline 接口（纯 Java）
    data/entity/      13 个 Room 实体
    data/dao/         8 个 DAO
    data/db/          AppDatabase、Converters（LocalDate <-> epochDay）
    data/repo/        BlockmateRepository 接口、FakeRepository、RoomRepository、
                      RepositoryProvider、ResidencyTimeline、AbsenceValidator、BillValidator、LedgerBootstrap
    data/seed/        DemoSeed（演示数据，Java 写成，日期相对今天）、SeedData
  sharedTest/java/    RepositoryContractTest：两种实现共用的契约测试
  test/java/          JVM 单元测试（不需要模拟器）
  androidTest/java/   RoomRepositoryContractTest（在模拟器上跑同一套契约）
```

## 页面怎么用

```java
BlockmateRepository repo = RepositoryProvider.get(requireContext());
List<Person> flatmates = repo.getResidentsOfUnit(DemoSeed.UNIT_508);
int unread = repo.countUnreadNotices(currentPersonId);
```

- 返回的对象都是**副本**：改了字段必须调用对应的 update 方法才会保存。
- 校验失败会抛 `IllegalArgumentException`，`getMessage()` 是可以直接显示给用户的英文句子。
- 账本只有 `appendLedgerEntries`，没有修改和删除，这是刻意的设计。
- 数据库允许在主线程查询：数据只有几百行，页面代码能保持同步、简单。生产环境应改为后台线程。

## 演示数据（DemoSeed）

日期相对于数据导入日计算，演示住户均使用虚构姓名。

| 人 | 单元 | 情况 |
| --- | --- | --- |
| Alex | 508 | 付款人（水电账户在他名下），房租按时交 |
| Mia | 508 | 登记过两周离开时段，房租欠 2 周 |
| Noah | 508 | 40 天前提前搬走，租约到 60 天后，搬走后不再交房租 |
| Luca | 508 | 45 天前中途入住，房租按时交，下周房租已登记、待房东确认 |
| Chen / Priya / Sam | 803 / 310 / 507 | 其他楼层住户，二手卖家 |
| Grace | — | 房东/楼管 |

**结算示例**：

1. 录入迟到的燃气账单：`DemoSeed.lateGasBill(today)`，$58.40，账期覆盖 Noah 还住着的日子。
2. 切换成 Mia，确认 Luca 转来的 $29.36。

预期为两笔转账，Noah 向 Alex 支付 $107.10，向 Mia 支付 $37.14。具体断言见 `DemoSettlementTest`。

升级安装会保留本地数据库。需要全新的演示数据时，请使用新模拟器，或在确认无需保留本地修改后使用首页的重置功能。

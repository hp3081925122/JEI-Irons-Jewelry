# JEI Irons Jewelry (1.21.1 NeoForge)

面向 [Iron's Gems 'n Jewelry](https://www.curseforge.com/minecraft/mc-mods/irons-jewelry) 的 JEI / EMI 附属模组，基于公共前置库 `HPSlib` 构建。

## 核心功能

- **珠宝材料图鉴（`jei_irons_jewelry:materials`）**：按任意金属/宝石物品查询品质倍率、所属材质分类、属性/触发效果/正负面效果（兼容数据包 `material_modifier` 覆写），以及可交互的适用图案网格。
- **饰品图案与工匠卷轴（`jei_irons_jewelry:patterns`）**：按饰品成品或工匠卷轴查询各部件材料消耗、主品质部件标记、词条与冷却规则，以及宝箱战利品、猪灵以物易物、珠宝商/流浪商人售卖与价格区间。
- **珠宝商与流浪商人交易（`jei_irons_jewelry:trades`）**：按等级展示 1~5 级珠宝商与流浪商人的金属/宝石收售、工匠卷轴及随机成品饰品交易，支持反查具体宝石与卷轴。
- **原生 EMI 兼容**：复用与 JEI 相同的分类 ID 与共享数据模型，注册饰品与工匠卷轴的精确组件对比规则，避免 JEMI 桥接复杂滚动页面错位。

## 构建说明

使用 JDK 21（`C:\Users\30819\.jdks\ms-21.0.11`）：

```powershell
$env:JAVA_HOME = 'C:\Users\30819\.jdks\ms-21.0.11'
.\gradlew.bat compileJava
```

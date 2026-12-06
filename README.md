# JEI Irons Jewelry (26.1.2 NeoForge)

面向 [Iron's Gems 'n Jewelry](https://www.curseforge.com/minecraft/mc-mods/irons-jewelry) 的 JEI 附属模组，基于公共前置库 `HPSlib` 构建。

## 核心功能

- **珠宝材料图鉴（`jei_irons_jewelry:materials`）**：按任意金属/宝石物品查询品质倍率、所属材质分类、属性/触发效果/正负面效果（兼容数据包 `material_modifier` 覆写），以及可交互的适用图案网格。
- **饰品图案与工匠卷轴（`jei_irons_jewelry:patterns`）**：按饰品成品或工匠卷轴查询各部件材料消耗、主品质部件标记、词条与冷却规则，以及宝箱战利品、猪灵以物易物、珠宝商/流浪商人售卖与绿宝石价格。
- **珠宝商与流浪商人交易（`jei_irons_jewelry:trades`）**：按等级展示 1~5 级珠宝商与流浪商人的金属/宝石收售、工匠卷轴及随机成品饰品交易，支持反查具体宝石与卷轴。

## 构建说明

使用 JDK 25（`C:\Users\30819\.jdks\jdk-25.0.4+7`）：

```powershell
$env:JAVA_HOME = 'C:\Users\30819\.jdks\jdk-25.0.4+7'
.\gradlew.bat compileJava
```

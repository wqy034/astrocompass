# Astrocompass

面向 **Create Aeronautics / Sable 物理引擎** 的 CC: Tweaked 附属库：
为电脑、海龟与掌上电脑提供**舰船感知**的坐标查询、实体扫描，以及
Sable 物理结构（船）的完整物理状态读取。

典型用途：火控雷达、自动炮台、头瞄系统、舰船姿态控制的数据源。

- 平台：Minecraft 1.21.1 + NeoForge 21.1.x
- 依赖：CC: Tweaked ≥ 1.120（必需）；Sable ≥ 1.2（可选，船舶支持，兼容至 2.0.3）
- 许可证：[AGPL-3.0](LICENSE)（修改声明见 [NOTICE](NOTICE)）

## 特性

- **舰船感知坐标**：电脑在物理结构上时自动返回世界坐标，
  而不是几万格以外的图纸投影坐标；
- **实体扫描**：玩家 / 生物 / 怪物 / 全部实体，统一世界坐标返回；
- **Sable 结构物理状态**：位置、姿态四元数、线速度（m/s）、角速度（rad/s）、
  质量、质心、转动惯量、上一帧位姿，一次调用给全；
- **全维度船舶枚举**：船舶雷达的数据源；
- **图纸坐标 ↔ 世界坐标**双向变换；
- **掌上电脑**持有者位置与视线数据；
- Java 侧直读 Sable 引擎，少了跨线程调度环节，更适合需要高频轮询的控制循环。

## 快速上手

```lua
local ac = astrocompass  -- API 是 CC:T 注入的全局变量，直接用

-- 自身世界坐标（船感知）
local pos = astrocompass.getCoord()

-- 所在船的完整物理状态（在地面返回 nil）
local ship = astrocompass.getSelfSableShip()
if ship then
    print(ship.name, ship.velocity.x, ship.velocity.y, ship.velocity.z)
end

-- 扫描 64 格内的实体（世界坐标，含 isPlayer 标记）
for uuid, e in pairs(astrocompass.getEntitiesAll(64)) do
    print(e.type, e.x, e.y, e.z)
end
```

完整 API 参考见在线 Wiki 文档：<https://pinkfox.top/wiki/astrocompass/>。

## 构建

```bash
./gradlew build   # 需要 JDK 21
# 产物: build/libs/astrocompass-1.2.0.jar
```

## 致谢与渊源

Astrocompass 基于已停更的 **Metaphysics**（作者 KallenKas024，AGPL-3.0）
重构：实体扫描逻辑与掌上电脑 API 概念沿用其设计；Valkyrien Skies 2
集成已整体移除，物理层为面向 Sable 引擎的全新实现。

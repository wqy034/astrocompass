# 更新日志

本项目基于已停更的 Metaphysics（作者 KallenKas024，AGPL-3.0）重构，物理层面向
Create Aeronautics / Sable 引擎全新实现。各版本归档见仓库根目录 `1.0/`、`1.1/`、`1.2/`。

## [1.2.0] - 2026-08-01

### 修复
- **掌机 API 静默缺失**：NeoForge 1.21 需在 `neoforge.mods.toml` 显式声明
  `[[mixins]]`，旧版 mixin 配置从未被加载，`astrocompassPocket` 全局不存在
- **掌机注入时机**：`PocketBrain` 构造完成时 holder 尚未就绪（`getEntity()` 为 null），
  改为在 `updateHolder` 阶段重试挂载，每台掌机只挂一次

### 验证
- 与 CC:Sable 逐项真机对比：位姿 / lastPose / 质量 / 惯量 / 质心 / uuid / aero
  环境数据在浮点精度内一致
- 掌机视线向量与雷达 `viewVector` 同源（点积 1.0）
- 测试脚本：`scripts/astrocompass_test.lua`、`scripts/pocket_test.lua`

## [1.1.0] - 2026-07-31

### 新增
- **aero 环境物理模块**（数据来自 Sable 维度物理配置）：
  `getGravity()`、`getMagneticNorth()`、`getUniversalDrag()`、
  `getAirPressure(x,y,z)`、`getDimensionPhysics()`
- 至此 CC:Sable 全部 API 均有对应实现

### 说明
- 重力等数值为 Create Aeronautics 自定义值（如主世界 −11 m/s²），
  物理计算请读 API，勿写死原版常数

## [1.0.0] - 2026-07-30

### 首个独立版本
- 自 Metaphysics 独立并更名 Astrocompass，mod id `astrocompass`，包 `com.astrocompass`
- 全局 API `astrocompass`（CC:T 官方 `registerAPIFactory` 注入，非外设）：
  坐标与状态、坐标变换、Sable 结构物理状态（姿态/速度/质量/惯量/lastPose）、
  全维度结构枚举、实体扫描（玩家/生物/怪物/全部）、方块查询
- 掌上电脑全局 API `astrocompassPocket`：持有者位置、姿态角、视线向量、正前方坐标
- 实体坐标统一预先变换为世界坐标；数据返回纯 Lua 表，不依赖 CC: Advanced Math 类型
- 舰船系 API 以 Sable 引擎命名：`getSelfSableShip()`、`getSableShips()`、
  `sableShipToWorld()`、`worldToSableShip()` 等

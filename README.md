# MCphone: Gun Terminal

把 **永恒枪械工坊：零**（Timeless and Classics Zero）搬进 **MCphone** 的手机里。
购买后主屏多一个 App，五个页面全在那一块 120×176 的屏幕里。

[![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-informational)](https://minecraft.net)
[![Forge](https://img.shields.io/badge/Forge-47.x-orange)](https://files.minecraftforge.net)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

> 需要 **MCphone** 与 **TaCZ**。服务端也装一份，背包与战绩功能才完整。

---

## 页面

| 页面 | 内容 |
|---|---|
| 枪械图鉴 | 全部枪械按名排序、搜索、按枪包筛选；参数卡含类型、伤害、射速、弹匣、弹速、口径、装填、开火模式、来源枪包、配件槽 |
| 弹药清单 | 背包里每把枪的已装弹数 + 各口径备弹合计 |
| 配件改装 | 列出物品栏与精妙背包里的枪，选一把改它的六个槽位；改完由服务端逐项校验 |
| 军械库 | 扫描周围 6×4×6 格内的容器，列出里面的枪、配件、弹药 |
| 战绩 | 射击 / 命中 / 爆头 / 击杀 / 总伤害 + 每把枪的击杀数 |

在手机的应用商店里用 **1 个枪械工作台**买断。列表都有可拖动的滑条。

## 实时数值是三层

| 层 | 来源 |
|---|---|
| 基础 | 枪的 `GunData` |
| 配件后 | TACZ 自己的属性缓存（`AttachmentCacheProperty`），和它开枪时用的是同一份 |
| 属性附加 | 物品上的 `AttributeModifier` —— 神化的词缀、`apotheosis_modern_ragnarok` 的枪械附魔都挂在这里 |

神化那层只展示、不参与计算：TACZ 的枪械伤害不走 attribute，硬算会给出假数字。

## 第三方枪包

把枪包放进 `<game>/tacz/`（zip 或解压出来的文件夹都行），由 TaCZ 加载，本模组读它加载完的数据 ——
**放进去、重开手机就在列表里**。客户端索引与公共索引是合并读取的：只在 `data` 里写了枪、
没给模型的枪包也不会整包消失。

## 构建

需要 **JDK 17**。两个依赖 jar 不进仓库，先按 [libs/README.md](libs/README.md) 放好：

```bash
./gradlew build          # 产物在 build/libs/
./gradlew runClient      # 开发环境（记得也把 MCphone / TaCZ 放进 libs/）
```

Windows：

```powershell
.\gradlew.bat build
```

## 代码怎么分的

```
MCphoneTacz             @Mod 主类：注册通道，TaCZ 在时才注册事件，taczLoaded() 守卫
net/Net                 SimpleChannel + 五个消息（字段全是字符串与整数，不出现 TaCZ 类型）
server/
  TaczServer            改装校验、军械库扫描、战绩读取、三个事件的累加
  TaczEvents            只在 TaCZ 在时手动注册的事件监听
  StatsData             SavedData，按玩家 UUID 存计数
client/
  app/                   GunIndexApp（IPhoneApp）/ GunIndexPage（十个视图）/ GunIndexPrice（价格）
  data/                  GunEntry、PackEntry、GunStats、TaczGuns、TaczInventory、GunCatalog、ClientState
  ui/                    PhoneUi（绘制原语）、ScrollBar
compat/BackpackAccess   精妙背包的反射入口（可选依赖，不参与编译）
```

三条线是刻意分开的：

- 只有 `TaczGuns`、`TaczInventory`、`TaczServer`、`TaczEvents` 这四处 import `com.tacz.*`，
  且都在 `taczLoaded()` 为真之后才被触碰；否则一个没装 TaCZ 的客户端会连 App 一起崩。
- 网络与数据类里没有一个 TaCZ 类型：配件用「槽位名 + 配件 id」两个字符串传。
- 页面层只认字符串，TaCZ 内部怎么改，翻译层改一处就够。

## 安全边界

唯一会写物品数据的路径是配件改装，校验全部在服务端：槽位必须被这把枪允许、
配件必须已在背包里、装上扣 1 卸下退回、配件锁定时拒绝、每玩家 250ms 冷却。
客户端只发「槽位 + 配件 id」，从不自己改 NBT。

## 许可

[MIT](LICENSE)。

不包含 TaCZ 的任何资源或代码，只在运行时调用它公开的 API。
TaCZ 本身是 GPL3 / CC BY-NC-ND 4.0，版权归 Serene Wave Studio | Timeless Squad。
MCphone 由 november521 开发，本项目是其附属。

# 怎么把这个模组传上 CurseForge

从零开始，一步不落。全程只需要一个账号和一个浏览器。

---

## 懒人路线：双击 `upload-release.bat`

这个文件夹里有个 `upload-release.bat`，走的是 CurseForge 官方的 Upload API，不是网页操作。

要做的事只有两件：

1. 打开 `curseforge-meta.json`，把 `"projectId": 0` 改成你的项目 ID（项目页 Settings 里能看到）；
2. 双击 `upload-release.bat`，按提示贴 **API Token**（项目页 Settings → API Tokens → 生成）。

其余它自己干：找到本目录的 jar、把 `CHANGELOG.md` 塞进 changelog、按 `curseforge-meta.json` 里的
`releaseType` 和 `gameVersions` 提交、打印服务器返回的 JSON（成功会带 `fileID`）。

Token 不落盘：脚本只用环境变量或当场输入，临时 metadata 传完就删。

**它做不了的**：创建项目本身、审核、改项目头像。那几件还是得在网页上点。

下面是手动流程，脚本出问题时照着走。

---

## 第 0 步：先确认 jar 是对的

要上传的是**一个 jar**，不是 zip：

```
mcphone-tacz-1.0.0.jar
```

它已经包含：`META-INF/mods.toml`（modId、版本、作者、许可证、logoFile）、`logo.png`、
两个 SPI 注册文件、全部类与语言文件。CurseForge 只认这个 jar，文档和图片单独传。

jar 在 `E:\Software\DSH输出\mcphone-tacz-1.0.0.jar`。

---

## 第 1 步：拿到 Author 资格

1. 打开 <https://www.curseforge.com>，注册或登录。
2. 进 <https://authors.curseforge.com/>，点 **Create Project**（第一次会让你补作者资料，按提示填）。
3. 项目类型选 **Minecraft** → **Mods**。

---

## 第 2 步：填项目基本信息

创建页会让你填这些：

| 字段 | 填什么 |
|---|---|
| **Name** | `MCphone: Gun Terminal` |
| **Summary**（一句话简介，会显示在列表里） | `A TaCZ terminal inside MCphone: gun index, ammo, attachments, armory scan and shooting stats.` |
| **Game Version** | `1.20.1` |
| **Mod Loader** | `Forge` |
| **Category** | `Armor, Tools, and Weapons` 与 `Utility`（两个都能选） |
| **License** | `MIT License`（与 `mods.toml` 里一致，别选错） |
| **Project Avatar** | 上传 `logo-512.png` |
| **Description** | 把 `curseforge-description.md` 的内容整段粘进去（Markdown 支持） |

**Slug**（URL 里的名字）建议填 `mcphone-gun-terminal`，之后不好改。

---

## 第 3 步：传文件

项目建好后，左侧 **Files** → **Upload File**：

| 字段 | 填什么 |
|---|---|
| **File** | `mcphone-tacz-1.0.0.jar` |
| **Display Name** | `MCphone Gun Terminal 1.0.0` |
| **Release Type** | 第一次传选 **Beta**（自己还没在多人服跑过就别选 Release） |
| **Game Version** | `1.20.1` |
| **Mod Loader** | `Forge` |
| **Java Version** | `Java 17` |
| **Changelog** | 把 `CHANGELOG.md` 里 1.0.0 那一节粘进去 |

传完点 **Upload**，等它处理完（几秒到一分钟）。

---

## 第 4 步：设依赖关系

左边 **Relations** → **Add Relation**。四个依赖**全都在 CurseForge 上**，直接按名字搜得到：

| 类型 | 项目 | CurseForge 页面 | 说明 |
|---|---|---|---|
| **Required Dependency** | MCphone | <https://www.curseforge.com/minecraft/mc-mods/mcphone> | 没它就打不开，必须标 |
| **Optional Dependency** | Timeless and Classics Zero (TaCZ) | <https://www.curseforge.com/minecraft/mc-mods/timeless-and-classics-zero> | 商店要它才显示 App |
| **Optional Dependency** | Sophisticated Backpacks | <https://www.curseforge.com/minecraft/mc-mods/sophisticated-backpacks> | 背包扫描用得上 |
| **Optional Dependency** | Apotheosis | <https://www.curseforge.com/minecraft/mc-mods/apotheosis> | 词缀显示用得上 |

**MCphone 只在 CurseForge 发布，Modrinth 上没有**（查过：`api.modrinth.com/v2/project/mcphone` 是 404，站内搜 `mcphone` 零结果）。
所以传 CurseForge 是对的，Required Dependency 也能正常标上；同样的项目如果传 Modrinth，那边就关联不到 MCphone。

---

## 第 5 步：等审核

新项目和新文件都会进审核队列，通常几小时到两天。审核看三件事：

- `mods.toml` 里的 license 与项目页选的一致（我们都是 MIT）；
- 不包含他人资源（我们没有打包 TaCZ 或 MCphone 的任何文件）；
- 描述里没有广告或误导。

**被退回**最常见的原因是：license 写成 "All Rights Reserved" 但 jar 里写 MIT，或者 jar 里带了别的 mod 的贴图。我们两样都没问题。

---

## 第 6 步：发布后

- 项目页右上 **Settings** 可以改分类、加截图；
- 建议传 2~3 张游戏内截图（手机主屏、图鉴列表、改装页），审核通过率会更高；
- 后续版本在 **Files → Upload File** 重复第 3 步，`mods.toml` 里的版本号必须和文件名一致（现在是 1.0.0）。

---

## 这张打包里都有什么

```
mcphone-tacz-1.0.0-curseforge/
├── mcphone-tacz-1.0.0.jar        ← 上传这个
├── curseforge-description.md     ← 粘到项目 Description
├── CURSEFORGE-UPLOAD.md          ← 本文件
├── CHANGELOG.md                  ← 粘到每个版本的 Changelog
├── README.md                     ← 仓库用，不用传
├── LICENSE                       ← 保留一份
├── logo-512.png                  ← 项目头像
└── logo.png                      ← jar 内已经有一份，这里只是备份
```

---

## 三个容易踩的坑

1. **jar 名带版本号**是对的，CurseForge 靠它区分文件；但 `mods.toml` 里的 `version` 必须跟着改，否则游戏里显示的版本和页面对不上。
2. **别把 `sources.jar` 一起传**。只传主 jar。
3. **第一次传 Beta**。自己没在多人服跑过的版本标 Release，出问题会被差评，而且不能撤回标签（只能删文件重传）。
4. **别把 MCphone 的 jar 打进发布包里**。CurseForge 审核会看，捆别人的 jar 会被退回；用 Relations 标依赖就够了。

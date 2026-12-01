# 怎么把这个项目传上 GitHub

从空白仓库到别人能 clone 能下载 jar，一步不落。

---

## 懒人路线：双击 `upload-release.bat`

这个文件夹里有个 `upload-release.bat`，它会：

1. 没有仓库就 `git init`
2. `git add` + commit（没有新改动就跳过）
3. 推 `main` 分支
4. 打 tag `v1.0.0` 并推送
5. 调 GitHub API 建 Release，把 `CHANGELOG.md` 当发布说明
6. **如果本目录有 jar，顺手当附件传上去**（没有就提示你手动传）

要准备的：

- 填一次仓库地址（`https://github.com/<你>/mcphone-tacz.git`）
- 填一次 `git user.name` / `user.email`（只写进这个仓库的 config）
- 一个 **GitHub Token**（Settings → Developer settings → Tokens，勾 `repo` 权限）

`git push` 那一步如果弹登录窗，密码处贴 **Token**，不是账号密码。

---

## 第 0 步：先看这个文件夹里有什么

```
mcphone-tacz-1.0.0/
├── src/                    ← 全部源码
├── build.gradle            ← ForgeGradle 构建脚本
├── gradle.properties       ← 版本号、依赖版本
├── settings.gradle
├── gradlew / gradlew.bat   ← wrapper，别人 clone 后不需要装 Gradle
├── gradle/wrapper/         ← 同上
├── libs/README.md          ← 依赖 jar 放哪（jar 本身不进仓库）
├── README.md               ← 项目首页
├── CHANGELOG.md
├── LICENSE                 ← MIT
├── logo-512.png            ← 仓库用的图标
├── .gitignore              ← 已经排除了 build/、libs/*.jar
└── GITHUB-UPLOAD.md        ← 本文件
```

**没有 jar，也没有源码之外的大文件。** 这是故意的：TaCZ 的 jar 有 68 MB，
而且它的许可是 GPL3 / CC BY-NC-ND，不能再分发。

---

## 第 1 步：建仓库

1. 登录 GitHub → 右上 **+** → **New repository**
2. **Repository name**：`mcphone-tacz`
3. **Public**（私有仓库的 Release 别人下不到）
4. **不要**勾 "Add a README file" / ".gitignore" / "license" —— 我们本地已经有这些，勾了会冲突
5. **Create repository**

建完页面会给你三条命令，接下来用前两条。

---

## 第 2 步：把源码推上去

在**解压出来的这个文件夹里**打开终端（PowerShell 或 Git Bash 都行）：

```bash
git init
git add .
git commit -m "Initial commit: MCphone Gun Terminal 1.0.0"
git branch -M main
git remote add origin https://github.com/<你的用户名>/mcphone-tacz.git
git push -u origin main
```

第一次 push 会要求登录。GitHub 现在不收密码，用 **Personal Access Token**：
Settings → Developer settings → Personal access tokens → Fine-grained tokens →
勾上这个仓库的 **Contents: Read and write**，拿 token 当密码用。

> 如果你的机器没装 Git：<https://git-scm.com/downloads>，装完重开终端。

推完刷新仓库页面，应该能看到 `src/` 和那排配置文件，**看不到 `build/` 也看不到 `libs/*.jar`** ——
说明 `.gitignore` 生效了。

---

## 第 3 步：本地编译（可选，但建议先确认一次）

别人 clone 下来是要能编的，你自己先验一遍：

1. 按 [libs/README.md](libs/README.md) 把 `mcphone-1.12.1-1.20.1-forge.jar` 和
   `tacz-forge-1.20.1-1.2.0-hotfix.jar` 放进 `libs/`
2. 确认 `JAVA_HOME` 指向 JDK 17
3. 跑：

```bash
./gradlew build
```

产物在 `build/libs/mcphone-tacz-1.0.0.jar`。**这个 jar 不进仓库**，它属于 Release。

---

## 第 4 步：发 Release（别人下 jar 的地方）

```bash
git tag -a v1.0.0 -m "MCphone Gun Terminal 1.0.0"
git push origin v1.0.0
```

然后网页上：仓库右侧 **Releases** → **Draft a new release**：

| 字段 | 填什么 |
|---|---|
| **Choose a tag** | 选刚推的 `v1.0.0` |
| **Release title** | `MCphone Gun Terminal 1.0.0` |
| **Describe this release** | 把 `CHANGELOG.md` 里 1.0.0 那节粘进来 |
| **Attach binaries** | 上传 `mcphone-tacz-1.0.0.jar` |
| **Pre-release** | 建议勾上（自己还没在多人服跑过） |

点 **Publish release**。

---

## 第 5 步（可选）：让 CI 自动编译

默认**没有**配 GitHub Actions，因为 `libs/` 里那两个 jar 不在仓库，
CI 直接 `./gradlew build` 会失败在 `compileOnly files(...)` 上。

想让 Actions 跑起来，两条路：

1. **把 jar 当 Release 附件传，CI 里下载** —— 用 `softprops/action-gh-release` 之类；
2. **把 jar 转成 base64 存成仓库 Secret**，workflow 里解码回 `libs/` —— 能跑，但等于把
   TaCZ 的 jar 塞进了你的 Secrets，**许可上不合适**（GPL3 不能再分发）。

**建议不配 CI**，本地编好、手动传 Release。仓库页面只要源码，jar 走 Release。

---

## 第 6 步：仓库装修（几分钟的事）

- **About**（右上齿轮）：填一句 `A TaCZ terminal inside MCphone`，加 topic：
  `minecraft`, `minecraft-mod`, `forge`, `mcphone`, `tacz`
- **Settings → Social preview**：传 `logo-512.png`
- 想要徽章的话，README 里已经有一排（Minecraft / Forge / License）

---

## 三个容易踩的坑

1. **别 `git add` 掉 `libs/*.jar`**。`.gitignore` 已经挡住了，但如果你的 Git 版本旧、或者
   之前手动 add 过，先 `git rm --cached libs/*.jar` 再提交 —— 否则 68 MB 会永远留在历史里。
2. **`.gitignore` 里那几条别删**。`build/` 和 `.gradle-home/` 加起来几百 MB，推上去会卡死。
3. **tag 名和 jar 名要能对上**。`v1.0.0` ↔ `mcphone-tacz-1.0.0.jar` ↔ `mods.toml` 里的 `1.0.0`，
   三处不一致时最难查。

# 上传到 GitHub：怎么操作这个 bat

`upload-release.bat` 双击就能跑，但它会问你四五个问题。这份写清楚每个问题怎么答。

---

## 先准备三样东西

| 要什么 | 去哪弄 |
|---|---|
| GitHub 账号 | 没有就注册，两分钟 |
| 一个**空仓库** | 第 1 步，网页点一下 |
| 一个 **Token** | 第 2 步，网页点一下（只显示一次，记得复制） |

---

## 第 1 步：建一个空仓库

1. 登录 GitHub，右上角 **+** → **New repository**
2. **Repository name** 填 `mcphone-tacz`
3. 选 **Public**
4. **下面三个勾全部不要勾**（Add a README / Add .gitignore / Choose a license）
   —— 勾了仓库就不是空的，第一次 `push` 会被拒
5. **Create repository**

建完页面会显示一串命令。**不用管那些命令**，直接关掉页面，接下来用 bat。

---

## 第 2 步：拿 Token

1. 右上角头像 → **Settings**
2. 左栏最下面 **Developer settings**
3. **Personal access tokens** → **Tokens (classic)**
4. **Generate new token (classic)**
5. Note 随便写（`mcphone`），Expiration 选 30 days
6. 勾选权限：只勾最上面那个 **`repo`**（勾了它下面四个会自动勾上，正常）
7. 拉到最下面 **Generate token**
8. 复制那串以 `ghp_` 开头的字符串

**这串只显示一次**，关掉页面就再也看不到。复制好先放记事本里。

---

## 第 3 步：双击 bat

打开桌面上的 `mcphone-tacz-1.0.0-github` 文件夹，双击 `upload-release.bat`。

黑色窗口会依次问你：

| 窗口里的提示 | 你填什么 |
|---|---|
| `Repo URL (https://github.com/<user>/<repo>.git)` | `https://github.com/你的用户名/mcphone-tacz.git` |
| `git user.name (shown in commits)` | 你的昵称，英文，例如 `yg` |
| `git user.email` | 一个邮箱，例如 `yg@example.com`（不会验证） |
| 弹出 GitHub 登录窗（可能不弹） | 用户名填你的 GitHub 名，**密码填 Token**（`ghp_...`） |
| `Token`（脚本最后问一次，给 API 用） | 粘贴同一个 `ghp_...` |

最后那个 Token 是给「创建 Release」用的，和登录窗是两回事，都用同一串就行。

---

## 第 4 步：看结果

成功的标志是这一行：

```
Release created: https://github.com/你的用户名/mcphone-tacz/releases/tag/v1.0.0
```

看到它就说明：

- 源码推上去了（`main` 分支）
- tag `v1.0.0` 打好了
- Release 建好了，`CHANGELOG.md` 是发布说明
- 如果文件夹里**有 jar**，也一起传成了附件

这个 GitHub 包里**本来没有 jar**（仓库只放源码）。想让 Release 自动带上 jar，
把 `mcphone-tacz-1.0.0.jar` 复制进这个文件夹再跑一次 bat —— 它会重新建一个同名 Release 会失败，
所以更简单的做法是：**发布后在网页上点 Edit release，把 jar 拖进附件区**。

---

## 出错了看这里

| 屏幕上出现 | 原因与解法 |
|---|---|
| `Push failed` 并让你输密码 | 密码处贴的是 Token，不是账号密码 |
| `remote origin already exists` | 这个文件夹跑过一次了。开终端执行 `git remote set-url origin https://github.com/你的用户名/mcphone-tacz.git` 改地址，或删掉文件夹里的 `.git` 重来 |
| `failed to push some refs` / `non-fast-forward` | 第 1 步的仓库不是空的（勾了 README）。删掉仓库重建，别勾任何初始化 |
| `Could not create the release` + 422 | `v1.0.0` 这个 Release 已经存在。去网页删掉旧 Release 再跑，或者换版本号 |
| `Git is not installed` | 装 Git：<https://git-scm.com/downloads>，装完**重开**窗口 |
| 窗口一闪就没了 | 用「右键 → 以管理员身份运行」，或看文件夹里是否缺 `upload-release.ps1` |

---

## 它会动哪些东西

- 只在这个文件夹里建 `.git`
- 只在这个仓库内写 `user.name` / `user.email`（不改全局）
- Token 不写进任何文件，只在你输入后用于这次请求
- `.gitignore` 已经挡住 `libs/*.jar` 和 `build/`，不会把 68 MB 的依赖推上去

---

## 手动路线

不想用 bat，就照 `GITHUB-UPLOAD.md` 里的六步手动来，命令都在里面。

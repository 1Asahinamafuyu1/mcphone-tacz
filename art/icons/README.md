# 图标用哪张

全部是同一个图形，只是尺寸不同。深色径向底 + 橙准星。

| 文件 | 尺寸 | 传哪里 |
|---|---|---|
| `mcphone-tacz-icon-512.png` | 512×512 | **CurseForge 项目头像**（Project Avatar） |
| `mcphone-tacz-icon-256.png` | 256×256 | 论坛签名、README 配图 |
| `mcphone-tacz-icon-128.png` | 128×128 | 小尺寸场合（群头像、列表缩略） |
| `mcphone-tacz-icon-400.png` | 400×400 | jar 里的 `logo.png`（想换的话，替换 `src/main/resources/logo.png` 再编译） |

## 为什么是这个图形

- **准星**：一眼看出是枪械相关，又不会和某个具体枪械画风绑死（第三方枪包风格各异）。
- **橙色 + 深底**：CurseForge 列表缩到 60 像素时，细线会糊，这个对比度撑得住。
- **无文字**：图标里放中英文都会在多语言环境里尴尬，纯图形最稳。

## 上传位置

- **CurseForge**：项目页 Settings → Project Avatar，传 512 那张。
- **GitHub**：Settings → Social preview，传 512；仓库里保留一份 `logo-512.png`。
- **jar 内 logo**：`src/main/resources/logo.png` 是 400×400，`mods.toml` 里 `logoFile="logo.png"`。

## 许可

自己画的，随 MIT 一起发布，没有第三方素材。

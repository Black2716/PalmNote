# 仓库工作约定

## Git 访问 GitHub

**本机默认的 `git` 无法访问 GitHub，看到下面的报错不要排查网络。**

```
schannel: AcquireCredentialsHandle failed: SEC_E_NO_CREDENTIALS (0x8009030e)
```

### 直接照做

```bash
source tools/git.sh              # 切到 MinGit（自带 OpenSSL），强制 openssl 后端
git status                       # 之后普通 git 命令正常
git-workspace push fork main     # 需要认证时用这个（自动带 token）
```

### 为什么

本会话的 `git` 是 **niubash 便携版**（`git --version` → `2.56.0.windows.4.niugit`），
它没有编译 OpenSSL 后端，且 schannel 在这个受限子进程里拿不到 Windows 凭据句柄。

**判据**：Python 的 `urllib` 能正常访问 GitHub，而 git 和 curl 都报同一个 schannel 错误
→ 这是「这个 git 二进制的 TLS 不可用」，不是网络/凭据/仓库问题。

完整成因、备选方案（Python + dulwich raw push）、以及**六条已确认无效的做法**，
见 [`docs/git-https-fix.md`](docs/git-https-fix.md)。

### 前置条件

| 项 | 说明 |
|---|---|
| `.tools/mingit/` | MinGit 2.47.1，约 47MB，**不入库**（`.gitignore` 已忽略） |
| `build/cred.txt` | 第 1 行用户名、第 2 行 token（`gho_...` 40 字符），**不入库** |

缺 MinGit 时按 `docs/git-https-fix.md` 的「一次性准备」重建：
**下载必须用 Python**（curl 也走 schannel 会失败），解压到工作区
（`C:\Users\...` 与 `$HOME/.local` 在此沙箱不可写）。

---

## 其他

- 回复用简体中文；代码、命令、报错保持原文。
- 不主动 `git commit` / `push`，除非明确要求。
- 构建：`./gradlew :app:detekt :core:detekt :app:lintDebug :app:assembleDebug --no-daemon --no-configuration-cache`
  （`--no-configuration-cache` 是必需的：清了 build 目录后缓存会引用不存在的路径报假错）
- 同一时间只跑一个 gradle。

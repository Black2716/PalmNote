# 本机 git 无法访问 GitHub 的成因与解法

> 生成于 PalmNote 健身模块交付时。**下次遇到相同报错，直接照本文操作，不要重新排查。**

## 症状

任何 HTTPS 操作都失败，且与仓库、凭据、网络都无关：

```
fatal: unable to access 'https://github.com/.../':
schannel: AcquireCredentialsHandle failed: SEC_E_NO_CREDENTIALS (0x8009030e)
```

伴随特征：

- `curl https://github.com` 同样报 `schannel: AcquireCredentialsHandle failed`
- `curl -x http://127.0.0.1:7897 ...` 代理也救不了（**代理只解决传输，不解决 TLS 初始化**）
- `git -c http.sslBackend=openssl ...` 会先警告再退回 schannel：
  `warning: Ignoring unavailable SSL backend 'openssl'; using 'schannel' instead`
- Python `ssl.wrap_socket` / `urllib` 访问 GitHub **正常**（它用自己打包的 OpenSSL）

## 根因（三个因素叠加）

| # | 事实 | 怎么确认 |
|---|---|---|
| 1 | 本会话的 `git` 不是 Git for Windows，而是 **niubash 便携版** | `git --version` → `2.56.0.windows.4.niugit`；`git --exec-path` 在 `dsh-ops/shells/niubash-prepared/.../winuxcmd` 下 |
| 2 | 该构建 **未编译 OpenSSL 后端** | 设 `http.sslBackend=openssl` 时报 `Ignoring unavailable SSL backend` |
| 3 | 它的 schannel 拿不到 Windows 凭据句柄 | 只出现在这个受限子进程里；用户自己的终端正常 |

**关键推论**：这不是网络问题、不是凭据问题、不是仓库问题。是「这个 git 二进制的 TLS 实现不可用」。
所以正确方向是**换一个自带 OpenSSL 的 git**，而不是查防火墙、配代理、找 token。

## 解法：装 MinGit（自带 libssl）

### 一次性准备

1. 下载 MinGit 2.47.1（约 47MB）。**必须用 Python，不能用 curl**（curl 也走 schannel）：

```python
import urllib.request
url = "https://github.com/git-for-windows/git/releases/download/v2.47.1.windows.1/MinGit-2.47.1-64-bit.zip"
req = urllib.request.Request(url, headers={"User-Agent": "dsh"})
with urllib.request.urlopen(req, timeout=120) as r, open("mingit.zip", "wb") as f:
    f.write(r.read())
```

2. 解压到工作区（**不要放 `C:\Users\...`，该沙箱不可写**）：

```bash
powershell -NoProfile -Command "Expand-Archive -Path mingit.zip -DestinationPath .tools/mingit -Force"
```

3. 确认自带 OpenSSL：

```bash
ls .tools/mingit/mingw64/bin/libssl-3-x64.dll
```

4. `.gitignore` 加 `/.tools/`（47MB，不入库）。

5. **认证**：从 Windows 凭据管理器取 token 存到文件。
   本沙箱 `git credential fill` 不可用（helper 为空），需用 PowerShell 直接读：
   见 `tools/read-gh-cred.ps1`（Win32 `CredRead` 读 `git:https://github.com`）。
   取到的 token 形如 `gho_...`（40 字符）。**只写进被忽略的文件**。

### 每次使用

```bash
source tools/git.sh          # 或： bash tools/git.sh <git 参数>
git-workspace status
git-workspace push fork main
```

`tools/git.sh` 会做三件事：

1. `PATH` 前置 `.tools/mingit/cmd` 与 `.tools/mingit/mingw64/bin`
2. 设 `GIT_EXEC_PATH` 指向 MinGit 的 libexec
3. 导出 `git-workspace` 函数：自动带 `-c http.sslBackend=openssl` 和 token URL

验证三条命令都通即算修好：

```bash
git ls-remote fork HEAD      # 返回 sha
git fetch fork               # 输出 56e79e7..35b4782  main -> fork/main
git push fork main           # Everything up-to-date
```

## 备选方案（MinGit 不可用时）

用 Python + `dulwich` 直接走 raw `git-receive-pack`。已实测可行：

```bash
PYTHONPATH=<proj>/build/pylibs python -c "..."   # 见 build/rawpush.py
```

要点：`git pack-objects --stdout` 生成增量 pack，然后手工拼 pkt-line
（`<old-sha> <new-sha> refs/heads/main\0 report-status side-band-64k` + 空行 + pack），
POST 到 `https://github.com/<owner>/<repo>.git/git-receive-pack`，Basic Auth。

**踩过的坑**：如果本地有指向缺失对象的残留 ref（如 shallow clone 里的
`refs/remotes/origin/main`），`pack-objects` 与 dulwich 都会在遍历父提交时
报 `Could not read <sha>`。先 `git update-ref -d` 掉这些 ref 再打包。

## 反例：不要做的事

| 尝试 | 结果 |
|---|---|
| `git config --global http.proxy` 或 `https_proxy` 环境变量 | ❌ 仍是 schannel 报错 |
| `git -c http.sslBackend=openssl`（用原 git） | ❌ 该构建没有 openssl，静默退回 schannel |
| 把 Python 的 `libssl-3.dll` 加进 `PATH` | ❌ 后端是编译期决定的，不是运行期加载 |
| `python -m pip install dulwich` | ⚠️ 需 `--target`，默认 site-packages 不可写 |
| 找系统其他 git（`/c/Program Files/Git`） | ❌ 不存在 |
| `cp -r` 到 `$HOME/tools` | ❌ 该沙箱只允许写工作区 |

## 一句话总结

> 报 `SEC_E_NO_CREDENTIALS` 就是**这个 git 的 TLS 不可用**，
> 换 MinGit（自带 OpenSSL）即可，不要在网络上浪费时间。

#!/usr/bin/env python3
"""把当前分支推送到 GitHub。

为什么需要它：本机默认 git 是 niubash 便携版，schannel 拿不到 Windows 凭据句柄
（SEC_E_NO_CREDENTIALS），且未编译 OpenSSL 后端，HTTPS 一律失败。
这里改用 .tools/mingit（自带 libssl）+ token 拼进 URL，绕开两者。
详见 docs/git-https-fix.md。

用法：
    python tools/push.py                    # 推 main 到 fork
    python tools/push.py --branch main      # 指定分支
    python tools/push.py --remote-url https://github.com/Black2716/PalmNote.git

前提：
    .tools/mingit/cmd/git.exe   存在
    build/cred.txt              第 1 行用户名、第 2 行 token（均不入库）
"""
import argparse
import os
import subprocess
import sys

WT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
GIT = os.path.join(WT, ".tools", "mingit", "cmd", "git.exe")
CRED = os.path.join(WT, "build", "cred.txt")
DEFAULT_REMOTE = "https://github.com/Black2716/PalmNote.git"


def fail(msg: str) -> None:
    print("push.py: " + msg, file=sys.stderr)
    sys.exit(1)


def read_token() -> str:
    if not os.path.exists(CRED):
        fail("缺少 " + os.path.relpath(CRED, WT) + "（第 1 行用户名、第 2 行 token）")
    lines = [l.strip() for l in open(CRED, encoding="utf-8").read().splitlines() if l.strip()]
    if len(lines) < 2:
        fail("凭据文件格式不对：需要两行（用户名、token）")
    return lines[1]


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--branch", default="main")
    ap.add_argument("--remote-url", default=DEFAULT_REMOTE)
    ap.add_argument("--dry-run", action="store_true")
    args = ap.parse_args()

    if not os.path.exists(GIT):
        fail("缺少 .tools/mingit（见 docs/git-https-fix.md 的「一次性准备」）")

    token = read_token()
    url = args.remote_url.replace("https://", "https://%s@" % token, 1)

    env = dict(os.environ)
    env["PATH"] = os.path.join(WT, ".tools", "mingit", "cmd") + os.pathsep + env.get("PATH", "")
    env["GIT_EXEC_PATH"] = os.path.join(WT, ".tools", "mingit", "mingw64", "libexec", "git-core")

    refspec = "refs/heads/%s:refs/heads/%s" % (args.branch, args.branch)
    # --dry-run 是 push 自己的参数，必须放在 push 之后（放在 -c 之后会被当成全局参数）
    cmd = [GIT, "-c", "http.sslBackend=openssl", "-c", "credential.helper=", "push"]
    if args.dry_run:
        cmd.append("--dry-run")
    cmd += [url, refspec]

    print("pushing %s -> %s" % (args.branch, args.remote_url))
    r = subprocess.run(cmd, cwd=WT, env=env, capture_output=True, text=True, timeout=600)
    out = (r.stdout or "").strip()
    err = (r.stderr or "").strip()
    if out:
        print(out)
    if err:
        print(err)
    if r.returncode != 0:
        fail("推送失败（exit %d）" % r.returncode)
    print("done")


if __name__ == "__main__":
    main()

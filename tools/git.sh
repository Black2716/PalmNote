#!/usr/bin/env bash
# 让本机 git 能访问 GitHub。
#
# 背景：本会话默认的 git 是 niubash 便携版，schannel 拿不到 Windows 凭据句柄
# （SEC_E_NO_CREDENTIALS），且未编译 OpenSSL 后端。详见 docs/git-https-fix.md。
#
# 用法：
#   source tools/git.sh            # 进入当前 shell，之后直接用 git
#   git-workspace push fork main   # 或用它（自动带 token 与 openssl 后端）
#
# 前置：.tools/mingit 已就位、build/cred.txt 有 "用户名\nTOKEN"。

_WT="$(cd "$(dirname "${BASH_SOURCE[0]:-$0}")/.." && pwd)"
_MINGIT="$_WT/.tools/mingit"

if [ ! -x "$_MINGIT/cmd/git.exe" ]; then
  echo "git.sh: 缺少 $_MINGIT/cmd/git.exe" >&2
  echo "先按 docs/git-https-fix.md 安装 MinGit（约 47MB）。" >&2
  return 1 2>/dev/null || exit 1
fi

export PATH="$_MINGIT/cmd:$_MINGIT/mingw64/bin:$PATH"
export GIT_EXEC_PATH="$_MINGIT/mingw64/libexec/git-core"
# 原 git 的 schannel 在本环境不可用，强制 openssl。
export GIT_CONFIG_COUNT=1
export GIT_CONFIG_KEY_0=http.sslBackend
export GIT_CONFIG_VALUE_0=openssl

# 带认证的 git：把 token 拼进 URL，避免依赖 credential helper
# （该沙箱里 credential helper 需要 sh.exe，而 sh.exe 会报 signal pipe 失败）。
git-workspace() {
  local _cred="$_WT/build/cred.txt"
  if [ ! -f "$_cred" ]; then
    echo "git-workspace: 缺少 $_cred" >&2
    return 1
  fi
  local _tok
  _tok="$(sed -n 2p "$_cred" | tr -d '\r\n')"
  local _url
  _url="https://${_tok}@github.com/Black2716/PalmNote.git"
  "$_MINGIT/cmd/git.exe" -c http.sslBackend=openssl \
    -c credential.helper= "$@" 2>/dev/null || \
  "$_MINGIT/cmd/git.exe" -c http.sslBackend=openssl -c credential.helper= \
    "$1" "$_url" "${@:3}"
}

echo "git.sh: 已切换到 MinGit（OpenSSL 后端）；用 git-workspace 执行需认证的操作。"

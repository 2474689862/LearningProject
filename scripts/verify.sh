#!/usr/bin/env bash
# 健康检查脚本（Linux / macOS）— 验证 AI 学习助手部署是否成功
# 用法：bash scripts/verify.sh http://localhost:8080/ai-study
set -u
BASE="${1:-http://localhost:8080/ai-study}"
BASE="${BASE%/}"
FAIL=0
pass(){ echo "[PASS] $1"; }
fail(){ echo "[FAIL] $1  ->  $2"; FAIL=$((FAIL+1)); }

echo "=== AI 学习助手部署验证: $BASE ==="

# 1. 登录页可达
BODY=$(curl -s -m 15 "$BASE/")
if echo "$BODY" | grep -qE "登录|AI"; then pass "登录页可达"; else fail "登录页可达" "$BODY"; fi

# 2. 登录成功（保存 cookie）
CJ=$(mktemp)
LOGIN=$(curl -s -m 15 -c "$CJ" -X POST "$BASE/auth/login.action" \
  -d "username=student&password=123456")
if echo "$LOGIN" | grep -q '"code":0'; then pass "student/123456 登录成功"; else fail "登录成功" "$LOGIN"; fi

# 3. 已登录可获取统计
STATS=$(curl -s -m 15 -b "$CJ" "$BASE/api/stats.action")
if echo "$STATS" | grep -q '"code":0'; then
  pass "已登录获取错题统计"
  echo "       $STATS" | head -c 200; echo
else fail "已登录获取错题统计" "$STATS"; fi

# 4. 未登录访问受保护接口被拦截（业务规则）
PROT=$(curl -s -m 15 "$BASE/api/questions.action?page=1&size=1")
if echo "$PROT" | grep -q '"code":401'; then pass "未登录访问 /api 被拦截(code=401)"; else fail "未登录拦截" "$PROT"; fi

rm -f "$CJ"
echo ""
if [ "$FAIL" -eq 0 ]; then echo "=== 全部通过：部署成功 ✓ ==="; exit 0; else echo "=== $FAIL 项未通过 ==="; exit 1; fi

#!/usr/bin/env bash
# ============================================================
#  启动本机 Ollama（可选步骤）
#  AI 服务选「本机 Ollama」时才需要；选「云端 API」或「本地规则」不需要。
#
#  前提：已安装 Ollama 并已拉取模型：
#      ollama pull qwen3:8b        （文字任务，默认）
#      ollama pull qwen2.5vl:7b    （识图任务，默认）
#  模型名如需修改，改这里的变量，或直接到网站「设置 -> AI 服务」里改。
#
#  自定义模型存放目录：先设置环境变量 OLLAMA_MODELS，再运行本脚本。
# ============================================================
set -euo pipefail

TEXT_MODEL=${TEXT_MODEL:-qwen3:8b}
VISION_MODEL=${VISION_MODEL:-qwen2.5vl:7b}

if ! command -v ollama &>/dev/null; then
    echo "[ERR] 未找到 ollama 命令。"
    echo "      请先安装 Ollama: https://ollama.com/download"
    echo "      安装后确认 'ollama -v' 在命令行可用。"
    exit 1
fi

if ss -ltn 2>/dev/null | grep -q ':11434 ' || netstat -ltn 2>/dev/null | grep -q ':11434 '; then
    echo "[OK] Ollama 已在 127.0.0.1:11434 运行"
else
    echo "[..] 正在后台启动 Ollama 服务..."
    nohup ollama serve >/dev/null 2>&1 &
    sleep 3
fi

echo
echo "[..] 当前已安装模型："
ollama list
echo
echo "本项目需要（缺哪个就 pull 哪个）："
echo "  文字：$TEXT_MODEL"
echo "  识图：$VISION_MODEL"
echo
echo "启动 Web 应用后访问： http://localhost:8080/ai-study/"

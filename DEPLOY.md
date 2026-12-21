# 部署指南 · AI 学习助手

> 技术基线：**Java EE 8 / `javax.*` / Tomcat 9 / JDK 11 / MySQL 8 / Maven 3.8+**，`war` 打包。
> 禁止：`jakarta.*`、Tomcat 10+、Jakarta EE 9+、Spring Boot 3。

本指南覆盖三种部署方式：**手动 WAR 部署**、**Docker 一键部署**、**Linux 云服务器部署**。任选其一即可。应用启动时会自动建库、建表、灌种子数据并创建演示账号，无需手工执行 SQL。

---

## 0. 环境前提

| 组件 | 版本要求 | 验证命令 |
|---|---|---|
| JDK | 11（必须，联网检索用到 `java.net.http.HttpClient`） | `java -version` |
| Maven | 3.8+ | `mvn -v` |
| MySQL | 8.x，服务已启动，账号有**建库权限** | `mysql --version` |
| Tomcat | 9.x（不要用 10/11） | （解压即用） |
| Docker（方式 B/C 可选） | 20.10+，docker compose v2 | `docker compose version` |

演示账号（首次启动自动创建）：

| 账号 | 密码 | 角色 |
|---|---|---|
| `student` | `123456` | 学生 |
| `admin` | `admin123` | 管理员 |

---

## 1. 配置数据库（密码外置，不写进源码）

应用按以下优先级读取数据库配置：**环境变量 > `db.properties` > 代码默认值**。

### 方式一：环境变量（推荐，避免密码落盘）

```bash
# Windows PowerShell
$env:DB_URL="jdbc:mysql://127.0.0.1:3306/ai_study?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false&allowMultiQueries=true"
$env:DB_USER="root"
$env:DB_PASSWORD="你的密码"

# Linux / macOS
export DB_URL="jdbc:mysql://127.0.0.1:3306/ai_study?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false&allowMultiQueries=true"
export DB_USER="root"
export DB_PASSWORD="你的密码"
```

### 方式二：配置文件（`db.properties` 已被 git 忽略，可放心写）

```bash
cp src/main/resources/db.properties.example src/main/resources/db.properties
# 编辑 jdbc.username / jdbc.password
```

> 若数据库账号无建库权限，先手动建库：
> ```sql
> CREATE DATABASE ai_study DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
> ```
> 表结构与种子数据会在首次启动时自动创建（`schema.sql` / `seed.sql`，幂等）。

---

## 2. 构建

```bash
mvn clean package -DskipTests
```

产物：`target/ai-study.war`。

> 注意：`mvn package` 会把本机 `db.properties` 打进 war。该 war **只能自己部署**，不要分发给他人（否则密码泄露）。分发请用 `db.properties.example` 模板 + 环境变量方式。

### 1.1 AI 配置（文字链路 / 视觉链路）

文字链路与视觉链路分开配置，优先级：**环境变量 > 设置页（`t_setting`）> `ai.properties` > 代码默认值**。

| 链路 | 环境变量 | 说明 |
| --- | --- | --- |
| 文字 | `AI_PROVIDER` | `auto` / `cloud` / `ollama` / `local` |
| 文字 | `AI_CLOUD_VENDOR`、`AI_CLOUD_BASE_URL`、`AI_CLOUD_API_KEY`、`AI_CLOUD_MODEL` | 云端文字 API（默认 DeepSeek） |
| 文字 | `OLLAMA_BASE_URL`、`OLLAMA_TEXT_MODEL`、`OLLAMA_SINGLE_MODEL`、`OLLAMA_KEEP_ALIVE` | 本机 Ollama 文字模型与显存调度 |
| 视觉 | `AI_VISION_MODE` | `ollama` / `cloud` / `local-ocr`（预留）/ `off` |
| 视觉 | `AI_VISION_OLLAMA_BASE_URL`、`AI_VISION_OLLAMA_MODEL`、`AI_VISION_OLLAMA_KEEP_ALIVE` | 本机 Ollama 视觉模型（独立配置） |
| 视觉 | `AI_VISION_CLOUD_VENDOR`、`AI_VISION_CLOUD_BASE_URL`、`AI_VISION_CLOUD_API_KEY`、`AI_VISION_CLOUD_MODEL` | 独立云端视觉 API（不继承文字链路 Key/模型） |
| 视觉 | `AI_VISION_TIMEOUT_SECONDS`、`AI_VISION_MAX_TOKENS`、`AI_VISION_TEMPERATURE`、`AI_OCR_TWO_STAGE`、`AI_OCR_PREPROCESS` | 视觉超时、参数与识图增强 |
| 本地 OCR | `AI_OCR_MAX_SIDE_LEN`、`AI_OCR_DO_ANGLE` | RapidOCR 最大边长（默认 960）与自动角度纠正（默认 true） |

> 也可以不设环境变量，首次启动后到「设置 → 文字链路 / 视觉链路」填写，保存后立即生效。
>
> 本地 OCR 已内置 RapidOCR（PP-OCRv4）中文模型，无需额外安装；WAR 因此增加约 33 MB。`rapidocr-onnx-platform` 会按**构建机操作系统**打包原生库：Windows 构建的 WAR 含 Windows 原生库，部署到 Linux 请在 Linux 上重新 `mvn package`。

---

## 3. 部署方式 A：手动 WAR 放入 Tomcat 9（脱离 IDE）

1. 准备一个独立的 `CATALINA_BASE`（避免污染 IDEA 的 Tomcat，且端口/配置可自由定制）：

   ```bash
   # Windows PowerShell
   $base = "C:\tomcat\ai-study-base"
   New-Item -ItemType Directory -Force -Path $base, "$base\conf", "$base\webapps", "$base\logs", "$base\temp", "$base\work" | Out-Null
   Copy-Item "C:\Program Files\Apache Software Foundation\apache-tomcat-9.0.121\conf\*" "$base\conf" -Recurse -Force
   ```

2. 拷贝 war 并设置环境变量后启动：

   ```bash
   Copy-Item target\ai-study.war "$base\webapps\ai-study.war"
   $env:JAVA_HOME="C:\path\to\jdk-11"
   $env:CATALINA_HOME="C:\Program Files\Apache Software Foundation\apache-tomcat-9.0.121"
   $env:CATALINA_BASE=$base
   $env:DB_USER="root"; $env:DB_PASSWORD="你的密码"
   $env:JAVA_OPTS="-Dfile.encoding=UTF-8"
   & "$env:CATALINA_HOME\bin\catalina.bat" run
   ```

3. 等待日志出现 `[AI-Study] 数据库初始化完成`，访问：

   ```
   http://localhost:8080/ai-study/
   ```

4. 停止：`& "$env:CATALINA_HOME\bin\shutdown.bat"`（同一窗口，环境变量已设）。

---

## 4. 部署方式 B：Docker 一键启动（Tomcat 9 + MySQL 8）

仓库提供 `docker-compose.yml`，一条命令同时拉起 MySQL 8 与 Tomcat 9：

```bash
cp .env.example .env        # 按需修改端口/密码/上下文路径
docker compose up -d --build
```

访问：`http://localhost:${TOMCAT_PORT:-8080}/${CONTEXT_PATH:-ai-study}/`

停止并清理：

```bash
docker compose down          # 保留数据卷
docker compose down -v       # 连数据库数据一起删（慎用）
```

镜像基于官方 `tomcat:9-jdk11-temurin` 与 `mysql:8.0`，与课程基线一致（Tomcat 9 + JDK 11）。密码、端口、上下文路径全部通过 `.env` 外置，不写死在镜像里。

---

## 5. 部署方式 C：Linux 云服务器

以 Ubuntu 22.04 为例：

```bash
# 1. 安装 JDK 11 + Maven + MySQL 8
sudo apt update
sudo apt install -y openjdk-11-jdk maven mysql-server
sudo systemctl enable --now mysql

# 2. 建库授权（让应用能自动建表；或给 root 密码）
sudo mysql -e "CREATE USER 'aistudy'@'%' IDENTIFIED BY '强密码'; GRANT ALL ON ai_study.* TO 'aistudy'@'%'; FLUSH PRIVILEGES;"

# 3. 安装 Tomcat 9
wget https://archive.apache.org/dist/tomcat/tomcat-9/v9.0.121/bin/apache-tomcat-9.0.121.tar.gz
sudo tar xzf apache-tomcat-9.0.121.tar.gz -C /opt
sudo ln -s /opt/apache-tomcat-9.0.121 /opt/tomcat9

# 4. 构建（本地或服务器上）
mvn clean package -DskipTests
sudo cp target/ai-study.war /opt/tomcat9/webapps/

# 5. 配置 systemd 服务，注入环境变量
sudo tee /etc/systemd/system/ai-study.service >/dev/null <<'EOF'
[Unit]
Description=AI Study Assistant (Tomcat 9)
After=network.target mysql.service
[Service]
Environment="JAVA_HOME=/usr/lib/jvm/java-11-openjdk-amd64"
Environment="DB_URL=jdbc:mysql://127.0.0.1:3306/ai_study?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false&allowMultiQueries=true"
Environment="DB_USER=aistudy"
Environment="DB_PASSWORD=强密码"
Environment="APP_SECRET=请替换为足够长的随机字符串"
Environment="JAVA_OPTS=-Dfile.encoding=UTF-8 -Xms256m -Xmx768m"
ExecStart=/opt/tomcat9/bin/catalina.sh run
ExecStop=/opt/tomcat9/bin/shutdown.sh
[Install]
WantedBy=multi-user.target
EOF
sudo systemctl daemon-reload
sudo systemctl enable --now ai-study

# 6. 放行安全组端口（云控制台）+ 防火墙
sudo ufw allow 8080/tcp
```

外部访问：`http://<服务器公网IP>:8080/ai-study/`（地址栏可见公网 URL 即非 IDE 访问证据）。

---

## 6. 验证（健康检查脚本）

仓库提供跨平台健康检查脚本，一键验证部署是否成功：

```bash
# Windows
powershell -ExecutionPolicy Bypass -File scripts/verify.ps1 -BaseUrl http://localhost:8080/ai-study

# Linux / macOS
bash scripts/verify.sh http://localhost:8080/ai-study
```

脚本依次检查：登录页可达、`student/123456` 登录成功、`/api/stats.action` 返回错题统计、未登录访问 `/api/questions.action` 返回 401。全部通过才算部署成功。

也可手工 curl：

```bash
curl.exe -s -X POST http://127.0.0.1:8080/ai-study/auth/login.action -d "username=student&password=123456"
# 期望：{"code":0,"msg":"登录成功",...}
```

---

## 7. 部署决策说明（300–500 字见实验七报告）

本项目坚持 **Java EE 8 + Tomcat 9 + `javax.*`** 是课程硬基线，因此镜像固定 `tomcat:9-jdk11`，绝不升级到 Tomcat 10/11（那会强制切到 `jakarta.servlet`，与基线冲突）。三种部署方式中：手动 WAR 最贴近教学、便于在任意机器复现；Docker Compose 一键起 MySQL+Tomcat，环境一致性最好，适合搭档复现与 CI；云服务器方式提供真实公网访问证据。密码、端口、上下文路径、`APP_SECRET` 全部外置（环境变量 / `.env`），源码与镜像中不含任何凭据，满足部署加固要求。

---

## 8. 常见问题（故障分支）

| 现象 | 原因 | 处理 |
|---|---|---|
| 启动日志 `数据库初始化失败` | MySQL 未启动 / 密码错 / 无建库权限 | 检查 `DB_PASSWORD`；确认服务运行；账号授建库权或先手动 `CREATE DATABASE` |
| 访问根路径 404 | 上下文路径不是 `/` | 用 `/ai-study/`；或部署为 `ROOT.war` |
| `BindException: Address already in use` | 8080 被占（常为 VMware / 其他服务） | `netstat -ano \| findstr :8080` 查 PID；改 `server.xml` 端口或 `.env` 的 `TOMCAT_PORT` |
| 登录页中文乱码 | JVM 默认编码非 UTF-8 | 启动加 `-Dfile.encoding=UTF-8`（脚本已默认带） |
| 识图提示"本机 Ollama 没有响应" | Ollama 未启动 | 这是设计行为，非部署失败；`ollama serve` + `ollama pull qwen2.5vl:7b` 即可；不影响错题本/分类/统计 |
| 重新部署后图片丢失 | （已修复）图片存在 Web 应用之外 `${user.home}/ai-study-uploads` | 迁移时把该目录一并复制；可用 `APP_UPLOADS_DIR` 指定位置 |
| 云端报 `model not found` / 401 | 模型名不在账号列表 / Key 无效 | 换 `deepseek-chat`；到 DeepSeek 控制台确认余额 |
| `Access denied` 但密码看似对 | 密码含 `#` 等特殊字符被误 URL 编码 | 本应用把密码作为独立参数传给 `DriverManager`，**不要**对 `DB_PASSWORD` 做 URL 编码，写字面值 |

---

## 9. 非 IDE 访问证据要求

报告中部署验证必须包含**地址栏可见 URL** 的浏览器截图（另一台电脑 / 手机 / 公网服务器均可），不能只有 IDEA 控制台。本机验证可截图 `http://<本机局域网IP>:8080/ai-study/` 并让手机访问同一地址作为旁证。

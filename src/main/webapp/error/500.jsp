<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>500 · 服务器内部错误</title>
    <style>
        body { margin: 0; height: 100vh; display: flex; align-items: center; justify-content: center;
               font-family: "Microsoft YaHei", sans-serif; background: #f5f7fb; color: #333; }
        .box { text-align: center; }
        h1 { font-size: 64px; margin: 0; color: #e06c75; }
        p { color: #666; }
        a { color: #6c7ae0; text-decoration: none; }
    </style>
</head>
<body>
<div class="box">
    <h1>500</h1>
    <p>服务器开小差了，请稍后重试；若持续出现请查看 Tomcat 日志。</p>
    <p><a href="${pageContext.request.contextPath}/index.jsp">返回登录页</a></p>
</div>
</body>
</html>

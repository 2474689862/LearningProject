<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <title>404 · 页面不存在</title>
    <style>
        body { margin: 0; height: 100vh; display: flex; align-items: center; justify-content: center;
               font-family: "Microsoft YaHei", sans-serif; background: #f5f7fb; color: #333; }
        .box { text-align: center; }
        h1 { font-size: 64px; margin: 0; color: #6c7ae0; }
        p { color: #666; }
        a { color: #6c7ae0; text-decoration: none; }
    </style>
</head>
<body>
<div class="box">
    <h1>404</h1>
    <p>页面不存在，可能地址输入有误。</p>
    <p><a href="${pageContext.request.contextPath}/index.jsp">返回登录页</a></p>
</div>
</body>
</html>

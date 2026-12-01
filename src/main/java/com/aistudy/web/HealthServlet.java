package com.aistudy.web;

import com.aistudy.util.DbUtil;

import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 部署健康检查：{@code GET /health}。
 *
 * <p>返回应用状态与数据库连通性，便于部署后用 curl 或监控脚本判断服务是否就绪。
 * 数据库不可用时返回 503，避免监控误判为健康。</p>
 */
public class HealthServlet extends HttpServlet {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean dbOk;
        try (Connection conn = DbUtil.getConnection()) {
            dbOk = conn.isValid(2);
        } catch (Exception e) {
            dbOk = false;
        }

        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        resp.setStatus(dbOk ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);

        String json = "{\"status\":\"" + (dbOk ? "UP" : "DEGRADED") + "\""
                + ",\"app\":\"ai-study\""
                + ",\"database\":\"" + (dbOk ? "UP" : "DOWN") + "\""
                + ",\"time\":\"" + LocalDateTime.now().format(FORMAT) + "\"}";
        PrintWriter out = resp.getWriter();
        out.write(json);
        out.flush();
    }
}

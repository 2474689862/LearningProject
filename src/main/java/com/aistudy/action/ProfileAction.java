package com.aistudy.action;

import com.aistudy.dao.AiDao;
import com.aistudy.dao.CatalogDao;
import com.aistudy.dao.QuestionDao;
import com.aistudy.model.User;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 个人中心：账号信息、学习统计、最近错题与最近 AI 调用。
 */
public class ProfileAction extends BaseAction {

    private final QuestionDao questionDao = new QuestionDao();
    private final CatalogDao catalogDao = new CatalogDao();
    private final AiDao aiDao = new AiDao();

    public String overview() {
        try {
            User user = currentUser();
            if (user == null) {
                return fail("请先登录");
            }

            Map<String, Object> profile = new LinkedHashMap<>();
            profile.put("id", user.id);
            profile.put("username", user.username);
            profile.put("nickname", user.nickname);
            profile.put("role", user.role);
            profile.put("createdAt", user.createdAt);

            Map<String, Object> stats = new LinkedHashMap<>();
            stats.put("totalQuestions", questionDao.countByUser(user.id));
            stats.put("todayQuestions", questionDao.countToday(user.id));
            stats.put("totalUploads", questionDao.countUploads(user.id));
            stats.put("totalCategories", catalogDao.listCategories(null, null).size());
            stats.put("totalSubjects", catalogDao.listSubjects().size());

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("user", profile);
            data.put("stats", stats);
            data.put("recentQuestions", questionDao.list(user.id, null, null, null, null, 1, 5).list);
            data.put("recentAiLogs", aiDao.recent(user.id, 5));
            return ok(data);
        } catch (Exception e) {
            return fail("加载个人中心失败：" + e.getMessage());
        }
    }
}

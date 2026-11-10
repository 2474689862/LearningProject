package com.aistudy.action;

import com.aistudy.dao.UploadDao;
import com.aistudy.model.User;
import com.aistudy.util.UploadPaths;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 题目图片上传：保存到独立的上传目录（{@link UploadPaths}），返回可访问 URL。
 *
 * <p>图片不再放进 webapp，避免 mvn clean / 重新部署时被清空；
 * 访问由 {@code UploadServlet} 映射到 {@code /uploads/*}。</p>
 *
 * <p>Struts 2.5 的文件上传由 FileUploadInterceptor 注入三个属性：
 * {@code image}（临时文件）、{@code imageFileName}（原始文件名）、
 * {@code imageContentType}，因此这里保留对应的 setter。</p>
 */
public class UploadAction extends BaseAction {

    private static final long MAX_SIZE = 10 * 1024 * 1024L;
    private static final List<String> ALLOWED_EXT = Arrays.asList("jpg", "jpeg", "png", "gif", "bmp", "webp");

    private final UploadDao uploadDao = new UploadDao();

    /** 表单文件域 name，与前端 FormData 的 key 保持一致 */
    private static final String FIELD = "image";

    private File image;
    private String imageFileName;
    private String imageContentType;

    public void setImage(File image) {
        this.image = image;
    }

    public void setImageFileName(String imageFileName) {
        this.imageFileName = imageFileName;
    }

    public void setImageContentType(String imageContentType) {
        this.imageContentType = imageContentType;
    }

    public String image() {
        try {
            User user = currentUser();
            if (user == null) {
                return fail("请先登录");
            }
            if (image == null || !image.isFile()) {
                return fail("请选择要上传的图片");
            }
            String originalName = imageFileName == null ? "" : imageFileName;
            long size = image.length();
            String contentType = imageContentType;
            if (size <= 0) {
                return fail("上传的文件为空");
            }
            if (size > MAX_SIZE) {
                return fail("图片不能超过 10MB");
            }
            String ext = extension(originalName);
            if (!ALLOWED_EXT.contains(ext)) {
                return fail("仅支持 jpg / jpeg / png / gif / bmp / webp 格式");
            }
            if (contentType != null && !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
                return fail("文件类型不是图片");
            }

            String monthDir = new SimpleDateFormat("yyyyMM").format(new Date());
            String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            String relative = UploadPaths.url(monthDir, fileName);

            // 存到 Web 应用之外，mvn clean / 重新部署都不会丢图
            Path dir = UploadPaths.root().resolve(monthDir);
            Files.createDirectories(dir);
            Path target = dir.resolve(fileName);
            try (InputStream in = Files.newInputStream(image.toPath())) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }

            uploadDao.insert(user.id, originalName, relative, contentType, size);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", relative);
            data.put("fileName", fileName);
            data.put("originalName", originalName);
            data.put("size", size);
            return ok("上传成功", data);
        } catch (Exception e) {
            return fail("上传失败：" + e.getMessage());
        }
    }

    private String extension(String name) {
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return "";
        }
        return name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}

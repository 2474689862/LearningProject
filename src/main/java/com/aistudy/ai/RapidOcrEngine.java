package com.aistudy.ai;

import com.benjaminwan.ocrlibrary.OcrResult;
import io.github.mymonstercat.Model;
import io.github.mymonstercat.ocr.InferenceEngine;
import io.github.mymonstercat.ocr.config.HardwareConfig;
import io.github.mymonstercat.ocr.config.ParamConfig;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 本地 OCR 兜底：RapidOCR（PP-OCRv4 / ONNX Runtime）。
 * 只负责提取图片中的文字，不做公式 LaTeX 与结构化；首次使用时懒加载模型与原生库。
 */
public final class RapidOcrEngine {

    private static final Object LOCK = new Object();
    private static volatile InferenceEngine engine;
    private static volatile boolean initialized;
    private static volatile String unavailableReason = "本地 OCR 尚未初始化";

    private RapidOcrEngine() {
    }

    /** 本地 OCR 是否可用（首次调用会初始化模型，可能耗时 1~3 秒） */
    public static boolean isAvailable() {
        ensureInit();
        return engine != null;
    }

    public static String unavailableReason() {
        ensureInit();
        return unavailableReason;
    }

    private static void ensureInit() {
        if (initialized) {
            return;
        }
        synchronized (LOCK) {
            if (initialized) {
                return;
            }
            try {
                HardwareConfig hw = HardwareConfig.getOnnxConfig();
                int threads = Math.max(1, Math.min(4, Runtime.getRuntime().availableProcessors() / 2));
                hw.setNumThread(threads);
                engine = InferenceEngine.getInstance(Model.ONNX_PPOCR_V4, hw);
                unavailableReason = "";
            } catch (Throwable e) {
                engine = null;
                unavailableReason = "本地 OCR 初始化失败："
                        + (e.getMessage() == null ? e.toString() : e.getMessage());
                System.err.println("[OCR] " + unavailableReason);
            } finally {
                initialized = true;
            }
        }
    }

    /** 识别单张图片（JPEG/PNG 字节），返回按行拼接的纯文本 */
    public static String recognize(byte[] imageBytes) throws Exception {
        if (imageBytes == null || imageBytes.length == 0) {
            throw new IllegalArgumentException("图片内容为空");
        }
        ensureInit();
        InferenceEngine e = engine;
        if (e == null) {
            throw new IllegalStateException(unavailableReason);
        }

        Path tmp = Files.createTempFile("ai-study-ocr-", ".jpg");
        try {
            Files.write(tmp, imageBytes);
            ParamConfig param = ParamConfig.getDefaultConfig();
            param.setMaxSideLen(AiConfig.ocrMaxSideLen());
            param.setDoAngle(AiConfig.ocrDoAngle());
            synchronized (LOCK) {
                OcrResult result = e.runOcr(tmp.toAbsolutePath().toString(), param);
                if (result == null || result.getStrRes() == null) {
                    return "";
                }
                return result.getStrRes();
            }
        } finally {
            try {
                Files.deleteIfExists(tmp);
            } catch (Exception ignored) {
                // 临时文件清理失败不影响识别结果
            }
        }
    }
}

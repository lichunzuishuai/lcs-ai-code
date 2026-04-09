package com.lcs.lcsaicode.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.StrUtil;
import com.lcs.lcsaicode.exception.ErrorCode;
import com.lcs.lcsaicode.exception.ThrowUtils;
import com.lcs.lcsaicode.manager.CosManager;
import com.lcs.lcsaicode.service.ScreenshotService;
import com.lcs.lcsaicode.utils.WebScreenshotUtils;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
@Slf4j
public class ScreenshotServiceImpl implements ScreenshotService {

    @Resource
    private CosManager cosManager;

    @Override
    public String generateAndUploadScreenshot(String webUrl) {
        ThrowUtils.throwIf(StrUtil.isBlank(webUrl), ErrorCode.PARAMS_ERROR, "网页URL不能为空");
        log.info("开始生成网页截图，URL: {}", webUrl);
        // 1. 生成本地截图
        String localScreenshotPath = WebScreenshotUtils.saveWebPageScreenshot(webUrl);
        ThrowUtils.throwIf(StrUtil.isEmpty(localScreenshotPath), ErrorCode.SYSTEM_ERROR, "截图生成失败");
        try {
            // 2. 上传到对象存储
            String cosUrl = uploadScreenshotToCos(localScreenshotPath);
            ThrowUtils.throwIf(StrUtil.isEmpty(cosUrl), ErrorCode.SYSTEM_ERROR, "上传失败");
            log.info("截图上传成功，访问URL: {}", cosUrl);
            return cosUrl;
        } finally {
            // 3. 清理本地文件
            cleanupLocalFile(localScreenshotPath);
        }
    }


    /**
     * 上传截图到对象存储
     *
     * @param localScreenshotPath 本地截图路径
     * @return 对象存储访问URL，失败返回null
     */
    private String uploadScreenshotToCos(String localScreenshotPath) {
        if (StrUtil.isEmpty(localScreenshotPath)) {
            return null;
        }
        File screenshotFile = FileUtil.file(localScreenshotPath);
        if (!screenshotFile.exists()) {
            log.error("截图文件不存在: {}", localScreenshotPath);
            return null;
        }
        String fileName = UUID.randomUUID().toString().substring(0, 8) + "_compressed.jpg";
        String cosKey = generateScreenshotKey(fileName);
        return cosManager.uploadFile(cosKey, screenshotFile);
    }

    /**
     * 生成截图的对象存储键
     * 格式：/screenshots/2025/07/31/filename.jpg
     */
    private String generateScreenshotKey(String fileName) {
        String dataPath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        return String.format("/screenshots/%s/%s", dataPath, fileName);
    }

    /**
     * 清理本地文件
     *
     * @param localFilePath 本地文件路径
     */
    private void cleanupLocalFile(String localFilePath) {
        File file = FileUtil.file(localFilePath);
        if (file.exists()) {
            //parentFile=D:\code\lcs-ai-code\tmp\screenshots\20260409_123456
            File parentFile = file.getParentFile();
            //删除D:\code\lcs-ai-code\tmp\screenshots\20260409_123456(整个20260409_123456目录都删掉包括20260409_123456)
            FileUtil.del(parentFile);
            log.info("清理本地文件成功: {}", localFilePath);
        }
    }
}

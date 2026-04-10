package com.lcs.lcsaicode.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * 项目下载 服务层。
 *
 * @author lcs
 * @since 2026-04-04
 */
public interface ProjectDownloadService {
    /**
     * 下载项目为zip
     *
     * @param projectPath 项目路径
     * @param downloadFileName 下载文件名
     * @param response 响应
     */
    void downloadProjectAsZip(String projectPath, String downloadFileName, HttpServletResponse response);
}

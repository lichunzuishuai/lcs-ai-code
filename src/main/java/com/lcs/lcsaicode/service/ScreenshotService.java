package com.lcs.lcsaicode.service;

/**
 * 截图服务
 */
public interface ScreenshotService {

    /**
     * 通用的截图服务，可返得到访问地址
     *
     * @param url 网页URL
     * @return 截图文件路径
     */
    String generateAndUploadScreenshot(String url);
}

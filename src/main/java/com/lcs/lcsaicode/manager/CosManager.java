package com.lcs.lcsaicode.manager;

import com.lcs.lcsaicode.config.CosClientConfig;
import com.qcloud.cos.COSClient;
import com.qcloud.cos.model.PutObjectRequest;
import com.qcloud.cos.model.PutObjectResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;

/**
 * 腾讯云COS上传工具类
 */
@Component
@Slf4j
public class CosManager {
    @Resource
    private CosClientConfig cosClientConfig;
    @Resource
    private COSClient cosClient;


    /**
     * 上传文件
     *
     * @param key       文件名
     * @param localFile 本地文件
     * @return
     */
    public PutObjectResult putObject(String key, File localFile) {
        PutObjectRequest putObjectRequest = new PutObjectRequest(cosClientConfig.getBucket(), key, localFile);
        return cosClient.putObject(putObjectRequest);
    }


    /**
     * 上传文件
     *
     * @param key       文件名
     * @param localFile 本地文件
     * @return
     */
    public String uploadFile(String key, File localFile) {
        PutObjectResult result = putObject(key, localFile);
        if (result != null) {
            //构建访问URL
            String url = String.format("%s/%s", cosClientConfig.getHost(), key);
            log.info("文件上传成功,访问地址为:{}->{}", localFile.getName(), url);
            return url;
        } else {
            log.error("文件上传失败:{}", localFile.getName());
            return null;
        }
    }
}

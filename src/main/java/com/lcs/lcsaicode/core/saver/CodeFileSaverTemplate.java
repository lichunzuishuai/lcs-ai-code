package com.lcs.lcsaicode.core.saver;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.lcs.lcsaicode.constant.AppConstant;
import com.lcs.lcsaicode.exception.BusinessException;
import com.lcs.lcsaicode.exception.ErrorCode;
import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;

import java.io.File;
import java.nio.charset.StandardCharsets;

/**
 * 代码保存模板
 *
 * @param <T>
 */
public abstract class CodeFileSaverTemplate<T> {
    /**
     * 文件保存根目录
     */
    protected static final String FILE_SAVE_ROOT_DIR = AppConstant.CODE_OUTPUT_ROOT_DIR;

    /**
     * 保存代码
     *
     * @param result 代码结果
     * @return 保存的目录
     */
    public final File saveCode(T result, Long appId) {
        //1.验证输入
        validateInput(result);
        //2.构建唯一目录
        String baseDirPath = buildUniqueDir(appId);
        //3.保存文件（具体有子类实现）
        saveFiles(result, baseDirPath);
        //4.返回目录文件对象
        return new File(baseDirPath);
    }

    /**
     * 保存文件X
     *
     * @param result 代码结果
     */
    protected abstract void saveFiles(T result, String baseDirPath);

    /**
     * 构建唯一目录
     *
     * @param appId
     * @return
     */
    protected final String buildUniqueDir(Long appId) {
        String bizType = getCodeType().getValue();
        String uniqueDirName = StrUtil.format("{}_{}", bizType, appId);
        String dirPath = FILE_SAVE_ROOT_DIR + File.separator + uniqueDirName;
        FileUtil.mkdir(dirPath);
        return dirPath;
    }

    /**
     * 获取代码类型
     *
     * @return
     */
    protected abstract CodeGenTypeEnum getCodeType();

    /**
     * 验证输入
     *
     * @param result
     */
    protected void validateInput(T result) {
        if (ObjUtil.isEmpty(result)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "代码结果不能为空");
        }
    }

    /**
     * 保存单个文件
     *
     * @param dirPath
     * @param fileName
     * @param content
     */
    protected static void writeToFile(String dirPath, String fileName, String content) {
        String filePath = dirPath + File.separator + fileName;
        FileUtil.writeString(content, filePath, StandardCharsets.UTF_8);
    }

}

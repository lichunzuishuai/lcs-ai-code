package com.lcs.lcsaicode.core.saver;

import cn.hutool.core.util.StrUtil;
import com.lcs.lcsaicode.ai.model.MultiFileCodeResult;
import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;

public class MultiFileCodeFileSaverTemplate extends  CodeFileSaverTemplate<MultiFileCodeResult>{


    @Override
    protected void saveFiles(MultiFileCodeResult result, String baseDirPath) {
        writeToFile(baseDirPath, "index.html", result.getHtmlCode());
        writeToFile(baseDirPath, "style.css", result.getCssCode());
        writeToFile(baseDirPath, "script.js", result.getJsCode());
    }

    @Override
    protected void validateInput(MultiFileCodeResult result) {
        super.validateInput(result);
        if (StrUtil.hasBlank(result.getHtmlCode(),result.getCssCode(),result.getJsCode())) {
            throw new IllegalArgumentException("多文件代码某个为空");
        }
    }

    @Override
    protected CodeGenTypeEnum getCodeType() {
        return CodeGenTypeEnum.MULTI_FILE;
    }
}

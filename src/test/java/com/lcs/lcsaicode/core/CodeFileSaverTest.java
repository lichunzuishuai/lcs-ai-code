package com.lcs.lcsaicode.core;

import com.lcs.lcsaicode.ai.AiCodeGeneratorService;
import com.lcs.lcsaicode.ai.model.HtmlCodeResult;
import com.lcs.lcsaicode.ai.model.MultiFileCodeResult;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class CodeFileSaverTest {
    @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;

    @Test
    void saveHtmlCodeResult() {
        HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCode("给我制作一个登录页面不超过20行代码");
        CodeFileSaver.saveHtmlCodeResult(result);
    }

    @Test
    void saveMultiFileCodeResult() {
        MultiFileCodeResult result = aiCodeGeneratorService.generateMultiFileCode("给我制作一个登录页面不超过50行代码");
        CodeFileSaver.saveMultiFileCodeResult(result);
    }

}
package com.lcs.lcsaicode.core;

import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

import java.io.File;
import java.util.List;


@SpringBootTest
class AiCodeGeneratorFacadeTest {

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Test
    void generateAndSaveCode() {
        File file = aiCodeGeneratorFacade.generateAndSaveCode("生成一个学习汉字网站不超过100行代码", CodeGenTypeEnum.MULTI_FILE, 1L);
        Assertions.assertNotNull(file);
    }

    @Test
    void generateAndSaveCodeStream() {
        Flux<String> flux = aiCodeGeneratorFacade.generateAndSaveCodeStream("生成一个任务记录网站不超过20行代码", CodeGenTypeEnum.HTML, 1L);
        //阻塞等待所有数据收集完成
        List<String> block = flux.collectList().block();
        //验证结果
        Assertions.assertNotNull(flux);
        //拼接完整内容
        String join = String.join("", block);
        Assertions.assertNotNull(join);


    }
}
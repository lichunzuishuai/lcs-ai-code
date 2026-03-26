package com.lcs.lcsaicode.core;

import com.lcs.lcsaicode.ai.AiCodeGeneratorService;
import com.lcs.lcsaicode.ai.model.HtmlCodeResult;
import com.lcs.lcsaicode.ai.model.MultiFileCodeResult;
import com.lcs.lcsaicode.exception.BusinessException;
import com.lcs.lcsaicode.exception.ErrorCode;
import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;


/**
 * AI 代码生成门面类，组合代码生成和文件保存功能
 */
@Service
@Slf4j
public class AiCodeGeneratorFacade {
    @Resource
    private AiCodeGeneratorService aiCodeGeneratorService;

    /**
     * 统一入口：根据类型生成并保存代码
     *
     * @param userMessage 用户提示词
     * @param codeGenType 生成类型
     * @return 保存的目录
     */
    public File generateAndSaveCode(String userMessage, CodeGenTypeEnum codeGenType) {
        if (codeGenType == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成类型不能为空");
        }
        return switch (codeGenType) {
            case HTML -> generateAndSaveHtmlCode(userMessage);
            case MULTI_FILE -> generateAndSaveMultiFileCode(userMessage);
            default -> {
                String message = "不支持的生成类型" + codeGenType.getValue();
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, message);
            }
        };
    }

    /**
     * 统一入口：根据类型生成并保存代码(流式)
     *
     * @param userMessage 用户提示词
     * @param codeGenType 生成类型
     * @return 保存的目录
     */
    public Flux<String> generateAndSaveCodeStream(String userMessage, CodeGenTypeEnum codeGenType) {
        if (codeGenType == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "生成类型不能为空");
        }
        return switch (codeGenType) {
            case HTML -> generateAndSaveHtmlCodeStream(userMessage);
            case MULTI_FILE -> generateAndSaveMultiFileCodeStream(userMessage);
            default -> {
                String message = "不支持的生成类型" + codeGenType.getValue();
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, message);
            }
        };
    }


    /**
     * 生成并保存 HTML 代码(流式)
     *
     * @param userMessage
     * @return
     */
    private Flux<String> generateAndSaveHtmlCodeStream(String userMessage) {
        Flux<String> flux = aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
        //当流式返回生成代码完成后，在保存代码
        StringBuilder codeBuilder = new StringBuilder();
        return flux.doOnNext(chunk -> {
            //实时收集生成的代码
            codeBuilder.append(chunk);
        }).doOnComplete(() -> {
            File file = null;
            try {
                HtmlCodeResult result = CodeParser.parseHtmlCode(codeBuilder.toString());
                file = CodeFileSaver.saveHtmlCodeResult(result);
                log.info("保存成功：{}", file.getAbsolutePath());
            } catch (Exception e) {
                log.info("保存失败：{}", e.getMessage());
            }

        });

    }

    /**
     * 生成并保存多文件代码(流式)
     *
     * @param userMessage
     * @return
     */
    private Flux<String> generateAndSaveMultiFileCodeStream(String userMessage) {
        Flux<String> flux = aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
        //当流式返回生成代码完成后，在保存代码
        StringBuilder codeBuilder = new StringBuilder();
        return flux.doOnNext(chunk -> {
            //实时收集生成的代码
            codeBuilder.append(chunk);
        }).doOnComplete(() -> {
            File file = null;
            try {
                MultiFileCodeResult result = CodeParser.parseMultiFileCode(codeBuilder.toString());
                file = CodeFileSaver.saveMultiFileCodeResult(result);
                log.info("保存成功：{}", file.getAbsolutePath());
            } catch (Exception e) {
                log.info("保存失败：{}", e.getMessage());
            }

        });
    }

    /**
     * 生成并保存 HTML 代码
     *
     * @param userMessage
     * @return
     */
    private File generateAndSaveHtmlCode(String userMessage) {
        HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCode(userMessage);
        return CodeFileSaver.saveHtmlCodeResult(result);
    }

    /**
     * 生成并保存多文件代码
     *
     * @param userMessage
     * @return
     */
    private File generateAndSaveMultiFileCode(String userMessage) {
        MultiFileCodeResult result = aiCodeGeneratorService.generateMultiFileCode(userMessage);
        return CodeFileSaver.saveMultiFileCodeResult(result);
    }


}

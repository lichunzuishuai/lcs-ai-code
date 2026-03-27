package com.lcs.lcsaicode.core;

import com.lcs.lcsaicode.ai.AiCodeGeneratorService;
import com.lcs.lcsaicode.ai.model.HtmlCodeResult;
import com.lcs.lcsaicode.ai.model.MultiFileCodeResult;
import com.lcs.lcsaicode.core.parser.CodeParserExecutor;
import com.lcs.lcsaicode.core.saver.CodeFileSaverExecutor;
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
            case HTML -> {
                HtmlCodeResult result = aiCodeGeneratorService.generateHtmlCode(userMessage);
                yield CodeFileSaver.saveHtmlCodeResult(result);
            }
            case MULTI_FILE -> {
                MultiFileCodeResult result = aiCodeGeneratorService.generateMultiFileCode(userMessage);
                yield CodeFileSaver.saveMultiFileCodeResult(result);
            }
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
            case HTML -> {
                Flux<String> flux = aiCodeGeneratorService.generateHtmlCodeStream(userMessage);
                yield processCodeStream(flux,codeGenType);
            }
            case MULTI_FILE -> {
                Flux<String> flux = aiCodeGeneratorService.generateMultiFileCodeStream(userMessage);
                yield processCodeStream(flux,codeGenType);
            }
            default -> {
                String message = "不支持的生成类型" + codeGenType.getValue();
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, message);
            }
        };
    }


    /**
     * 生成并保存多文件代码(流式)
     *
     * @return
     */

    private Flux<String> processCodeStream(Flux<String> flux,CodeGenTypeEnum codeGenType) {
        //当流式返回生成代码完成后，在保存代码
        StringBuilder codeBuilder = new StringBuilder();
        return flux.doOnNext(chunk -> {
            //实时收集生成的代码
            codeBuilder.append(chunk);
        }).doOnComplete(() -> {
            File file = null;
            try {
                //流式返回完成后保存代码
                String completeCode = codeBuilder.toString();
                //解析代码为对象
                Object objectResult = CodeParserExecutor.executeParser(completeCode, codeGenType);
                //保存代码到文件
                file = CodeFileSaverExecutor.executeSaver(objectResult, codeGenType);
                log.info("保存成功：{}", file.getAbsolutePath());
            } catch (Exception e) {
                log.info("保存失败：{}", e.getMessage());
            }

        });
    }

}

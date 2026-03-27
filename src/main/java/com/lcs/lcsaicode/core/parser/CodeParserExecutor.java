package com.lcs.lcsaicode.core.parser;

import com.lcs.lcsaicode.exception.BusinessException;
import com.lcs.lcsaicode.exception.ErrorCode;
import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;

/**
 * 代码解析器执行器
 */
public class CodeParserExecutor {
    /**
     * HTML代码解析器
     */
    private static final HtmlCodeParser htmlCodeParser = new HtmlCodeParser();

    /**
     * 多文件代码解析器
     */
    private static final  MultiCodeParser multiCodeParser = new MultiCodeParser();
    /**
     * 执行代码解析器
     *
     * @param codeContent  原始代码内容
     * @param codeGenTypeEnum 生成类型
     * @return 解析结果
     */
    public static Object executeParser(String codeContent, CodeGenTypeEnum codeGenTypeEnum) {
        return switch (codeGenTypeEnum) {
            case HTML -> htmlCodeParser.parseCode(codeContent);
            case MULTI_FILE -> multiCodeParser.parseCode(codeContent);
            default -> throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的生成类型:" + codeGenTypeEnum);
        };
    }
}

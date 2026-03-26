package com.lcs.lcsaicode.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * 多文件代码结果
 */
@Data
@Description(value = "生成多个代码文件的结果")
public class MultiFileCodeResult {

    /**
     * HTML 代码
     */
    @Description(value = "HTML 代码")
    private String htmlCode;

    /**
     * CSS 代码
     */
    @Description(value = "CSS 样式代码")
    private String cssCode;

    /**
     * JS 代码
     */
    @Description(value = "JS 代码")
    private String jsCode;

    /**
     * 描述
     */
    @Description(value = "生成代码的描述")
    private String description;
}

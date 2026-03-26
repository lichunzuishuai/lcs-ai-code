package com.lcs.lcsaicode.ai.model;

import dev.langchain4j.model.output.structured.Description;
import lombok.Data;

/**
 * HTML 代码结果
 */
@Data
@Description(value = "生成 HTML 代码文件的结果")
public class HtmlCodeResult {

    /**
     * HTML 代码
     */
    @Description(value = "HTML 代码")
    private String htmlCode;

    /**
     * 描述
     */
    @Description(value = "生成代码的描述")
    private String description;
}

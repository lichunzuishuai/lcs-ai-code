package com.lcs.lcsaicode.model.dto.app;

import com.mybatisflex.annotation.Column;
import lombok.Data;

import java.io.Serializable;

@Data
public class AppAdminUpdateRequest implements Serializable {

    /**
     * id
     */
    private Long id;

    /**
     * 应用封面
     */
    private String cover;

    /**
     * 应用名称
     */
    @Column("appName")
    private String appName;

    /**
     * 优先级
     */
    private Integer priority;

    private static final long serialVersionUID = 1L;

}

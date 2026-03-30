package com.lcs.lcsaicode.service;

import com.lcs.lcsaicode.model.dto.app.AppQueryRequest;
import com.lcs.lcsaicode.model.vo.AppVO;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.lcs.lcsaicode.model.entity.App;

import java.util.List;

/**
 * 应用 服务层。
 *
 * @author lcs
 * @since 2026-03-27
 */
public interface AppService extends IService<App> {

    /**
     * 获取应用视图对象
     *
     * @param app
     * @return
     */
    AppVO getAppVO(App app);

    /**
     * 获取查询条件
     *
     * @param appQueryRequest
     * @return
     */
    QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest);

    /**
     * 获取应用视图对象列表
     *
     * @param appList
     * @return
     */
    List<AppVO> getAppVOList(List<App> appList);
}

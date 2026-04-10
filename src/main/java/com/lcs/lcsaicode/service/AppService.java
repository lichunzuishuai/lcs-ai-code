package com.lcs.lcsaicode.service;

import com.lcs.lcsaicode.model.dto.app.AppAddRequest;
import com.lcs.lcsaicode.model.dto.app.AppQueryRequest;
import com.lcs.lcsaicode.model.entity.User;
import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;
import com.lcs.lcsaicode.model.vo.AppVO;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.lcs.lcsaicode.model.entity.App;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * 应用 服务层。
 *
 * @author lcs
 * @since 2026-03-27
 */
public interface AppService extends IService<App> {

    /**
     * 聊天生成代码
     *
     * @param appId       应用Id
     * @param userMessage 用户提示词
     * @param loginUser   登录用户
     * @return
     */
    Flux<String> chatToGenCode(Long appId, String userMessage, User loginUser);

    /**
     * 创建应用
     *
     * @param appAddRequest
     * @param loginUser
     * @return
     */
    Long createApp(AppAddRequest appAddRequest, User loginUser);

    /**
     * 应用部署
     */
    String deployApp(Long appId, User loginUser);

    /**
     * 生成应用截图，并且更新数据库
     *
     * @param appId
     * @param webUrl
     */
    void generateAppScreenshotAsync(Long appId, String webUrl);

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

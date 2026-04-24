package com.lcs.lcsaicode.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.lcs.lcsaicode.ai.AiCodeGenTypeRoutingService;
import com.lcs.lcsaicode.ai.AiCodeGenTypeRoutingServiceFactory;
import com.lcs.lcsaicode.constant.AppConstant;
import com.lcs.lcsaicode.core.AiCodeGeneratorFacade;
import com.lcs.lcsaicode.core.builder.VueProjectBuilder;
import com.lcs.lcsaicode.core.handler.StreamHandlerExecutor;
import com.lcs.lcsaicode.exception.BusinessException;
import com.lcs.lcsaicode.exception.ErrorCode;
import com.lcs.lcsaicode.exception.ThrowUtils;
import com.lcs.lcsaicode.model.dto.app.AppAddRequest;
import com.lcs.lcsaicode.model.dto.app.AppQueryRequest;
import com.lcs.lcsaicode.model.entity.User;
import com.lcs.lcsaicode.model.enums.ChatHistoryMessageTypeEnum;
import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;
import com.lcs.lcsaicode.model.vo.AppVO;
import com.lcs.lcsaicode.model.vo.UserVO;
import com.lcs.lcsaicode.monitor.MonitorContext;
import com.lcs.lcsaicode.monitor.MonitorContextHolder;
import com.lcs.lcsaicode.service.ChatHistoryService;
import com.lcs.lcsaicode.service.ScreenshotService;
import com.lcs.lcsaicode.service.UserService;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.lcs.lcsaicode.model.entity.App;
import com.lcs.lcsaicode.mapper.AppMapper;
import com.lcs.lcsaicode.service.AppService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.io.File;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现。
 *
 * @author lcs
 * @since 2026-03-27
 */
@Service
@Slf4j
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @Resource
    private UserService userService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;
    @Resource
    private ChatHistoryService chatHistoryService;
    @Resource
    private StreamHandlerExecutor streamHandlerExecutor;
    @Resource
    private VueProjectBuilder vueProjectBuilder;
    @Resource
    private ScreenshotService screenshotService;
    @Resource
    private AiCodeGenTypeRoutingServiceFactory aiCodeGenTypeRoutingServiceFactory;

    /**
     * 聊天生成代码
     *
     * @param appId       应用Id
     * @param userMessage 用户提示词
     * @param loginUser   登录用户
     * @return
     */
    @Override
    public Flux<String> chatToGenCode(Long appId, String userMessage, User loginUser) {
        //参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.NOT_FOUND_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(StrUtil.isEmpty(userMessage), ErrorCode.PARAMS_ERROR, "用户提示词不能为空");
        //判断用户是否有权限
        App app = this.getById(appId);
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        //获取应用的代码生成类型
        CodeGenTypeEnum enumByValue = CodeGenTypeEnum.getEnumByValue(app.getCodeGenType());
        ThrowUtils.throwIf(enumByValue == null, ErrorCode.PARAMS_ERROR, "代码生成类型错误");
        //添加用户消息到对话历史
        chatHistoryService.addChatMessage(appId, userMessage, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser.getId());
        // 设置监控上下文
        MonitorContextHolder.setContext(MonitorContext.builder()
                .userId(loginUser.getId().toString())
                .appId(appId.toString())
                .build());
        //调用ai生成代码
        Flux<String> contentFlux = aiCodeGeneratorFacade.generateAndSaveCodeStream(userMessage, enumByValue, appId);
        //收集Ai相应的内容，并在完成后完成后保存记录到历史会话中
        return streamHandlerExecutor.doExecute(contentFlux, chatHistoryService, appId, loginUser, enumByValue)
                //保存完成后清理监控上下文
                .doFinally(signalType -> {
                    //流结束时清理（无论成功/失败/取消）
                    MonitorContextHolder.cleatContext();
                });
    }

    /**
     * 创建应用
     *
     * @param appAddRequest 应用创建请求
     * @param loginUser     登录用户
     * @return
     */
    @Override
    public Long createApp(AppAddRequest appAddRequest, User loginUser) {
        //校验参数
        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(StrUtil.isBlank(initPrompt), ErrorCode.PARAMS_ERROR, "请输入应用初始化prompt");
        //构造入库对象
        App app = new App();
        app.setUserId(loginUser.getId());
        //属性拷贝
        BeanUtils.copyProperties(appAddRequest, app);
        //应用名称暂时为prompt前十二位
        app.setAppName(initPrompt.substring(0, Math.min(initPrompt.length(), 12)));
        //使用Ai智能选择代码生成类型
        AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService = aiCodeGenTypeRoutingServiceFactory.createAiCodeGenTypeRoutingService();
        CodeGenTypeEnum codeGenTypeEnum = aiCodeGenTypeRoutingService.routeCodeGenType(initPrompt);
        app.setCodeGenType(codeGenTypeEnum.getValue());
        //插入数据库
        boolean result = this.save(app);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return app.getId();
    }


    /**
     * 部署应用
     *
     * @param appId     应用Id
     * @param loginUser 登录用户
     * @return
     */
    @Override
    public String deployApp(Long appId, User loginUser) {
        //1.参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.NOT_FOUND_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "未登录");
        //2.查询应用信息
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        //3.权限校验，仅本人可以部署自己的应用
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限部署该应用");
        }
        //4.检查是否已有deployKey
        String deployKey = app.getDeployKey();
        if (StrUtil.isEmpty(deployKey)) {
            //如果没有，生成六位deployKey
            deployKey = RandomUtil.randomString(6);
        }
        //5.获取代码生成类型，获取原始代码生成路径（应用访问目录）
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/" + sourceDirName;

        //6.检查路径是否存存在
        File sourceDir = new File(sourceDirPath);
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "应用代码路径不存在，请先生成应用");
        }
        //Vue 项目构建
        if (codeGenType.equals(CodeGenTypeEnum.VUE_PROJECT.getValue())) {
            boolean result = vueProjectBuilder.buildProject(sourceDirPath);
            ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败");
            File distDir = new File(sourceDirPath, "dist");
            ThrowUtils.throwIf(!distDir.exists() || !distDir.isDirectory(), ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败");
            sourceDir = distDir;
        }
        //7.复制文件到部署目录
        String deployDirName = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
        try {
            FileUtil.copyContent(sourceDir, new File(deployDirName), true);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "复制文件失败");
        }
        //8.更新数据库
        App appUpdate = new App();
        appUpdate.setId(appId);
        appUpdate.setDeployKey(deployKey);
        appUpdate.setDeployedTime(LocalDateTime.now());
        boolean update = this.updateById(appUpdate);
        ThrowUtils.throwIf(!update, ErrorCode.SYSTEM_ERROR, "更新数据库失败");
        //9.返回可访问的URL
        String appDeployUrl = String.format("%s/%s", AppConstant.CODE_DEPLOY_HOST, deployKey);
        //异步生成截图，并且更新数据库
        generateAppScreenshotAsync(appId, appDeployUrl);
        return appDeployUrl;
    }

    /**
     * 异步生成应用封面截图，并且更新数据库
     *
     * @param appId
     * @param webUrl
     * @return
     */
    @Override
    public void generateAppScreenshotAsync(Long appId, String webUrl) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.NOT_FOUND_ERROR, "应用ID不能为空");
        ThrowUtils.throwIf(StrUtil.isEmpty(webUrl), ErrorCode.PARAMS_ERROR, "网页URL不能为空");
        Thread.startVirtualThread(() -> {
            //调用截图服务生成截图并上传
            String screenshotUrl = screenshotService.generateAndUploadScreenshot(webUrl);
            //更新数据库的封面
            App appUpdate = new App();
            appUpdate.setId(appId);
            appUpdate.setCover(screenshotUrl);
            appUpdate.setEditTime(LocalDateTime.now());
            boolean result = this.updateById(appUpdate);
            ThrowUtils.throwIf(!result, ErrorCode.SYSTEM_ERROR, "更新数据库失败");
        });
    }

    /**
     * 获取应用详情
     *
     * @param app
     * @return
     */
    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        BeanUtil.copyProperties(app, appVO);
        //关联查询用户信息
        Long userId = appVO.getUserId();
        User user = userService.getById(userId);
        UserVO userVO = userService.getUserVO(user);
        appVO.setUser(userVO);
        return appVO;
    }

    @Override
    public QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = appQueryRequest.getId();
        String appName = appQueryRequest.getAppName();
        String cover = appQueryRequest.getCover();
        String initPrompt = appQueryRequest.getInitPrompt();
        String codeGenType = appQueryRequest.getCodeGenType();
        String deployKey = appQueryRequest.getDeployKey();
        Integer priority = appQueryRequest.getPriority();
        Long userId = appQueryRequest.getUserId();
        String sortField = appQueryRequest.getSortField();
        String sortOrder = appQueryRequest.getSortOrder();
        return QueryWrapper.create().eq("id", id).like("appName", appName).like("cover", cover).like("initPrompt", initPrompt).eq("codeGenType", codeGenType).eq("deployKey", deployKey).eq("priority", priority).eq("userId", userId).orderBy(sortField, "ascend".equals(sortOrder));
    }

    /**
     * 获取应用列表
     *
     * @param appList
     * @return
     */
    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        Set<Long> userIdSet = appList.stream().map(App::getUserId).collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userService.listByIds(userIdSet).stream().map(user -> userService.getUserVO(user)).collect(Collectors.toMap(UserVO::getId, userVO -> userVO));
        List<AppVO> collect = appList.stream().map(app -> {
            AppVO appVO = getAppVO(app);
            UserVO userVO = userVOMap.get(app.getUserId());
            appVO.setUser(userVO);
            return appVO;
        }).collect(Collectors.toList());
        return collect;
    }

    /**
     * 删除应用时关联删除聊天记录
     *
     * @param id
     * @return
     */
    @Override
    public boolean removeById(Serializable id) {
        if (id == null) {
            return false;
        }
        //转为 Long
        Long appId = Long.parseLong(id.toString());
        if (appId <= 0) {
            return false;
        }
        try {
            chatHistoryService.deleteByAppId(appId);
        } catch (Exception e) {
            log.info("删除应用时，删除聊天记录失败: {}", e.getMessage());
        }
        return super.removeById(appId);
    }

}

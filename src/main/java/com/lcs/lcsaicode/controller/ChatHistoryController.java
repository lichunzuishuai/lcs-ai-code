package com.lcs.lcsaicode.controller;

import com.lcs.lcsaicode.annotation.AuthCheck;
import com.lcs.lcsaicode.common.BaseResponse;
import com.lcs.lcsaicode.common.ResultUtils;
import com.lcs.lcsaicode.constant.UserConstant;
import com.lcs.lcsaicode.exception.ErrorCode;
import com.lcs.lcsaicode.exception.ThrowUtils;
import com.lcs.lcsaicode.model.dto.chathistory.ChatHistoryQueryRequest;
import com.lcs.lcsaicode.model.entity.User;
import com.lcs.lcsaicode.service.UserService;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import com.lcs.lcsaicode.model.entity.ChatHistory;
import com.lcs.lcsaicode.service.ChatHistoryService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 对话历史 控制层。
 *
 * @author lcs
 * @since 2026-04-04
 */
@RestController
@RequestMapping("/chatHistory")
public class ChatHistoryController {

    @Resource
    private ChatHistoryService chatHistoryService;
    @Resource
    private UserService userService;

    /**
     * 获取指定应用下的对话历史列表(游标查询)。
     *
     * @param appId          应用ID
     * @param pageSize       每页大小
     * @param lastCreateTime 最后创建时间
     * @param request        HttpServletRequest对象
     * @return 对话历史列表
     */
    @GetMapping("/app/{appId}")
    public BaseResponse<Page<ChatHistory>> listAppHistoryByPage(@PathVariable Long appId,
                                                                @RequestParam(defaultValue = "10") int pageSize,
                                                                @RequestParam(required = false) LocalDateTime lastCreateTime,
                                                                HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Page<ChatHistory> chatHistoryPage = chatHistoryService.listAppHistoryByPage(appId, pageSize,
                lastCreateTime, loginUser);
        return ResultUtils.success(chatHistoryPage);
    }

    /**
     * 管理员分页查询所有对话历史
     *
     * @param chatHistoryQueryRequest 查询请求
     * @return 对话历史分页
     */
    @PostMapping("/admin/list/page/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<ChatHistory>> listAllChatHistoryByPageForAdmin(@RequestBody ChatHistoryQueryRequest chatHistoryQueryRequest) {
        ThrowUtils.throwIf(chatHistoryQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long pageNum = chatHistoryQueryRequest.getPageNum();
        long pageSize = chatHistoryQueryRequest.getPageSize();
        // 查询数据
        QueryWrapper queryWrapper = chatHistoryService.getQueryWrapper(chatHistoryQueryRequest);
        Page<ChatHistory> result = chatHistoryService.page(Page.of(pageNum, pageSize), queryWrapper);
        return ResultUtils.success(result);
    }


}

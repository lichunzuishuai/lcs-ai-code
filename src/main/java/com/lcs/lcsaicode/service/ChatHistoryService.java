package com.lcs.lcsaicode.service;

import com.lcs.lcsaicode.model.dto.chathistory.ChatHistoryQueryRequest;
import com.lcs.lcsaicode.model.entity.User;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.core.service.IService;
import com.lcs.lcsaicode.model.entity.ChatHistory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;

import java.time.LocalDateTime;

/**
 * 对话历史 服务层。
 *
 * @author lcs
 * @since 2026-04-04
 */
public interface ChatHistoryService extends IService<ChatHistory> {

    /**
     * 添加对话消息
     *
     * @param appId       应用id
     * @param message     消息
     * @param messageType 消息类型
     * @param userId      用户id
     * @return 是否添加成功
     */
    boolean addChatMessage(Long appId, String message, String messageType, Long userId);

    /**
     * 获取应用下的所有对话消息
     *
     * @param appId          应用id
     * @param pageSize       页面大小
     * @param lastCreateTime 最后创建时间
     * @param loginUser      登录用户
     * @return 对话消息列表
     */
    Page<ChatHistory> listAppHistoryByPage(Long appId,
                                           int pageSize,
                                           LocalDateTime lastCreateTime,
                                           User loginUser);

    /**
     * 获取查询参数
     *
     * @param chatHistoryQueryRequest 查询参数
     * @return 查询参数
     */
    QueryWrapper getQueryWrapper(ChatHistoryQueryRequest chatHistoryQueryRequest);

    /**
     * 加载应用下的对话消息到内存
     *
     * @param appId 应用id
     * @param memory 聊天记忆
     * @param maxMessages 最大消息数
     * @return 是否加载成功
     */
    int loadChatHistoryToMemory(Long appId, MessageWindowChatMemory memory, int maxMessages);

    /**
     * 删除应用下的所有对话消息
     *
     * @param appId 应用id
     * @return 是否删除成功
     */
    boolean deleteByAppId(Long appId);
}

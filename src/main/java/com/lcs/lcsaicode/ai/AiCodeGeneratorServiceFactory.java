package com.lcs.lcsaicode.ai;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.lcs.lcsaicode.ai.guardrail.PromptSafetyInputGuardrail;
import com.lcs.lcsaicode.ai.tools.ToolManager;
import com.lcs.lcsaicode.exception.BusinessException;
import com.lcs.lcsaicode.exception.ErrorCode;
import com.lcs.lcsaicode.model.enums.CodeGenTypeEnum;
import com.lcs.lcsaicode.service.ChatHistoryService;
import com.lcs.lcsaicode.utils.SpringContextUtil;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * AI 服务创建工厂
 */
@Configuration
@Slf4j
public class AiCodeGeneratorServiceFactory {

    @Resource(name = "openAiChatModel")
    private ChatModel chatModel;
    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;
    @Resource
    private ChatHistoryService chatHistoryService;
    @Resource
    private ToolManager toolManager;
    /**
     * AI服务实例缓存
     */
    private final Cache<String, AiCodeGeneratorService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)//最大缓存数量
            .expireAfterWrite(Duration.ofMinutes(30))//写入后缓存30过期
            .expireAfterAccess(Duration.ofMinutes(10)) //访问后缓存10分钟过期
            .removalListener((key, value, cause) -> {//缓存被移除时触发
                log.debug("AI服务实例被移除，appId：{},原因：{}", key, cause);
            })
            .build();


    /**
     * 根据 appId 获取服务（为了兼容老逻辑）
     *
     * @param appId 应用id
     * @return AI服务实例
     */
    public AiCodeGeneratorService getAiCodeGeneratorService(long appId) {
        //解释一下这个代码：缓存中获取appId对应的AI服务实例，
        // 如果缓存中没有，则从this::createCodeGeneratorService创建一个并放入缓存中。
        return getAiCodeGeneratorService(appId, CodeGenTypeEnum.HTML);
    }

    /**
     * 获取AI服务实例
     *
     * @param appId       应用id
     * @param codeGenType 代码生成类型
     * @return AI服务实例
     */
    public AiCodeGeneratorService getAiCodeGeneratorService(long appId, CodeGenTypeEnum codeGenType) {
        //解释一下这个代码：缓存中获取appId对应的AI服务实例，
        // 如果缓存中没有，则从this::createCodeGeneratorService创建一个并放入缓存中。
        String cacheKey = buildCacheKey(appId, codeGenType);
        return serviceCache.get(cacheKey, key -> createCodeGeneratorService(appId, codeGenType));
    }


    /**
     * 创建AI服务实例
     *
     * @param appId       应用id
     * @param codeGenType 代码生成类型
     * @return AI服务实例
     */
    private AiCodeGeneratorService createCodeGeneratorService(long appId, CodeGenTypeEnum codeGenType) {
        log.debug("创建AI服务实例，appId：{}", appId);
        MessageWindowChatMemory memory = MessageWindowChatMemory
                .builder()
                .id(appId)
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(20)
                .build();
        //从数据库加载对话历史到记忆中
        chatHistoryService.loadChatHistoryToMemory(appId, memory, 20);
        return switch (codeGenType) {
            // Vue 项目生成 ，使用推理模型和工具调用
            case VUE_PROJECT -> {
                StreamingChatModel reasoningStreamingChatModel = SpringContextUtil.getBean("reasoningStreamingChatModelPrototype", StreamingChatModel.class);
                yield AiServices.builder(AiCodeGeneratorService.class)
                        .chatModel(chatModel)
                        .streamingChatModel(reasoningStreamingChatModel)
                        //根据id构建独立的聊天记忆
                        .chatMemory(memory)
                        .chatMemoryProvider(memoryId -> memory)
                        .tools(toolManager.getAllTools())
                        .maxSequentialToolsInvocations(20)  // 最多连续调用 20 次工具
                        .inputGuardrails(new PromptSafetyInputGuardrail())//添加输入护轨
                        // .outputGuardrails(new RetryOutputGuardrail()) // 添加输出护轨，为了流式输出，这里不使用
                        //处理工具调用幻觉问题
                        .hallucinatedToolNameStrategy(request ->
                                ToolExecutionResultMessage.from(request, "Error: there is no tool called " + request.name())
                        )
                        .build();
            }
            //HTML和多文件生成，使用流式模型
            case HTML, MULTI_FILE -> {
                StreamingChatModel openAiStreamingChatModel = SpringContextUtil.getBean("streamingChatModelPrototype", StreamingChatModel.class);
                yield AiServices.builder(AiCodeGeneratorService.class)
                        .chatModel(chatModel)
                        .streamingChatModel(openAiStreamingChatModel)
                        .inputGuardrails(new PromptSafetyInputGuardrail())//添加输入护轨
                        // .outputGuardrails(new RetryOutputGuardrail()) // 添加输出护轨，为了流式输出，这里不使用
                        //根据id构建独立的聊天记忆
                        .chatMemory(memory)
                        .build();
            }
            default ->
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, "不支持的代码生成类型:" + codeGenType.getValue());
        };
    }

    @Bean
    public AiCodeGeneratorService createAiCodeGeneratorService() {
        return getAiCodeGeneratorService(0);
    }

    /**
     * 构建缓存key
     *
     * @param appId       应用id
     * @param codeGenType 代码生成类型
     * @return 缓存key
     */
    private String buildCacheKey(long appId, CodeGenTypeEnum codeGenType) {
        return appId + "_" + codeGenType.getValue();
    }
}

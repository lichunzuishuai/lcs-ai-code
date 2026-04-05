package com.lcs.lcsaicode.ai;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.lcs.lcsaicode.service.ChatHistoryService;
import dev.langchain4j.community.store.memory.chat.redis.RedisChatMemoryStore;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * AI 服务创建工厂
 */
@Configuration
public class AiCodeGeneratorServiceFactory {

    private static final Logger log = LoggerFactory.getLogger(AiCodeGeneratorServiceFactory.class);
    @Resource
    private ChatModel chatModel;
    @Resource
    private StreamingChatModel streamingChatModel;
    @Resource
    private RedisChatMemoryStore redisChatMemoryStore;
    @Resource
    private ChatHistoryService chatHistoryService;
    /**
     * AI服务实例缓存
     */
    private final Cache<Long, AiCodeGeneratorService> serviceCache = Caffeine.newBuilder()
            .maximumSize(1000)//最大缓存数量
            .expireAfterWrite(Duration.ofMinutes(30))//写入后缓存30过期
            .expireAfterAccess(Duration.ofMinutes(10)) //访问后缓存10分钟过期
            .removalListener((key, value, cause) -> {//缓存被移除时触发
                log.debug("AI服务实例被移除，appId：{},原因：{}", key, cause);
            })
            .build();


    /**
     * 获取AI服务实例
     * @param appId 应用id
     * @return AI服务实例
     */
    public AiCodeGeneratorService getAiCodeGeneratorService(long appId) {
        //解释一下这个代码：缓存中获取appId对应的AI服务实例，
        // 如果缓存中没有，则从this::createCodeGeneratorService创建一个并放入缓存中。
        return serviceCache.get(appId,this::createCodeGeneratorService);
    }

    /**
     * 创建AI服务实例
     * @param appId 应用id
     * @return AI服务实例
     */
    private AiCodeGeneratorService createCodeGeneratorService(long appId) {
        log.debug("创建AI服务实例，appId：{}", appId);
        MessageWindowChatMemory memory = MessageWindowChatMemory
                .builder()
                .id(appId)
                .chatMemoryStore(redisChatMemoryStore)
                .maxMessages(20)
                .build();
        //从数据库加载对话历史到记忆中
        chatHistoryService.loadChatHistoryToMemory(appId, memory, 20);
        return AiServices.builder(AiCodeGeneratorService.class)
                .chatModel(chatModel)
                .streamingChatModel(streamingChatModel)
                //根据id构建独立的聊天记忆
                .chatMemory(memory)
                .build();
    }

    @Bean
    public AiCodeGeneratorService createAiCodeGeneratorService() {
        return getAiCodeGeneratorService(0);
    }
}

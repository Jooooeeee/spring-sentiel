package com.example.sentinel.service;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Sentinel Service 层示例
 * 
 * 演示在 Service 层使用 @SentinelResource 进行资源保护
 * 包括：热点参数限流、自定义资源名等
 */
@Slf4j
@Service
public class SentinelService {

    /**
     * 处理消息的 Service 方法
     * 资源名：processMessage-service
     */
    @SentinelResource(
        value = "processMessage-service",
        blockHandler = "handleProcessBlock",
        fallback = "handleProcessFallback"
    )
    public Map<String, Object> processMessage(String message) {
        // 模拟业务处理
        if ("error".equalsIgnoreCase(message)) {
            throw new RuntimeException("模拟 Service 业务异常");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("originalMessage", message);
        result.put("processedMessage", "[Processed at " + 
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")) + "] " + message.toUpperCase());
        result.put("serviceLayer", true);
        return result;
    }

    /**
     * Service 层限流处理
     */
    public Map<String, Object> handleProcessBlock(String message, BlockException ex) {
        log.warn("[Service] 处理消息被限流：{}", message);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "服务层限流处理中...请稍后重试");
        result.put("layer", "service");
        result.put("type", "BLOCKED");
        return result;
    }

    /**
     * Service 层降级处理
     */
    public Map<String, Object> handleProcessFallback(String message, Throwable t) {
        log.error("[Service] 处理消息发生异常：{}，错误：{}", message, t.getMessage());
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "服务降级，使用默认处理");
        result.put("defaultResult", "DEFAULT MESSAGE");
        result.put("layer", "service");
        result.put("type", "FALLBACK");
        return result;
    }

    /**
     * 热点参数限流示例
     * 当特定参数值频繁访问时会触发限流
     * 
     * 使用方式：需要在 SentinelConfig 或控制台配置 ParamFlowRule
     */
    @SentinelResource(
        value = "hotspot-check",
        blockHandler = "handleHotspotBlock"
    )
    public Map<String, Object> hotspotCheck(String userId) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("userId", userId);
        result.put("message", "热点参数检查通过");
        return result;
    }

    public Map<String, Object> handleHotspotBlock(String userId, BlockException ex) {
        log.warn("[Hotspot] 用户 {} 访问频率过高，触发热点限流", userId);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("userId", userId);
        result.put("message", "访问频率过高，请稍后重试 🔥");
        result.put("type", "HOTSPOT_LIMITED");
        return result;
    }
}

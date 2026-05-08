package com.example.sentinel.controller;

import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.Tracer;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.example.sentinel.service.SentinelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * Sentinel 学习示例控制器
 * 
 * 演示内容：
 * 1. SphU.entry() API 方式定义资源
 * 2. @SentinelResource 注解方式保护资源
 * 3. 自定义限流/降级处理
 * 4. 异常统计和 Trace 记录
 */
@Slf4j
@RestController
@RequestMapping("/sentinel-demo")
public class SentinelDemoController {

    @Autowired
    private SentinelService sentinelService;

    /**
     * 示例1：基础流控演示（使用 SphU.entry() API）
     * 资源名：hello
     * 限制：QPS = 2（在 SentinelConfig 中配置）
     * 
     * 访问方式：
     * - 正常访问：http://localhost:8080/sentinel-demo/hello
     * - 压测：for i in {1..10}; do curl http://localhost:8080/sentinel-demo/hello; done
     */
    @GetMapping("/hello")
    public Map<String, Object> hello() {
        Map<String, Object> result = new HashMap<>();
        
        try (Entry entry = SphU.entry("hello")) {
            // 被保护的业务逻辑
            result.put("success", true);
            result.put("message", "Hello Sentinel! 请求成功 ✅");
            result.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            
        } catch (BlockException e) {
            // 被限流/降级时的处理
            log.warn("[Sentinel] 请求被限流！资源：hello，原因：{}", e.getClass().getSimpleName());
            result.put("success", false);
            result.put("message", "系统繁忙，请稍后再试 ❌（已被限流）");
            result.put("errorType", e.getClass().getSimpleName());
            result.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        }
        
        return result;
    }

    /**
     * 示例2：使用 @SentinelResource 注解（推荐方式）
     * 资源名：test
     * blockHandler：限流时调用的方法
     * fallback：异常时调用的方法（降级）
     * 
     * 访问：http://localhost:8080/sentinel-demo/test?name=张三
     */
    @GetMapping("/test")
    @SentinelResource(
        value = "test",
        blockHandler = "handleTestBlock",
        fallback = "handleTestFallback"
    )
    public Map<String, Object> test(@RequestParam(required = false, defaultValue = "World") String name) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "你好，" + name + "！这是注解方式的示例 🎯");
        result.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return result;
    }

    /**
     * test 方法的限流处理方法
     * 注意：参数列表要原方法 + BlockException，返回类型一致
     */
    public Map<String, Object> handleTestBlock(String name, BlockException ex) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "请求过于频繁，已被限流 ⚠️ [blockHandler]");
        result.put("resource", "test");
        return result;
    }

    /**
     * test 方法的降级处理方法（当业务逻辑抛出异常时触发）
     */
    public Map<String, Object> handleTestFallback(String name, Throwable t) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "服务降级中，请稍后重试 🔧 [fallback]");
        result.put("error", t.getMessage());
        return result;
    }

    /**
     * 示例3：慢调用模拟（用于测试熔断降级）
     * 资源名：slow
     * 限制：并发线程数 = 3
     * 
     * 可以模拟慢调用触发熔断
     * 访问：http://localhost:8080/sentinel-demo/slow?ms=1000
     */
    @GetMapping("/slow")
    @SentinelResource(
        value = "slow",
        blockHandler = "handleSlowBlock",
        fallback = "handleSlowFallback"
    )
    public Map<String, Object> slowCall(@RequestParam(defaultValue = "100") long ms) throws InterruptedException {
        Thread.sleep(ms);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "慢调用完成，耗时：" + ms + "ms 🐢");
        result.put("time", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return result;
    }

    public Map<String, Object> handleSlowBlock(long ms, BlockException ex) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "慢调用被限流（超过最大并发数）🚫");
        return result;
    }

    public Map<String, Object> handleSlowFallback(long ms, Throwable t) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "服务降级：慢调用异常 ⚡");
        return result;
    }

    /**
     * 示例4：异常比例熔断演示
     * 访问：http://localhost:8080/sentinel-demo/error?rate=50
     * rate 参数控制异常概率（百分比）
     */
    @GetMapping("/error")
    @SentinelResource(
        value = "error-demo",
        fallback = "handleErrorFallback"
    )
    public Map<String, Object> errorDemo(@RequestParam(defaultValue = "50") int rate) {
        if (Math.random() * 100 < rate) {
            throw new RuntimeException("模拟业务异常（异常率：" + rate + "%）💥");
        }
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("message", "请求成功！✨");
        return result;
    }

    public Map<String, Object> handleErrorFallback(int rate, Throwable t) {
        // 记录异常到 Sentinel 统计
        Tracer.trace(t);
        
        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("message", "服务已降级（异常过多）🛡️");
        result.put("originalError", t.getMessage());
        return result;
    }

    /**
     * 示例5：调用 Service 层（展示在 Service 中使用 Sentinel）
     * 访问：http://localhost:8080/sentinel-demo/service?msg=Hello
     */
    @GetMapping("/service")
    public Map<String, Object> callService(@RequestParam(defaultValue = "Hello") String msg) {
        return sentinelService.processMessage(msg);
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> result = new HashMap<>();
        result.put("status", "UP");
        result.put("application", "spring-sentinel-demo");
        result.put("sentinel", "active");
        result.put("timestamp", LocalDateTime.now().toString());
        return result;
    }
}

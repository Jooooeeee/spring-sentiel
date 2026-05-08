package com.example.sentinel.handler;

import com.alibaba.csp.sentinel.adapter.spring.webmvc.callback.BlockExceptionHandler;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.alibaba.csp.sentinel.slots.block.authority.AuthorityException;
import com.alibaba.csp.sentinel.slots.block.degrade.DegradeException;
import com.alibaba.csp.sentinel.slots.block.flow.FlowException;
import com.alibaba.csp.sentinel.slots.block.flow.param.ParamFlowException;
import com.alibaba.csp.sentinel.slots.system.SystemBlockException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;

/**
 * 自定义 Sentinel 全局限流/降级异常处理器
 * 
 * 当请求被 Sentinel 阻断（限流、熔断、热点、授权等）时，
 * 会自动调用此类返回友好的错误信息。
 * 
 * 优先级低于 @SentinelResource 的 blockHandler/fallback
 */
@Slf4j
@Component
public class CustomBlockExceptionHandler implements BlockExceptionHandler {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, BlockException e) throws Exception {
        log.warn("[Sentinel Global] 请求被阻断！URI：{}，原因：{}", request.getRequestURI(), e.getClass().getSimpleName());

        response.setStatus(429);  // Too Many Requests
        response.setContentType("application/json;charset=UTF-8");

        Map<String, Object> result = new HashMap<>();
        result.put("success", false);
        result.put("timestamp", System.currentTimeMillis());
        result.put("path", request.getRequestURI());

        // 根据不同异常类型返回不同的提示信息
        if (e instanceof FlowException) {
            result.put("code", 429);
            result.put("message", "⚠️ 请求过于频繁，已被限流（Flow Limit）");
            result.put("type", "FLOW_LIMITED");
        } 
        else if (e instanceof DegradeException) {
            result.put("code", 503);
            result.put("message", "🔧 服务已降级或熔断，请稍后重试（Degrade/Circuit Breaker）");
            result.put("type", "DEGRADED");
        }
        else if (e instanceof ParamFlowException) {
            result.put("code", 429);
            result.put("message", "🔥 热点参数限流（Param Flow Limit）");
            result.put("type", "PARAM_FLOW_LIMITED");
        }
        else if (e instanceof SystemBlockException) {
            result.put("code", 503);
            result.put("message", "⚙️ 系统负载过高，触发系统保护（System Protect）");
            result.put("type", "SYSTEM_BLOCKED");
        }
        else if (e instanceof AuthorityException) {
            result.put("code", 403);
            result.put("message", "🚫 无访问权限（Authorization Denied）");
            result.put("type", "AUTHORITY_DENIED");
        } 
        else {
            result.put("code", 429);
            result.put("message", "请求被 Sentinel 限制");
            result.put("type", "UNKNOWN");
        }

        result.put("exceptionClass", e.getClass().getSimpleName());
        result.put("rule", e.getRule() != null ? e.getRule().toString() : null);

        response.getWriter().write(objectMapper.writeValueAsString(result));
    }
}

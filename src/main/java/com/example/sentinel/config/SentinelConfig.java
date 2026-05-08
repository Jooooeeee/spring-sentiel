package com.example.sentinel.config;

import com.alibaba.csp.sentinel.annotation.aspectj.SentinelResourceAspect;
import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

/**
 * Sentinel 配置类
 * 
 * 主要功能：
 * 1. 注册 SentinelResourceAspect 切面（支持 @SentinelResource 注解）
 * 2. 初始化流控规则（代码方式）
 */
@Configuration
public class SentinelConfig {

    /**
     * 注册 Sentinel 注解切面
     * 支持 @SentinelResource 注解进行资源保护和降级处理
     */
    @Bean
    public SentinelResourceAspect sentinelResourceAspect() {
        return new SentinelResourceAspect();
    }

    /**
     * 初始化流控规则（代码硬编码方式）
     * 实际生产中建议使用控制台或配置中心动态管理规则
     */
    @PostConstruct
    public void initFlowRules() {
        List<FlowRule> rules = new ArrayList<>();

        // 规则1：限制 /hello 接口 QPS 为 2
        FlowRule helloRule = new FlowRule();
        helloRule.setResource("hello");  // 资源名
        helloRule.setGrade(RuleConstant.FLOW_GRADE_QPS);  // QPS 模式
        helloRule.setCount(2);  // 阈值：每秒最多 2 次请求
        rules.add(helloRule);

        // 规则2：限制 /test 接口 QPS 为 5
        FlowRule testRule = new FlowRule();
        testRule.setResource("test");
        testRule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        testRule.setCount(5);
        rules.add(testRule);

        // 规则3：限制 /slow 接口并发线程数为 3
        FlowRule slowRule = new FlowRule();
        slowRule.setResource("slow");
        slowRule.setGrade(RuleConstant.FLOW_GRADE_THREAD);  // 线程数模式
        slowRule.setCount(3);  // 最大并发线程数 3
        rules.add(slowRule);

        // 加载规则
        FlowRuleManager.loadRules(rules);
        
        System.out.println("[Sentinel] 流控规则初始化完成，共 " + rules.size() + " 条规则");
    }
}

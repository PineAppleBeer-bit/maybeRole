package org.example.maybeRole.Service;

import org.example.maybeRole.entity.Rule;
import org.example.maybeRole.entity.RuleAction;
import org.example.maybeRole.entity.RuleCondition;
import org.example.maybeRole.entity.RuleContext;
import org.example.maybeRole.entity.RuleEvaluationResult;
import org.example.maybeRole.entity.RuleTarget;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 简单规则引擎：按优先级遍历规则，匹配条件后执行动作
 */
@Component
public class RuleEngine {

    private static final Logger logger = LoggerFactory.getLogger(RuleEngine.class);

    private final RuleRepository ruleRepository;

    public RuleEngine(RuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    /**
     * 执行指定服务与接口的规则
     */
    public RuleEvaluationResult evaluate(RuleContext context) {
        long start = System.currentTimeMillis();

        List<Rule> candidateRules = ruleRepository.findByTarget(context.getServiceName(), context.getApiPath());
        if (CollectionUtils.isEmpty(candidateRules)) {
            return result(false, null, start, "no rule configured");
        }

        // 按优先级排序，越小越优先
        List<Rule> sorted = candidateRules.stream()
                .sorted(Comparator.comparing(rule -> rule.getPriority() == null ? Integer.MAX_VALUE : rule.getPriority()))
                .collect(Collectors.toList());

        for (Rule rule : sorted) {
            if (!Boolean.TRUE.equals(rule.getEnabled())) {
                continue;
            }
            if (!matchTargets(rule.getTargets(), context)) {
                continue;
            }
            if (matchConditions(rule.getConditions(), context)) {
                RuleEvaluationResult result = executeActions(rule, context);
                result.setRuleId(rule.getId());
                result.setMatched(true);
                result.setElapsedMs(System.currentTimeMillis() - start);
                return result;
            }
        }

        return result(false, null, start, "no rule matched");
    }

    private boolean matchTargets(List<RuleTarget> targets, RuleContext context) {
        if (CollectionUtils.isEmpty(targets)) {
            return true;
        }
        return targets.stream().anyMatch(target ->
                (target.getServiceName() == null || Objects.equals(target.getServiceName(), context.getServiceName())) &&
                        (target.getHttpMethod() == null || target.getHttpMethod().equalsIgnoreCase(context.getHttpMethod())) &&
                        (target.getApiPath() == null || Objects.equals(target.getApiPath(), context.getApiPath())));
    }

    private boolean matchConditions(List<RuleCondition> conditions, RuleContext context) {
        if (CollectionUtils.isEmpty(conditions)) {
            return true;
        }

        Map<Integer, List<RuleCondition>> grouped = conditions.stream()
                .collect(Collectors.groupingBy(cond -> cond.getGroupId() == null ? 0 : cond.getGroupId()));

        // 所有组都满足才能命中（组间默认 AND，可扩展 groupRelation）
        for (List<RuleCondition> group : grouped.values()) {
            boolean groupMatch = group.stream().allMatch(cond -> evaluateCondition(cond, context));
            if (!groupMatch) {
                return false;
            }
        }
        return true;
    }

    private boolean evaluateCondition(RuleCondition condition, RuleContext context) {
        String left = condition.getLeftOperand();
        Object leftValue = extractValue(left, context);
        String operator = condition.getOperator();
        String right = condition.getRightOperand();
        if ("=".equals(operator)) {
            return Objects.equals(String.valueOf(leftValue), right);
        } else if ("!=".equals(operator)) {
            return !Objects.equals(String.valueOf(leftValue), right);
        } else if ("contains".equalsIgnoreCase(operator)) {
            return leftValue != null && String.valueOf(leftValue).contains(right);
        } else if ("regex".equalsIgnoreCase(operator)) {
            return leftValue != null && String.valueOf(leftValue).matches(right);
        }
        return false;
    }

    private Object extractValue(String leftOperand, RuleContext context) {
        if (!StringUtils.hasText(leftOperand)) {
            return null;
        }
        if ("serviceName".equals(leftOperand)) {
            return context.getServiceName();
        }
        if ("apiPath".equals(leftOperand)) {
            return context.getApiPath();
        }
        if ("httpMethod".equals(leftOperand)) {
            return context.getHttpMethod();
        }
        if (leftOperand.startsWith("header.")) {
            String key = leftOperand.substring("header.".length());
            return context.getHeaders().get(key);
        }
        if (leftOperand.startsWith("query.")) {
            String key = leftOperand.substring("query.".length());
            return context.getQueryParams().get(key);
        }
        if (leftOperand.startsWith("body.")) {
            String key = leftOperand.substring("body.".length());
            return context.getBody().get(key);
        }
        return null;
    }

    private RuleEvaluationResult executeActions(Rule rule, RuleContext context) {
        RuleEvaluationResult result = new RuleEvaluationResult();
        if (CollectionUtils.isEmpty(rule.getActions())) {
            result.setFinalDecision("ALLOW");
            result.setMessage("matched rule without actions");
            return result;
        }

        for (RuleAction action : rule.getActions()) {
            String actionType = action.getActionType();
            result.getExecutedActions().add(actionType);
            if ("DENY".equalsIgnoreCase(actionType)) {
                result.setFinalDecision("DENY");
                result.setMessage("request blocked by rule");
                break;
            } else if ("ALLOW".equalsIgnoreCase(actionType)) {
                result.setFinalDecision("ALLOW");
            } else if ("TAG".equalsIgnoreCase(actionType)) {
                result.setMessage("tagged: " + action.getParams());
            } else if ("ALERT".equalsIgnoreCase(actionType)) {
                logger.warn("Rule {} triggered alert: {}", rule.getId(), action.getParams());
            } else {
                logger.info("Rule {} executed custom action {}", rule.getId(), actionType);
            }
        }

        if (!StringUtils.hasText(result.getFinalDecision())) {
            result.setFinalDecision("ALLOW");
        }
        return result;
    }

    private RuleEvaluationResult result(boolean matched, Long ruleId, long start, String message) {
        RuleEvaluationResult result = new RuleEvaluationResult();
        result.setMatched(matched);
        result.setRuleId(ruleId);
        result.setMessage(message);
        result.setFinalDecision(matched ? "ALLOW" : "NONE");
        result.setElapsedMs(System.currentTimeMillis() - start);
        return result;
    }
}


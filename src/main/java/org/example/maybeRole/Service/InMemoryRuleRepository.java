package org.example.maybeRole.Service;

import org.example.maybeRole.entity.Rule;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * 简单的内存实现，便于规则管理功能迭代开发与测试
 */
public class InMemoryRuleRepository implements RuleRepository {

    private final ConcurrentHashMap<Long, Rule> storage = new ConcurrentHashMap<>();
    private final AtomicLong idGenerator = new AtomicLong(1);

    @Override
    public Rule save(Rule rule) {
        if (rule.getId() == null) {
            rule.setId(idGenerator.getAndIncrement());
        }
        storage.put(rule.getId(), rule);
        return rule;
    }

    @Override
    public Optional<Rule> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Rule> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public void deleteById(Long id) {
        storage.remove(id);
    }

    @Override
    public List<Rule> findByTarget(String serviceName, String apiPath) {
        return storage.values().stream()
                .filter(rule -> rule.getTargets() != null && rule.getTargets().stream()
                        .anyMatch(target -> (serviceName == null || serviceName.equals(target.getServiceName()))
                                && (apiPath == null || apiPath.equals(target.getApiPath()))))
                .collect(Collectors.toList());
    }
}


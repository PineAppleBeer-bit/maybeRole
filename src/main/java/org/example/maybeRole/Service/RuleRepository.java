package org.example.maybeRole.Service;

import org.example.maybeRole.entity.Rule;

import java.util.List;
import java.util.Optional;

/**
 * 规则存储接口
 * 后续可由 MyBatis/JPA/内存实现
 */
public interface RuleRepository {

    Rule save(Rule rule);

    Optional<Rule> findById(Long id);

    List<Rule> findAll();

    void deleteById(Long id);

    /**
     * 根据服务名称和可选接口路径查询规则
     */
    List<Rule> findByTarget(String serviceName, String apiPath);
}


package org.example.maybeRole.Service;

import org.example.maybeRole.entity.Rule;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * 规则管理服务，封装基础 CRUD 操作
 */
@Service
public class RuleService {

    private final RuleRepository ruleRepository;

    public RuleService(RuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    public Rule createRule(Rule rule) {
        return ruleRepository.save(rule);
    }

    public Rule updateRule(Rule rule) {
        return ruleRepository.save(rule);
    }

    public Optional<Rule> getRule(Long id) {
        return ruleRepository.findById(id);
    }

    public List<Rule> getAllRules() {
        return ruleRepository.findAll();
    }

    public void deleteRule(Long id) {
        ruleRepository.deleteById(id);
    }
}


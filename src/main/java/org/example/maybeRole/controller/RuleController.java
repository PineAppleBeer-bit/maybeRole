package org.example.maybeRole.controller;

import org.example.maybeRole.Service.RuleService;
import org.example.maybeRole.controller.dto.RuleRequest;
import org.example.maybeRole.controller.dto.RuleResponse;
import org.example.maybeRole.entity.Rule;
import org.springframework.beans.BeanUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 规则管理 REST 接口
 */
@RestController
@RequestMapping("/api/rules")
public class RuleController {

    private final RuleService ruleService;

    public RuleController(RuleService ruleService) {
        this.ruleService = ruleService;
    }

    @PostMapping
    public ResponseEntity<RuleResponse> createRule(@RequestBody RuleRequest request) {
        Rule rule = convertToEntity(request);
        Rule saved = ruleService.createRule(rule);
        return ResponseEntity.ok(convertToResponse(saved));
    }

    @PutMapping("/{id}")
    public ResponseEntity<RuleResponse> updateRule(@PathVariable Long id, @RequestBody RuleRequest request) {
        request.setId(id);
        Rule rule = convertToEntity(request);
        Rule updated = ruleService.updateRule(rule);
        return ResponseEntity.ok(convertToResponse(updated));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RuleResponse> getRule(@PathVariable Long id) {
        return ruleService.getRule(id)
                .map(rule -> ResponseEntity.ok(convertToResponse(rule)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<RuleResponse>> listRules() {
        List<RuleResponse> responses = ruleService.getAllRules().stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
        return ResponseEntity.ok(responses);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRule(@PathVariable Long id) {
        ruleService.deleteRule(id);
        return ResponseEntity.noContent().build();
    }

    private Rule convertToEntity(RuleRequest request) {
        Rule rule = new Rule();
        BeanUtils.copyProperties(java.util.Objects.requireNonNull(request), rule);
        rule.setConditions(request.getConditions());
        rule.setActions(request.getActions());
        rule.setTargets(request.getTargets());
        return rule;
    }

    private RuleResponse convertToResponse(Rule rule) {
        RuleResponse response = new RuleResponse();
        BeanUtils.copyProperties(java.util.Objects.requireNonNull(rule), response);
        response.setConditions(rule.getConditions());
        response.setActions(rule.getActions());
        response.setTargets(rule.getTargets());
        return response;
    }
}


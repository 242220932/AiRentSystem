package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.AlertRuleDto;
import com.zzyl.dto.AlertRuleQueryDto;
import com.zzyl.entity.AlertRule;
import com.zzyl.mapper.AlertRuleMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.AlertRuleVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AlertRuleService extends ServiceImpl<AlertRuleMapper, AlertRule> {

    public PageBean<AlertRuleVo> pageQuery(AlertRuleQueryDto dto) {
        Page<AlertRule> page = new Page<>(safePageNum(dto), safePageSize(dto));
        lambdaQuery()
                .like(notBlank(dto.getAlertRuleName()), AlertRule::getAlertRuleName, dto.getAlertRuleName())
                .eq(notBlank(dto.getProductKey()), AlertRule::getProductKey, dto.getProductKey())
                .like(notBlank(dto.getFunctionName()), AlertRule::getFunctionName, dto.getFunctionName())
                .orderByDesc(AlertRule::getCreateTime)
                .page(page);

        Page<AlertRuleVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(this::toVo).toList());
        return PageBean.of(voPage);
    }

    @Transactional
    public void add(AlertRuleDto dto) {
        AlertRule rule = BeanUtil.toBean(dto, AlertRule.class);
        LocalDateTime now = LocalDateTime.now();
        rule.setCreateTime(now);
        rule.setUpdateTime(now);
        rule.setCreateBy(currentUserId());
        rule.setUpdateBy(currentUserId());
        if (rule.getStatus() == null) {
            rule.setStatus(1);
        }
        if (rule.getAlertDataType() == null) {
            rule.setAlertDataType(1);
        }
        normalize(rule);
        save(rule);
    }

    @Transactional
    public void update(AlertRuleDto dto) {
        AlertRule rule = BeanUtil.toBean(dto, AlertRule.class);
        rule.setUpdateTime(LocalDateTime.now());
        rule.setUpdateBy(currentUserId());
        normalize(rule);
        updateById(rule);
    }

    @Transactional
    public void delete(Long id) {
        removeById(id);
    }

    public AlertRuleVo detail(Long id) {
        AlertRule rule = getById(id);
        return rule == null ? null : toVo(rule);
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        AlertRule rule = new AlertRule();
        rule.setId(id);
        rule.setStatus(status);
        rule.setUpdateTime(LocalDateTime.now());
        rule.setUpdateBy(currentUserId());
        updateById(rule);
    }

    private void normalize(AlertRule rule) {
        if ("-1".equals(rule.getIotId())) {
            rule.setDeviceName("\u5168\u90e8\u8bbe\u5907");
        }
        if (rule.getModuleId() == null || rule.getModuleId().trim().isEmpty()) {
            rule.setModuleId("-1");
        }
        if (rule.getModuleName() == null || rule.getModuleName().trim().isEmpty()) {
            rule.setModuleName("\u9ed8\u8ba4\u6a21\u5757");
        }
        if (isAlarmStatusRule(rule)) {
            rule.setOperator("=");
            rule.setValue(1F);
            if (rule.getDuration() == null || rule.getDuration() < 1) {
                rule.setDuration(1);
            }
            if (rule.getAlertRuleName() == null || rule.getAlertRuleName().trim().isEmpty()) {
                rule.setAlertRuleName("\u62a5\u8b66\u5668\u72b6\u6001\u62a5\u8b66");
            }
        }
    }

    private boolean isAlarmStatusRule(AlertRule rule) {
        String functionId = rule.getFunctionId() == null ? "" : rule.getFunctionId().toLowerCase();
        String functionName = rule.getFunctionName() == null ? "" : rule.getFunctionName();
        return functionId.contains("alarm") || functionId.contains("alert") || functionId.contains("state")
                || functionName.contains("\u62a5\u8b66") || functionName.contains("\u72b6\u6001");
    }

    private AlertRuleVo toVo(AlertRule rule) {
        AlertRuleVo vo = BeanUtil.toBean(rule, AlertRuleVo.class);
        if (isAlarmStatusRule(rule)) {
            vo.setRules(rule.getFunctionName() + "=true");
        } else {
            vo.setRules(rule.getFunctionName() + rule.getOperator() + rule.getValue());
        }
        return vo;
    }

    private long safePageNum(AlertRuleQueryDto dto) {
        return dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
    }

    private long safePageSize(AlertRuleQueryDto dto) {
        return dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : dto.getPageSize();
    }

    private boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private Long currentUserId() {
        try {
            return RequestHolder.getCurrentUserId();
        } catch (Exception ex) {
            return null;
        }
    }
}

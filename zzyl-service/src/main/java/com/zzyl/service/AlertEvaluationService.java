package com.zzyl.service;

import cn.hutool.core.collection.CollUtil;
import com.zzyl.entity.AlertData;
import com.zzyl.entity.AlertRule;
import com.zzyl.entity.Device;
import com.zzyl.entity.DeviceData;
import com.zzyl.entity.Message;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AlertEvaluationService {

    private static final long BACKEND_ALL_USER_ID = -1L;
    private static final int MESSAGE_TYPE_ALERT = 0;
    private static final int ALERT_STATUS_PENDING = 0;
    private static final int DEVICE_ALERT_TYPE = 1;

    private final DeviceDataService deviceDataService;
    private final AlertRuleService alertRuleService;
    private final AlertDataService alertDataService;
    private final MessageService messageService;
    private final Map<String, Integer> hitCounts = new ConcurrentHashMap<>();

    @Transactional
    public void recordAndEvaluate(Device device, String functionId, String functionName, Object value, LocalDateTime reportTime) {
        if (device == null || isBlank(device.getIotId()) || isBlank(functionId)) {
            return;
        }

        DeviceData deviceData = buildDeviceData(device, functionId, value, reportTime);
        deviceDataService.save(deviceData);

        List<AlertRule> rules = alertRuleService.lambdaQuery()
                .eq(AlertRule::getStatus, 1)
                .eq(AlertRule::getAlertDataType, DEVICE_ALERT_TYPE)
                .eq(AlertRule::getProductKey, device.getProductKey())
                .and(wrapper -> wrapper.eq(AlertRule::getIotId, device.getIotId()).or().eq(AlertRule::getIotId, "-1"))
                .eq(AlertRule::getFunctionId, functionId)
                .list();
        if (CollUtil.isEmpty(rules)) {
            return;
        }

        for (AlertRule rule : rules) {
            evaluateRule(device, rule, functionName, value, reportTime);
        }
    }

    private DeviceData buildDeviceData(Device device, String functionId, Object value, LocalDateTime reportTime) {
        DeviceData data = new DeviceData();
        data.setIotId(device.getIotId());
        data.setDeviceName(device.getDeviceName());
        data.setNickname(device.getNickname());
        data.setProductKey(device.getProductKey());
        data.setProductName(device.getProductName());
        data.setFunctionId(functionId);
        data.setDataValue(String.valueOf(value));
        data.setAlarmTime(reportTime);
        data.setAccessLocation(device.getBindingLocation());
        data.setLocationType(device.getLocationType());
        data.setPhysicalLocationType(device.getPhysicalLocationType());
        data.setDeviceDescription(device.getDeviceDescription());
        data.setCreateTime(LocalDateTime.now());
        data.setUpdateTime(LocalDateTime.now());
        return data;
    }

    private void evaluateRule(Device device, AlertRule rule, String functionName, Object value, LocalDateTime reportTime) {
        String key = rule.getId() + ":" + device.getIotId() + ":" + rule.getFunctionId();
        boolean hit = isHit(rule, value);
        if (!hit) {
            hitCounts.remove(key);
            return;
        }

        int hitCount = hitCounts.merge(key, 1, Integer::sum);
        int duration = normalizedDuration(rule);
        if (hitCount < duration || inSilentPeriod(rule, device.getIotId())) {
            return;
        }
        hitCounts.put(key, 0);

        AlertData alertData = buildAlertData(device, rule, functionName, value, reportTime);
        alertDataService.save(alertData);
        messageService.save(buildMessage(alertData));
    }

    private boolean isHit(AlertRule rule, Object value) {
        if (isAlarmStatusRule(rule)) {
            return isTrueValue(value);
        }
        if (value instanceof Boolean || "true".equalsIgnoreCase(String.valueOf(value)) || "false".equalsIgnoreCase(String.valueOf(value))) {
            return isTrueValue(value);
        }

        BigDecimal actual = parseDecimal(value);
        BigDecimal threshold = rule.getValue() == null ? null : BigDecimal.valueOf(rule.getValue());
        if (actual == null || threshold == null) {
            return false;
        }

        String operator = normalizeOperator(rule.getOperator());
        int compare = actual.compareTo(threshold);
        switch (operator) {
            case ">":
                return compare > 0;
            case ">=":
                return compare >= 0;
            case "<":
                return compare < 0;
            case "<=":
                return compare <= 0;
            case "=":
            case "==":
                return compare == 0;
            case "!=":
            case "<>":
                return compare != 0;
            default:
                return compare >= 0;
        }
    }

    private boolean isAlarmStatusRule(AlertRule rule) {
        String functionId = rule.getFunctionId() == null ? "" : rule.getFunctionId().toLowerCase();
        String functionName = rule.getFunctionName() == null ? "" : rule.getFunctionName();
        return functionId.contains("alarm") || functionId.contains("alert") || functionId.contains("state")
                || functionName.contains("\u62a5\u8b66") || functionName.contains("\u72b6\u6001");
    }

    private boolean isTrueValue(Object value) {
        if (value instanceof Boolean) {
            return Boolean.TRUE.equals(value);
        }
        String text = String.valueOf(value).trim();
        return "true".equalsIgnoreCase(text) || "1".equals(text) || "yes".equalsIgnoreCase(text);
    }

    private String normalizeOperator(String operator) {
        if (operator == null || operator.trim().isEmpty()) {
            return ">=";
        }
        return operator.trim().replace("\u2265", ">=").replace("\u2264", "<=");
    }

    private boolean inSilentPeriod(AlertRule rule, String iotId) {
        int silentMinutes = rule.getAlertSilentPeriod() == null ? 0 : rule.getAlertSilentPeriod();
        if (silentMinutes <= 0) {
            return false;
        }
        LocalDateTime silentStart = LocalDateTime.now().minusMinutes(silentMinutes);
        long count = alertDataService.lambdaQuery()
                .eq(AlertData::getIotId, iotId)
                .eq(AlertData::getAlertRuleId, rule.getId())
                .ge(AlertData::getAlarmTime, silentStart)
                .count();
        return count > 0;
    }

    private AlertData buildAlertData(Device device, AlertRule rule, String functionName, Object value, LocalDateTime reportTime) {
        AlertData alertData = new AlertData();
        alertData.setIotId(device.getIotId());
        alertData.setDeviceName(device.getDeviceName());
        alertData.setNickname(device.getNickname());
        alertData.setProductKey(device.getProductKey());
        alertData.setProductName(device.getProductName());
        alertData.setFunctionId(rule.getFunctionId());
        alertData.setAccessLocation(device.getBindingLocation());
        alertData.setLocationType(device.getLocationType());
        alertData.setPhysicalLocationType(device.getPhysicalLocationType());
        alertData.setDeviceDescription(device.getDeviceDescription());
        alertData.setDataValue(String.valueOf(value));
        alertData.setAlarmTime(reportTime);
        alertData.setAlertRuleId(rule.getId());
        alertData.setAlertReason(buildReason(rule, functionName));
        alertData.setType(DEVICE_ALERT_TYPE);
        alertData.setStatus(ALERT_STATUS_PENDING);
        alertData.setUserId(BACKEND_ALL_USER_ID);
        alertData.setCreateTime(LocalDateTime.now());
        alertData.setUpdateTime(LocalDateTime.now());
        return alertData;
    }

    private Message buildMessage(AlertData alertData) {
        Message message = new Message();
        message.setTitle("\u8bbe\u5907\u62a5\u8b66\u901a\u77e5");
        message.setContent(alertData.getDeviceName() + " " + alertData.getAlertReason() + "\uff0c\u5f53\u524d\u503c\uff1a" + alertData.getDataValue());
        message.setType(MESSAGE_TYPE_ALERT);
        message.setUserId(BACKEND_ALL_USER_ID);
        message.setIsRead(0);
        message.setRelevantId(alertData.getId());
        message.setCreateTime(LocalDateTime.now());
        message.setUpdateTime(LocalDateTime.now());
        return message;
    }

    private String buildReason(AlertRule rule, String functionName) {
        String name = isBlank(rule.getFunctionName()) ? functionName : rule.getFunctionName();
        if (isAlarmStatusRule(rule)) {
            return name + "=true,\u6301\u7eed" + normalizedDuration(rule) + "\u4e2a\u5468\u671f\u62a5\u8b66";
        }
        String operator = isBlank(rule.getOperator()) ? "=" : rule.getOperator();
        String threshold = rule.getValue() == null ? "true" : String.valueOf(rule.getValue());
        return name + operator + threshold + ",\u6301\u7eed" + normalizedDuration(rule) + "\u4e2a\u5468\u671f\u62a5\u8b66";
    }

    private int normalizedDuration(AlertRule rule) {
        return rule.getDuration() == null || rule.getDuration() < 1 ? 1 : rule.getDuration();
    }

    private BigDecimal parseDecimal(Object value) {
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}

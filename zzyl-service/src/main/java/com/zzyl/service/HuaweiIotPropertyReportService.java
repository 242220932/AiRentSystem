package com.zzyl.service;

import cn.hutool.core.collection.CollUtil;
import com.huaweicloud.sdk.iot.device.IoTDevice;
import com.huaweicloud.sdk.iot.device.client.requests.ServiceProperty;
import com.huaweicloud.sdk.iot.device.transport.ActionListener;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.ShowProductRequest;
import com.huaweicloud.sdk.iotda.v5.model.ShowProductResponse;
import com.zzyl.dto.DeviceDto;
import com.zzyl.entity.Device;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.InputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

@Slf4j
@Service
@RequiredArgsConstructor
public class HuaweiIotPropertyReportService implements DisposableBean {

    private static final String DEVICE_SERVER_URI = "ssl://f8fb3f9762.st1.iotda-device.cn-north-4.myhuaweicloud.com:8883";
    private static final String IOT_ROOT_CA_RES_PATH = "ca.jks";
    private static final long REPORT_INTERVAL_SECONDS = 10L;
    private static final char[] SECRET_CHARS = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ_-".toCharArray();

    private final IoTDAClient ioTDAClient;
    private final AlertEvaluationService alertEvaluationService;
    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(4);
    private final Map<String, ReportTask> reportTasks = new ConcurrentHashMap<>();
    private final Random random = new SecureRandom();

    public String newDeviceSecret() {
        StringBuilder secret = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            secret.append(SECRET_CHARS[random.nextInt(SECRET_CHARS.length)]);
        }
        return secret.toString();
    }

    public void startReport(DeviceDto dto, String deviceId, String deviceSecret) {
        if (dto == null) {
            return;
        }
        Device device = new Device();
        device.setIotId(deviceId);
        device.setProductKey(dto.getProductKey());
        device.setProductName(dto.getProductName());
        device.setDeviceName(dto.getDeviceName());
        device.setNickname(dto.getNickname());
        device.setBindingLocation(dto.getBindingLocation());
        device.setLocationType(dto.getLocationType());
        device.setPhysicalLocationType(dto.getPhysicalLocationType());
        device.setDeviceDescription(dto.getDeviceDescription());
        startReport(device, deviceSecret);
    }

    public void startReport(Device device, String deviceSecret) {
        if (device == null || isBlank(device.getProductKey()) || isBlank(device.getIotId()) || isBlank(deviceSecret)) {
            log.warn("skip Huawei IoT property report, productKey/deviceId/secret is blank");
            return;
        }

        stopReport(device.getIotId());
        ReportTask reportTask = new ReportTask(device, deviceSecret);
        ScheduledFuture<?> future = executor.scheduleWithFixedDelay(reportTask, 0, REPORT_INTERVAL_SECONDS, TimeUnit.SECONDS);
        reportTask.setFuture(future);
        reportTasks.put(device.getIotId(), reportTask);
        log.info("start Huawei IoT property report, deviceId={}, interval={}s", device.getIotId(), REPORT_INTERVAL_SECONDS);
    }

    public void stopReport(String deviceId) {
        ReportTask oldTask = reportTasks.remove(deviceId);
        if (oldTask != null) {
            oldTask.close();
        }
    }

    @Override
    public void destroy() {
        reportTasks.values().forEach(ReportTask::close);
        executor.shutdownNow();
    }

    private List<ServiceProperty> buildReportProperties(Device device) {
        ShowProductRequest request = new ShowProductRequest();
        request.withProductId(device.getProductKey());
        ShowProductResponse response = ioTDAClient.showProduct(request);
        if (CollUtil.isEmpty(response.getServiceCapabilities())) {
            return List.of();
        }

        LocalDateTime reportTime = LocalDateTime.now();
        List<ServiceProperty> serviceProperties = new ArrayList<>();
        for (com.huaweicloud.sdk.iotda.v5.model.ServiceCapability capability : response.getServiceCapabilities()) {
            if (isBlank(capability.getServiceId()) || CollUtil.isEmpty(capability.getProperties())) {
                continue;
            }
            Map<String, Object> values = new HashMap<>();
            for (com.huaweicloud.sdk.iotda.v5.model.ServiceProperty property : capability.getProperties()) {
                if (isBlank(property.getPropertyName())) {
                    continue;
                }
                Object value = randomValue(property);
                values.put(property.getPropertyName(), value);
                alertEvaluationService.recordAndEvaluate(device, property.getPropertyName(), property.getDescription(), value, reportTime);
            }
            if (values.isEmpty()) {
                continue;
            }
            ServiceProperty serviceProperty = new ServiceProperty();
            serviceProperty.setServiceId(capability.getServiceId());
            serviceProperty.setEventTime(DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(java.time.ZoneOffset.UTC).format(Instant.now()));
            serviceProperty.setProperties(values);
            serviceProperties.add(serviceProperty);
        }
        return serviceProperties;
    }

    private Object randomValue(com.huaweicloud.sdk.iotda.v5.model.ServiceProperty property) {
        String dataType = Optional.ofNullable(property.getDataType()).orElse("").toLowerCase();
        switch (dataType) {
            case "int":
            case "integer":
                return randomInt(property, 0, 100);
            case "long":
                return (long) randomInt(property, 0, 100);
            case "decimal":
            case "float":
            case "double":
                return BigDecimal.valueOf(random.nextDouble() * 100).setScale(2, RoundingMode.HALF_UP).doubleValue();
            case "boolean":
                return random.nextBoolean();
            case "enum":
                if (property.getEnumList() != null && !property.getEnumList().isEmpty()) {
                    return property.getEnumList().get(random.nextInt(property.getEnumList().size()));
                }
                return 0;
            case "datetime":
            case "date_time":
                return DateTimeFormatter.ISO_INSTANT.format(Instant.now());
            case "jsonobject":
            case "json_object":
                Map<String, Object> json = new HashMap<>();
                json.put("value", random.nextInt(100));
                return json;
            case "string list":
            case "string_list":
                return Arrays.asList("AUTO", String.valueOf(random.nextInt(100)));
            case "string":
            default:
                return String.valueOf(randomInt(property, 0, 100));
        }
    }

    private int randomInt(com.huaweicloud.sdk.iotda.v5.model.ServiceProperty property, int defaultMin, int defaultMax) {
        int min = parseInt(property.getMin(), defaultMin);
        int max = parseInt(property.getMax(), defaultMax);
        if (max < min) {
            max = min;
        }
        return min + random.nextInt(max - min + 1);
    }

    private int parseInt(Object value, int defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        try {
            return new BigDecimal(String.valueOf(value)).intValue();
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private File copyCaFile() throws Exception {
        File tmpCAFile = new File(System.getProperty("java.io.tmpdir"), "huaweicloud-iotda-" + IOT_ROOT_CA_RES_PATH);
        try (InputStream inputStream = new ClassPathResource(IOT_ROOT_CA_RES_PATH).getInputStream()) {
            Files.copy(inputStream, tmpCAFile.toPath(), REPLACE_EXISTING);
        }
        return tmpCAFile;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private class ReportTask implements Runnable {
        private final Device deviceInfo;
        private final String deviceId;
        private final String deviceSecret;
        private IoTDevice device;
        private ScheduledFuture<?> future;

        private ReportTask(Device deviceInfo, String deviceSecret) {
            this.deviceInfo = deviceInfo;
            this.deviceId = deviceInfo.getIotId();
            this.deviceSecret = deviceSecret;
        }

        private void setFuture(ScheduledFuture<?> future) {
            this.future = future;
        }

        @Override
        public void run() {
            try {
                IoTDevice currentDevice = getDevice();
                if (currentDevice == null) {
                    return;
                }
                List<ServiceProperty> properties = buildReportProperties(deviceInfo);
                if (properties.isEmpty()) {
                    log.warn("Huawei IoT product has no reportable properties, productKey={}", deviceInfo.getProductKey());
                    return;
                }
                currentDevice.getClient().reportProperties(properties, new ActionListener() {
                    @Override
                    public void onSuccess(Object context) {
                        log.debug("report Huawei IoT properties success, deviceId={}", deviceId);
                    }

                    @Override
                    public void onFailure(Object context, Throwable throwable) {
                        log.error("report Huawei IoT properties failed, deviceId={}", deviceId, throwable);
                    }
                });
            } catch (Exception ex) {
                log.error("report Huawei IoT properties exception, deviceId={}", deviceId, ex);
            }
        }

        private IoTDevice getDevice() throws Exception {
            if (device != null) {
                return device;
            }
            IoTDevice newDevice = new IoTDevice(DEVICE_SERVER_URI, deviceId, deviceSecret, copyCaFile());
            if (newDevice.init() != 0) {
                log.error("init Huawei IoT device failed, deviceId={}", deviceId);
                return null;
            }
            device = newDevice;
            return device;
        }

        private void close() {
            if (future != null) {
                future.cancel(true);
            }
            if (device != null) {
                try {
                    device.getClient().close();
                } catch (Exception ex) {
                    log.warn("close Huawei IoT device failed, deviceId={}", deviceId, ex);
                }
            }
        }
    }
}

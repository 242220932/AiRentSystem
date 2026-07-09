package com.zzyl.runner;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.huaweicloud.sdk.iotda.v5.IoTDAClient;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceRequest;
import com.huaweicloud.sdk.iotda.v5.model.ShowDeviceResponse;
import com.zzyl.entity.Device;
import com.zzyl.service.DeviceService;
import com.zzyl.service.HuaweiIotPropertyReportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class HuaweiIotDeviceStartupRunner implements ApplicationRunner {

    private final DeviceService deviceService;
    private final IoTDAClient ioTDAClient;
    private final HuaweiIotPropertyReportService reportService;

    @Override
    public void run(ApplicationArguments args) {
        List<Device> devices = deviceService.list();
        if (CollUtil.isEmpty(devices)) {
            return;
        }
        for (Device device : devices) {
            startDeviceReport(device);
        }
    }

    private void startDeviceReport(Device device) {
        try {
            if (device == null || StrUtil.isBlank(device.getIotId())) {
                return;
            }
            ShowDeviceRequest request = new ShowDeviceRequest();
            request.withDeviceId(device.getIotId());
            ShowDeviceResponse response = ioTDAClient.showDevice(request);
            if (response.getAuthInfo() == null || StrUtil.isBlank(response.getAuthInfo().getSecret())) {
                log.warn("skip startup report, device secret is blank, deviceId={}", device.getIotId());
                return;
            }
            reportService.startReport(device, response.getAuthInfo().getSecret());
        } catch (Exception ex) {
            log.warn("start Huawei IoT report failed on startup, deviceId={}", device == null ? null : device.getIotId(), ex);
        }
    }
}

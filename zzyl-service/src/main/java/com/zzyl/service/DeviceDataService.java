package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.DeviceDataPageReqDto;
import com.zzyl.entity.DeviceData;
import com.zzyl.mapper.DeviceDataMapper;
import com.zzyl.vo.DeviceDataVo;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class DeviceDataService extends ServiceImpl<DeviceDataMapper, DeviceData> {

    public PageBean<DeviceDataVo> pageQuery(DeviceDataPageReqDto dto) {
        Page<DeviceData> page = new Page<>(safePageNum(dto), safePageSize(dto));
        var query = lambdaQuery()
                .like(notBlank(dto.getDeviceName()), DeviceData::getDeviceName, dto.getDeviceName())
                .eq(notBlank(dto.getProductKey()), DeviceData::getProductKey, dto.getProductKey())
                .eq(notBlank(dto.getFunctionId()), DeviceData::getFunctionId, dto.getFunctionId())
                .eq(notBlank(dto.getIotId()), DeviceData::getIotId, dto.getIotId())
                .eq(notBlank(dto.getLocationType()), DeviceData::getLocationType, dto.getLocationType());
        if (dto.getStartTime() != null) {
            query.ge(DeviceData::getAlarmTime, toDateTime(dto.getStartTime()));
        }
        if (dto.getEndTime() != null) {
            query.le(DeviceData::getAlarmTime, toDateTime(dto.getEndTime()));
        }
        query.orderByDesc(DeviceData::getAlarmTime).page(page);
        Page<DeviceDataVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(item -> BeanUtil.toBean(item, DeviceDataVo.class)).toList());
        return PageBean.of(voPage);
    }

    private LocalDateTime toDateTime(Long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }

    private long safePageNum(DeviceDataPageReqDto dto) {
        return dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
    }

    private long safePageSize(DeviceDataPageReqDto dto) {
        return dto.getPageSize() == null || dto.getPageSize() < 1 ? 10 : dto.getPageSize();
    }

    private boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}

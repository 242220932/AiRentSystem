package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.AlertDataHandleDto;
import com.zzyl.dto.AlertDataPageQueryDto;
import com.zzyl.entity.AlertData;
import com.zzyl.mapper.AlertDataMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.AlertDataVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class AlertDataService extends ServiceImpl<AlertDataMapper, AlertData> {

    public PageBean<AlertDataVo> pageQuery(AlertDataPageQueryDto dto) {
        Page<AlertData> page = new Page<>(safePageNum(dto), safePageSize(dto));
        var query = lambdaQuery()
                .eq(dto.getId() != null, AlertData::getId, dto.getId())
                .eq(dto.getStatus() != null, AlertData::getStatus, dto.getStatus())
                .like(notBlank(dto.getDeviceName()), AlertData::getDeviceName, dto.getDeviceName());
        if (dto.getStartTime() != null) {
            query.ge(AlertData::getAlarmTime, toDateTime(dto.getStartTime()));
        }
        if (dto.getEndTime() != null) {
            query.le(AlertData::getAlarmTime, toDateTime(dto.getEndTime()));
        }
        query.orderByDesc(AlertData::getAlarmTime).page(page);
        Page<AlertDataVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(page.getRecords().stream().map(item -> BeanUtil.toBean(item, AlertDataVo.class)).toList());
        return PageBean.of(voPage);
    }

    @Transactional
    public void handle(AlertDataHandleDto dto) {
        AlertData data = new AlertData();
        data.setId(dto.getId());
        data.setStatus(1);
        data.setProcessingResult(dto.getProcessingResult());
        data.setProcessorId(currentUserId());
        data.setProcessingTime(LocalDateTime.now());
        data.setUpdateTime(LocalDateTime.now());
        updateById(data);
    }

    private LocalDateTime toDateTime(Long millis) {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault());
    }

    private long safePageNum(AlertDataPageQueryDto dto) {
        return dto.getPageNum() == null || dto.getPageNum() < 1 ? 1 : dto.getPageNum();
    }

    private long safePageSize(AlertDataPageQueryDto dto) {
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

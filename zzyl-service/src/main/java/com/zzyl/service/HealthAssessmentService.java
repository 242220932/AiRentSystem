package com.zzyl.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.HealthAssessmentDto;
import com.zzyl.entity.HealthAssessment;
import com.zzyl.mapper.HealthAssessmentMapper;
import org.springframework.stereotype.Service;

@Service
public class HealthAssessmentService extends ServiceImpl<HealthAssessmentMapper, HealthAssessment> {

    public PageBean<HealthAssessment> pageQuery(HealthAssessmentDto dto) {
        Page<HealthAssessment> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        pager = this.lambdaQuery().page(pager);
        return PageBean.of(pager);
    }

    public HealthAssessment getHealthAssessment(Long id) {
        return this.lambdaQuery().eq(HealthAssessment::getId,id).one();
    }
}

package com.zzyl.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.NursingTaskPageQueryDto;
import com.zzyl.entity.NursingTask;
import com.zzyl.mapper.NursingTaskMapper;
import com.zzyl.vo.NursingTaskVo;
import org.springframework.stereotype.Service;

@Service
public class NursingTaskService extends ServiceImpl<NursingTaskMapper, NursingTask> {


    public PageBean<NursingTaskVo> pageQuery(NursingTaskPageQueryDto dto) {
        Page<NursingTask> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager, NursingTaskVo.class);
    }
}
package com.zzyl.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.VisitPageQueryDto;
import com.zzyl.entity.Visit;
import com.zzyl.mapper.VisitMapper;
import com.zzyl.vo.VisitVo;
import org.springframework.stereotype.Service;

@Service
public class VisitService extends ServiceImpl<VisitMapper, Visit> {

    public PageBean<VisitVo> pageQuery(VisitPageQueryDto dto) {
        Page<VisitVo> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        this.baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager, VisitVo.class);
    }
}

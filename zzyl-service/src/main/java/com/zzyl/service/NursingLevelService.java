package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zzyl.base.PageBean;
import com.zzyl.dto.NursingLevelDto;
import com.zzyl.dto.NursingLevelPageQueryDto;
import com.zzyl.entity.NursingLevel;
import com.zzyl.mapper.NursingLevelMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.NursingLevelVo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NursingLevelService extends ServiceImpl<NursingLevelMapper, NursingLevel> {

    public PageBean<NursingLevelVo> pageQuery(NursingLevelPageQueryDto dto) {
        Page<NursingLevelVo> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        page = baseMapper.pageQuery(page, dto);
        return PageBean.of(page);

    }

    public List<NursingLevel> getAllNursingLevel() {
        return this.lambdaQuery()
                .eq(NursingLevel::getStatus,1)
                .list();
    }

    public void addNursingLevel(NursingLevelDto dto) {
        NursingLevel bean = BeanUtil.toBean(dto,NursingLevel.class);
        bean.setCreateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setCreateTime(LocalDateTime.now());
        bean.setUpdateTime(LocalDateTime.now());
        save(bean);
    }

    public void updateNursingLevel(NursingLevelDto dto) {
        NursingLevel bean = BeanUtil.toBean(dto,NursingLevel.class);
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateTime(LocalDateTime.now());
        updateById(bean);
    }

    public void delectNursingLevel(Long id) {
        NursingLevel bean = this.getById(id);
        if(bean==null){
            throw new RuntimeException("不存在的护理等级");
        }
        if(bean.getStatus()==1){
            throw new RuntimeException("启用中，不允许删除");
        }
        this.removeById(bean);
    }

    public void changeNursingLevelStatus(Long id, Integer status) {
        this.lambdaUpdate()
                .set(NursingLevel::getStatus,status)
                .set(NursingLevel::getUpdateBy, RequestHolder.getCurrentUserId())
                .set(NursingLevel::getUpdateTime, LocalDateTime.now())
                .eq(NursingLevel::getId,id)
                .update();
    }
}

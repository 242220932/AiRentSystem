package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.NursingProjectDto;
import com.zzyl.dto.NursingProjectPageQueryDto;
import com.zzyl.entity.NursingProject;
import com.zzyl.mapper.NursingProjectMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.NursingProjectVo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NursingProjectService extends ServiceImpl<NursingProjectMapper, NursingProject> {

    public PageBean<NursingProjectVo> pageQuery(NursingProjectPageQueryDto dto){
        Page<NursingProjectVo> page = new Page<>(dto.getPageNum(),dto.getPageSize());
        page=baseMapper.pageQuery(page,dto);
        return PageBean.of(page);

    }

    public void addNursingProject(NursingProjectDto dto) {
        NursingProject bean= BeanUtil.toBean(dto,NursingProject.class);
        bean.setCreateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setCreateTime(LocalDateTime.now());
        bean.setUpdateTime(LocalDateTime.now());
        save(bean);

    }

    public void updateNursingProject(NursingProjectDto dto) {
        NursingProject bean= BeanUtil.toBean(dto,NursingProject.class);
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateTime(LocalDateTime.now());
        this.updateById(bean);
    }

    public void changeStatus(Long id, Integer status) {
        this.lambdaUpdate()
                .set(NursingProject::getStatus, status) //状态
                .set(NursingProject::getUpdateTime, LocalDateTime.now()) //更新时间
                .set(NursingProject::getUpdateBy, RequestHolder.getCurrentUserId()) //更新人
                .eq(NursingProject::getId, id)
                .update();
    }

    public String deleteNursingProject(Long id) {
        NursingProject bean = this.getById(id);
        if(bean==null){
            throw new RuntimeException("不存在的项目");
        }
        if(bean.getStatus()==1){
            throw new RuntimeException("启用状态不能删除");
        }
        String name = bean.getName();
        this.removeById(bean);

        return name;

    }

    /**
     * 获取所有护理项目
     */
    public List<NursingProject> getAllNursingProject() {
        return this.lambdaQuery()
                .eq(NursingProject::getStatus, 1) //状态
                .orderByAsc(NursingProject::getOrderNo)
                .list();
    }
}

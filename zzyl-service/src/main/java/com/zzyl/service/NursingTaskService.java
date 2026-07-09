package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.NursingTaskDto;
import com.zzyl.dto.NursingTaskPageQueryDto;
import com.zzyl.entity.Elder;
import com.zzyl.entity.NursingTask;
import com.zzyl.mapper.NursingTaskMapper;
import com.zzyl.vo.NursingTaskVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import com.zzyl.entity.CheckInConfig;
import com.zzyl.entity.Member;
import com.zzyl.entity.NursingProject;

import com.zzyl.mapper.NursingElderMapper;


@Service
public class NursingTaskService extends ServiceImpl<NursingTaskMapper, NursingTask> {

    @Autowired
    ElderService elderService;

    @Autowired
    NursingProjectService nursingProjectService;

    @Autowired
    MemberService memberService;

    @Autowired
    NursingElderMapper nursingElderMapper;

    @Autowired
    CheckInConfigService checkInConfigService;

    public PageBean<NursingTaskVo> pageQuery(NursingTaskPageQueryDto dto) {
        Page<NursingTask> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager, NursingTaskVo.class);
    }

    public NursingTaskVo getDetailById(Long taskId) {
        NursingTask nursingTask = getById(taskId);
        NursingTaskVo bean = BeanUtil.toBean(nursingTask, NursingTaskVo.class);

        // 获取老人信息
        if (nursingTask.getElderId() != null) {
            Elder elder = elderService.getById(nursingTask.getElderId());
            if (elder != null) {
                bean.setElderName(elder.getName());
                bean.setSex(elder.getSex());
                bean.setIdCardNo(elder.getIdCardNo());
                bean.setImage(elder.getImage());
                bean.setBedNumber(elder.getBedNumber());
            }
            // 获取服务等级(从入住配置中获取)
            CheckInConfig checkInConfig = checkInConfigService.lambdaQuery().eq(CheckInConfig::getElderId, nursingTask.getElderId()).orderByDesc(CheckInConfig::getCreateTime).last("limit 1").one();
            if (checkInConfig != null) {
                bean.setLName(checkInConfig.getNursingLevelName());
            }
            // 获取护理员名称列表
            List<String> nursingNames = nursingElderMapper.selectNameByElderId(nursingTask.getElderId());
            bean.setNursingName(nursingNames);
        }

        // 获取护理项目信息
        if (nursingTask.getProjectId() != null) {
            NursingProject project = nursingProjectService.getById(nursingTask.getProjectId());
            if (project != null) {
                bean.setProjectName(project.getName());
            }
        }

        // 获取创建人(用户端/小程序端)
        if (nursingTask.getCreateBy() != null) {
            Member member = memberService.getById(nursingTask.getCreateBy());
            if (member != null) {
                bean.setCreator(member.getName());
            }
        }

        return bean;
    }

    public void taskDone(NursingTaskDto dto) {
        LocalDateTime time;
        if (dto.getRealServerTime() != null) {
            time = LocalDateTime.ofInstant(
                    Instant.ofEpochMilli(dto.getRealServerTime()),
                    ZoneId.systemDefault()
            );
        } else {
            time = LocalDateTime.now();
        }

        lambdaUpdate().eq(NursingTask::getId,dto.getTaskId())
                .set(NursingTask::getMark,dto.getMark())
                .set(NursingTask::getTaskImage,dto.getTaskImage())
                .set(NursingTask::getRealServerTime,time)
                .set(NursingTask::getStatus,2)
                .update();
    }

    public void cancel(NursingTaskDto dto) {
        lambdaUpdate().eq(NursingTask::getId, dto.getTaskId())
                .set(NursingTask::getCancelReason, dto.getReason())
                .set(NursingTask::getStatus, 3)
                .update();
    }
}
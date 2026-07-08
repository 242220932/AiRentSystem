package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.entity.NursingPlan;
import com.zzyl.entity.NursingProject;
import com.zzyl.entity.NursingProjectPlan;
import com.zzyl.mapper.NursingProjectPlanMapper;
import com.zzyl.vo.NursingProjectPlanVo;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NursingProjectPlanService extends ServiceImpl<NursingProjectPlanMapper, NursingProjectPlan> {

    public void addNursingProjectPlans(List<NursingProjectPlanVo> vo) {
        if(!vo.isEmpty()){
            vo.forEach(this::addNursingProjectPlan);
        }else{
            throw new RuntimeException("护理项目不能为空");
        }
    }

    public void addNursingProjectPlan(NursingProjectPlanVo nursingProjectPlanVo) {
        NursingProjectPlan bean=BeanUtil.toBean(nursingProjectPlanVo, NursingProjectPlan.class);
        bean.setCreateTime(LocalDateTime.now());
        bean.setUpdateTime(LocalDateTime.now());
        save(bean);
    }
    public List<NursingProjectPlan> getByPlanId(Long planId) {
        return this.lambdaQuery()
                .eq(NursingProjectPlan::getPlanId, planId)
                .list();
    }
//    public void delectNursingProjectPlanById(Long id) {
//        NursingProjectPlan bean = this.getById(id);
//        if(bean==null){
//            throw new RuntimeException("不存在的项目");
//        }
//        this.removeById(bean);
//    }


}

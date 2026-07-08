package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.NursingPlanPageQueryDto;

import com.zzyl.entity.NursingPlan;
import com.zzyl.entity.NursingProject;
import com.zzyl.entity.NursingProjectPlan;
import com.zzyl.mapper.NursingPlanMapper;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.NursingPlanVo;
import com.zzyl.vo.NursingProjectPlanVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class NursingPlanService extends ServiceImpl<NursingPlanMapper, NursingPlan> {
    @Autowired
    private NursingProjectPlanService nursingProjectPlanService;
    @Autowired
    private NursingProjectService nursingProjectService;

    public PageBean<NursingPlanVo> pageQuery(NursingPlanPageQueryDto dto) {
        Page<NursingPlanVo> page = new Page<>(dto.getPageNum(), dto.getPageSize());
        page = baseMapper.pageQuery(page, dto);
        return PageBean.of(page);
    }
    @Transactional
    public void addNursingPlan(NursingPlanVo vo) {

        NursingPlan bean = BeanUtil.toBean(vo, NursingPlan.class);
        bean.setCreateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setCreateTime(LocalDateTime.now());
        bean.setUpdateTime(LocalDateTime.now());
        save(bean);

        List<NursingProjectPlanVo> nursingProjectPlans = vo.getProjectPlans();
        Long generatedPlanId = bean.getId();
        if (nursingProjectPlans != null && !nursingProjectPlans.isEmpty()) {
            for (NursingProjectPlanVo projectPlan : nursingProjectPlans) {
                projectPlan.setPlanId(generatedPlanId);
            }
            nursingProjectPlanService.addNursingProjectPlans(nursingProjectPlans);
        }
    }
    public List<NursingPlan> getAllNursingProject() {
        return this.lambdaQuery()
                .eq(NursingPlan::getStatus, 1)
                .orderByAsc(NursingPlan::getSortNo)
                .list();
    }

    public void changeStatus(Long id, Integer status) {
        this.lambdaUpdate()
                .set(NursingPlan::getStatus, status) //状态
                .set(NursingPlan::getUpdateTime, LocalDateTime.now()) //更新时间
                .set(NursingPlan::getUpdateBy, RequestHolder.getCurrentUserId()) //更新人
                .eq(NursingPlan::getId, id)
                .update();
    }

    public String delectNursingPlanById(Long id) {
        NursingPlan bean = this.getById(id);
        if(bean==null){
            throw new RuntimeException("不存在的项目");
        }
        if(bean.getStatus()==1){
            throw new RuntimeException("启用状态不能删除");
        }
        String name = bean.getPlanName();
        this.removeById(bean);
        return name;

    }
    @Transactional
    public NursingPlanVo getNursingPlanById(Long id) {
        // 1. 查询主表 (护理计划)
        NursingPlan bean = this.getById(id);
        if (bean == null) {
            return null;
        }
        NursingPlanVo nursingPlanVo = BeanUtil.toBean(bean, NursingPlanVo.class);
        // 2. 查询子表关联记录 (护理项目计划关联表)
        List<NursingProjectPlan> list = nursingProjectPlanService.getByPlanId(id);

        // 如果没有子项，直接返回主表数据即可
        if (list == null || list.isEmpty()) {
            return nursingPlanVo;
        }

        // 3. 【核心优化】提取所有的 projectId，去批量查另一张表 (NursingProject)
        List<Long> projectIds = list.stream()
                .map(NursingProjectPlan::getProjectId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, String> projectNameMap = new HashMap<>();
        if (!projectIds.isEmpty()) {
            List<NursingProject> projects = nursingProjectService.listByIds(projectIds);
            // 直接遍历放入预先定义好的 map 中，不改变 projectNameMap 的引用
            projects.forEach(p -> projectNameMap.put(p.getId(), p.getName()));
        }

        // 4. 将子表 entity 转为 VO，并塞入刚才查出来的 name
        List<NursingProjectPlanVo> voList = list.stream().map(item -> {
            NursingProjectPlanVo vo = BeanUtil.toBean(item, NursingProjectPlanVo.class);
            // 从 Map 中精准拿取对应的 name (假设你的 VO 里面叫 projectName)
            vo.setProjectName(projectNameMap.get(item.getProjectId()));
            return vo;
        }).collect(Collectors.toList());

        // 5. 将组装好的完美子集，塞进主表的 VO 中
        nursingPlanVo.setProjectPlans(voList);

        return nursingPlanVo;
    }
    @Transactional
    public void updateNursingPlan(NursingPlanVo vo) {
        // 1. 更新主表
        NursingPlan bean = BeanUtil.toBean(vo, NursingPlan.class);
        bean.setUpdateBy(RequestHolder.getCurrentUserId());
        bean.setUpdateTime(LocalDateTime.now());
        this.updateById(bean);

        // 2. 删除旧的子表关联记录
        nursingProjectPlanService.remove(
                new LambdaQueryWrapper<NursingProjectPlan>()
                        .eq(NursingProjectPlan::getPlanId, bean.getId())
        );

        // 3. 添加新的子表关联记录
        List<NursingProjectPlanVo> nursingProjectPlans = vo.getProjectPlans();
        if (nursingProjectPlans != null && !nursingProjectPlans.isEmpty()) {
            for (NursingProjectPlanVo projectPlan : nursingProjectPlans) {
                projectPlan.setPlanId(bean.getId());
            }
            nursingProjectPlanService.addNursingProjectPlans(nursingProjectPlans);
        }

    }


//    public void addNursingPlan(ArrayList<NursingProjectPlanDto> nursingProjectPlanDtos) {
//        nursingProjectPlanDtos.forEach(dto -> {
//            NursingProjectPlan nursingProjectPlan = BeanUtil.toBean(dto, NursingProjectPlan.class);
//            nursingProjectPlan.setCreateTime(LocalDateTime.now());
//            nursingProjectPlan.setUpdateTime(LocalDateTime.now());
//            nursingProjectPlan.setCreateBy(RequestHolder.getCurrentUserId());
//            nursingProjectPlan.setUpdateBy(RequestHolder.getCurrentUserId());
//            save(BeanUtil.toBean(nursingProjectPlan,NursingPlan.class));
//        }
//        );
//    }

}


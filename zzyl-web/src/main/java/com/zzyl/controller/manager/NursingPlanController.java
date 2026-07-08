package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.NursingPlanDto;
import com.zzyl.dto.NursingPlanPageQueryDto;
import com.zzyl.dto.NursingProjectDto;
import com.zzyl.dto.NursingProjectPlanDto;
import com.zzyl.entity.NursingPlan;
import com.zzyl.entity.NursingProject;
import com.zzyl.entity.NursingProjectPlan;
import com.zzyl.service.NursingPlanService;
import com.zzyl.service.NursingProjectPlanService;
import com.zzyl.vo.NursingPlanVo;
import com.zzyl.vo.NursingProjectPlanVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/nursing/plan")
@Api(tags = "护理计划管理")
@Slf4j
public class NursingPlanController {
    @Autowired
    private NursingPlanService nursingPlanService;
    @ApiOperation("分页查询")
    @GetMapping("/search")
    public ResponseResult<PageBean<NursingPlanVo>> pageQuery(NursingPlanPageQueryDto dto){
        PageBean<NursingPlanVo> pageBean =nursingPlanService.pageQuery(dto);
        return ResponseResult.success(pageBean);
    }

    @ApiOperation("添加计划")
    @PostMapping
    public ResponseResult<Void> addNursingProjectPlan(@RequestBody NursingPlanVo vo) {
        nursingPlanService.addNursingPlan(vo);
        return ResponseResult.success();
    }
    @ApiOperation("查询所有护理计划")
    @GetMapping("/all")
    public ResponseResult<List<NursingPlan>> getAllNursingPlan() {
        List<NursingPlan> list = nursingPlanService.getAllNursingProject();
        return ResponseResult.success(list);
    }
    @ApiOperation("根据id查数据")
    @GetMapping("/{id}")
    public ResponseResult<NursingPlanVo> getNursingPlanById(@PathVariable Long id) {
        NursingPlanVo bean =nursingPlanService.getNursingPlanById(id);
        return ResponseResult.success(bean);
    }
    @ApiOperation("更改状态")
    @PutMapping("/{id}/status/{status}")
    public ResponseResult<Void> changeStatus(@PathVariable Long id,
                                             @PathVariable Integer status){
        nursingPlanService.changeStatus(id,status);
        return ResponseResult.success();
    }
    @ApiOperation("删除护理计划")
    @DeleteMapping("/{id}")
    public ResponseResult<String> deleteNursingPlan(@PathVariable Long id){
        String name=nursingPlanService.delectNursingPlanById(id);
        return ResponseResult.success(name);
    }
    @ApiOperation("更新护理项目")
    @PutMapping
    public ResponseResult<Void> update(@RequestBody NursingPlanVo vo) {
        nursingPlanService.updateNursingPlan(vo);
        return ResponseResult.success();
    }

}

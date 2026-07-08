package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.NursingLevelDto;
import com.zzyl.dto.NursingLevelPageQueryDto;
import com.zzyl.dto.NursingPlanPageQueryDto;
import com.zzyl.entity.NursingLevel;
import com.zzyl.entity.NursingPlan;
import com.zzyl.service.NursingLevelService;
import com.zzyl.vo.NursingLevelVo;
import com.zzyl.vo.NursingPlanVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/nursingLevel")
@Api(tags = "护理等级管理")
@Slf4j
public class NursingLevelController {
    @Autowired
    private NursingLevelService nursingLevelService;


    @ApiOperation("分页查询")
    @GetMapping("/listByPage")
    public ResponseResult<PageBean<NursingLevelVo>> pageQuery(NursingLevelPageQueryDto dto){
        PageBean<NursingLevelVo> pageBean =nursingLevelService.pageQuery(dto);
        return ResponseResult.success(pageBean);
    }
    @ApiOperation("查询所有")
    @GetMapping("/listAll")
    public ResponseResult<List<NursingLevel>> getAllNursingLevel() {
        List<NursingLevel> list = nursingLevelService.getAllNursingLevel();
        return ResponseResult.success(list);
    }
    @ApiOperation("添加护理等级")
    @PostMapping("/insert")
    public ResponseResult<Void> addNursingLevel(@RequestBody NursingLevelDto dto) {
        nursingLevelService.addNursingLevel(dto);
        return ResponseResult.success();
    }
    @GetMapping("/{id}")
    public ResponseResult<NursingLevel> getNursingLevelById(@PathVariable Long id) {
        return ResponseResult.success(nursingLevelService.getById(id));
    }
    @PutMapping("/update")
    public ResponseResult<Void> updateNursingLevel(@RequestBody NursingLevelDto dto) {
        nursingLevelService.updateNursingLevel(dto);
        return ResponseResult.success();
    }
    @DeleteMapping("/delete/{id}")
    public ResponseResult<Void> deleteNursingLevelById(@PathVariable Long id) {
        nursingLevelService.delectNursingLevel(id);
        return ResponseResult.success();
    }
    @PutMapping("/{id}/status/{status}")
    public ResponseResult<Void> changeStatus(@PathVariable Long id,
                                             @PathVariable Integer status){
        nursingLevelService.changeNursingLevelStatus(id,status);
        return ResponseResult.success();

    }



}
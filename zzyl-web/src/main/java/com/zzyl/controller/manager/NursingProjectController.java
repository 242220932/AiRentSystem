package com.zzyl.controller.manager;


import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.NursingProjectDto;
import com.zzyl.dto.NursingProjectPageQueryDto;
import com.zzyl.entity.NursingProject;
import com.zzyl.service.NursingProjectService;
import com.zzyl.vo.NursingProjectVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/nursing_project")
@Api(tags = "护理项目管理口")
public class NursingProjectController {
    @Autowired
    private NursingProjectService nursingProjectService;
    @ApiOperation("分页查询")
    @GetMapping
    public ResponseResult<PageBean<NursingProjectVo>> pageQuery(NursingProjectPageQueryDto dto) {
        PageBean<NursingProjectVo> pageBean =nursingProjectService.pageQuery(dto);
        return ResponseResult.success(pageBean);
    }
    @ApiOperation("添加护理项目")
    @PostMapping
    public ResponseResult<Void> addNursingProject(@RequestBody NursingProjectDto dto) {
        nursingProjectService.addNursingProject(dto);
        return ResponseResult.success();
    }
    @ApiOperation("根据id查数据")
    @GetMapping("/{id}")
    public ResponseResult<NursingProject> getById(@PathVariable Long id) {
        NursingProject bean =nursingProjectService.getById(id);
        return ResponseResult.success(bean);
    }
    @ApiOperation("更新护理项目")
    @PutMapping
    public ResponseResult<Void> update(@RequestBody NursingProjectDto dto) {
        nursingProjectService.updateNursingProject(dto);
        return ResponseResult.success();
    }
    @ApiOperation("状态更新")
    @PutMapping("/{id}/status/{status}")
    public ResponseResult<Void> changeStatus(@PathVariable Long id,
                                           @PathVariable Integer status) {
        nursingProjectService.changeStatus(id,status);
        return ResponseResult.success();
    }
    @ApiOperation("删除护理项目")
    @DeleteMapping("/{id}")
    public ResponseResult<String> delete(@PathVariable Long id) {
        String name = nursingProjectService.deleteNursingProject(id);
        return ResponseResult.success(name);
    }
    @ApiOperation("查询所有护理项目")
    @GetMapping("/all")
    public ResponseResult<List<NursingProject>> getAllNursingProject() {
        List<NursingProject> list = nursingProjectService.getAllNursingProject();
        return ResponseResult.success(list);
    }


}

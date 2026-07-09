package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.NursingTaskDto;
import com.zzyl.dto.NursingTaskPageQueryDto;
import com.zzyl.service.NursingTaskService;
import com.zzyl.vo.NursingTaskVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/nursingTask")
@Api(tags = "护理任务管理")
public class NursingTaskController {

    @Autowired
    private NursingTaskService nursingTaskService;

    @GetMapping("/page")
    @ApiOperation("分页查询任务")
    ResponseResult<PageBean<NursingTaskVo>> pageQuery(NursingTaskPageQueryDto dto) {
        PageBean<NursingTaskVo> pageBean = nursingTaskService.pageQuery(dto);
        return ResponseResult.success(pageBean);
    }

    @ApiOperation("查询任务详情")
    @GetMapping("/detail/{taskId}")
    ResponseResult<NursingTaskVo> detail(@PathVariable Long taskId) {
        NursingTaskVo nursingTaskVo = nursingTaskService.getDetailById(taskId);
        return ResponseResult.success(nursingTaskVo);
    }

    @ApiOperation("任务完成")
    @PutMapping("/do")
    ResponseResult<Void> taskDone(@RequestBody NursingTaskDto dto){

        nursingTaskService.taskDone(dto);

        return ResponseResult.success();
    }

    @ApiOperation("任务取消")
    @PutMapping("/cancel")
    ResponseResult<Void> cancel(@RequestBody NursingTaskDto dto) {
        nursingTaskService.cancel(dto);
        return ResponseResult.success();
    }
}

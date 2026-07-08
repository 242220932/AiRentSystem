package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.NursingTaskPageQueryDto;
import com.zzyl.service.NursingTaskService;
import com.zzyl.vo.NursingTaskVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/nursingTask")
@Api(tags = "护理任务管理")
public class NursingTaskController {

    @Resource
    private NursingTaskService nursingTaskService;

    @GetMapping("/page")
    @ApiOperation("分页查询任务")
    ResponseResult<PageBean<NursingTaskVo>> pageQuery(NursingTaskPageQueryDto dto) {
        PageBean<NursingTaskVo> pageBean = nursingTaskService.pageQuery(dto);
        return ResponseResult.success(pageBean);
    }
}

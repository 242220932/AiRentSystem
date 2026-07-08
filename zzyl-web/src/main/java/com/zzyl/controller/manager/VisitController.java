package com.zzyl.controller.manager;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.VisitPageQueryDto;
import com.zzyl.service.VisitService;
import com.zzyl.vo.VisitVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/visit")
@Api(tags = "来访管理")
public class VisitController {

    @Autowired
    private VisitService visitService;

    @GetMapping("/page")
    @ApiOperation("分页查询来访")
    public ResponseResult<PageBean<VisitVo>> pageQuery(VisitPageQueryDto dto) {
        PageBean<VisitVo> visitVos = visitService.pageQuery(dto);
        return ResponseResult.success(visitVos);
    }
}

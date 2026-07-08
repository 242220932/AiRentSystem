package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.*;
import com.zzyl.service.CheckInService;
import com.zzyl.vo.CheckInDetailVo;
import com.zzyl.vo.CheckInPageQueryVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/check-in")
@Api(tags = "入住管理相关接口")
@Slf4j
public class CheckInController {

    @Autowired
    private CheckInService checkInService;

    @GetMapping("/pageQuery")
    @ApiOperation(value = "分页查询入住列表")
    public ResponseResult<PageBean<CheckInPageQueryVo>> pageQuery(CheckInPageQueryDto dto) {
        return ResponseResult.success(checkInService.pageQuery(dto));
    }
    @PostMapping("/apply")
    public ResponseResult<Void> addCheckIn(@RequestBody CheckInApplyDto dto) {
        checkInService.addCheckIn(dto);
        return ResponseResult.success();

    }
    @GetMapping("/detail/{id}")
    public ResponseResult<CheckInDetailVo> detail(@PathVariable Long id) {
        CheckInDetailVo detailVo = checkInService.getCheckInDetail(id);
        return ResponseResult.success(detailVo);
    }

}


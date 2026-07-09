package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.AlertDataHandleDto;
import com.zzyl.dto.AlertDataPageQueryDto;
import com.zzyl.service.AlertDataService;
import com.zzyl.vo.AlertDataVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/alert-data")
@Api(tags = "????????")
public class AlertDataController {

    @Autowired
    private AlertDataService alertDataService;

    @GetMapping({"/page", "/pageQuery"})
    public ResponseResult<PageBean<AlertDataVo>> pageQuery(AlertDataPageQueryDto dto) {
        return ResponseResult.success(alertDataService.pageQuery(dto));
    }

    @PutMapping({"/handle", "/handleAlertData/{id}"})
    public ResponseResult<Void> handle(@PathVariable(required = false) Long id, @RequestBody AlertDataHandleDto dto) {
        if (id != null) {
            dto.setId(id);
        }
        alertDataService.handle(dto);
        return ResponseResult.success();
    }
}

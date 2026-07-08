package com.zzyl.controller.manager;

import com.zzyl.base.ResponseResult;
import com.zzyl.dto.BedDto;
import com.zzyl.service.BedService;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/bed")
@Api(tags = "床位管理")
@Slf4j
@RequiredArgsConstructor //自动注入 BedService
public class BedController {
    @Autowired
    private BedService bedService;
    @PostMapping("/create")
    public ResponseResult<Void> create(@RequestBody BedDto bedDto) {
        bedService.createBed(bedDto);
        return ResponseResult.success();
    }


}

package com.zzyl.controller.customer;

import com.zzyl.base.ResponseResult;
import com.zzyl.dto.DeviceDto;
import com.zzyl.dto.UserLoginRequestDto;
import com.zzyl.service.DeviceService;
import com.zzyl.service.MemberService;
import com.zzyl.vo.DevicePropertyStatusVo;
import com.zzyl.vo.DeviceVo;
import com.zzyl.vo.WxLoginVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@Api(tags = "客户管理")
@RestController
@RequestMapping("/customer/user")
public class CustomerUserController {

    @Autowired
    private MemberService memberService;
    @Autowired
    private DeviceService deviceService;

    @ApiOperation("C端用户登录--微信登录")
    @PostMapping("/login")
    public ResponseResult<WxLoginVo> wxLogin(@RequestBody UserLoginRequestDto dto) {
        WxLoginVo wxLoginVo = memberService.wxLogin(dto);
        return ResponseResult.success(wxLoginVo);
    }
    @ApiOperation("查询设备属性状态值")
    @PostMapping("/QueryDevicePropertyStatus")
    public ResponseResult<List<DevicePropertyStatusVo>> getDevicePropertyStatus(@RequestBody DeviceDto dto) {
        List<DevicePropertyStatusVo> list = deviceService.queryDevicePropertyStatus(dto);
        return ResponseResult.success(list);
    }
}

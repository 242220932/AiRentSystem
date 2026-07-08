package com.zzyl.controller.security;

import com.zzyl.base.ResponseResult;
import com.zzyl.dto.LoginDto;
import com.zzyl.service.UserService;
import com.zzyl.vo.LoginVo;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/security")
@Api(tags = "后台登录")
public class LoginController {
    @Autowired
    private UserService userService;

    @RequestMapping("/login")
    public ResponseResult<LoginVo> login(@RequestBody LoginDto dto) {
        LoginVo vo =userService.login(dto);
        return ResponseResult.success(vo);

    }

}

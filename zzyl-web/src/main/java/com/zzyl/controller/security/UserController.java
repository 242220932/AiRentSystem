package com.zzyl.controller.security;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.UserDto;
import com.zzyl.service.UserService;
import com.zzyl.vo.UserVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@Api(tags = "用户管理")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    final UserService userService;

    @ApiOperation("用户分页")
    @PostMapping("/page/{pageNum}/{pageSize}")
    public ResponseResult<PageBean<UserVo>> pageQuery(@PathVariable Integer pageNum,
                                                      @PathVariable Integer pageSize,
                                                      @RequestBody UserDto dto) {
        PageBean<UserVo> pageBean = userService.pageQuery(pageNum, pageSize, dto);
        return ResponseResult.success(pageBean);
    }

    @PostMapping("/list")
    @ApiOperation("用户列表")
    public ResponseResult<List<UserVo>> getUserList(@RequestBody UserDto dto) {
        List<UserVo> userVoList = userService.getUserList(dto);
        return ResponseResult.success(userVoList);
    }

    @GetMapping("/current-user")
    @ApiOperation(value = "个人信息", notes = "个人信息")
    public ResponseResult<UserVo> getCurrentUser() {
        UserVo userVo = userService.getCurrentUser();
        return ResponseResult.success(userVo);
    }
}

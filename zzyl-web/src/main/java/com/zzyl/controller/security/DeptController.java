package com.zzyl.controller.security;


import com.zzyl.base.ResponseResult;
import com.zzyl.dto.DeptDto;
import com.zzyl.service.DeptService;
import com.zzyl.vo.DeptVo;
import com.zzyl.vo.TreeVo;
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
@Api(tags = "部门管理")
@RestController
@RequestMapping("/dept")
public class DeptController {

    @Autowired
    private DeptService deptService;

    @PostMapping("/tree")
    @ApiOperation(value = "部门树形", notes = "部门树形")
    public ResponseResult<TreeVo> deptTreeVo(@RequestBody DeptDto deptDto) {
        TreeVo treeVo = deptService.deptTreeVo(deptDto);
        return ResponseResult.success(treeVo);
    }

    @PostMapping("/list")
    @ApiOperation("部门列表")
    public ResponseResult<List<DeptVo>> getDeptList(@RequestBody DeptDto deptDto) {
        List<DeptVo> deptVoList = deptService.getDeptList(deptDto);
        return ResponseResult.success(deptVoList);
    }
}

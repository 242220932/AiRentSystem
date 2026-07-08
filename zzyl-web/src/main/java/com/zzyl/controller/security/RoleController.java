package com.zzyl.controller.security;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.RoleDto;
import com.zzyl.dto.RolePageReqDto;
import com.zzyl.entity.Role;
import com.zzyl.service.RoleService;
import com.zzyl.vo.RoleVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

@Slf4j
@RestController
@RequestMapping("/role")
@Api(tags = "角色管理")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @ApiOperation("角色分页")
    @PostMapping("/page")
    public ResponseResult<PageBean<RoleVo>> pageQuery(@RequestBody RolePageReqDto dto) {
        PageBean<RoleVo> pageBean = roleService.pageQuery(dto);
        return ResponseResult.success(pageBean);
    }

    @PostMapping("init-roles")
    @ApiOperation(value = "查询所有角色", notes = "角色下拉框")
    ResponseResult<List<Role>> list() {
        List<Role> rs = roleService.lambdaQuery().list();
        return ResponseResult.success(rs);
    }

    @ApiOperation("根据角色查询选中的资源数据")
    @GetMapping("/find-checked-resources/{roleId}")
    public ResponseResult<Set<String>> findCheckResourceNo(@PathVariable Long roleId) {
        Set<String> resourceNos = roleService.getCheckResourceNoByRoleId(roleId);
        return ResponseResult.success(resourceNos);
    }

    @ApiOperation("角色修改")
    @PatchMapping
    public ResponseResult<Void> updateRole(@RequestBody RoleDto dto) {
        roleService.updateRole(dto);
        return ResponseResult.success();
    }

}

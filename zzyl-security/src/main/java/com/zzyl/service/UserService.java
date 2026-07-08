package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.LoginDto;
import com.zzyl.dto.UserDto;
import com.zzyl.entity.*;
import com.zzyl.mapper.UserMapper;
import com.zzyl.utils.NoProcessing;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.LoginVo;
import com.zzyl.vo.UserVo;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户表服务类
 */
@Slf4j
@Service
public class UserService extends ServiceImpl<UserMapper, User> {

    @Autowired
    private UserRoleService userRoleService;
    @Autowired
    private RoleService roleService;

    public LoginVo login(LoginDto dto) {
        User user = lambdaQuery().eq(User::getUsername, dto.getUsername()).one();
        if(user == null) {
            throw new RuntimeException("用户不存在");
        }
        if(!StrUtil.equals(user.getPassword(), dto.getPassword())) {
            throw new RuntimeException("密码错误 ");
        }
        if(StrUtil.equals(user.getDataState(),"1")) {
            throw new RuntimeException("该账号已被禁用");
        }
        Map<String, Object> map = Map.of("id", user.getId());
        String token = com.zzyl.utils.JwtUtil.createJWT(map);
        LoginVo loginVo = BeanUtil.toBean(user, LoginVo.class);
        loginVo.setUserToken(token);
        return loginVo;

    }

    public PageBean<UserVo> pageQuery(Integer pageNum, Integer pageSize, UserDto dto) {
        //处理部门编号，提取部门的有效前缀，SQL会模糊查询部门比编号
        String deptNo = NoProcessing.processString(dto.getDeptNo()); //100001000000000 -> 100001
        dto.setDeptNo(deptNo);

        //////////////////////////////////////////一个用户对应一个部门
        //////////////////////////////////////////一个用户对应一个职位
        Page<UserVo> pager = new Page<>(pageNum, pageSize);
        this.getBaseMapper().pageQuery(pager, dto);
        //////////////////////////////////////////一个用户对应多个角色
        pager.getRecords().forEach(userVo -> {
            //创建UserVo对象 = User信息 + List角色信息
            //查询用户的角色集合
            List<UserRole> urs = userRoleService.lambdaQuery()
                    .eq(UserRole::getUserId, userVo.getId())
                    .list();

            //提取  List<Role> 中的每一个角色的id
            List<String> roleIds = CollUtil.getFieldValues(urs, "roleId", String.class);
            //提取  List<Role> 中的每一个角色的名称
            List<Role> rs = roleService.lambdaQuery().in(Role::getId, roleIds).list();
            List<String> roleNames = CollUtil.getFieldValues(rs, "roleName", String.class);

            //将处理之后角色信息封装到UserVo中（UserVo信息就已经补全完毕）
            userVo.setRoleVoIds(Set.copyOf(roleIds));
            userVo.setRoleLabels(Set.copyOf(roleNames));
        });

        return PageBean.of(pager);
    }

    public List<UserVo> getUserList(UserDto dto) {
        if (StrUtil.isNotBlank(dto.getDeptNo())) {
            dto.setDeptNo(NoProcessing.processString(dto.getDeptNo()));
        }
        List<User> userList = this.lambdaQuery()
                .like(StrUtil.isNotBlank(dto.getDeptNo()), User::getDeptNo, dto.getDeptNo())
                .list();
        return BeanUtil.copyToList(userList, UserVo.class);
    }

    @Autowired
    private DeptService deptService;
    @Autowired
    private PostService postService;

    public UserVo getCurrentUser() {
        Long userId = RequestHolder.getCurrentUserId();
        User user = this.getById(userId);
        UserVo userVo = BeanUtil.toBean(user, UserVo.class);

        List<Role> roleList = userRoleService.lambdaQuery()
                .eq(UserRole::getUserId, userId)
                .list()
                .stream()
                .map(userRole -> roleService.getById(userRole.getRoleId()))
                .toList();

        Set<String> roleNames = roleList.stream().map(Role::getRoleName).collect(Collectors.toSet());
        userVo.setRoleNames(roleNames);

        Dept dept = deptService.lambdaQuery().eq(Dept::getDeptNo, user.getDeptNo()).one();
        userVo.setDeptName(dept.getDeptName());

        Post post = postService.lambdaQuery().eq(Post::getPostNo, user.getPostNo()).one();
        userVo.setPostName(post.getPostName());

        return userVo;
    }
}

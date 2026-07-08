package com.zzyl.controller.security;


import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.PostDto;
import com.zzyl.service.PostService;
import com.zzyl.vo.PostVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@Api(tags = "岗位管理")
@RestController
@RequestMapping("/post")
public class PostController {

    @Autowired
    private PostService postService;

    @PostMapping("/page/{pageNum}/{pageSize}")
    @ApiOperation("岗位分页")
    public ResponseResult<PageBean<PostVo>> pageQuery(@RequestBody PostDto postDto,
                                                      @PathVariable("pageNum") int pageNum,
                                                      @PathVariable("pageSize") int pageSize) {
        PageBean<PostVo> pageBean = postService.pageQuery(postDto, pageNum, pageSize);
        return ResponseResult.success(pageBean);
    }

    @PostMapping("/list")
    @ApiOperation("岗位列表")
    public ResponseResult<List<PostVo>> getPostList(@RequestBody PostDto postDto) {
        List<PostVo> postVoList = postService.getPostList(postDto);
        return ResponseResult.success(postVoList);
    }
}

package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.ElderPageQueryDto;
import com.zzyl.dto.NursingElderDto;
import com.zzyl.entity.Elder;
import com.zzyl.service.ElderService;
import com.zzyl.vo.ElderPageQueryVo;
import com.zzyl.vo.ElderVo;
import com.zzyl.vo.RetreatElderVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/elder")
@Api(tags = "客户老人管理")
public class ElderController {

    @Resource
    private ElderService elderService;

    @GetMapping("/selectList")
    @ApiOperation(value = "列表")
    public ResponseResult<List<ElderVo>> selectList() {
        List<ElderVo> elderVos = elderService.selectList();
        return ResponseResult.success(elderVos);
    }
    @GetMapping("/selectByIdCard")
    public ResponseResult<Elder> selectByIdCardNo(@RequestParam("idCard") String idCardNo) {
         Elder bean = elderService.selectByIdCardNo(idCardNo);
        return ResponseResult.success(bean);
    }


    @GetMapping("/pageQuery")
    @ApiOperation(value = "老人分页查询")
    public ResponseResult<PageBean<ElderPageQueryVo>> pageQuery(ElderPageQueryDto dto) {
        PageBean<ElderPageQueryVo> pageBean = elderService.pageQuery(dto);
        return ResponseResult.success(pageBean);
    }

    @PutMapping("/setNursing")
    @ApiOperation(value = "设置护理员", notes = "设置护理员")
    public ResponseResult<Void> setNursing(@RequestBody List<NursingElderDto> nursingElders) {
        elderService.setNursing(nursingElders);
        return ResponseResult.success();
    }
    @GetMapping("/checkInInfo/{id}")
    public ResponseResult<RetreatElderVo> checkInInfo(@PathVariable Long id) {
        RetreatElderVo retreatDetail = elderService.getCheckInInfo(id);
        return ResponseResult.success(retreatDetail);

    }
}
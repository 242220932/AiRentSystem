package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.AlertRuleDto;
import com.zzyl.dto.AlertRuleQueryDto;
import com.zzyl.service.AlertRuleService;
import com.zzyl.vo.AlertRuleVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/alert-rule")
public class AlertRuleController {

    @Autowired
    private AlertRuleService alertRuleService;

    @GetMapping({"/page", "/get-page"})
    public ResponseResult<PageBean<AlertRuleVo>> pageQuery(AlertRuleQueryDto dto) {
        return ResponseResult.success(alertRuleService.pageQuery(dto));
    }

    @GetMapping("/read/{id}")
    public ResponseResult<AlertRuleVo> detail(@PathVariable Long id) {
        return ResponseResult.success(alertRuleService.detail(id));
    }

    @PostMapping({"", "/create"})
    public ResponseResult<Void> add(@RequestBody AlertRuleDto dto) {
        alertRuleService.add(dto);
        return ResponseResult.success();
    }

    @PutMapping({"", "/update/{id}"})
    public ResponseResult<Void> update(@PathVariable(required = false) Long id, @RequestBody AlertRuleDto dto) {
        if (id != null) {
            dto.setId(id);
        }
        alertRuleService.update(dto);
        return ResponseResult.success();
    }

    @PutMapping("/{id}/status/{status}")
    public ResponseResult<Void> updateStatus(@PathVariable Long id, @PathVariable Integer status) {
        alertRuleService.updateStatus(id, status);
        return ResponseResult.success();
    }

    @DeleteMapping({"/{id}", "/delete/{id}"})
    public ResponseResult<Void> delete(@PathVariable Long id) {
        alertRuleService.delete(id);
        return ResponseResult.success();
    }
}

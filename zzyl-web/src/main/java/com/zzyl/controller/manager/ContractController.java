package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.ContractPageQueryDto;
import com.zzyl.entity.Contract;
import com.zzyl.service.ContractService;
import com.zzyl.vo.ContractVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/contract")
@Api(tags = "合同管理")
public class ContractController {

    @Autowired
    private ContractService contractService;

    @GetMapping("/list")
    @ApiOperation(value = "分页查询合同信息")
    public ResponseResult<PageBean<ContractVo>> pageQuery(ContractPageQueryDto dto) {
        PageBean<ContractVo> pageInfo = contractService.pageQuery(dto);
        return ResponseResult.success(pageInfo);
    }
    @GetMapping("/{id}")
    public ResponseResult<ContractVo> getContractById(@PathVariable Long id) {
        ContractVo bean= contractService.getContractById(id);
        return ResponseResult.success(bean);
    }
}


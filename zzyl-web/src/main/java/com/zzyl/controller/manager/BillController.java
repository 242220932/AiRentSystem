package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.BillPageQueryDto;
import com.zzyl.dto.PrepaidRechargeRecordDto;
import com.zzyl.dto.RetreatClearingBillDto;
import com.zzyl.service.BillService;
import com.zzyl.vo.BillVo;
import com.zzyl.vo.retreat.RetreatBillVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Api(tags = "账单管理")
@RestController
@RequestMapping("/bill")
public class BillController {

    @Autowired
    private BillService billService;

    @ApiOperation("分页查询账单")
    @GetMapping("/page")
    public ResponseResult<PageBean<BillVo>> pageBill(BillPageQueryDto dto) {
        PageBean<BillVo> arrears = billService.pageBillForAdmin(dto);
        return ResponseResult.success(arrears);
    }

    @ApiOperation("分页查询欠费账单")
    @GetMapping("/arrears/")
    public ResponseResult<PageBean<BillVo>> pageQueryArrearsBill(BillPageQueryDto dto) {
        PageBean<BillVo> arrears = billService.pageQueryArrearsBill(dto);
        return ResponseResult.success(arrears);
    }
    @GetMapping("/retreatSettlement")
    public ResponseResult<RetreatBillVo> getRetreatSettlement(RetreatClearingBillDto dto) {
        RetreatBillVo retreatBillVo = billService.getRetreatSettlement(dto);
        return ResponseResult.success(retreatBillVo);
    }
    @PostMapping("/prepaidRechargeRecord")
    public ResponseResult<Void> setPrepaidRechargeRecord(@RequestBody PrepaidRechargeRecordDto dto){
        billService.setPrepaidRechargeRecord(dto);
        return ResponseResult.success();
    }
}

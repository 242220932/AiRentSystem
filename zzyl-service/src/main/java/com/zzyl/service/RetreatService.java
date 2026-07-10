package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.zzyl.base.PageBean;
import com.zzyl.dto.RetreatApplyDto;
import com.zzyl.dto.RetreatPageQueryDto;
import com.zzyl.entity.*;
import com.zzyl.mapper.RetreatMapper;
import com.zzyl.utils.CodeUtil;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.RefundVoucherVo;
import com.zzyl.vo.RetreatDetailVo;
import com.zzyl.vo.RetreatElderVo;
import com.zzyl.vo.RetreatPageQueryVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class RetreatService extends ServiceImpl<RetreatMapper, Retreat> {
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    @Autowired
    private ElderService elderService;
    @Autowired
    private ContractService contractService;
    @Autowired
    private UserService userService;
    @Autowired
    private RetreatBillService retreatBillService;
    @Autowired
    private BillService billService;
    @Autowired
    private BalanceService balanceService;

    public PageBean<RetreatPageQueryVo> pageQuery(RetreatPageQueryDto dto) {
        Page<RetreatPageQueryVo> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        this.baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager, RetreatPageQueryVo.class);
    }
    public RetreatDetailVo getRetreatDetail(Long id) {
        // 1. 查询退住主表记录
        Retreat retreat = this.getById(id);
        if (retreat == null) {
            return null; // 或者根据业务抛出自定义异常
        }

        // 2. 创建最外层的详情响应模型
        RetreatDetailVo detailVo = new RetreatDetailVo();

        // 对应前端“解除协议”模块：退住时间即为解除合同时间，合同URL即为上传的解除协议PDF
        detailVo.setReleaseDate(retreat.getCheckOutTime());
        detailVo.setReleasePdfUrl(retreat.getContractUrl());

        // Load bill snapshot for the detail page from retreat_bill.
        RetreatBill retreatBill = retreatBillService.lambdaQuery()
                .eq(RetreatBill::getRetreatId, id)
                .one();
        if (retreatBill != null) {
            detailVo.setBillJson(retreatBill.getBillJson());
            detailVo.setRefundVoucherVo(BeanUtil.toBean(retreatBill, RefundVoucherVo.class));
        }

        // 3. 组装内嵌的 RetreatElderVo (退住老人快照信息)
        RetreatElderVo elderVo = new RetreatElderVo();

        // 直接从 retreat 对象的快照字段中挨个提取并赋值
        elderVo.setId(retreat.getElderId());                // 老人id
        elderVo.setName(retreat.getName());                // 老人姓名
        elderVo.setIdCardNo(retreat.getIdCardNo());        // 老人身份证号
        elderVo.setCheckOutTime(retreat.getCheckOutTime());  // 退住时间
        elderVo.setReason(retreat.getReason());            // 退住原因
        elderVo.setCheckInStartTime(retreat.getCheckInStartTime()); // 入住开始时间
        elderVo.setCheckInEndTime(retreat.getCheckInEndTime());     // 入住结束时间
        elderVo.setCostStartTime(retreat.getCostStartTime());       // 费用开始时间
        elderVo.setCostEndTime(retreat.getCostEndTime());           // 费用结算时间
        elderVo.setNursingLevelName(retreat.getNursingLevelName()); // 护理等级名称
        elderVo.setBedNumber(retreat.getBedNumber());               // 床位号
        elderVo.setNursingName(retreat.getNursingName());           // 护理员名称（多个已由逗号隔开）
        elderVo.setPhone(retreat.getPhone());                      // 联系方式
        elderVo.setAddress(retreat.getAddress());                  // 家庭住址
        elderVo.setApplicat(retreat.getApplicat());                // 申请人

        // 将组装好的老人信息设置到外层 VO 中
        detailVo.setRetreatElderVo(elderVo);

        if (detailVo.getRefundVoucherVo() == null) {
            detailVo.setRefundVoucherVo(new RefundVoucherVo());
        }

        return detailVo;
    }
    @Transactional
    public void setRetreatApply(RetreatApplyDto dto) {
        Retreat bean = BeanUtil.toBean(dto.getRetreatElderDto(), Retreat.class);
        String retreatCode = CodeUtil.generateCode2("TZ", redisTemplate, 7);
        bean.setRetreatCode(retreatCode);
        Long elderId=dto.getRetreatElderDto().getId();
        bean.setTitle(elderService.getById(elderId).getName()+"的退住申请");
        bean.setElderId(elderId);
        bean.setIdCardNo(elderService.getById(elderId).getIdCardNo());
        Contract constract = contractService.getByElderId(elderId);
        bean.setContractName(constract.getName());
        bean.setContractUrl(constract.getPdfUrl());
        bean.setContractNo(constract.getContractNo());
        bean.setApplicat(userService.getCurrentUser().getRealName());
        bean.setApplicatId(userService.getCurrentUser().getId());
        bean.setDeptNo(userService.getCurrentUser().getDeptNo());
        bean.setCreateBy(RequestHolder.getCurrentUserId());
        bean.setCreateTime(LocalDateTime.now());
        this.save(bean);

        //
        Object billJson = dto.getBillJson();
        String jsonStr = billJson instanceof String ? (String) billJson : JSON.toJSONString(billJson);
        RetreatBill retreatBill = BeanUtil.toBean(dto.getRefundVoucherDto(), RetreatBill.class);
        retreatBill.setBillJson(jsonStr);
        retreatBill.setRetreatId(bean.getId());
        retreatBill.setCreateBy(RequestHolder.getCurrentUserId());
        retreatBill.setCreateTime(LocalDateTime.now());
        retreatBill.setUpdateTime(LocalDateTime.now());
        retreatBillService.save(retreatBill);

        //
        this.changeRetreatElderStatus(elderId);



    }
    @Transactional
    public void changeRetreatElderStatus(Long elderId) {
        Elder elder = elderService.getById(elderId);
        Contract elderContract = contractService.getByElderId(elderId);
        List<Bill> elderAllBill = billService.getElderAllBill(elderId);
        Balance balance = balanceService.getByElderId(elderId);
        balance.setStatus(1);
        balanceService.updateById(balance);
        elder.setStatus(1);
        elderService.updateById(elder);
        elderContract.setStatus(3);
        contractService.updateById(elderContract);
        elderAllBill.forEach(bill -> {
            bill.setTransactionStatus(3);
            billService.updateById(bill);
        });
    }
}

package com.zzyl.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.zzyl.base.PageBean;
import com.zzyl.dto.BillPageQueryDto;
import com.zzyl.dto.PrepaidRechargeRecordDto;
import com.zzyl.dto.RetreatClearingBillDto;
import com.zzyl.entity.*;
import com.zzyl.enums.BillType;
import com.zzyl.mapper.BillMapper;
import com.zzyl.utils.CodeUtil;
import com.zzyl.utils.JwtUtil;
import com.zzyl.utils.RequestHolder;
import com.zzyl.vo.*;
import com.zzyl.vo.retreat.Arrearage;
import com.zzyl.vo.retreat.DueBack;
import com.zzyl.vo.retreat.RetreatBillVo;
import com.zzyl.vo.retreat.Unpaid;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BillService extends ServiceImpl<BillMapper, Bill> {
    @Autowired
    private RedisTemplate<String, String> redisTemplate;
    @Autowired
    private MemberElderService memberElderService;
    @Autowired
    private MemberService memberService;
    @Autowired
    private OrderService orderService;
    @Autowired
    private TradingService tradingService;
    @Autowired
    private RefundRecordService refundRecordService;
    @Autowired
    private BalanceService balanceService;
    @Autowired
    private ContractService contractService;
    @Autowired
    private BillService billService;
    @Autowired
    private PrepaidRechargeRecordService prepaidRechargeRecordService;;


    public PageBean<BillVo> pageBillForAdmin(BillPageQueryDto dto) {
        Page<BillVo> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        this.baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager, BillVo.class);
    }

    public PageBean<BillVo> pageQueryArrearsBill(BillPageQueryDto dto) {
        Page<BillVo> pager = new Page<>(dto.getPageNum(), dto.getPageSize());
        this.baseMapper.pageQueryArrearsBill(pager, dto);
        return PageBean.of(pager, BillVo.class);
    }

    public PageBean<BillVo> pageQuery4Customer(BillPageQueryDto dto) {
        //如果elderId有值，就只查询该老人的账单
        //如果elderId没有值，就查询该用户关联的所有老人账单
        if (ObjectUtil.isNotEmpty(dto.getElderId())) {
            List<Long> elderId = List.of(dto.getElderId());
            //给老人Id的集合赋值，因为它是sql中的动态条件
            dto.setElderIds(elderId);
        } else {
            //获取当前用户id
            ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            HttpServletRequest request = requestAttributes.getRequest();
            String token = request.getHeader("Authorization");
            Claims map = JwtUtil.parseJWT(token);
            Long memberId = map.get("id", Long.class);

            //根据用户id查询关联的老人列表
            List<MemberElder> memberElders = memberElderService.lambdaQuery()
                    .eq(MemberElder::getMemberId, memberId)
                    .list();
            //提取集合中每一个对象的某一个属性值
            List<Long> elderIds = CollUtil.getFieldValues(memberElders, "elderId", Long.class);
            dto.setElderIds(elderIds);
        }

        //开启分页查询
        Page<BillVo> pager = new Page<>(dto.getPageNum(), dto.getPageSize());

        this.baseMapper.pageQuery(pager, dto);
        return PageBean.of(pager, BillVo.class);
    }
    public Long getBillId(String checkInConfigCode){
        return this.lambdaQuery().eq(Bill::getCheckInCode,checkInConfigCode).one().getId();

    }

    public BillVo getBillById(Long id) {
        Bill bill = this.getById(id);
        BillVo billVo = BeanUtil.toBean(bill, BillVo.class);
        CheckInConfigVo checkInConfigVo = billVo.getCheckInConfigVo();
        BigDecimal add = checkInConfigVo.getBedCost().add(checkInConfigVo.getNursingCost()).add(checkInConfigVo.getOtherCost());
        checkInConfigVo.setAdd1(add);
        BigDecimal add1 = checkInConfigVo.getGovernmentSubsidy().add(checkInConfigVo.getMedicalInsurancePayment());
        checkInConfigVo.setAdd2(add1);
        checkInConfigVo.setMonthCost(add.subtract(add1));
        billVo.setCheckInConfigVo(checkInConfigVo);
        BigDecimal subtract = billVo.getBillAmount().subtract(billVo.getPrepaidAmount());

        // 已支付 已关闭并且应付大于0的情况 展示其他支付方式的金额
        if (billVo.getTransactionStatus().equals(1) || (billVo.getTransactionStatus().equals(2) && billVo.getPayableAmount().compareTo(new BigDecimal(0)) == 0)) {
            billVo.setOtherAmount(subtract);
        }

        if (billVo.getBillType().equals(BillType.PROJECT.getOrdinal())) {
            Trading tradByTradingOrderNo = tradingService.lambdaQuery().eq(Trading::getTradingOrderNo, bill.getTradingOrderNo()).one();
            if (ObjectUtil.isNotEmpty(tradByTradingOrderNo)) {
                RefundRecordVo refundRecordVo = new RefundRecordVo();
                List<RefundRecord> listByTradingOrderNo = refundRecordService.lambdaQuery().eq(RefundRecord::getTradingOrderNo, bill.getTradingOrderNo()).list();
                if (CollUtil.isNotEmpty(listByTradingOrderNo)) {
                    refundRecordVo = BeanUtil.toBean(listByTradingOrderNo.get(0), RefundRecordVo.class);

                }
                Member byId = memberService.getById(tradByTradingOrderNo.getCreateBy());
                if (ObjectUtil.isNotEmpty(byId)) {
                    tradByTradingOrderNo.setMemberCreator(byId.getName());
                    tradByTradingOrderNo.setPhone(byId.getPhone());
                    billVo.setMemberCreator(byId.getName());
                    refundRecordVo.setCreator(byId.getName());
                }
                billVo.setRefundRecordVo(refundRecordVo);
                List<Order> orders = orderService.lambdaQuery().eq(Order::getTradingOrderNo, bill.getTradingOrderNo()).list();
                if (CollUtil.isNotEmpty(orders)) {
                    billVo.setOrderId(orders.get(0).getId());
                    billVo.setOrderNo(orders.get(0).getOrderNo());
                    String format = LocalDateTimeUtil.format(orders.get(0).getCreateTime(), "yyyy-MM");
                    billVo.setBillMonth(format);
                }
                billVo.setTradingVo(Lists.newArrayList(BeanUtil.toBean(tradByTradingOrderNo, TradingVo.class)));
            }
        }
        return billVo;
    }
    private Bill getLatestByElderId(Long elderId) {
        return this.lambdaQuery().eq(Bill::getElderId, elderId).orderByAsc(Bill::getCreateTime).one();
    }
    public RetreatBillVo getRetreatSettlement(RetreatClearingBillDto dto) {

//        private List<DueBack> dueBackList; // 应退账单
//        private List<Arrearage> arrearageList; // 月度欠费
//        private BalanceVo balanceVo; // 余额（押金+预缴款）
//        private List<Unpaid> unpaidList; // 订单未缴
        RetreatBillVo vo = new RetreatBillVo();
        Long elderId = dto.getElderId();

        // 1. 处理 BalanceVo (账户余额与押金)
        Balance balance = balanceService.getByElderId(elderId);

        BalanceVo balanceVo = BeanUtil.toBean(balance, BalanceVo.class);
//        if (balance != null) {
//            balanceVo.setDepositAmount(balance.getDepositAmount() != null ? balance.getDepositAmount() : BigDecimal.ZERO);
//            // 假设 AvailableBalance 就是预缴款余额
//            balanceVo.setPrepaidBalance(balance.getPrepaidBalance() != null ? balance.getPrepaidBalance() : BigDecimal.ZERO);
//        } else {
//            balanceVo.setDepositAmount(BigDecimal.ZERO);
//            balanceVo.setPrepaidBalance(BigDecimal.ZERO);
//        }
        vo.setBalanceVo(balanceVo);

        // ==========================================
        // 2. 处理 dueBackList (应退账单：算天数折算房费)
        // ==========================================

        Contract contract = contractService.getByElderId(elderId);
        List<Bill> billList = this.getElderAllBill(elderId);
        List<DueBack> dueBackList=billList.stream().map(bill->{
            DueBack dueBack = new DueBack();
            dueBack.setCode(bill.getBillNo());
            dueBack.setType(0);
            dueBack.setBillMonth(bill.getBillMonth());
            if(bill.getTransactionStatus()==0){//未支付
//                dueBack.setAmount(bill.getBillAmount().negate());
            }else if(bill.getBillMonth().equals(
                    contract.getEndTime().format(DateTimeFormatter.ofPattern("yyyy-MM")))){
                LocalDate contractStart = contract.getStartTime().toLocalDate();
                LocalDate contractEnd = contract.getEndTime().toLocalDate();
                LocalDate actualCheckOut = dto.getLocalDateTime().toLocalDate();
                long totalContractDays = ChronoUnit.DAYS.between(contractStart, contractEnd) + 1;
                long actualStayedDays = ChronoUnit.DAYS.between(contractStart, actualCheckOut) + 1;
                long refundDays = totalContractDays - actualStayedDays;
                BigDecimal monthlyCost = bill.getCurrentCost();
                // 日均单价 = 月均 / 30天
                BigDecimal dailyCost = monthlyCost.divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP);
                // 应退金额
                BigDecimal refundAmount = dailyCost.multiply(BigDecimal.valueOf(refundDays));
                dueBack.setAmount(refundAmount);
                }
            return dueBack;
        }).collect(Collectors.toList());
        List<Order> orderList=orderService.lambdaQuery().eq(Order::getElderId, elderId).list();
        orderList.forEach(order->{;
            if(order.getPaymentStatus()==1 && order.getStatus()==0){
                DueBack dueBack = new DueBack();
                dueBack.setCode(order.getOrderNo());
                dueBack.setType(1);
                dueBack.setAmount(order.getAmount());
                dueBackList.add(dueBack);
            }
        });
        vo.setDueBackList(dueBackList);

//        Bill currentBill = billService.getLatestByElderId(elderId); // 取当前生效的账单标准
//
//        if (contract != null && contract.getEndTime() != null && dto.getLocalDateTime() != null) {
//            LocalDate contractStart = contract.getStartTime().toLocalDate();
//            LocalDate contractEnd = contract.getEndTime().toLocalDate();
//            LocalDate actualCheckOut = dto.getLocalDateTime().toLocalDate();
//
//            // 计算已住天数和合同总天数（算头算尾）
//            long totalContractDays = ChronoUnit.DAYS.between(contractStart, contractEnd) + 1;
//            long actualStayedDays = ChronoUnit.DAYS.between(contractStart, actualCheckOut) + 1;
//
//            // 计算应该退费的天数
//            long refundDays = totalContractDays - actualStayedDays;
//
//            if (refundDays > 0 && currentBill != null && currentBill.getCurrentCost() != null) {
//                // 每月应付费用
//                BigDecimal monthlyCost = currentBill.getCurrentCost();
//                // 日均单价 = 月均 / 30天
//                BigDecimal dailyCost = monthlyCost.divide(BigDecimal.valueOf(30), 2, RoundingMode.HALF_UP);
//                // 应退金额
//                BigDecimal refundAmount = dailyCost.multiply(BigDecimal.valueOf(refundDays));
//
//                // 构建应退明细对象
//                DueBack dueBack = new DueBack();
////                dueBack.setFeeName("提前退订房费折算退款");
////                dueBack.setDays((int) refundDays);      // 记录退了多少天
//                dueBack.setAmount(refundAmount);        // 记录退了多少钱
//                dueBackList.add(dueBack);
//            }
//        }
//        vo.setDueBackList(dueBackList);

        // ==========================================
        // 3. 处理 arrearageList (月度欠费账单)
        // ==========================================
        // 从数据库中查出该老人所有状态为 "未缴费" 或 "部分缴费" 的月度长护/床位账单
        List<Arrearage> arrearageList = billService.listUnpaidBills(elderId);
        if (arrearageList == null) {
            arrearageList = new ArrayList<>();
        }
        vo.setArrearageList(arrearageList);

        // ==========================================
        // 4. 处理 unpaidList (订单未缴)
        // ==========================================
        // 从数据库中查出该老人所有未支付的服务订单（如餐饮、医疗服务等）
        List<Unpaid> unpaidList = orderService.listUnpaidOrders(elderId);
        if (unpaidList == null) {
            unpaidList = new ArrayList<>();
        }
        vo.setUnpaidList(unpaidList);


        return vo;

        // 5. 保存退住结算信息到数据库（假设有一个退住结算表）
//        RetreatClearingBill retreatClearingBill = new RetreatClearingBill();
//        retreatClearingBill.setElderId(dto.getElderId());
//        retreatClearingBill.setLocalDateTime(dto.getLocalDateTime());
//        retreatClearingBill.setDepositDeductions(depositDeductions);
//        retreatClearingBill.setBillDeductions(billD

    }

    public List<Bill> getElderAllBill(Long elderId) {
        return this.lambdaQuery().eq(Bill::getElderId,elderId).list();
    }

    public List<Arrearage> listUnpaidBills(Long elderId) {
        List<Bill> billList = this.lambdaQuery()
                .eq(Bill::getElderId, elderId)
                .eq(Bill::getTransactionStatus, 0)
                .orderByAsc(Bill::getBillMonth) // 按月份先后排序
                .list();

        // 2. 将 Bill 对象转换为 Arrearage 对象
        return billList.stream().map(bill -> {
            Arrearage arrearage = new Arrearage();

            arrearage.setCode(bill.getBillNo()); // 账单编号 映射到 账单编码
            arrearage.setType(0); // 账单类型固定为 0 (月度账单)
            arrearage.setBillMonth(bill.getBillMonth()); // 账单月份直接赋值

            // 欠费金额赋值。通常欠费使用“应付金额(payableAmount)”或“账单金额(billAmount)”
            // 这里默认使用 payableAmount，请根据你们系统的资金设定核对
            arrearage.setAmount(bill.getPayableAmount());

            return arrearage;
        }).collect(Collectors.toList());
    }

    @Transactional
    public void setPrepaidRechargeRecord(PrepaidRechargeRecordDto dto) {
        PrepaidRechargeRecord bean = BeanUtil.toBean(dto, PrepaidRechargeRecord.class);
        bean.setCreateBy(RequestHolder.getCurrentUserId());
        bean.setCreateTime(LocalDateTime.now());
        bean.setUpdateTime(LocalDateTime.now());
        String prepaidRechargeNo = CodeUtil.generateCode2("YJ", redisTemplate, 7);
        bean.setPrepaidRechargeNo(prepaidRechargeNo);
        prepaidRechargeRecordService.save(bean);
        Balance balance = balanceService.getByElderId(dto.getElderId());
        balance.setPrepaidBalance(balance.getPrepaidBalance().add(dto.getRechargeAmount()));
        balanceService.updateById(balance);
    }
}
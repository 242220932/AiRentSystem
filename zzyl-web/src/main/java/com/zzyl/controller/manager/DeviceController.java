package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.DeviceDto;
import com.zzyl.dto.DevicePageQueryDto;
import com.zzyl.entity.Device;
import com.zzyl.service.DeviceService;
import com.zzyl.vo.DevicePropertyStatusVo;
import com.zzyl.vo.DeviceVo;
import com.zzyl.vo.ProductVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@Api(tags = "Iot设备管理")
@RequestMapping("/iot")
public class DeviceController {
    @Autowired
    private DeviceService deviceService;
    @GetMapping("/allProduct")
    public ResponseResult<List<ProductVo>> getAllProducts() {
        List<ProductVo> products = deviceService.getAllProducts();
        return ResponseResult.success(products);
    }
    @GetMapping("/pageQueryDevice")
    public ResponseResult<PageBean<DeviceVo>> pageQueryDevice(DevicePageQueryDto dto){
        PageBean<DeviceVo> deviceVoPageBean = deviceService.pageQueryDevice(dto);
        return ResponseResult.success(deviceVoPageBean);
    }
    @ApiOperation("同步设备列表")
    @PostMapping("/syncProductList")
    public ResponseResult<Void> syncProductList() {
        deviceService.syncDeviceList4Iot();
        return ResponseResult.success();
    }
    @PostMapping("/RegisterDevice")
    public ResponseResult<Void> addDevice(@RequestBody DeviceDto dto) {
        deviceService.addDevice(dto);
        return ResponseResult.success();
    }
    @PostMapping("/QueryThingModelPublished")
    public ResponseResult<Map<String, Object>> queryThingModelPublished(@RequestBody DeviceDto dto) {
        return ResponseResult.success(deviceService.queryThingModelPublished(dto));
    }

    @PostMapping("/QueryDeviceDetail")
    public ResponseResult<Device> getDeviceByIotId(@RequestBody DeviceDto dto) {
        Device device= deviceService.getDeviceByIotId(dto);
        return ResponseResult.success(device);
    }
    @PostMapping("/UpdateDevice")
    public ResponseResult<Void> updateDevice(@RequestBody DeviceDto dto) {
        deviceService.updateDeviceById(dto);
        return ResponseResult.success();
    }
    @DeleteMapping("/DeleteDevice")
    public ResponseResult<Void> deleteDevice(@RequestBody DeviceDto dto) {
        deviceService.deleteDeviceByIotId(dto);
        return ResponseResult.success();
    }
    @ApiOperation("查询设备属性状态值")
    @PostMapping("/QueryDevicePropertyStatus")
    public ResponseResult<List<DevicePropertyStatusVo>> getDevicePropertyStatus(@RequestBody DeviceDto dto) {
        List<DevicePropertyStatusVo> list = deviceService.queryDevicePropertyStatus(dto);
        return ResponseResult.success(list);
    }


}

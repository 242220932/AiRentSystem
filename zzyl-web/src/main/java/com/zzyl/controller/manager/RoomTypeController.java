package com.zzyl.controller.manager;

import com.zzyl.base.ResponseResult;
import com.zzyl.dto.RoomTypeDto;
import com.zzyl.entity.RoomType;
import com.zzyl.service.RoomTypeService;
import com.zzyl.vo.RoomTypeVo;
import io.swagger.annotations.Api;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/roomTypes")
@Api(tags = "房型管理")
public class RoomTypeController {
    @Autowired
    private RoomTypeService roomTypeService;
    @GetMapping
    public ResponseResult<List<RoomType>> getAllRoomType() {
        List<RoomType> roomTypes = roomTypeService.getAllRoomType();
        return ResponseResult.success(roomTypes);
    }
    @PostMapping
    public ResponseResult<Void> addRoomType(@RequestBody RoomTypeDto dto) {
        roomTypeService.addRoonType(dto);
        return ResponseResult.success();
    }



}

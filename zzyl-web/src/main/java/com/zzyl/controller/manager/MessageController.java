package com.zzyl.controller.manager;

import com.zzyl.base.PageBean;
import com.zzyl.base.ResponseResult;
import com.zzyl.dto.MessagePageQueryDto;
import com.zzyl.service.MessageService;
import com.zzyl.vo.MessageReadStatusCountVo;
import com.zzyl.vo.MessageVo;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/message")
@Api(tags = "Message management")
public class MessageController {

    @Autowired
    private MessageService messageService;

    @GetMapping("/pageQuery")
    @ApiOperation("Page query messages")
    public ResponseResult<PageBean<MessageVo>> pageQuery(MessagePageQueryDto dto) {
        return ResponseResult.success(messageService.pageQuery(dto));
    }

    @DeleteMapping("/batchDelete")
    @ApiOperation("Batch delete messages")
    public ResponseResult<Void> batchDelete(@RequestParam List<Long> ids) {
        messageService.batchDelete(ids);
        return ResponseResult.success();
    }

    @DeleteMapping("/allDelete/readStatus/{readStatus}")
    @ApiOperation("Delete messages by read status")
    public ResponseResult<Void> allDelete(@PathVariable String readStatus) {
        messageService.allDelete(readStatus);
        return ResponseResult.success();
    }

    @PutMapping("/allMarkRead")
    @ApiOperation("Mark all messages read")
    public ResponseResult<Void> allMarkRead() {
        messageService.allMarkRead();
        return ResponseResult.success();
    }

    @PutMapping("/batchMarkRead")
    @ApiOperation("Batch mark messages read")
    public ResponseResult<Void> batchMarkRead(@RequestParam List<Long> ids) {
        messageService.batchMarkRead(ids);
        return ResponseResult.success();
    }

    @GetMapping("/countByReadStatus")
    @ApiOperation("Count messages by read status")
    public ResponseResult<MessageReadStatusCountVo> countByReadStatus(MessagePageQueryDto dto) {
        return ResponseResult.success(messageService.countByReadStatus(dto));
    }

    @GetMapping("/queryVoiceNotifyStatus")
    @ApiOperation("Voice notify status")
    public ResponseResult<Integer> queryVoiceNotifyStatus() {
        return ResponseResult.success(messageService.queryVoiceNotifyStatus());
    }

    @PutMapping("/updateVoiceNotifyStatus/{status}")
    @ApiOperation("Voice notify status")
    public ResponseResult<Void> updateVoiceNotifyStatus(@PathVariable Integer status) {
        messageService.updateVoiceNotifyStatus(status);
        return ResponseResult.success();
    }
}

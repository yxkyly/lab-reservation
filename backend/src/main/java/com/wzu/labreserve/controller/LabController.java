package com.wzu.labreserve.controller;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.common.Result;
import com.wzu.labreserve.dto.LabDtos;
import com.wzu.labreserve.service.LabService;
import com.wzu.labreserve.vo.LabVos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "实验室管理", description = "实验室的增删改查")
@RestController
@RequestMapping("/api/labs")
public class LabController {

    private final LabService labService;

    public LabController(LabService labService) {
        this.labService = labService;
    }

    @Operation(summary = "分页查询实验室（支持名称/位置关键字搜索）")
    @GetMapping
    @PreAuthorize("hasAuthority('lab:list')")
    public Result<PageResult<LabVos.LabVO>> page(@RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "10") int size,
                                                 @RequestParam(required = false) String keyword) {
        return Result.ok(labService.page(page, size, keyword));
    }

    @Operation(summary = "查询实验室详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('lab:view')")
    public Result<LabVos.LabVO> get(@PathVariable Long id) {
        return Result.ok(labService.get(id));
    }

    @Operation(summary = "新增实验室")
    @PostMapping
    @PreAuthorize("hasAuthority('lab:create')")
    public Result<LabVos.LabVO> create(@Valid @RequestBody LabDtos.LabSaveRequest request) {
        return Result.ok(labService.create(request));
    }

    @Operation(summary = "修改实验室")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('lab:update')")
    public Result<LabVos.LabVO> update(@PathVariable Long id, @Valid @RequestBody LabDtos.LabSaveRequest request) {
        return Result.ok(labService.update(id, request));
    }

    @Operation(summary = "删除实验室")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('lab:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        labService.delete(id);
        return Result.ok();
    }
}

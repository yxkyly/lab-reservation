package com.wzu.labreserve.controller;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.common.Result;
import com.wzu.labreserve.dto.EquipmentDtos;
import com.wzu.labreserve.service.EquipmentService;
import com.wzu.labreserve.vo.EquipmentVos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "设备管理", description = "设备的增删改查")
@RestController
@RequestMapping("/api/equipments")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @Operation(summary = "分页查询设备（支持名称/编号关键字、所属实验室、状态筛选）")
    @GetMapping
    @PreAuthorize("hasAuthority('equipment:list')")
    public Result<PageResult<EquipmentVos.EquipmentVO>> page(@RequestParam(defaultValue = "0") int page,
                                                             @RequestParam(defaultValue = "10") int size,
                                                             @RequestParam(required = false) String keyword,
                                                             @RequestParam(required = false) Long labId,
                                                             @RequestParam(required = false) String status) {
        return Result.ok(equipmentService.page(page, size, keyword, labId, status));
    }

    @Operation(summary = "查询设备详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('equipment:view')")
    public Result<EquipmentVos.EquipmentVO> get(@PathVariable Long id) {
        return Result.ok(equipmentService.get(id));
    }

    @Operation(summary = "新增设备")
    @PostMapping
    @PreAuthorize("hasAuthority('equipment:create')")
    public Result<EquipmentVos.EquipmentVO> create(@Valid @RequestBody EquipmentDtos.EquipmentSaveRequest request) {
        return Result.ok(equipmentService.create(request));
    }

    @Operation(summary = "修改设备")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('equipment:update')")
    public Result<EquipmentVos.EquipmentVO> update(@PathVariable Long id,
                                                   @Valid @RequestBody EquipmentDtos.EquipmentSaveRequest request) {
        return Result.ok(equipmentService.update(id, request));
    }

    @Operation(summary = "删除设备")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('equipment:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        equipmentService.delete(id);
        return Result.ok();
    }
}

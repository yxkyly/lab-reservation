package com.wzu.labreserve.controller;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.common.Result;
import com.wzu.labreserve.dto.ReservationDtos;
import com.wzu.labreserve.service.ReservationService;
import com.wzu.labreserve.vo.ReservationVos;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag(name = "预约单管理", description = "预约单增删改查、取消、审核、领用、归还（跨角色状态流转）")
@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Operation(summary = "分页查询预约单（支持状态、设备、关键字筛选；普通用户只能看到自己的）")
    @GetMapping
    @PreAuthorize("hasAuthority('reservation:list')")
    public Result<PageResult<ReservationVos.ReservationVO>> page(@RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "10") int size,
                                                                 @RequestParam(required = false) String status,
                                                                 @RequestParam(required = false) Long equipmentId,
                                                                 @RequestParam(required = false) String keyword) {
        return Result.ok(reservationService.page(page, size, status, equipmentId, keyword));
    }

    @Operation(summary = "查询预约单详情")
    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('reservation:view')")
    public Result<ReservationVos.ReservationVO> get(@PathVariable Long id) {
        return Result.ok(reservationService.get(id));
    }

    @Operation(summary = "提交预约申请（状态变为 PENDING 待审核）")
    @PostMapping
    @PreAuthorize("hasAuthority('reservation:create')")
    public Result<ReservationVos.ReservationVO> create(@Valid @RequestBody ReservationDtos.ReservationSaveRequest request) {
        return Result.ok(reservationService.create(request));
    }

    @Operation(summary = "修改本人的待审核预约单")
    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('reservation:update')")
    public Result<ReservationVos.ReservationVO> update(@PathVariable Long id,
                                                       @Valid @RequestBody ReservationDtos.ReservationSaveRequest request) {
        return Result.ok(reservationService.update(id, request));
    }

    @Operation(summary = "删除本人的待审核预约单")
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('reservation:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        reservationService.delete(id);
        return Result.ok();
    }

    @Operation(summary = "取消本人预约单（PENDING/APPROVED → CANCELLED）")
    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('reservation:cancel')")
    public Result<ReservationVos.ReservationVO> cancel(@PathVariable Long id) {
        return Result.ok(reservationService.cancel(id));
    }

    @Operation(summary = "审核预约单（PENDING → APPROVED / REJECTED，实验室老师）")
    @PostMapping("/{id}/audit")
    @PreAuthorize("hasAuthority('reservation:audit')")
    public Result<ReservationVos.ReservationVO> audit(@PathVariable Long id,
                                                      @Valid @RequestBody ReservationDtos.AuditRequest request) {
        return Result.ok(reservationService.audit(id, request));
    }

    @Operation(summary = "办理设备领用（APPROVED → IN_USE，设备管理员）")
    @PostMapping("/{id}/use")
    @PreAuthorize("hasAuthority('reservation:use')")
    public Result<ReservationVos.ReservationVO> use(@PathVariable Long id) {
        return Result.ok(reservationService.use(id));
    }

    @Operation(summary = "办理设备归还（IN_USE → COMPLETED，设备管理员）")
    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('reservation:complete')")
    public Result<ReservationVos.ReservationVO> complete(@PathVariable Long id) {
        return Result.ok(reservationService.complete(id));
    }
}

package com.wzu.labreserve.service.impl;

import com.wzu.labreserve.common.BusinessException;
import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.ReservationDtos;
import com.wzu.labreserve.entity.Equipment;
import com.wzu.labreserve.entity.Lab;
import com.wzu.labreserve.entity.Reservation;
import com.wzu.labreserve.entity.User;
import com.wzu.labreserve.repository.EquipmentRepository;
import com.wzu.labreserve.repository.LabRepository;
import com.wzu.labreserve.repository.ReservationRepository;
import com.wzu.labreserve.repository.UserRepository;
import com.wzu.labreserve.security.SecurityUtils;
import com.wzu.labreserve.service.ReservationService;
import com.wzu.labreserve.vo.ReservationVos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 预约单业务：包含跨角色的状态流转与数据归属校验。
 *
 * 状态流转：
 *   学生提交                → PENDING 待审核
 *   PENDING  → APPROVED / REJECTED   （实验室老师审核）
 *   PENDING / APPROVED → CANCELLED   （申请人本人取消）
 *   APPROVED → IN_USE                （设备管理员办理领用，设备置为 IN_USE）
 *   IN_USE   → COMPLETED             （设备管理员办理归还，设备恢复 AVAILABLE）
 * 其余任何跳转都会被后端拒绝（HTTP 409）。
 */
@Service
@Transactional
public class ReservationServiceImpl implements ReservationService {

    private static final Map<String, String> STATUS_TEXT = Map.of(
            "PENDING", "待审核",
            "APPROVED", "已通过",
            "REJECTED", "已驳回",
            "IN_USE", "使用中",
            "COMPLETED", "已完成",
            "CANCELLED", "已取消");

    private static final Map<String, String> EQUIPMENT_STATUS_TEXT = Map.of(
            "AVAILABLE", "可用",
            "IN_USE", "使用中",
            "MAINTENANCE", "维修中");

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final EquipmentRepository equipmentRepository;
    private final LabRepository labRepository;

    public ReservationServiceImpl(ReservationRepository reservationRepository, UserRepository userRepository,
                                  EquipmentRepository equipmentRepository, LabRepository labRepository) {
        this.reservationRepository = reservationRepository;
        this.userRepository = userRepository;
        this.equipmentRepository = equipmentRepository;
        this.labRepository = labRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<ReservationVos.ReservationVO> page(int page, int size, String status,
                                                         Long equipmentId, String keyword) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 100);
        User me = currentUser();
        // 数据归属：没有审核/领用/归还权限的普通用户只能看到自己的预约单
        Long userId = isStaff() ? null : me.getId();
        Page<Reservation> result = reservationRepository.search(normalize(status), userId, equipmentId,
                normalize(keyword), PageRequest.of(p, s));
        List<ReservationVos.ReservationVO> records = toVOs(result.getContent());
        return new PageResult<>(result.getTotalElements(), p, s, records);
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationVos.ReservationVO get(Long id) {
        Reservation reservation = find(id);
        User me = currentUser();
        if (!reservation.getUserId().equals(me.getId()) && !isStaff()) {
            throw BusinessException.forbidden("无权查看他人的预约单");
        }
        return toVOs(List.of(reservation)).get(0);
    }

    @Override
    public ReservationVos.ReservationVO create(ReservationDtos.ReservationSaveRequest request) {
        User me = currentUser();
        validateTime(request.startTime(), request.endTime());
        Equipment equipment = equipmentRepository.findById(request.equipmentId())
                .orElseThrow(() -> BusinessException.notFound("设备不存在"));
        if ("MAINTENANCE".equals(equipment.getStatus())) {
            throw BusinessException.conflict("设备正在维修中，暂不可预约");
        }
        if (reservationRepository.hasOverlap(equipment.getId(), -1L, request.startTime(), request.endTime())) {
            throw BusinessException.conflict("该设备在所选时间段内已被预约，请更换时间或设备");
        }
        Reservation reservation = new Reservation();
        reservation.setUserId(me.getId());
        reservation.setEquipmentId(equipment.getId());
        reservation.setLabId(equipment.getLabId());
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.endTime());
        reservation.setPurpose(request.purpose().trim());
        reservation.setStatus("PENDING");
        Reservation saved = reservationRepository.save(reservation);
        return toVOs(List.of(saved)).get(0);
    }

    @Override
    public ReservationVos.ReservationVO update(Long id, ReservationDtos.ReservationSaveRequest request) {
        Reservation reservation = find(id);
        checkOwner(reservation, "只能修改自己的预约单");
        if (!"PENDING".equals(reservation.getStatus())) {
            throw BusinessException.conflict("当前状态[" + statusText(reservation.getStatus())
                    + "]不允许修改，只有待审核的预约单可以修改");
        }
        validateTime(request.startTime(), request.endTime());
        Equipment equipment = equipmentRepository.findById(request.equipmentId())
                .orElseThrow(() -> BusinessException.notFound("设备不存在"));
        if ("MAINTENANCE".equals(equipment.getStatus())) {
            throw BusinessException.conflict("设备正在维修中，暂不可预约");
        }
        if (reservationRepository.hasOverlap(equipment.getId(), reservation.getId(),
                request.startTime(), request.endTime())) {
            throw BusinessException.conflict("该设备在所选时间段内已被预约，请更换时间或设备");
        }
        reservation.setEquipmentId(equipment.getId());
        reservation.setLabId(equipment.getLabId());
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.endTime());
        reservation.setPurpose(request.purpose().trim());
        return toVOs(List.of(reservationRepository.save(reservation))).get(0);
    }

    @Override
    public void delete(Long id) {
        Reservation reservation = find(id);
        checkOwner(reservation, "只能删除自己的预约单");
        if (!"PENDING".equals(reservation.getStatus())) {
            throw BusinessException.conflict("当前状态[" + statusText(reservation.getStatus())
                    + "]不允许删除，只有待审核的预约单可以删除");
        }
        reservationRepository.delete(reservation);
    }

    @Override
    public ReservationVos.ReservationVO cancel(Long id) {
        Reservation reservation = find(id);
        checkOwner(reservation, "只能取消自己的预约单");
        String status = reservation.getStatus();
        if (!"PENDING".equals(status) && !"APPROVED".equals(status)) {
            throw BusinessException.conflict("当前状态[" + statusText(status)
                    + "]不允许取消，只有待审核或已通过的预约单可以取消");
        }
        reservation.setStatus("CANCELLED");
        return toVOs(List.of(reservationRepository.save(reservation))).get(0);
    }

    @Override
    public ReservationVos.ReservationVO audit(Long id, ReservationDtos.AuditRequest request) {
        Reservation reservation = find(id);
        if (!"PENDING".equals(reservation.getStatus())) {
            throw BusinessException.conflict("当前状态[" + statusText(reservation.getStatus())
                    + "]不允许审核，只有待审核的预约单可以审核");
        }
        reservation.setStatus(Boolean.TRUE.equals(request.approved()) ? "APPROVED" : "REJECTED");
        reservation.setReviewerId(currentUser().getId());
        reservation.setReviewComment(request.comment() == null ? null : request.comment().trim());
        reservation.setReviewTime(LocalDateTime.now());
        return toVOs(List.of(reservationRepository.save(reservation))).get(0);
    }

    @Override
    public ReservationVos.ReservationVO use(Long id) {
        Reservation reservation = find(id);
        if (!"APPROVED".equals(reservation.getStatus())) {
            throw BusinessException.conflict("当前状态[" + statusText(reservation.getStatus())
                    + "]不允许领用，只有已通过的预约单可以办理领用");
        }
        Equipment equipment = equipmentRepository.findById(reservation.getEquipmentId())
                .orElseThrow(() -> BusinessException.notFound("预约的设备不存在"));
        if (!"AVAILABLE".equals(equipment.getStatus())) {
            throw BusinessException.conflict("设备当前状态为[" + equipmentStatusText(equipment.getStatus())
                    + "]，无法办理领用");
        }
        equipment.setStatus("IN_USE");
        reservation.setStatus("IN_USE");
        equipmentRepository.save(equipment);
        return toVOs(List.of(reservationRepository.save(reservation))).get(0);
    }

    @Override
    public ReservationVos.ReservationVO complete(Long id) {
        Reservation reservation = find(id);
        if (!"IN_USE".equals(reservation.getStatus())) {
            throw BusinessException.conflict("当前状态[" + statusText(reservation.getStatus())
                    + "]不允许归还，只有使用中的预约单可以办理归还");
        }
        Equipment equipment = equipmentRepository.findById(reservation.getEquipmentId())
                .orElseThrow(() -> BusinessException.notFound("预约的设备不存在"));
        equipment.setStatus("AVAILABLE");
        reservation.setStatus("COMPLETED");
        equipmentRepository.save(equipment);
        return toVOs(List.of(reservationRepository.save(reservation))).get(0);
    }

    // ------------------------------------------------------------------
    // 内部辅助方法
    // ------------------------------------------------------------------

    private Reservation find(Long id) {
        return reservationRepository.findById(id).orElseThrow(() -> BusinessException.notFound("预约单不存在"));
    }

    private User currentUser() {
        return userRepository.findByUsername(SecurityUtils.currentUsername())
                .orElseThrow(() -> BusinessException.unauthorized("登录用户不存在"));
    }

    /** 是否具备“查看全部预约单”的工作角色（实验室老师 / 设备管理员 / 超级管理员） */
    private boolean isStaff() {
        return SecurityUtils.hasAnyAuthority("reservation:audit", "reservation:use", "reservation:complete");
    }

    private void checkOwner(Reservation reservation, String message) {
        User me = currentUser();
        if (!reservation.getUserId().equals(me.getId())) {
            throw BusinessException.forbidden(message);
        }
    }

    private void validateTime(LocalDateTime start, LocalDateTime end) {
        if (!end.isAfter(start)) {
            throw BusinessException.badRequest("结束时间必须晚于开始时间");
        }
        if (!start.isAfter(LocalDateTime.now())) {
            throw BusinessException.badRequest("开始时间必须晚于当前时间");
        }
    }

    private static String statusText(String status) {
        return STATUS_TEXT.getOrDefault(status, status);
    }

    private static String equipmentStatusText(String status) {
        return EQUIPMENT_STATUS_TEXT.getOrDefault(status, status);
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private List<ReservationVos.ReservationVO> toVOs(List<Reservation> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Set<Long> userIds = new HashSet<>();
        Set<Long> equipmentIds = new HashSet<>();
        Set<Long> labIds = new HashSet<>();
        for (Reservation r : list) {
            userIds.add(r.getUserId());
            if (r.getReviewerId() != null) {
                userIds.add(r.getReviewerId());
            }
            equipmentIds.add(r.getEquipmentId());
            labIds.add(r.getLabId());
        }
        Map<Long, User> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        Map<Long, Equipment> equipments = equipmentRepository.findAllById(equipmentIds).stream()
                .collect(Collectors.toMap(Equipment::getId, e -> e));
        Map<Long, Lab> labs = labRepository.findAllById(labIds).stream()
                .collect(Collectors.toMap(Lab::getId, l -> l));
        List<ReservationVos.ReservationVO> result = new ArrayList<>();
        for (Reservation r : list) {
            User applicant = users.get(r.getUserId());
            User reviewer = r.getReviewerId() == null ? null : users.get(r.getReviewerId());
            Equipment equipment = equipments.get(r.getEquipmentId());
            Lab lab = labs.get(r.getLabId());
            result.add(new ReservationVos.ReservationVO(
                    r.getId(),
                    r.getUserId(),
                    applicant == null ? null : applicant.getUsername(),
                    applicant == null ? null : applicant.getNickname(),
                    r.getEquipmentId(),
                    equipment == null ? null : equipment.getCode(),
                    equipment == null ? null : equipment.getName(),
                    r.getLabId(),
                    lab == null ? null : lab.getName(),
                    r.getStartTime(),
                    r.getEndTime(),
                    r.getPurpose(),
                    r.getStatus(),
                    statusText(r.getStatus()),
                    r.getReviewerId(),
                    reviewer == null ? null : (reviewer.getNickname() == null ? reviewer.getUsername() : reviewer.getNickname()),
                    r.getReviewComment(),
                    r.getReviewTime(),
                    r.getCreatedAt(),
                    r.getUpdatedAt()));
        }
        return result;
    }
}

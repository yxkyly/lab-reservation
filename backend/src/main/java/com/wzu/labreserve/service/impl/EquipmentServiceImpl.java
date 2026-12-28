package com.wzu.labreserve.service.impl;

import com.wzu.labreserve.common.BusinessException;
import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.EquipmentDtos;
import com.wzu.labreserve.entity.Equipment;
import com.wzu.labreserve.entity.Lab;
import com.wzu.labreserve.repository.EquipmentRepository;
import com.wzu.labreserve.repository.LabRepository;
import com.wzu.labreserve.repository.ReservationRepository;
import com.wzu.labreserve.service.EquipmentService;
import com.wzu.labreserve.vo.EquipmentVos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final LabRepository labRepository;
    private final ReservationRepository reservationRepository;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository, LabRepository labRepository,
                                ReservationRepository reservationRepository) {
        this.equipmentRepository = equipmentRepository;
        this.labRepository = labRepository;
        this.reservationRepository = reservationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<EquipmentVos.EquipmentVO> page(int page, int size, String keyword, Long labId, String status) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 100);
        Page<Equipment> result = equipmentRepository.search(normalize(keyword), labId, normalize(status),
                PageRequest.of(p, s, Sort.by(Sort.Direction.ASC, "id")));
        List<Equipment> content = result.getContent();
        Set<Long> labIds = content.stream().map(Equipment::getLabId).collect(Collectors.toSet());
        java.util.Map<Long, String> labNames = labRepository.findAllById(labIds).stream()
                .collect(Collectors.toMap(Lab::getId, Lab::getName));
        List<EquipmentVos.EquipmentVO> records = content.stream()
                .map(e -> toVO(e, labNames.getOrDefault(e.getLabId(), null)))
                .toList();
        return new PageResult<>(result.getTotalElements(), p, s, records);
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentVos.EquipmentVO get(Long id) {
        Equipment equipment = find(id);
        String labName = labRepository.findById(equipment.getLabId()).map(Lab::getName).orElse(null);
        return toVO(equipment, labName);
    }

    @Override
    public EquipmentVos.EquipmentVO create(EquipmentDtos.EquipmentSaveRequest request) {
        Lab lab = labRepository.findById(request.labId())
                .orElseThrow(() -> BusinessException.badRequest("所属实验室不存在"));
        String code = request.code().trim();
        if (equipmentRepository.existsByCode(code)) {
            throw BusinessException.conflict("设备编号已存在");
        }
        Equipment equipment = new Equipment();
        equipment.setLabId(lab.getId());
        equipment.setCode(code);
        equipment.setName(request.name().trim());
        equipment.setModel(request.model());
        equipment.setStatus(request.status() == null || request.status().isBlank() ? "AVAILABLE" : request.status());
        return toVO(equipmentRepository.save(equipment), lab.getName());
    }

    @Override
    public EquipmentVos.EquipmentVO update(Long id, EquipmentDtos.EquipmentSaveRequest request) {
        Equipment equipment = find(id);
        Lab lab = labRepository.findById(request.labId())
                .orElseThrow(() -> BusinessException.badRequest("所属实验室不存在"));
        String code = request.code().trim();
        if (equipmentRepository.existsByCodeAndIdNot(code, id)) {
            throw BusinessException.conflict("设备编号已存在");
        }
        if ("IN_USE".equals(equipment.getStatus()) && request.status() != null) {
            throw BusinessException.conflict("设备正在使用中，无法修改设备状态");
        }
        equipment.setLabId(lab.getId());
        equipment.setCode(code);
        equipment.setName(request.name().trim());
        equipment.setModel(request.model());
        if (request.status() != null && !request.status().isBlank()) {
            equipment.setStatus(request.status());
        }
        return toVO(equipmentRepository.save(equipment), lab.getName());
    }

    @Override
    public void delete(Long id) {
        Equipment equipment = find(id);
        if (reservationRepository.existsByEquipmentId(id)) {
            throw BusinessException.conflict("该设备存在预约记录，无法删除");
        }
        equipmentRepository.delete(equipment);
    }

    private Equipment find(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> BusinessException.notFound("设备不存在"));
    }

    private EquipmentVos.EquipmentVO toVO(Equipment e, String labName) {
        return new EquipmentVos.EquipmentVO(e.getId(), e.getLabId(), labName, e.getCode(), e.getName(),
                e.getModel(), e.getStatus(), e.getCreatedAt(), e.getUpdatedAt());
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

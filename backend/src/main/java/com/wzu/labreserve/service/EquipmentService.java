package com.wzu.labreserve.service;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.EquipmentDtos;
import com.wzu.labreserve.vo.EquipmentVos;

public interface EquipmentService {

    PageResult<EquipmentVos.EquipmentVO> page(int page, int size, String keyword, Long labId, String status);

    EquipmentVos.EquipmentVO get(Long id);

    EquipmentVos.EquipmentVO create(EquipmentDtos.EquipmentSaveRequest request);

    EquipmentVos.EquipmentVO update(Long id, EquipmentDtos.EquipmentSaveRequest request);

    void delete(Long id);
}

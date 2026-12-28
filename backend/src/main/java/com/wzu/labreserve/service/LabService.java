package com.wzu.labreserve.service;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.LabDtos;
import com.wzu.labreserve.vo.LabVos;

public interface LabService {

    PageResult<LabVos.LabVO> page(int page, int size, String keyword);

    LabVos.LabVO get(Long id);

    LabVos.LabVO create(LabDtos.LabSaveRequest request);

    LabVos.LabVO update(Long id, LabDtos.LabSaveRequest request);

    void delete(Long id);
}

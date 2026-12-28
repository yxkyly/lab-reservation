package com.wzu.labreserve.service;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.ReservationDtos;
import com.wzu.labreserve.vo.ReservationVos;

public interface ReservationService {

    PageResult<ReservationVos.ReservationVO> page(int page, int size, String status, Long equipmentId, String keyword);

    ReservationVos.ReservationVO get(Long id);

    ReservationVos.ReservationVO create(ReservationDtos.ReservationSaveRequest request);

    ReservationVos.ReservationVO update(Long id, ReservationDtos.ReservationSaveRequest request);

    void delete(Long id);

    ReservationVos.ReservationVO cancel(Long id);

    ReservationVos.ReservationVO audit(Long id, ReservationDtos.AuditRequest request);

    ReservationVos.ReservationVO use(Long id);

    ReservationVos.ReservationVO complete(Long id);
}

package com.wzu.labreserve.service.impl;

import com.wzu.labreserve.common.BusinessException;
import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.LabDtos;
import com.wzu.labreserve.entity.Lab;
import com.wzu.labreserve.repository.EquipmentRepository;
import com.wzu.labreserve.repository.LabRepository;
import com.wzu.labreserve.repository.ReservationRepository;
import com.wzu.labreserve.service.LabService;
import com.wzu.labreserve.vo.LabVos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class LabServiceImpl implements LabService {

    private final LabRepository labRepository;
    private final EquipmentRepository equipmentRepository;
    private final ReservationRepository reservationRepository;

    public LabServiceImpl(LabRepository labRepository, EquipmentRepository equipmentRepository,
                          ReservationRepository reservationRepository) {
        this.labRepository = labRepository;
        this.equipmentRepository = equipmentRepository;
        this.reservationRepository = reservationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<LabVos.LabVO> page(int page, int size, String keyword) {
        int p = Math.max(page, 0);
        int s = Math.min(Math.max(size, 1), 100);
        Page<Lab> result = labRepository.search(normalize(keyword),
                PageRequest.of(p, s, Sort.by(Sort.Direction.ASC, "id")));
        List<LabVos.LabVO> records = result.getContent().stream().map(this::toVO).toList();
        return new PageResult<>(result.getTotalElements(), p, s, records);
    }

    @Override
    @Transactional(readOnly = true)
    public LabVos.LabVO get(Long id) {
        return toVO(find(id));
    }

    @Override
    public LabVos.LabVO create(LabDtos.LabSaveRequest request) {
        String name = request.name().trim();
        if (labRepository.existsByName(name)) {
            throw BusinessException.conflict("实验室名称已存在");
        }
        Lab lab = new Lab();
        lab.setName(name);
        lab.setLocation(request.location().trim());
        lab.setCapacity(request.capacity());
        lab.setDescription(request.description());
        return toVO(labRepository.save(lab));
    }

    @Override
    public LabVos.LabVO update(Long id, LabDtos.LabSaveRequest request) {
        Lab lab = find(id);
        String name = request.name().trim();
        if (labRepository.existsByNameAndIdNot(name, id)) {
            throw BusinessException.conflict("实验室名称已存在");
        }
        lab.setName(name);
        lab.setLocation(request.location().trim());
        lab.setCapacity(request.capacity());
        lab.setDescription(request.description());
        return toVO(labRepository.save(lab));
    }

    @Override
    public void delete(Long id) {
        Lab lab = find(id);
        if (equipmentRepository.existsByLabId(id)) {
            throw BusinessException.conflict("该实验室下还有设备，无法删除");
        }
        if (reservationRepository.existsByLabId(id)) {
            throw BusinessException.conflict("该实验室下还有预约记录，无法删除");
        }
        labRepository.delete(lab);
    }

    private Lab find(Long id) {
        return labRepository.findById(id).orElseThrow(() -> BusinessException.notFound("实验室不存在"));
    }

    private LabVos.LabVO toVO(Lab lab) {
        return new LabVos.LabVO(lab.getId(), lab.getName(), lab.getLocation(), lab.getCapacity(),
                lab.getDescription(), lab.getCreatedAt(), lab.getUpdatedAt());
    }

    private static String normalize(String keyword) {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }
}

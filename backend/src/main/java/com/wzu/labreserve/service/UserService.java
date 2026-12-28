package com.wzu.labreserve.service;

import com.wzu.labreserve.common.PageResult;
import com.wzu.labreserve.dto.UserDtos;
import com.wzu.labreserve.vo.UserVos;

public interface UserService {

    PageResult<UserVos.UserVO> page(int page, int size, String keyword, Integer status);

    UserVos.UserVO get(Long id);

    UserVos.UserVO create(UserDtos.UserCreateRequest request);

    UserVos.UserVO update(Long id, UserDtos.UserUpdateRequest request);

    void delete(Long id);

    UserVos.UserVO updateStatus(Long id, UserDtos.StatusRequest request);

    UserVos.UserVO assignRoles(Long id, UserDtos.AssignRolesRequest request);
}

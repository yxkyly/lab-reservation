package com.wzu.labreserve.common;

import java.util.List;

/**
 * 分页返回结构
 */
public record PageResult<T>(long total, int page, int size, List<T> records) {
}

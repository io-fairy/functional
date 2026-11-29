/*
 * Copyright (C) 2021 iofairy, <https://github.com/io-fairy/functional>
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.iofairy.si;

import java.util.List;

/**
 * Filter for pipeline syntax of string interpolation. <br>
 * 字符串插值（管道语法）的过滤器。
 * <p>
 * <b>Examples:</b>
 * <blockquote><pre>{@code
 * SI.registerGlobalFilter("mask", (value, args) -> S.mask(value.toString(), 3, 4));
 * }</pre></blockquote>
 *
 *
 * @since 0.7.0
 */
@FunctionalInterface
public interface SIFilter {

    /**
     * Applies the filter to the value.
     *
     * <p>
     * Note: the value passed in will never be {@code null} (null values skip the whole filter chain).
     * If the value cannot be processed by this filter, you can return it as-is (lenient),
     * or throw a {@link RuntimeException} to signal the failure.
     * </p>
     * <br>
     * 针对值应用的过滤器。<br>
     * 注意：传入的值不会为 {@code null}（null 值会跳过整条过滤器链）。
     * 若过滤器无法处理该值，可以直接原样返回（宽容策略），也可以抛出 {@link RuntimeException} 表示失败。
     *
     * @param value the value to be filtered. It will never be {@code null}. 待过滤的值，不会为 {@code null}
     * @param args  the arguments of the filter, e.g. {@code num('#,##0.00')} → {@code ["#,##0.00"]}. 过滤器参数
     * @return the filtered value. 过滤后的值
     */
    Object apply(Object value, List<String> args);

}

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
package com.iofairy.except;

/**
 * Signals that the value cannot be converted to the type expected by a conversion filter
 * ({@code dt}, {@code num}, {@code currency}) during string interpolation with the pipeline syntax.
 * <p>
 * This is an internal signal exception: the filter chain will re-throw it when
 * {@code enableFilterConvertException} is enabled (strict mode), or treat the value as-is
 * (lenient mode, the default) when disabled. Custom conversion filters can also throw this
 * exception to participate in the lenient/strict mechanism. <br><br>
 * 字符串插值（管道语法）时，值无法转换为转换型过滤器（{@code dt}、{@code num}、{@code currency}）所期望的类型，则抛出此异常<br>
 * 这是一个内部信号异常：当 {@code enableFilterConvertException} 开启时（严格模式），过滤器链会将其重新抛出；
 * 关闭时（宽容模式，默认），过滤器链会按原样传递该值。
 * 自定义的转换型过滤器也可抛出此异常，以参与宽容/严格模式的处理机制。
 *
 * @since 0.7.0
 */
public class FilterConvertException extends BaseRuntimeException {
    private static final long serialVersionUID = 656057297L;


    /**
     * Constructs an {@code FilterConvertException} with {@code null}
     * as its error detail message.
     */
    public FilterConvertException() {
        super();
    }

    /**
     * Constructs a {@code FilterConvertException} <br>
     * <b>Examples:</b>
     * <blockquote><pre>{@code
     * try {
     *     throw new FilterConvertException("The value `${value}` cannot be converted to a number by the filter `${filterName}`. ", "'abc'", "num");
     * } catch (Exception e) {
     *     assertEquals(e.getMessage(), "The value `'abc'` cannot be converted to a number by the filter `num`. ");
     * }
     * }</pre></blockquote>
     *
     * @param msgTemplate message template. It is recommended to use any one of <b>{@code ${0}}</b> or <b>{@code ${?}}</b> or <b>{@code ${…}}</b>
     *                    or <b>{@code ${_}}</b> or <b>meaningful names</b> as placeholders
     * @param args        arguments use to fill placeholder
     */
    public FilterConvertException(String msgTemplate, Object... args) {
        super(msgTemplate, args);
    }

    public FilterConvertException(Throwable cause, String msgTemplate, Object... args) {
        super(cause, msgTemplate, args);
    }

    public FilterConvertException(Throwable cause) {
        super(cause);
    }

    @Override
    public FilterConvertException setCode(String code) {
        this.code = code;
        return this;
    }
}

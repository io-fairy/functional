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
 * No filter was found during string interpolation, will throw {@code UndefinedFilterException}. <br>
 * 字符串插值时（管道语法），未找到对应的过滤器，则抛出此异常
 *
 * @since 0.7.0
 */
public class UndefinedFilterException extends BaseRuntimeException {
    private static final long serialVersionUID = 656057296L;


    /**
     * Constructs an {@code UndefinedFilterException} with {@code null}
     * as its error detail message.
     */
    public UndefinedFilterException() {
        super();
    }

    /**
     * Constructs a {@code UndefinedFilterException} <br>
     * <b>Examples:</b>
     * <blockquote><pre>{@code
     * try {
     *     throw new UndefinedFilterException("Cannot resolve filter `${filterName}` in \"${sourceString}\". ", "unknownFilter", "${name | unknownFilter}");
     * } catch (Exception e) {
     *     assertEquals(e.getMessage(), "Cannot resolve filter `unknownFilter` in \"${name | unknownFilter}\". ");
     * }
     * }</pre></blockquote>
     *
     * @param msgTemplate message template. It is recommended to use any one of <b>{@code ${0}}</b> or <b>{@code ${?}}</b> or <b>{@code ${…}}</b>
     *                    or <b>{@code ${_}}</b> or <b>meaningful names</b> as placeholders
     * @param args        arguments use to fill placeholder
     */
    public UndefinedFilterException(String msgTemplate, Object... args) {
        super(msgTemplate, args);
    }

    public UndefinedFilterException(Throwable cause, String msgTemplate, Object... args) {
        super(cause, msgTemplate, args);
    }

    public UndefinedFilterException(Throwable cause) {
        super(cause);
    }

    @Override
    public UndefinedFilterException setCode(String code) {
        this.code = code;
        return this;
    }
}

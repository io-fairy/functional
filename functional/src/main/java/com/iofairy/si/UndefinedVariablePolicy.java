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

/**
 * Undefined variable policy for string interpolation. <br>
 * 字符串插值时，变量（占位符）未定义（缺失）时的处理策略。
 * <p>
 * 无论何种策略，只要占位符指定了<b>冒号默认值</b>（如 <code>${name: N/A}</code> 中的 <code>N/A</code>），
 * 变量缺失时均<b>优先使用冒号默认值</b>，不会抛出异常。策略仅约束
 * "变量缺失<b>且</b>未指定冒号默认值" 时的行为。
 * </p>
 *
 * @see SI#setUndefinedVariablePolicy(UndefinedVariablePolicy)
 * @see SI#setUndefinedVariableValue(String)
 * @see SI#setGlobalUndefinedVariablePolicy(UndefinedVariablePolicy)
 * @see SI#setGlobalUndefinedVariableValue(String)
 * @since 0.7.0
 */
public enum UndefinedVariablePolicy {
    /**
     * Keep the original placeholder text unchanged (e.g. outputs <code>${name}</code>). <b>默认策略</b>
     */
    KEEP,
    /**
     * Replace with the configured undefined-variable value (configured by {@link SI#setUndefinedVariableValue(String)}
     * or {@link SI#setGlobalUndefinedVariableValue(String)}, empty string <code>""</code> if not configured). <br>
     * 使用缺失默认值替换（由 {@link SI#setUndefinedVariableValue(String)} 或
     * {@link SI#setGlobalUndefinedVariableValue(String)} 配置，未配置时为空字符串 <code>""</code>）。
     */
    DEFAULT,
    /**
     * Throw an {@link com.iofairy.except.UndefinedVariableException}. <br>
     * 抛出 {@link com.iofairy.except.UndefinedVariableException} 异常。
     */
    EXCEPTION
}

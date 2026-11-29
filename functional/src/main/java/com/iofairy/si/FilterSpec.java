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

import java.util.Collections;
import java.util.List;

/**
 * Filter spec in pipeline syntax. <br>
 * 管道语法中的过滤器规格（过滤器名 + 参数列表）。
 * <p>
 * e.g. {@code upper}, {@code num('#,##0.00')}, {@code replace('a', 'b')}
 * </p>
 *
 * @since 0.7.0
 */
public class FilterSpec {
    /**
     * 过滤器名
     */
    final String name;
    /**
     * 过滤器参数列表
     */
    final List<String> args;

    public FilterSpec(String name) {
        this(name, Collections.emptyList());
    }

    public FilterSpec(String name, List<String> args) {
        this.name = name;
        this.args = args == null ? Collections.emptyList() : Collections.unmodifiableList(args);
    }

    public String getName() {
        return name;
    }

    public List<String> getArgs() {
        return args;
    }

    @Override
    public String toString() {
        return "FilterSpec{" +
                "name='" + name + '\'' +
                ", args=" + args +
                '}';
    }
}

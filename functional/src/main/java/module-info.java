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

module iofairy.functional {
    requires transitive java.logging;
    requires transitive java.sql;

    exports com.iofairy.annos;
    exports com.iofairy.base;
    exports com.iofairy.except;
    exports com.iofairy.except.ai;
    exports com.iofairy.fp;
    exports com.iofairy.id;
    exports com.iofairy.lambda;
    exports com.iofairy.os;
    exports com.iofairy.pattern;
    exports com.iofairy.pattern.mapping;
    exports com.iofairy.pattern.matcher;
    exports com.iofairy.pattern.type;
    exports com.iofairy.range;
    exports com.iofairy.si;
    exports com.iofairy.string;
    exports com.iofairy.tcf;
    exports com.iofairy.time;
    exports com.iofairy.top;
    exports com.iofairy.top.base;
    exports com.iofairy.tuple;
    exports com.iofairy.validator;

}
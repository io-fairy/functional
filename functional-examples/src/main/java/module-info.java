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
module functional.example {
    requires iofairy.functional;
    requires java.sql;
    requires jmh.core;

    /*
     JMH runner uses reflection to instantiate the generated *_jmhTest classes
     (compiled from target/generated-sources/annotations into this package).
     Export it only to jmh.core (automatic module name of jmh-core). <br>
     将 JMH 注解处理器生成的包定向导出给 jmh.core，供运行时反射实例化。
     */
    exports com.iofairy.example.benchmark.jmh_generated to jmh.core;
}

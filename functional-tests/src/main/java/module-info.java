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
/**
 * Main module descriptor for the test artifact. <br>
 * 测试模块的 main module 描述符。
 * <p>
 * maven-compiler-plugin requires a main module descriptor when the test sources
 * declare one (module {@code functional.test} in {@code src/test/java}). This
 * artifact is never published (deploy/install skipped), so an empty descriptor
 * with a different module name is enough to satisfy the plugin. <br>
 * maven-compiler-plugin 要求：测试源码声明了 module 描述符时，main 也必须有。
 * 本模块不会发布（deploy/install 均已跳过），因此用一个不同名的空描述符满足插件要求即可。
 * </p>
 */
module functional.test.main {
}

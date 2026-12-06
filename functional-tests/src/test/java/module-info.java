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
 * @author GG
 */
module functional.test {
    requires iofairy.functional;
    requires org.junit.jupiter.api;
    requires org.junit.jupiter.params;
    requires java.sql;

    exports com.iofairy.test to org.junit.platform.commons;
    exports com.iofairy.test.nullpattern to org.junit.platform.commons;
    exports com.iofairy.test.time to org.junit.platform.commons;
    exports com.iofairy.test.si to org.junit.platform.commons;
    opens com.iofairy.test.si to org.junit.platform.commons;
    opens com.iofairy.test.time to org.junit.platform.commons;
    opens com.iofairy.test to org.junit.platform.commons;
    opens com.iofairy.test.nullpattern to org.junit.platform.commons;

}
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
package com.iofairy.example.string;

import com.iofairy.string.CaseAutoConverter;
import com.iofairy.string.CaseMapConverter;

import java.util.HashMap;
import java.util.Map;

import static com.iofairy.string.CaseConverter.*;
import static com.iofairy.string.StringCase.*;

/**
 * Case Demo: naming-style conversion (camelCase, snake_case, kebab-case ...)
 * with static conversion, auto converter and mapping converter.
 *
 * @author GG
 * @since 0.7.1
 */
public class CaseDemo {
    public static void main(String[] args) {
        System.out.println(">>>>> convert (between named styles) <<<<<");
        System.out.println("UC_LC 'aBcDeF':        " + UC_LC.convert("aBcDeF"));
        System.out.println("LC_UC 'aBcDeF':        " + LC_UC.convert("aBcDeF"));
        System.out.println("UC_LU 'aBcDeF':        " + UC_LU.convert("aBcDeF"));
        System.out.println("US_LC 'hello_World':   " + US_LC.convert("hello_World"));
        System.out.println("UH_LC 'hello-World':   " + UH_LC.convert("hello-World"));
        System.out.println("LC_UH 'helloWorld':    " + LC_UH.convert("helloWorld"));
        System.out.println("LU_US 'HelloWorld':    " + LU_US.convert("HelloWorld"));

        System.out.println(">>>>> CaseAutoConverter (auto detect source style) <<<<<");
        CaseAutoConverter toUpperHyphen = CaseAutoConverter.of(UPPER_HYPHEN);
        System.out.println("'helloWorld' -> UPPER_HYPHEN: " + toUpperHyphen.convert("helloWorld"));
        System.out.println("'hello_world' -> UPPER_HYPHEN: " + toUpperHyphen.convert("hello_world"));
        CaseAutoConverter toLowerUnderscore = CaseAutoConverter.of(LOWER_UNDERSCORE);
        System.out.println("'HelloWorld' -> LOWER_UNDERSCORE: " + toLowerUnderscore.convert("HelloWorld"));

        System.out.println(">>>>> CaseMapConverter (custom mapping table) <<<<<");
        Map<String, String> mapping = new HashMap<>();
        mapping.put("hello World", "helloWorld");
        mapping.put("hello_World", "helloWorld");
        CaseMapConverter caseMap = CaseMapConverter.of(mapping, false);
        System.out.println("'hello World' -> " + caseMap.convert("hello World"));
        System.out.println("'hello_World' -> " + caseMap.convert("hello_World"));
    }
}

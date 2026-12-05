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

import com.iofairy.string.Identifier;

import java.util.Arrays;

/**
 * Identifier Demo: validate Java-style identifiers with configurable rules
 * (keyword exclusion, Chinese chars, custom reserved words).
 *
 * @author GG
 * @since 0.7.1
 */
public class IdentifierDemo {
    public static void main(String[] args) {
        System.out.println(">>>>> Identifier.isValidIdentifier <<<<<");
        String[] samples = {"1kfdsalkj", "_lkjfdsa232$_", "_lkjfdsa中文232$_", "_lkjfdsa232中文_", "public"};

        for (String s : samples) {
            System.out.println("'" + s + "'"
                    + "  default: " + Identifier.isValidIdentifier(s)
                    + "  chinese: " + Identifier.isValidIdentifier(s, true)
                    + "  chinese+$: " + Identifier.isValidIdentifier(s, true, true)
                    + "  keywords: " + Identifier.isValidIdentifier(s, false, false, Arrays.asList("assert", "public")));
        }
    }
}

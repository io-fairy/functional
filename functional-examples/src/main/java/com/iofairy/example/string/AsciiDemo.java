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

import com.iofairy.string.Ascii;
import com.iofairy.top.G;

/**
 * Ascii Demo: ASCII-only case conversion (non-ASCII chars are kept as-is)
 * and case counting.
 *
 * @author GG
 * @since 0.7.1
 */
public class AsciiDemo {
    public static void main(String[] args) {
        System.out.println(">>>>> toUpper / toLower (ASCII only) <<<<<");
        String s = "toUpperFirstCharABCDEFG";
        System.out.println("toLower: " + Ascii.toLower(s));
        System.out.println("toUpper: " + Ascii.toUpper(s));

        System.out.println(">>>>> toUpperFirstChar / toLowerFirstChar <<<<<");
        System.out.println("toUpperFirstChar: " + Ascii.toUpperFirstChar("helloWorld"));
        System.out.println("toLowerFirstChar: " + Ascii.toLowerFirstChar("HelloWorld"));

        System.out.println(">>>>> countCases [lower, upper, ascii] <<<<<");
        System.out.println("'$%^678 AblkjAE hhByyZ': " + G.toString(Ascii.countCases("$%^678 AblkjAE hhByyZ")));
        System.out.println("'$%^678中Ablkj文AEhhB字y符yZ': " + G.toString(Ascii.countCases("$%^678中Ablkj文AEhhB字y符yZ")));
    }
}

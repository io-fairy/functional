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
package com.iofairy.example.base;

import com.iofairy.base.*;

/**
 * Base Demo: semantic constant classes — expressive alternatives to magic
 * values (true/false, 0/1, empty string, NaN, infinity ...).
 *
 * @author GG
 * @since 0.7.1
 */
public class BaseDemo {
    public static void main(String[] args) {
        System.out.println(">>>>> boolean-like constants <<<<<");
        System.out.println("True.TRUE.value:  " + True.TRUE.value);
        System.out.println("False.FALSE.value: " + False.FALSE.value);
        System.out.println("Yes.YES.value:    " + Yes.YES.value);
        System.out.println("No.NO.value:      " + No.NO.value);

        System.out.println(">>>>> number-like constants <<<<<");
        System.out.println("Zero.ZERO.value:  " + Zero.ZERO.value);
        System.out.println("One.ONE.value:    " + One.ONE.value);
        System.out.println("NaN.NAN.value:    " + NaN.NAN.value);
        System.out.println("Infinity.INFINITY.positiveInfinity: " + Infinity.INFINITY.positiveInfinity);
        System.out.println("Infinity.INFINITY.negativeInfinity: " + Infinity.INFINITY.negativeInfinity);

        System.out.println(">>>>> other semantic constants <<<<<");
        System.out.println("Empty.EMPTY.value: '" + Empty.EMPTY.value + "'");
        System.out.println("Top.Nul.NUL.value (code point): " + (int) Top.Nul.NUL.value);
        System.out.println("Null.NULL:   " + Null.NULL);
        System.out.println("Undefined.UNDEFINED: " + Undefined.UNDEFINED);
    }
}

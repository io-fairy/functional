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
package com.iofairy.example.top;

import com.iofairy.top.G;
import com.iofairy.top.O;
import com.iofairy.top.S;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Global Demo: G (global object utilities), S (string utilities) and
 * O (number comparison).
 *
 * @author GG
 * @since 0.7.1
 */
public class GlobalDemo {
    public static void main(String[] args) {
        emptyAndNull();
        System.out.println("============================================================");
        dtString();
        System.out.println("============================================================");
        toStringDemo();
        System.out.println("============================================================");
        numberCompare();
    }

    static void emptyAndNull() {
        System.out.println(">>>>> G / S empty & null checks <<<<<");
        String s1 = "";
        String s2 = "abcd";
        String s3 = null;
        String[] ss1 = new String[]{};
        Map<Object, Object> map = Collections.emptyMap();

        System.out.println("G.isEmpty(s1): " + G.isEmpty(s1));
        System.out.println("G.isEmpty(s2): " + G.isEmpty(s2));
        System.out.println("G.isEmpty(ss1): " + G.isEmpty(ss1));
        System.out.println("G.isEmpty(map): " + G.isEmpty(map));
        System.out.println("G.hasNull(s1, s2, s3): " + G.hasNull(s1, s2, s3));
        System.out.println("G.allNull(s3): " + G.allNull(s3));
        System.out.println("S.hasEmpty(s1, s2, s3): " + S.hasEmpty(s1, s2, s3));
        System.out.println("S.allEmpty(s1, s3): " + S.allEmpty(s1, s3));
        System.out.println("S.isBlank(s3): " + S.isBlank(s3));
    }

    static void dtString() {
        System.out.println(">>>>> G datetime strings <<<<<");
        java.time.LocalDateTime ldt = java.time.LocalDateTime.of(2022, 2, 27, 8, 0, 10, 100);
        System.out.println("G.dtSimple: " + G.dtSimple(ldt));
        System.out.println("G.dtDetail: " + G.dtDetail(ldt));
    }

    static void toStringDemo() {
        System.out.println(">>>>> G.toString (readable value rendering) <<<<<");
        System.out.println(G.toString(10.98767899876D));
        List<Object> list = Arrays.asList("a", 1, true);
        System.out.println(G.toString(list));
        System.out.println(G.toString((Object) null));
    }

    static void numberCompare() {
        System.out.println(">>>>> O.compare (cross number types) <<<<<");
        System.out.println("O.compare(null, null): " + O.compare(null, null));
        System.out.println("O.compare(null, 111.0): " + O.compare(null, 111111789789.00000));
        System.out.println("O.compare(1, null): " + O.compare(1, null));
        System.out.println("O.compare(double, BigDecimal): "
                + O.compare(111111789789.0, BigDecimal.valueOf(111111789789.00000)));
        System.out.println("O.compare(1.000001, 1.00010): " + O.compare(111111789789.000001, 111111789789.00010));
    }
}

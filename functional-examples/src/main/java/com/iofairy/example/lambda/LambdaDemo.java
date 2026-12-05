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
package com.iofairy.example.lambda;

import com.iofairy.lambda.R1;
import com.iofairy.lambda.R2;
import com.iofairy.lambda.RT2;
import com.iofairy.lambda.V2;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Lambda Demo: custom functional interfaces with arity / void / throws
 * variants (Vn / Rn / RTn / VTn ...), enabling checked exceptions inside
 * lambda expressions.
 *
 * @author GG
 * @since 0.7.1
 */
public class LambdaDemo {
    public static void main(String[] args) throws IOException {
        v2Demo();
        r1Demo();
        r2VsRt2();
        interfaceMeta();
    }

    static void v2Demo() {
        System.out.println(">>>>> V2 (two args, void) <<<<<");
        V2<String, String> v2 = (s1, s2) -> System.out.println(s1 + " -- " + s2);
        v2.$("hello", "world");
    }

    static void r1Demo() {
        System.out.println(">>>>> R1 (one arg, returns value) <<<<<");
        List<String> ls = Arrays.asList("1", "2", "3", "4");
        List<Integer> mapped = new ArrayList<>();
        for (String s : ls) {
            R1<String, Integer> r1 = s1 -> Integer.parseInt(s1) + 20;
            mapped.add(r1.$(s));
        }
        System.out.println(mapped);
    }

    static void r2VsRt2() throws IOException {
        System.out.println(">>>>> R2 vs RT2 (checked exception support) <<<<<");
        /*
         * R2 does NOT support throwing checked exceptions — must try-catch inside the lambda
         */
        R2<String, Integer, String> r2 = (s, i) -> {
            try {
                if (i == 5) throw new IOException("抛出异常");
            } catch (IOException e) {
                e.printStackTrace();
            }
            return s + i;
        };
        System.out.println("R2 result: " + r2.$("abcd", 1));

        /*
         * RT2 supports checked exceptions — handle them at the call site
         */
        RT2<String, Integer, String, IOException> rt2 = (s, i) -> {
            if (i == 5) throw new IOException("抛出异常");
            return s + i;
        };
        System.out.println("RT2 result: " + rt2.$("abcd", 1));
        try {
            rt2.$("abcd", 5);
        } catch (IOException e) {
            System.out.println("RT2 rethrown: " + e.getMessage());
        }
    }

    static void interfaceMeta() {
        System.out.println(">>>>> lambda interface metadata <<<<<");
        com.iofairy.lambda.R0<Integer> r0 = () -> 1;
        System.out.println("r0.arity(): " + r0.arity()
                + ", isVoid(): " + r0.isVoid()
                + ", hasThrows(): " + r0.hasThrows());
    }
}

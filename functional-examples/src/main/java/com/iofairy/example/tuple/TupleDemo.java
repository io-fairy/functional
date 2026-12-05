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
package com.iofairy.example.tuple;

import com.iofairy.tuple.EasyTuple;
import com.iofairy.tuple.EasyTuple2;
import com.iofairy.tuple.EasyTuple4;
import com.iofairy.tuple.Tuple2;
import com.iofairy.tuple.Tuple4;

import static com.iofairy.example.tuple.TupleAliases.*;

/**
 * Tuple Demo: fixed-length tuples with element aliases (Tuple2~Tuple9) and
 * the string-friendly EasyTuple.
 *
 * @author GG
 * @since 0.7.1
 */
public class TupleDemo {
    public static void main(String[] args) {
        tupleWithAlias();
        System.out.println("============================================================");
        easyTuple();
    }

    static void tupleWithAlias() {
        System.out.println(">>>>> Tuple4 + alias <<<<<");
        Tuple4<Integer, String, String, Integer> userInfo = new Tuple4<>(1, "Tom", "nullval", 20);
        userInfo.alias(ID, NAME, null, AGE);

        Integer id = userInfo.__(ID);           // recommended: access by enum alias
        String name = userInfo.__(NAME);
        String nullVal = userInfo.__((String) null);   // null alias falls back to index access

        System.out.println("ID: " + id + "  name: " + name + "  nullVal: " + nullVal);
        System.out.println("userInfo: " + userInfo);

        Tuple2<String, Integer> t2 = new Tuple2<>("abc", 20).alias("NAME", "AGE");
        Integer age = t2.<Integer>__("AGE");    // access by alias string
        System.out.println("age: " + age);
    }

    static void easyTuple() {
        System.out.println(">>>>> EasyTuple (string-friendly) <<<<<");
        EasyTuple4<String> userInfo = EasyTuple.of("1", "Tom", "nullval", "打篮球");
        System.out.println("before alias: " + userInfo);

        userInfo.alias(ID, NAME, null, HOBBY);
        System.out.println("after alias:  " + userInfo);

        String name = userInfo.__(NAME);
        System.out.println("name: " + name);

        userInfo.clearAlias();
        System.out.println("cleared:      " + userInfo);

        EasyTuple2<Integer> t2 = new EasyTuple2<>(123456, 20).alias("ID", "AGE");
        System.out.println("id: " + t2.__("ID") + ", age: " + t2.__(AGE));
    }
}

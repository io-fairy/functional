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
package com.iofairy.example.pattern;

import com.iofairy.tuple.Tuple;
import com.iofairy.tuple.Tuple2;

import static com.iofairy.pattern.Pattern.*;

/**
 * Pattern Demo: value matching (match ... when / whenNext / with / orElse) —
 * a switch-like expression covering: multi-value matching via {@code in(...)},
 * enum matching, string match modes (IGNORECASE / CONTAIN / PREFIX / ...),
 * null matching, type matching ({@code TYPE}), boolean condition chains and
 * preAction (predicate) matching for parameter validation.
 *
 * @author GG
 * @since 0.7.1
 */
public class PatternDemo {
    public static void main(String[] args) {
        valueMatch();
        System.out.println("============================================================");
        conditionMatch();
        System.out.println("============================================================");
        whenNextMatch();
        System.out.println("============================================================");
        stringMatchModes();
        System.out.println("============================================================");
        nullMatch();
        System.out.println("============================================================");
        typeMatch();
        System.out.println("============================================================");
        enumMatch();
        System.out.println("============================================================");
        preActionMatch();
        System.out.println("============================================================");
        noMatch();
    }

    static void valueMatch() {
        System.out.println(">>>>> value matching + in(...) multi-value, equivalent to switch <<<<<");
        String s = "5";
        String result = match(s)
                .when("1",                      v -> v + v)
                .when("2",                      v -> v + "a")
                .when(in("3", "4", "5", "6"),   v -> v + " - abcd")     // equivalent to case "3": case "4": ...
                .orElse(                        v -> "no match");
        System.out.println("match result: " + result);
        /*
         * the code above is equivalent to:
         * switch (s) {
         *     case "1": ...
         *     case "3": case "4": case "5": case "6": result = s + " - abcd"; break;
         *     default: result = "no match";
         * }
         */
    }

    static void conditionMatch() {
        System.out.println(">>>>> boolean condition matching (match(true) / match()) <<<<<");
        int score = 85;
        String grade = match(true)
                .with(score >= 90, v -> "A")
                .with(score >= 80, v -> "B")
                .with(score >= 60, v -> "C")
                .orElse(           v -> "D");
        System.out.println("score " + score + " -> grade " + grade);

        /*
         * match() with no argument: every `.when(condition, ...)` is a pure boolean condition
         */
        int i = 10;
        String res = match()
                .when(i == 0,           v -> "i is zero")
                .when(i > 5,            v -> "i is greater than 5")
                .orElse(                v -> "i is equals to: " + v);
        System.out.println("match() result: " + res);
    }

    static void whenNextMatch() {
        System.out.println(">>>>> whenNext: matched, but matching continues <<<<<");
        /*
         * `when` stops at the first match, `whenNext` executes the action and
         * keeps matching the rest of the chain.
         */
        int i = 10;
        match(i)
                .when(1,      v -> { System.out.println("match value: " + v); })
                .whenNext(10, v -> System.out.println("match value: " + v + " (whenNext, continue...)"))
                .when(20,     v -> System.out.println("match value: " + v))
                .orElse(      v -> System.out.println("--orElse-- (still runs after whenNext)"));
    }

    static void stringMatchModes() {
        System.out.println(">>>>> string match modes: IGNORECASE / CONTAIN / PREFIX / ICSUFFIX <<<<<");
        String str = "aBcdE123.$fGHIj";

        String ignoreCase = match(str, IGNORECASE)
                .when("abcd",           v -> "match 'abcd' (ignore case)")
                .when("abcde123.$fGHIj", v -> "match whole string (ignore case)")
                .orElse(                 v -> "no match");
        System.out.println("IGNORECASE: " + ignoreCase);

        String contain = match(str, CONTAIN)
                .when("abcd",   v -> "contains 'abcd'")
                .when("E123",   v -> "contains 'E123'")
                .orElse(        v -> "no match");
        System.out.println("CONTAIN: " + contain);

        String prefix = match(str, PREFIX)
                .when("abcd",   v -> "starts with 'abcd'")
                .when("aBcd",   v -> "starts with 'aBcd'")
                .orElse(        v -> "no match");
        System.out.println("PREFIX: " + prefix);

        String icSuffix = match(str, ICSUFFIX)
                .when("fghij",  v -> "ends with 'fGHIj' (ignore case)")
                .when("aBcd",   v -> "ends with 'aBcd'")
                .orElse(        v -> "no match");
        System.out.println("ICSUFFIX: " + icSuffix);
    }

    static void nullMatch() {
        System.out.println(">>>>> null matching <<<<<");
        String s = null;
        /*
         * to match `null` value, use `(String) null` or `in(null)`,
         * otherwise the overload resolves to the boolean-condition version
         */
        String res1 = match(s)
                .when((String) null,    v -> "string null value")
                .when("abcd",           v -> "is not null")
                .orElse(                v -> "other value");
        System.out.println("match((String) null): " + res1);

        String res2 = match(s)
                .when(in((String) null),        v -> "contains null value")
                .when(in("a", "b", null, "c"),  v -> "multi-value contains null")
                .when("abcd",                   v -> "is not null")
                .orElse(                        v -> "other value");
        System.out.println("match(in(null)): " + res2);

        /*
         * caution: `s.equals("a")` as condition would throw NPE for null input,
         * it is always evaluated; `.when("a", v -> s.equals("a") + "")` is safe,
         * because the action only runs when the value matches
         */
        String res3 = match(s)
                .when(s == null,    v -> "s is null")
                .when("a",          v -> s.equals("a") + "")
                .orElse(            v -> "other value");
        System.out.println("safe null check: " + res3);
    }

    static void typeMatch() {
        System.out.println(">>>>> type matching (match(o, TYPE)) <<<<<");
        Object o = Tuple.of("zs", 20);

        /*
         * `TYPE` makes `.when(Class, ...)` match by type, equivalent to if/else instanceof
         */
        Integer result = match(o, TYPE)
                .when(Integer.class,    v -> 10)
                .when(Tuple2.class,     v -> v.arity())
                .when(String.class,     v -> v.contains("abc") ? 20 : 30)
                .orElse(                v -> 40);
        System.out.println("Tuple2 matched, arity = " + result);
    }

    enum Season { SPRING, SUMMER, AUTUMN, WINTER }

    static void enumMatch() {
        System.out.println(">>>>> enum matching <<<<<");
        Season season = Season.AUTUMN;
        String sRes = match(season)
                .when(Season.SPRING,    v -> "it is " + v)
                .when(Season.SUMMER,    v -> "it is " + v)
                .when(Season.AUTUMN,    v -> "it is " + v)
                .orElse(                v -> "it is " + v);
        System.out.println("season: " + sRes);
    }

    static void preActionMatch() {
        System.out.println(">>>>> preAction: predicate matching for parameter validation <<<<<");
        /*
         * `match(predicate, type)`: each `.when(value, ...)` checks `predicate.test(value)`,
         * perfect for "find the first invalid/empty parameter" scenarios
         */
        String ip = "127.0.0.1";
        String dbName = "";
        String dbType = null;
        String userName = "user1";

        String msg = match(s -> s == null || s.isEmpty(), String.class)
                .when(ip,                   v -> "ip is null or empty")
                .when(in(userName, dbName), v -> "userName or dbName is null or empty")
                .when(dbType,               v -> "dbType is null or empty")
                .orElse(                    v -> null);
        System.out.println("invalid parameter: " + msg);

        /*
         * `match(value, preAction, type)`: the `when` targets are transformed
         * by preAction first, then compared with the original value.
         * here "ABC" becomes "123abc" after preAction and matches "123abc"
         */
        String str = "123abc";
        String res = match(str, s -> "123" + (s == null ? null : s.toLowerCase()), String.class)
                .when("123",        v -> "1 -- '123' -> '123123', not matched")
                .when("123ABC",     v -> "2 -- '123ABC' -> '123123abc', not matched")
                .when("ABC",        v -> "3 -- 'ABC' -> '123abc', matched with value: " + v)
                .orElse(            v -> "orElse " + v);
        System.out.println("preAction transform: " + res);
    }

    static void noMatch() {
        System.out.println(">>>>> orElse fallback <<<<<");
        String str = "xyz";
        String res = match(str)
                .when("abc",    v -> "match abc")
                .when("def",    v -> "match def")
                .orElse(        v -> "no match for '" + str + "'");
        System.out.println(res);
    }
}

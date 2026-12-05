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
package com.iofairy.example.tcf;

import com.iofairy.tcf.Try;

/**
 * Try Demo: try-catch-finally shorthand with {@link Try}.
 *
 * @author GG
 * @since 0.7.1
 */
public class TryDemo {
    public static void main(String[] args) {
        trySleep();
        tryTcf();
        tryDefaultReturn();
        tryTcft();
        tryTcfr();
        tryTcfc();
    }

    static void trySleep() {
        System.out.println(">>>>> Try.sleep <<<<<");
        long startTime = System.currentTimeMillis();
        Try.sleep(100);
        Try.sleep(200);
        System.out.println("cost time: " + (System.currentTimeMillis() - startTime) + " ms");
    }

    static void tryTcf() {
        System.out.println(">>>>> Try.tcf (catch & log) <<<<<");
        /*
         * log the exception (print stack trace)
         */
        Try.tcf(() -> { throw new NullPointerException("null pointer..."); }, true);
        /*
         * silently catch the exception
         */
        Try.tcf(() -> { throw new NullPointerException("null pointer..."); }, false);
        System.out.println("tcf done");
    }

    static void tryDefaultReturn() {
        System.out.println(">>>>> Try.tcf with default return <<<<<");
        Integer result = Try.tcf(() -> { throw new NullPointerException("null pointer..."); }, -10, true);
        System.out.println("result with default value: " + result);
    }

    static void tryTcft() {
        System.out.println(">>>>> Try.tcft (throwable with message template) <<<<<");
        Integer result = Try.tcft(() -> { throw new NullPointerException("null pointer..."); }, -10,
                "orderId: ${orderId} has been closed! ", 10000);
        System.out.println("tcft result: " + result);
        Try.sleep(100);
    }

    static void tryTcfr() {
        System.out.println(">>>>> Try.tcfr (rethrow to caller) <<<<<");
        try {
            Try.tcfr(() -> { throw new NullPointerException("null pointer..."); }, -10,
                    "orderId: ${orderId} has been closed! ", 10000);
        } catch (Exception e) {
            System.out.println("An exception was caught externally! ");
            System.out.println("message: " + e.getMessage());
        }
        Try.sleep(100);
    }

    static void tryTcfc() {
        System.out.println(">>>>> Try.tcfc (catch and do something) <<<<<");
        Try.tcfc(() -> { throw new NullPointerException("null pointer..."); },
                t -> System.out.println(t.getMessage() + " >> catch and do something"));
    }
}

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
package com.iofairy.example.except;

import com.iofairy.except.ConditionsNotMetException;
import com.iofairy.except.GeneralException;
import com.iofairy.except.OutOfBoundsException;
import com.iofairy.top.G;

/**
 * Exception Demo: exception classes in com.iofairy.except and stack trace printing with {@link G}.
 *
 * @author GG
 * @since 0.7.1
 */
public class ExceptionDemo {
    public static void main(String[] args) {
        outOfBoundsException();
        System.out.println("---------------------------------------------------------------------------------------");
        conditionsNotMetException();
        System.out.println("---------------------------------------------------------------------------------------");
        generalException();
    }

    static void outOfBoundsException() {
        System.out.println(">>>>> OutOfBoundsException <<<<<");
        try {
            throw new OutOfBoundsException(10.98767899876D);
        } catch (OutOfBoundsException e) {
            System.out.println(G.stackTraceSimple(e, "com.iofairy"));
        }
        try {
            throw new OutOfBoundsException(10.98767000033D, "数值必须小于[10]。");
        } catch (OutOfBoundsException e) {
            System.out.println(e.getMessage());
        }
    }

    static void conditionsNotMetException() {
        System.out.println(">>>>> ConditionsNotMetException（message template） <<<<<");
        /*
         * ${0} / ${?} / ${_} / ${…} are placeholders for the args
         */
        try {
            throw new ConditionsNotMetException("orderId: ${0}, orderName: ${?}, `orderStatus` must be non-empty! ", 10000, "'order_test'");
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        try {
            throw new ConditionsNotMetException("userId: ${_}, `phone` must be non-empty! ", 10000);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        try {
            throw new ConditionsNotMetException(new RuntimeException("发生了运行时异常！"), "userId: ${_}, `phone` must be non-empty! ", 10000);
        } catch (Exception e) {
            System.out.println(G.stackTraceSimple(e, "com.iofairy"));
        }
    }

    static void generalException() {
        System.out.println(">>>>> GeneralException (with code) <<<<<");
        try {
            throw new GeneralException("userId: ${_}, `phone` must be non-empty! ", 10000).setCode("-1");
        } catch (GeneralException e) {
            System.out.println("code: " + e.getCode());
            System.out.println("message: " + e.getMessage());
        }
    }
}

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
package com.iofairy.example.validator;

import com.iofairy.validator.ErrorMsgType;

import static com.iofairy.validator.Preconditions.*;

/**
 * Preconditions Demo: parameter validation with unified error messages.
 *
 * @author GG
 * @since 0.7.1
 */
public class PreconditionsDemo {
    public static void main(String[] args) {
        checkDemo();
        System.out.println("============================================================");
        errorMsgDemo();
    }

    static void checkDemo() {
        System.out.println(">>>>> check* methods (throw on violation) <<<<<");
        /*
         * passing checks: do nothing
         */
        checkNull("abc", "The parameter `s` must be non-null! ");
        checkBlank("abc", "The parameter `s` must be non-blank! ");
        System.out.println("checkNull / checkBlank passed");

        /*
         * failing checks: throw ConditionsNotMetException
         */
        try {
            checkNull(null, "userId: ${?} must be non-null! ", 10000);
        } catch (RuntimeException e) {
            System.out.println("caught: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        try {
            checkBlank("   ");
        } catch (RuntimeException e) {
            System.out.println("caught: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
    }

    static void errorMsgDemo() {
        System.out.println(">>>>> getErrorMsg (unified message templates) <<<<<");
        System.out.println(ErrorMsgType.NULL + ": " + getErrorMsg(ErrorMsgType.NULL, (String[]) null));
        System.out.println(ErrorMsgType.NULL + ": " + getErrorMsg(ErrorMsgType.NULL, new String[]{null, "p2", "p3"}));
        System.out.println(ErrorMsgType.NULL + ": " + getErrorMsg(ErrorMsgType.NULL, "p1"));
        System.out.println(ErrorMsgType.EMPTY + ": " + getErrorMsg(ErrorMsgType.EMPTY, "p1"));
        System.out.println(ErrorMsgType.BLANK + ": " + getErrorMsg(ErrorMsgType.BLANK, "p1"));
    }
}

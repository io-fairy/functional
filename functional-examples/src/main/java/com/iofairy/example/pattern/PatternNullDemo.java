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

import com.iofairy.example.pattern.model.Account;
import com.iofairy.example.pattern.model.Order;
import com.iofairy.example.pattern.model.User;
import com.iofairy.top.S;
import com.iofairy.tuple.Tuple7;
import com.iofairy.tuple.Tuple9;

import static com.iofairy.pattern.Pattern.*;

/**
 * PatternNull Demo: nested null / blank checking with {@code matchNull()}, which replaces
 * the deeply nested if-null-check style.
 *
 * @author GG
 * @since 0.7.1
 */
public class PatternNullDemo {
    public static void main(String[] args) {
        validOrder();
        System.out.println("============================================================");
        buyerIsNull();
        System.out.println("============================================================");
        accountIsNull();
    }

    static void validOrder() {
        System.out.println(">>>>> valid order: no failure message <<<<<");
        Account account = new Account("12345", "abc", "aaaa");
        Order order = new Order("order_123456", 10.5, new User("zs", 10, account));

        Tuple9<User, Account, String, Double, String, Integer, String, String, String> values = matchNull()
                .whenV(order,   v -> v.buyer,       "order is null or order.buyer is null!")
                .whenW(VALUE1,  v -> v.account,     "order.buyer.account is null!")
                .whenV(order,   v -> v.orderId,     S::isBlank, "order.orderId is blank!")
                .whenV(order,   v -> v.price,       v -> v < 0, "order.price < 0!")
                .whenW(VALUE1,  v -> v.name,        S::isEmpty, "order.buyer.name is empty!")
                .whenW(VALUE1,  v -> v.age,         v -> v < 0, "order.buyer.age < 0!")
                .whenW(VALUE2,  v -> v.id,          S::isBlank, "order.buyer.account.id is blank!")
                .whenW(VALUE2,  v -> v.userName,    "order.buyer.account.userName is null!")
                .orElse(null);

        String msg = values._9;
        System.out.println("msg: " + msg);
        if (msg != null) return;

        System.out.println("order.buyer: " + values._1);
        System.out.println("order.buyer.account: " + values._2);
        System.out.println("order.orderId: " + values._3);
        System.out.println("order.price: " + values._4);
        System.out.println("order.buyer.name: " + values._5);
        System.out.println("order.buyer.age: " + values._6);
        System.out.println("order.buyer.account.id: " + values._7);
        System.out.println("order.buyer.account.userName: " + values._8);
    }

    static void buyerIsNull() {
        System.out.println(">>>>> buyer is null: fail fast with message <<<<<");
        Order order = new Order("order_123456", 10.5, null);

        Tuple9<User, Account, String, Double, String, Integer, String, String, String> values = matchNull()
                .whenV(order,   v -> v.buyer,       "order is null or order.buyer is null!")
                .whenW(VALUE1,  v -> v.account,     "order.buyer.account is null!")
                .whenV(order,   v -> v.orderId,     S::isBlank, "order.orderId is blank!")
                .whenV(order,   v -> v.price,       v -> v < 0, "order.price < 0!")
                .whenW(VALUE1,  v -> v.name,        S::isEmpty, "order.buyer.name is empty!")
                .whenW(VALUE1,  v -> v.age,         v -> v < 0, "order.buyer.age < 0!")
                .whenW(VALUE2,  v -> v.id,          S::isBlank, "order.buyer.account.id is blank!")
                .whenW(VALUE2,  v -> v.userName,    "order.buyer.account.userName is null!")
                .orElse(null);

        System.out.println("msg: " + values._9);
    }

    static void accountIsNull() {
        System.out.println(">>>>> account is null: custom message by lambda <<<<<");
        Account account = null;
        Order order = new Order("order_123456", 10.5, new User("zs", 10, account));

        Tuple7<User, Account, String, Double, String, Integer, String> values = matchNull()
                .whenV(order,   v -> v.buyer,   "order is null or order.buyer is null!")
                .whenW(VALUE1,  v -> v.account, v -> "user " + v._1.name + "'s account is null!")
                .whenV(order,   v -> v.orderId, S::isBlank, "order.orderId is blank!")
                .whenV(order,   v -> v.price,   v -> v < 0, "order.price < 0!")
                .whenW(VALUE1,  v -> v.name,    S::isEmpty, "order.buyer.name is empty!")
                .whenW(VALUE1,  v -> v.age,     v -> v < 0, "order.buyer.age < 0!")
                .orElse(null);

        System.out.println("msg: " + values._7);
    }
}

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
package com.iofairy.example.fp;

import com.iofairy.fp.TailRecursion;

import java.math.BigInteger;

/**
 * TailRecursion Demo: tail recursion without StackOverflowError.
 *
 * @author GG
 * @since 0.7.2
 */
public class TailRecursionDemo {
    public static void main(String[] args) {
        fibDemo();
        sumDemo();
        mutualRecursionDemo();
        factorialDemo();
        listDemo();
    }

    static TailRecursion<Long> sum(long remaining, long acc) {
        if (remaining == 0) return TailRecursion.done(acc);
        return TailRecursion.more(() -> sum(remaining - 1, acc + remaining));
    }

    static long naiveSum(long remaining, long acc) {
        if (remaining == 0) return acc;
        return naiveSum(remaining - 1, acc + remaining);
    }

    static TailRecursion<Boolean> isEven(int n) {
        if (n == 0) return TailRecursion.done(true);
        return TailRecursion.more(() -> isOdd(n - 1));
    }

    static TailRecursion<Boolean> isOdd(int n) {
        if (n == 0) return TailRecursion.done(false);
        return TailRecursion.more(() -> isEven(n - 1));
    }

    static TailRecursion<BigInteger> factorial(int remaining, BigInteger acc) {
        if (remaining == 0) return TailRecursion.done(acc);
        return TailRecursion.more(() -> factorial(remaining - 1, acc.multiply(BigInteger.valueOf(remaining))));
    }

    static BigInteger naiveFactorial(int remaining, BigInteger acc) {
        if (remaining == 0) return acc;
        return naiveFactorial(remaining - 1, acc.multiply(BigInteger.valueOf(remaining)));
    }

    static long naiveFibAcc(int k, long a, long b) {
        if (k == 0) return a;
        return naiveFibAcc(k - 1, b, a + b);
    }

    static TailRecursion<BigInteger> fibTr(int k, BigInteger a, BigInteger b) {
        if (k == 0) return TailRecursion.done(a);
        return TailRecursion.more(() -> fibTr(k - 1, b, a.add(b)));
    }

    /**
     * Custom singly-linked list: traversing it recursively consumes one stack
     * frame per node, so a naive recursive walker overflows on long lists.
     */
    static final class Node {
        final int value;
        final Node next;

        Node(int value, Node next) {
            this.value = value;
            this.next = next;
        }
    }

    static Node buildList(int size) {
        Node head = null;
        for (int i = size; i >= 1; i--) {
            head = new Node(i, head);
        }
        return head;
    }

    static TailRecursion<Long> listLength(Node node, long acc) {
        if (node == null) return TailRecursion.done(acc);
        return TailRecursion.more(() -> listLength(node.next, acc + 1));
    }

    static TailRecursion<Long> listSum(Node node, long acc) {
        if (node == null) return TailRecursion.done(acc);
        return TailRecursion.more(() -> listSum(node.next, acc + node.value));
    }

    /**
     * Demo 4: same accumulator-based tail-call SHAPE, with and without the
     * trampoline — the naive one still overflows because javac performs no
     * tail-call optimization; the trampolined one runs to completion.
     */
    static void fibDemo() {
        System.out.println(">>>>> fib: tail-call shape without vs with TailRecursion <<<<<");
        int n = 10_0000;

        java.math.BigInteger f = fibTr(n, java.math.BigInteger.ZERO, java.math.BigInteger.ONE).run();
        System.out.println("fibTr(10_0000).run(): fib(100000) has " + f.toString().length() + " digits");

        try {
            naiveFibAcc(n, 0, 1);
            System.out.println("naive fibAcc(10_0000): finished");
        } catch (StackOverflowError e) {
            System.out.println("naive fibAcc(10_0000): StackOverflowError!  (tail-call shape, still overflows)");
        }

    }

    /**
     * Demo 5: linked-list traversal — the everyday recursive-looking task
     * whose depth equals the data size.
     */
    static void listDemo() {
        System.out.println(">>>>> linked list (10_0000 nodes) via TailRecursion <<<<<");
        Node head = buildList(10_0000);

        System.out.println("listLength(10_0000 nodes): " + listLength(head, 0).run());
        System.out.println("listSum(1..10_0000):       " + listSum(head, 0).run());
    }

    /**
     * Demo 1: sum 1..n with an accumulator. The naive recursive version
     * overflows the stack at the same depth; the trampolined one runs fine.
     */
    static void sumDemo() {
        System.out.println(">>>>> sum 1..100_0000 via TailRecursion <<<<<");
        long n = 100_0000;

        System.out.println("trampolined sum(100_0000): " + sum(n, 0).run());

        try {
            System.out.println("naive sum(100_0000): " + naiveSum(n, 0));
        } catch (StackOverflowError e) {
            System.out.println("naive sum(100_0000): StackOverflowError!");
        }
    }

    /**
     * Demo 2: mutually tail-recursive isEven / isOdd — the classic case the
     * JIT cannot optimize away, safe only via the trampoline.
     */
    static void mutualRecursionDemo() {
        System.out.println(">>>>> mutual recursion: isEven / isOdd <<<<<");

        System.out.println("isEven(10_0000).run(): " + isEven(10_0000).run());
        System.out.println("isOdd(9_9999).run():   " + isOdd(9_9999).run());
    }

    /**
     * Demo 3: factorial with an accumulator, deep enough to overflow a naive
     * implementation, returning an exact BigInteger.
     */
    static void factorialDemo() {
        System.out.println(">>>>> factorial(2_0000) via TailRecursion <<<<<");
        int n = 2_0000;

        String s = factorial(n, BigInteger.ONE).run().toString();
        System.out.println("trampolined 20000! digits: " + s.length() + ", head: " + s.substring(0, 20) + "...");

        try {
            naiveFactorial(n, BigInteger.ONE);
            System.out.println("naive factorial(2_0000): finished");
        } catch (StackOverflowError e) {
            System.out.println("naive factorial(2_0000): StackOverflowError!");
        }
    }
}

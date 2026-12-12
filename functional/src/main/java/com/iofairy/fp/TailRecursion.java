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
package com.iofairy.fp;

import java.util.function.Supplier;

/**
 * A trampoline for tail recursion: converts stack-consuming tail calls into a
 * heap-based loop, so that arbitrarily deep tail-recursive computations
 * (including mutually tail-recursive ones) never throw
 * {@link StackOverflowError}. <br>
 * A tail-recursive method returns either {@link #done(Object) done(value)} as
 * the final result, or {@link #more(Supplier) more(() -> nextStep())} to bounce
 * to the next step; {@link #run()} drives the whole chain with a plain loop,
 * so the JVM stack depth stays constant regardless of the recursion depth. <br>
 * Only tail calls are supported: after the recursive call, the current frame
 * must not perform any further computation (aggregate with an accumulator
 * parameter instead). Non-tail recursion (e.g. tree-shaped recursion such as
 * naive {@code fib(n-1) + fib(n-2)}) cannot be expressed with this class. <br><br>
 * 用蹦床（trampoline）机制执行尾递归：把消耗调用栈的尾调用转换为基于堆的循环，
 * 使得任意深度的尾递归计算（包括互相尾递归）都不会抛出 {@link StackOverflowError}。<br>
 * 尾递归方法以 {@link #done(Object) done(value)} 返回最终结果，或以
 * {@link #more(Supplier) more(() -> nextStep())} 跳转到下一步；
 * {@link #run()} 用普通 while 循环驱动整条计算链，因此无论递归多深，
 * JVM 栈深都保持恒定。<br>
 * 仅支持尾调用：递归调用之后，当前栈帧不得再有任何后续计算
 * （聚合逻辑应改用累加器参数）。非尾递归（如树形递归
 * {@code fib(n-1) + fib(n-2)}）无法用本类表达。 <br><br>
 * <p>
 * 示例：
 * <pre>{@code
 * TailRecursion<Long> sum(long n, long acc) {
 *     if (n == 0) return TailRecursion.done(acc);
 *     return TailRecursion.more(() -> sum(n - 1, acc + n));
 * }
 *
 * long total = sum(100_0000, 0).run();      // 500000500000，栈深恒定
 *
 * TailRecursion<Boolean> isEven(int n) {
 *     if (n == 0) return TailRecursion.done(true);
 *     return TailRecursion.more(() -> isOdd(n - 1));
 * }
 * TailRecursion<Boolean> isOdd(int n) {
 *     if (n == 0) return TailRecursion.done(false);
 *     return TailRecursion.more(() -> isEven(n - 1));
 * }
 * boolean even = isEven(10_0000).run();     // 互相尾递归同样安全
 * }</pre>
 *
 * @param <T> the result type. 结果类型
 * @since 0.7.2
 */
public abstract class TailRecursion<T> {

    /**
     * Sole constructor. (For invocation by subclass constructors, typically private.) <br>
     * 私有构造器。（仅供子类构造器调用，通常为 private。）
     */
    private TailRecursion() {
    }

    /**
     * Creates a tail-recursive computation that has reached its final result. <br>
     * 创建一个已到达最终结果的尾递归计算。
     *
     * @param value the final result. 最终结果
     * @param <T>   the result type. 结果类型
     * @return a completed computation. 已完成的计算
     * @since 0.7.2
     */
    public static <T> TailRecursion<T> done(T value) {
        return new Done<>(value);
    }

    /**
     * Creates a tail-recursive computation that defers to the next step. <br>
     * The supplier is invoked lazily by {@link #run()}, one bounce per step. <br><br>
     * 创建一个延迟到下一步的尾递归计算。<br>
     * supplier 由 {@link #run()} 惰性调用，每一步 bounce 一次。
     *
     * @param next the supplier producing the next step of the computation. 产生下一步计算的 supplier
     * @param <T>  the result type. 结果类型
     * @return a deferred computation. 延迟的计算
     * @since 0.7.2
     */
    public static <T> TailRecursion<T> more(Supplier<TailRecursion<T>> next) {
        return new More<>(next);
    }

    /**
     * Drives the trampoline chain and returns the final result. <br>
     * Each bounce allocates one step object on the heap instead of one stack
     * frame, so the JVM stack depth stays constant. <br><br>
     * 驱动蹦床计算链并返回最终结果。<br>
     * 每次 bounce 在堆上分配一个步骤对象（而不是一个栈帧），因此 JVM 栈深保持恒定。
     *
     * @return the final result of the computation. 计算的最终结果
     * @throws NullPointerException if a {@code more(...)} supplier returns {@code null}. supplier 返回 null 时抛出
     * @since 0.7.2
     */
    public T run() {
        TailRecursion<T> cur = this;
        while (cur instanceof More) {
            cur = ((More<T>) cur).next.get();
        }
        return ((Done<T>) cur).value;
    }

    /**
     * Internal node: the computation has finished and holds the final result. <br>
     * 内部节点：计算已结束，持有最终结果。
     */
    private static final class Done<T> extends TailRecursion<T> {
        final T value;

        Done(T value) {
            this.value = value;
        }
    }

    /**
     * Internal node: the computation defers to the next step. <br>
     * 内部节点：计算延迟到下一步。
     */
    private static final class More<T> extends TailRecursion<T> {
        final Supplier<TailRecursion<T>> next;

        More(Supplier<TailRecursion<T>> next) {
            this.next = next;
        }
    }
}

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
package com.iofairy.test;

import com.iofairy.fp.TailRecursion;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * @author GG
 */
@DisplayName("TailRecursion 蹦床：尾递归的栈安全求值")
public class TailRecursionTest {

    /*###################################################################################
     ************************************************************************************
     ------------------------------------------------------------------------------------
     *********************          静态 Provider / 辅助方法          *********************
     ------------------------------------------------------------------------------------
     ************************************************************************************
     ###################################################################################*/

    static TailRecursion<Long> sumTr(long n, long acc) {
        if (n == 0) return TailRecursion.done(acc);
        return TailRecursion.more(() -> sumTr(n - 1, acc + n));
    }

    static TailRecursion<Long> countingSumTr(long n, long acc, AtomicInteger bounceCounter) {
        if (n == 0) return TailRecursion.done(acc);
        bounceCounter.incrementAndGet();
        return TailRecursion.more(() -> countingSumTr(n - 1, acc + n, bounceCounter));
    }

    static TailRecursion<Boolean> isEvenTr(int n) {
        if (n == 0) return TailRecursion.done(true);
        return TailRecursion.more(() -> isOddTr(n - 1));
    }

    static TailRecursion<Boolean> isOddTr(int n) {
        if (n == 0) return TailRecursion.done(false);
        return TailRecursion.more(() -> isEvenTr(n - 1));
    }

    static TailRecursion<Long> fibTr(int k, long a, long b) {
        if (k == 0) return TailRecursion.done(a);
        return TailRecursion.more(() -> fibTr(k - 1, b, a + b));
    }

    static Stream<Arguments> sumCases() {
        return Stream.of(
                arguments(0L, 0L),
                arguments(1L, 1L),
                arguments(2L, 3L),
                arguments(10L, 55L),
                arguments(100L, 5050L),
                arguments(1000L, 500500L),
                arguments(1_0000L, 5000_5000L)
        );
    }

    static Stream<Arguments> fibCases() {
        return Stream.of(
                arguments(0, 0L),
                arguments(1, 1L),
                arguments(2, 1L),
                arguments(3, 2L),
                arguments(10, 55L),
                arguments(20, 6765L),
                arguments(50, 12586269025L)
        );
    }

    /*###################################################################################
     ************************************************************************************
     ------------------------------------------------------------------------------------
     *********************                    测试用例                *********************
     ------------------------------------------------------------------------------------
     ************************************************************************************
     ###################################################################################*/

    @Nested
    @DisplayName("done：已完成计算")
    class DoneTest {

        @Test
        @DisplayName("done(value).run() 直接返回结果")
        public void testDone() {
            assertEquals("abc", TailRecursion.done("abc").run());
            assertEquals(Integer.valueOf(42), TailRecursion.done(42).run());
        }

        @Test
        @DisplayName("done(null)：null 结果可正常返回")
        public void testDoneNull() {
            assertNull(TailRecursion.done(null).run());
        }

        @Test
        @DisplayName("run() 返回同一个结果引用")
        public void testSameInstance() {
            String v = "hello";
            assertSame(v, TailRecursion.done(v).run());
        }
    }

    @Nested
    @DisplayName("more：延迟一步与惰性求值")
    class MoreTest {

        @Test
        @DisplayName("单次 more：run() 兑现至 done")
        public void testSingleMore() {
            assertEquals(Integer.valueOf(10), TailRecursion.<Integer>more(() -> TailRecursion.done(10)).run());
        }

        @Test
        @DisplayName("多层 more 链按顺序兑现")
        public void testNestedMore() {
            TailRecursion<String> tr = TailRecursion.more(() ->
                    TailRecursion.more(() ->
                            TailRecursion.done("x")));
            assertEquals("x", tr.run());
        }

        @Test
        @DisplayName("惰性求值：run() 之前 supplier 不执行")
        public void testLazy() {
            AtomicInteger counter = new AtomicInteger(0);
            TailRecursion<Integer> tr = TailRecursion.more(() -> {
                counter.incrementAndGet();
                return TailRecursion.done(1);
            });
            assertEquals(0, counter.get());
            assertEquals(Integer.valueOf(1), tr.run());
            assertEquals(1, counter.get());
        }

        @Test
        @DisplayName("bounce 次数等于递归步数（每步一次堆分配）")
        public void testBounceCount() {
            AtomicInteger counter = new AtomicInteger(0);
            long n = 100;
            assertEquals(5050L, countingSumTr(n, 0, counter).run().longValue());
            assertEquals(100, counter.get());
        }

        @Test
        @DisplayName("supplier 返回 null 时 run() 抛 NullPointerException")
        public void testNullSupplier() {
            assertThrows(NullPointerException.class, () -> TailRecursion.<Integer>more(() -> null).run());
        }
    }

    @Nested
    @DisplayName("栈安全：深递归与互相尾递归")
    class StackSafetyTest {

        @Test
        @DisplayName("100_0000 层累加求和不爆栈")
        public void testDeepSum() {
            assertEquals(500000500000L, sumTr(100_0000, 0).run().longValue());
        }

        @Test
        @DisplayName("10_0000 层互相尾递归（isEven / isOdd）不爆栈")
        public void testMutualRecursion() {
            assertTrue(isEvenTr(10_0000).run());
            assertTrue(isOddTr(9_9999).run());
        }
    }

    @Nested
    @DisplayName("参数化：线性递推场景")
    class LinearRecursionTest {

        @ParameterizedTest(name = "sum({0}) = {1}")
        @MethodSource("com.iofairy.test.TailRecursionTest#sumCases")
        @DisplayName("累加器求和：sumTr(n, 0).run()")
        public void testSum(long n, long expected) {
            assertEquals(expected, sumTr(n, 0).run().longValue());
        }

        @ParameterizedTest(name = "fib({0}) = {1}")
        @MethodSource("com.iofairy.test.TailRecursionTest#fibCases")
        @DisplayName("滚动状态斐波那契：fibTr(k, 0, 1).run()")
        public void testFib(int k, long expected) {
            assertEquals(expected, fibTr(k, 0, 1).run().longValue());
        }
    }
}

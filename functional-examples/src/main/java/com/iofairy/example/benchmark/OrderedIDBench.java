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
package com.iofairy.example.benchmark;

import com.iofairy.id.OrderedID;
import org.openjdk.jmh.annotations.*;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.concurrent.TimeUnit;

/**
 * JMH micro-benchmark for ordered ID generation ({@code com.iofairy.id} package),
 * migrated from the 100-million loop in {@code OrderedIDTest#testOrderedIDPerformance}. <br>
 * 有序 ID 生成微基准测试（迁移自 OrderedIDTest 中的 1 亿次循环用例）。
 *
 * <p>Quick run (single class): <pre>
 * mvn -pl functional-examples -am exec:java -Dexec.mainClass=com.iofairy.example.bench.OrderedIDBench -Dgpg.skip=true
 * </pre>
 * For command-line tuning, run JMH's launcher instead: <pre>
 * mvn -pl functional-examples -am exec:java -Dexec.mainClass=org.openjdk.jmh.Main -Dexec.args="OrderedIDBench -wi 2 -i 5"
 * </pre></p>
 *
 * @author GG
 * @since 0.7.1
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 5, time = 1)
/*
 * Fork 0 (in-process) is required for exec:java runs: the forked JVM launched by JMH
 * inherits Maven's java.class.path and cannot see the project classes. In-process
 * results share JIT state across benchmarks — good enough for trend tracking.
 * For publication-grade numbers, build a standalone jar and run with forks >= 1.
 */
@Fork(0)
public class OrderedIDBench {

    /**
     * Generate a single ordered ID under the category "分类1".
     */
    @Benchmark
    @Threads(10)
    public long nextId() {
        return OrderedID.nextId("分类1");
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(OrderedIDBench.class.getSimpleName())
                .build();
        new Runner(opt).run();
    }
}

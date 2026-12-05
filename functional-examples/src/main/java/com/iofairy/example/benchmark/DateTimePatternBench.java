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

import com.iofairy.time.DateTimePattern;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.runner.Runner;
import org.openjdk.jmh.runner.RunnerException;
import org.openjdk.jmh.runner.options.Options;
import org.openjdk.jmh.runner.options.OptionsBuilder;

import java.util.concurrent.TimeUnit;

/**
 * JMH micro-benchmarks for date-pattern inference ({@code DateTimePattern.forSDF / forDTF}),
 * migrated from the timing loop in {@code DateTimePatternTest#testCostTime}. <br>
 * 日期模式推理微基准测试（迁移自 DateTimePatternTest 的计时用例 testCostTime）。
 *
 * <p>Quick run (single class): <pre>
 * mvn -pl functional-examples -am exec:java -Dexec.mainClass=com.iofairy.example.benchmark.DateTimePatternBench -Dgpg.skip=true
 * </pre>
 * For command-line tuning (iterations, forks, regex selection), run JMH's launcher instead: <pre>
 * mvn -pl functional-examples -am exec:java -Dexec.mainClass=org.openjdk.jmh.Main -Dexec.args="DateTimePatternBench -wi 2 -i 5"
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
public class DateTimePatternBench {

    static final String SAMPLE = "2020-01-2 06:6:06";

    /**
     * infer a SimpleDateFormat pattern from the sample string.
     */
    @Benchmark
    public String forSDF() {
        return DateTimePattern.forSDF(SAMPLE);
    }

    /**
     * infer a DateTimeFormatter pattern from the sample string.
     */
    @Benchmark
    public String forDTF() {
        return DateTimePattern.forDTF(SAMPLE);
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(DateTimePatternBench.class.getSimpleName())
                .build();
        new Runner(opt).run();
    }
}

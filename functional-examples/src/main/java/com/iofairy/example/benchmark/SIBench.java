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

import com.iofairy.si.SI;
import com.iofairy.tuple.Tuple;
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

import java.util.HashMap;
import java.util.concurrent.TimeUnit;

/**
 * JMH micro-benchmarks for string interpolation ({@code com.iofairy.si} package),
 * migrated from the timing loops in {@code InterpolatorTest}. <br>
 * 模插值微基准测试（迁移自 InterpolatorTest 中的计时用例）。
 *
 * <p>Quick run (single class): <pre>
 * mvn -pl functional-examples -am exec:java -Dexec.mainClass=com.iofairy.example.bench.SIBench -Dgpg.skip=true
 * </pre>
 * For command-line tuning (iterations, forks, regex selection), run JMH's launcher instead: <pre>
 * mvn -pl functional-examples -am exec:java -Dexec.mainClass=org.openjdk.jmh.Main -Dexec.args="SIBench -wi 2 -i 5"
 * </pre></p>
 *
 * @author GG
 * @since 0.7.1
 */
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 2, time = 1)
@Measurement(iterations = 5, time = 1)
/*
 * Fork 0 (in-process) is required for exec:java runs: the forked JVM launched by JMH
 * inherits Maven's java.class.path and cannot see the project classes. In-process
 * results share JIT state across benchmarks — good enough for trend tracking.
 * For publication-grade numbers, build a standalone jar and run with forks >= 1.
 */
@Fork(0)
public class SIBench {

    static final String INIT_TEMPLATE =
            "${}---ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}---" +
                    "ip1: ${ip1}---port: ${port1}---db1: ${db1}---description1: ${description1}---" +
                    "ip: ${ip}---port: ${port}---dbName: ${dbName}---otherInfo1: ${==${other_info1}==}";

    static final String SIMPLE_TEMPLATE = "ip: ${ip}---port: ${port}---db: ${db}---otherInfo: ${other_info}";

    static final String CALC_TEMPLATE =
            "${NAME}--${age: 18}--${nickName}--${ID}--${height}--${_1}--${_2}" +
                    "${NAME}--${age: 18}--${nickName}--${ID}--${==${height}}--${_1}--${_2}" +
                    "${NAME}--${age: 18}--${nickName}--${ID}--${==${height}}--${_1}--${_2}";

    /**
     * init + fill + add + interpolate (with a nested value placeholder), one operation per invocation.
     */
    @Benchmark
    public String initFillAddInterpolate() {
        SI si = SI.init(
                "          ip -> ", "127.0.0.1",
                "          db -> ", "testdb",
                "        port -> ", 3306,
                "      dbType -> ", "mysql",
                "  other_info -> ", Tuple.of("isCluster", true),
                " description -> ", new Object(),
                "         ip1 -> ", "127.0.0.1",
                "       port1 -> ", 3306,
                "     dbType1 -> ", "mysql");

        si.fill("         db1 -> ", "testdb",
                " other_info1 -> ", Tuple.of("isCluster1", true),
                "description1 -> ", new Object());

        si.add("dbName", "this is dbName!");

        return si.$(INIT_TEMPLATE);
    }

    /**
     * SI.init + interpolate.
     */
    @Benchmark
    public String initInterpolate() {
        SI si = SI.init(
                "         ip -> ", "127.0.0.1",
                "         db -> ", "testdb",
                "       port -> ", 3306,
                "     dbType -> ", "mysql",
                " other_info -> ", Tuple.of("isCluster", true),
                "description -> ", new Object());
        return si.$(SIMPLE_TEMPLATE);
    }

    /**
     * SI.load + interpolate.
     */
    @Benchmark
    public String loadInterpolate() {
        SI si = SI.load("ip ->", "127.0.0.1",
                "port ->", 3306,
                "db ->", "testdb",
                "dbType ->", "mysql",
                "other_info ->", Tuple.of("isCluster", true),
                "description ->", new Object());
        return si.$(SIMPLE_TEMPLATE);
    }

    /**
     * add / del / set + interpolate (template re-parsed on every invocation).
     */
    @Benchmark
    public String addDelSetInterpolate() {
        String source = CALC_TEMPLATE;

        SI si0 = Tuple.of("zs", 123456).alias("NAME", "ID").toSI();
        si0.$(source);

        SI si1 = Tuple.of("zs", 123456).toSI();   // alias is _1, _2
        si1.$(source);

        SI si = Tuple.of().toSI();
        si.$(source);

        Tuple t2 = Tuple.of(20, "tom").alias("age", "nickName");
        si.add(t2);         // add
        si.$(source);

        HashMap<String, Object> hashMap = new HashMap<>();
        hashMap.put("height", 175);
        si.add(hashMap);    // add
        si.$(source);

        si.del("age", "nickName");  // delete
        si.$(source);

        Tuple t3 = Tuple.of(20, "tom").alias("age", "nickName");
        si.set(t3);             // set
        return si.$(source);
    }

    public static void main(String[] args) throws RunnerException {
        Options opt = new OptionsBuilder()
                .include(SIBench.class.getSimpleName())
                .build();
        new Runner(opt).run();
    }
}

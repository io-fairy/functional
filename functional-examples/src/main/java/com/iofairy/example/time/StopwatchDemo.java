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
package com.iofairy.example.time;

import com.iofairy.time.Stopwatch;
import com.iofairy.tcf.Try;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static java.util.concurrent.TimeUnit.MILLISECONDS;
import static java.util.concurrent.TimeUnit.SECONDS;

/**
 * Stopwatch Demo: timing with marks — create / start / mark / elapsed /
 * reset / stop, elapsed between arbitrary marks (by name or index),
 * business-step timing (elapsedLast*AndMark), the internal state getters
 * and the state-machine error cases.
 *
 * @author GG
 * @since 0.7.1
 */
public class StopwatchDemo {
    public static void main(String[] args) {
        stopAndMark();
        System.out.println("============================================================");
        elapsedBetweenMarks();
        System.out.println("============================================================");
        runAndBusinessTiming();
        System.out.println("============================================================");
        stateAndErrors();
    }

    static void stopAndMark() {
        System.out.println(">>>>> create / start / mark / elapsed / reset / stop <<<<<");
        Stopwatch stopwatch = Stopwatch.create();
        System.out.println("before start: " + stopwatch.getMarks());

        System.out.println("================== start =================");
        stopwatch.start();
        System.out.println(stopwatch.getMarks());

        Try.sleep(100);
        System.out.println("================== sleep(100) =================");
        stopwatch.mark();
        System.out.println(stopwatch.getMarks());

        Try.sleep(150);
        stopwatch.mark("a");
        System.out.println(stopwatch.getMarks());

        Stopwatch.Elapsed elapsed = stopwatch.elapsed("MARK1", 0);
        System.out.println("elapsed(MARK1, 0): " + elapsed);

        Try.sleep(300);
        stopwatch.mark("b");
        System.out.println(stopwatch.getMarks());

        elapsed = stopwatch.elapsed("MARK1", 3);
        System.out.println("elapsed(MARK1, 3): " + elapsed);
        System.out.println("elapsed details -> millis(exact): " + elapsed.elapsedExact(MILLISECONDS)
                + ", toMillis(): " + elapsed.elapsed().toMillis()
                + ", toFullString(): " + elapsed.toFullString());

        System.out.println("================== reset =================");
        stopwatch.reset();      // keep running, drop all marks except START
        System.out.println(stopwatch.getMarks());

        Try.sleep(100);
        System.out.println("================== stop =================");
        stopwatch.stop();
        System.out.println(stopwatch.getMarks());
        System.out.println("after stop, elapsed: " + stopwatch.elapsedExact(MILLISECONDS) + "ms");
    }

    static void elapsedBetweenMarks() {
        System.out.println(">>>>> elapsed between arbitrary marks (by name or index) <<<<<");
        Stopwatch stopwatch = Stopwatch.create().start();

        Try.sleep(120);
        stopwatch.mark("db");           // 1=db
        Try.sleep(260);
        stopwatch.mark("compute");      // 2=compute
        Try.sleep(180);
        stopwatch.mark("render");       // 3=render

        System.out.println("marks: " + stopwatch.getMarks());
        System.out.println("elapsed(\"db\", \"compute\") (by name):      " + stopwatch.elapsed("db", "compute"));
        System.out.println("elapsed(2, 3)            (by index):     " + stopwatch.elapsed(2, 3));
        System.out.println("elapsed(\"db\", 3)         (mixed):        " + stopwatch.elapsed("db", 3));
        System.out.println("elapsed(START, \"render\")  (whole span):   " + stopwatch.elapsed("START", "render"));

        System.out.println("isRunning: " + stopwatch.isRunning()
                + ", markIndex: " + stopwatch.getMarkIndex());

        stopwatch.stop();
        System.out.println("marks after stop: " + stopwatch.getMarks());
    }

    static void runAndBusinessTiming() {
        System.out.println(">>>>> run (auto start) / elapsedLast*AndMark: business-step timing <<<<<");
        /*
         * `elapsedLast...AndMark` measures the segment since the previous mark
         * AND drops a new mark in one call — handy for timing sequential steps
         */
        Map<String, String> steps = new LinkedHashMap<>();
        Stopwatch stopwatch = Stopwatch.run();
        try {
            Try.sleep(300);
            steps.put("Business 1", stopwatch.elapsedLastStringAndMark());
            Try.sleep(620);
            steps.put("Business 2", stopwatch.elapsedLastStringAndMark());
            Try.sleep(1200);
            steps.put("Business 3", stopwatch.elapsedLastStringAndMark());
            stopwatch.stop();
        } finally {
            System.out.println("step timings:");
            for (Map.Entry<String, String> entry : steps.entrySet()) {
                System.out.println("\t\"" + entry.getKey() + "\" : " + entry.getValue());
            }
        }

        System.out.println(">>>>> elapsedExact / elapsedLastExact with explicit unit <<<<<");
        Stopwatch sw = Stopwatch.run();
        Try.sleep(150);
        System.out.println("elapsedExact(SECONDS): " + sw.elapsedExact(SECONDS) + "(s) --- " + sw);
        Try.sleep(150);
        sw.mark();
        System.out.println("elapsedLastExact(SECONDS): " + sw.elapsedLastExact(SECONDS) + "(s) --- " + sw.elapsedLastString());
        sw.stop();
    }

    static void stateAndErrors() {
        System.out.println(">>>>> state machine: wrong usage is rejected with clear messages <<<<<");
        Stopwatch stopwatch = Stopwatch.create().start();
        Try.sleep(50);

        try {                       // double start
            stopwatch.start();
        } catch (Exception e) {
            System.out.println("double start:  " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        stopwatch.stop();
        try {                       // double stop
            stopwatch.stop();
        } catch (Exception e) {
            System.out.println("double stop:   " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        try {                       // mark after stop
            stopwatch.mark();
        } catch (Exception e) {
            System.out.println("mark stopped:  " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }

        stopwatch.start();
        /*
         * 'START' / 'STOP' / 'MARK1', 'MARK2', ... are reserved mark names
         */
        for (String name : new String[]{"start", "stop", "mark0"}) {
            try {
                stopwatch.mark(name);
            } catch (Exception e) {
                System.out.println("mark(\"" + name + "\"): " + e.getClass().getSimpleName() + " - " + e.getMessage());
            }
        }
        try {                       // mismatched parameter types
            stopwatch.elapsed("a", new Object());
        } catch (Exception e) {
            System.out.println("elapsed mixed types: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        try {                       // mark not found
            stopwatch.elapsed(3, "a");
        } catch (Exception e) {
            System.out.println("mark not found: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        try {                       // null mark name
            stopwatch.mark(null);
        } catch (Exception e) {
            System.out.println("null mark name: " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        stopwatch.stop();
    }
}

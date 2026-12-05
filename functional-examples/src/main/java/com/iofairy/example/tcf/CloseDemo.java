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
package com.iofairy.example.tcf;

import com.iofairy.tcf.Close;
import com.iofairy.tcf.Try;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * Close Demo: safe resource closing with {@link Close}.
 *
 * @author GG
 * @since 0.7.1
 */
public class CloseDemo {
    public static void main(String[] args) {
        closeMethod();
        closeAllMethod();
        closeOfTcf();
        closeWithThrowAction();
        closeWithFinallyAction();
        closeSilently();
    }

    static void closeMethod() {
        System.out.println(">>>>> close(rs, st, conn) in finally <<<<<");
        Connection conn = null;
        PreparedStatement st = null;
        ResultSet rs = null;
        try {
            System.out.println("do something");
        } finally {
            Close.close(rs);
            Close.close(st);
            Close.close(conn);
            System.out.println("close all resources one by one");
        }
    }

    static void closeAllMethod() {
        System.out.println(">>>>> closeAll(...) in finally <<<<<");
        Connection conn = null;
        PreparedStatement st = null;
        ResultSet rs = null;
        try {
            System.out.println("do something");
        } finally {
            Close.closeAll(rs, st, conn);
            System.out.println("close all resources at once");
        }
    }

    static void closeOfTcf() {
        System.out.println(">>>>> Close.of(x).tcf(...) <<<<<");
        InputStream in = null;
        try {
            in = CloseDemo.class.getClassLoader().getResourceAsStream("TestClose.txt");
        } finally {
            /*
             * will print log if an exception occurs during close
             */
            Close.of(in).tcf(c -> { c.close(); throw new Exception("occur exception when close"); });
            Try.sleep(10);
            System.out.println("close with log when exception occurs");
        }
    }

    static void closeWithThrowAction() {
        System.out.println(">>>>> close with throwAction <<<<<");
        Connection conn = null;
        try {
            System.out.println("do something");
        } finally {
            /*
             * custom action when an exception occurs during close
             */
            Close.close(conn, (c, e) -> e.printStackTrace());
            Close.of(conn).tcf(c -> c.close(), (c, e) -> e.printStackTrace());
            System.out.println("close with custom throwAction");
        }
    }

    static void closeWithFinallyAction() {
        System.out.println(">>>>> close with finallyAction <<<<<");
        InputStream in = null;
        try {
            in = CloseDemo.class.getClassLoader().getResourceAsStream("TestClose.txt");
        } finally {
            /*
             * finallyAction runs after the close attempt (whether it succeeds or not)
             */
            Close.close(in, null, f -> System.out.println("finally action 1"));
            Close.of(in).tcf(c -> c.close(), null, f -> System.out.println("finally action 2"));
        }
    }

    static void closeSilently() {
        System.out.println(">>>>> close silently <<<<<");
        InputStream in = null;
        try {
            in = CloseDemo.class.getClassLoader().getResourceAsStream("TestClose.txt");
        } finally {
            /*
             * will be silently (do nothing) if an exception occurs during close
             */
            Close.of(in).tcf(c -> { c.close(); throw new Exception("occur exception when close"); }, false);
            System.out.println("close silently when exception occurs");
        }
    }
}

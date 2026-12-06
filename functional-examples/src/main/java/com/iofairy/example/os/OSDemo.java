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
package com.iofairy.example.os;

import com.iofairy.os.OS;

/**
 * OS Demo: system & java environment information of {@link OS}.
 *
 * @author GG
 * @since 0.7.1
 */
public class OSDemo {
    public static void main(String[] args) {
        osInfo();
        System.out.println("============================================================");
        javaInfo();
    }

    static void osInfo() {
        System.out.println(">>>>> OS info <<<<<");

        System.out.println("os name: " + OS.OS_NAME);
        System.out.println("os version: " + OS.OS_VERSION);
        System.out.println("os arch: " + OS.OS_ARCH);
        System.out.println("user home: " + OS.USER_HOME);
        System.out.println("module root dir: " + OS.USER_DIR);
        System.out.println("os language: " + OS.USER_LANGUAGE);
        System.out.println("user timezone: " + OS.USER_TIMEZONE);
        System.out.println("user timezone: " + System.getProperty("user.timezone"));
        System.out.println("awt toolkit classname: " + OS.AWT_TOOLKIT_CLASSNAME);
        System.out.println("line separator: " + OS.LINE_SEPARATOR);
        System.out.println("file separator: " + OS.FILE_SEPARATOR);
        System.out.println("path separator: " + OS.PATH_SEPARATOR);
        System.out.println("is mac os: " + OS.IS_MAC);
        System.out.println("is windows system: " + OS.IS_WINDOWS);
        System.out.println("is windows 10: " + OS.IS_WINDOWS_10);
        System.out.println("DEFAULT_LOCALE: " + OS.DEFAULT_LOCALE);
        System.out.println("DEFAULT_LANG: " + OS.DEFAULT_LANG);
        System.out.println("DEFAULT_COUNTRY: " + OS.DEFAULT_COUNTRY);
        System.out.println("IS_ZH_LANG: " + OS.IS_ZH_LANG);
    }

    static void javaInfo() {
        System.out.println(">>>>> Java info <<<<<");

        System.out.println("JAVA_HOME: " + OS.JAVA_HOME);
        System.out.println("JAVA_CLASS_PATH: " + OS.JAVA_CLASS_PATH);
        System.out.println("JAVA_COMPILER: " + OS.JAVA_COMPILER);
        System.out.println("JAVA_LIBRARY_PATH: " + OS.JAVA_LIBRARY_PATH);
        System.out.println("JAVA_EXT_DIRS: " + OS.JAVA_EXT_DIRS);
        System.out.println("JAVA_VM_INFO: " + OS.JAVA_VM_INFO);
        System.out.println("JAVA_AWT_PRINTERJOB: " + OS.JAVA_AWT_PRINTERJOB);
        System.out.println("JAVA_IO_TMPDIR: " + OS.JAVA_IO_TMPDIR);
        System.out.println("JAVA_VENDOR_URL_BUG: " + OS.JAVA_VENDOR_URL_BUG);
        System.out.println("JAVA_ENDORSED_DIRS: " + OS.JAVA_ENDORSED_DIRS);
        System.out.println("JAVA_AWT_GRAPHICSENV: " + OS.JAVA_AWT_GRAPHICSENV);
        System.out.println("JAVA_VENDOR_URL: " + OS.JAVA_VENDOR_URL);
        System.out.println("JAVA_VERSION: " + OS.JAVA_VERSION);
        System.out.println("JAVA_SPECIFICATION_VERSION: " + OS.JAVA_SPECIFICATION_VERSION);
        System.out.println("J_VERSION: " + OS.J_VERSION);
        System.out.println("JAVA_VERSION_NUMBER: " + OS.JAVA_VERSION_NUMBER);
        System.out.println("JAVA_CLASS_VERSION: " + OS.JAVA_CLASS_VERSION);
        System.out.println("JAVA_RUNTIME_VERSION: " + OS.JAVA_RUNTIME_VERSION);
        System.out.println("JAVA_VM_VERSION: " + OS.JAVA_VM_VERSION);
        System.out.println("JAVA_VM_SPECIFICATION_VERSION: " + OS.JAVA_VM_SPECIFICATION_VERSION);
        System.out.println("JAVA_SPECIFICATION_NAME: " + OS.JAVA_SPECIFICATION_NAME);
        System.out.println("JAVA_RUNTIME_NAME: " + OS.JAVA_RUNTIME_NAME);
        System.out.println("JAVA_VM_NAME: " + OS.JAVA_VM_NAME);
        System.out.println("JAVA_VM_SPECIFICATION_NAME: " + OS.JAVA_VM_SPECIFICATION_NAME);
        System.out.println("JAVA_VENDOR: " + OS.JAVA_VENDOR);
        System.out.println("JAVA_SPECIFICATION_VENDOR: " + OS.JAVA_SPECIFICATION_VENDOR);
        System.out.println("JAVA_VM_VENDOR: " + OS.JAVA_VM_VENDOR);
        System.out.println("JAVA_VM_SPECIFICATION_VENDOR: " + OS.JAVA_VM_SPECIFICATION_VENDOR);
    }
}

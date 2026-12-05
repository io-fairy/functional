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

import com.iofairy.time.DateTimes;
import com.iofairy.top.G;

import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.Date;

/**
 * DateTimes Demo: simple / detail datetime strings for any temporal type,
 * and the built-in detailed formatter constant.
 *
 * @author GG
 * @since 0.7.1
 */
public class DateTimesDemo {
    public static void main(String[] args) {
        LocalDateTime ldt = LocalDateTime.of(2022, 1, 27, 6, 0, 10, 65891000);
        Date date = new Date();
        ZonedDateTime zdt = ZonedDateTime.now();

        System.out.println(">>>>> dtSimple / dtDetail for any temporal type <<<<<");
        System.out.println("dtSimple(Date): " + DateTimes.dtSimple(date));
        System.out.println("dtSimple(LocalDateTime): " + DateTimes.dtSimple(ldt));
        System.out.println("dtSimple(ZonedDateTime): " + DateTimes.dtSimple(zdt));
        System.out.println("dtDetail(LocalDateTime): " + DateTimes.dtDetail(ldt));
        System.out.println("dtDetail(ZonedDateTime): " + DateTimes.dtDetail(zdt));

        System.out.println(">>>>> G shorthand (delegates to DateTimes) <<<<<");
        System.out.println("G.dtSimple: " + G.dtSimple(ldt));
        System.out.println("G.dtDetail: " + G.dtDetail(ldt));

        System.out.println(">>>>> built-in detailed formatter <<<<<");
        System.out.println(DateTimes.DTF_NS_ZONE_OFFSET.format(zdt));
    }
}

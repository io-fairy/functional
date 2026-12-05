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
package com.iofairy.example.id;

import com.iofairy.id.TimedID;

import java.time.Instant;

/**
 * TimedID Demo: time-related unique IDs in various formats and lengths,
 * plus the customizable builder.
 *
 * @author GG
 * @since 0.7.1
 */
public class TimedIDDemo {
    public static void main(String[] args) {
        System.out.println(">>>>> preset ID styles <<<<<");
        System.out.println("getId():    " + TimedID.getId());
        System.out.println("newId():    " + TimedID.newId());
        System.out.println("shortId():  " + TimedID.shortId());
        System.out.println("mediumId(): " + TimedID.mediumId());
        System.out.println("longId():   " + TimedID.longId());
        System.out.println("linedId():  " + TimedID.linedId());
        System.out.println("nid():      " + TimedID.nid());
        System.out.println("sid():      " + TimedID.sid());
        System.out.println("mid():      " + TimedID.mid());
        System.out.println("lid():      " + TimedID.lid());
        System.out.println("_id():      " + TimedID._id());

        System.out.println(">>>>> customized builder <<<<<");
        TimedID timedID1 = TimedID.newBuilder()
                .withTimestamp(true)
                .withStartInstant("20240101000000000")
                .withIdLength(25)
                .build();
        System.out.println("custom (string start): " + timedID1.getId());

        TimedID timedID2 = TimedID.newBuilder()
                .withTimestamp(true)
                .withStartInstant(Instant.now())
                .withIdLength(25)
                .build();
        System.out.println("custom (Instant start): " + timedID2.getId());

        TimedID timedID3 = TimedID.newBuilder().withYearLength(5).build();
        System.out.println("custom (5-digit year):  " + timedID3.getId());
    }
}

package com.example.hearing.seed;

import java.time.LocalDate;
import java.util.List;

/**
 * FE의 timelineData.ts와 동일한 한국사 38건. ID는 BE가 자동 할당한다.
 * wikiTitle은 ko.wikipedia.org/api/rest_v1/page/summary/{title} 검색용.
 */
public final class KoreanHistorySeedData {

    private KoreanHistorySeedData() {}

    public static final List<KoreanEventSeed> EVENTS = List.of(
            // 2025
            new KoreanEventSeed("윤석열_대통령_탄핵", "윤석열 파면", LocalDate.of(2025, 4, 4)),

            // 2024
            new KoreanEventSeed("제주항공_2216편_활주로_이탈_사고", "제주항공 2216편 활주로 이탈 사고", LocalDate.of(2024, 12, 29)),
            new KoreanEventSeed("2024년_대한민국_비상계엄", "12.3 비상계엄 선포", LocalDate.of(2024, 12, 3)),
            new KoreanEventSeed("한강_(소설가)", "한강 작가 노벨상 수상", LocalDate.of(2024, 10, 10)),
            new KoreanEventSeed("서울대학교_딥페이크_성착취물_제작_사건", "서울대 N번방 사건", LocalDate.of(2024, 5, 1), LocalDate.of(2024, 5, 1), LocalDate.of(2024, 8, 31), "Seoul National University"),
            new KoreanEventSeed("2024년_대한민국_의료_파동", "전공의 파업", LocalDate.of(2024, 2, 19)),

            // 2023
            new KoreanEventSeed("서울_서이초등학교_교사_사망_사건", "서울서이초 교사 사망 사건", LocalDate.of(2023, 7, 18), LocalDate.of(2023, 7, 18), LocalDate.of(2023, 7, 18), "Korean teachers protest 2023"),

            // 2022
            new KoreanEventSeed("이태원_압사_사고", "이태원 참사 발생", LocalDate.of(2022, 10, 29)),
            new KoreanEventSeed("윤석열", "윤석열 대통령 취임", LocalDate.of(2022, 5, 10)),

            // 2021
            new KoreanEventSeed("변희수", "변희수 하사 성전환 강제전역 사건", LocalDate.of(2021, 8, 24)),
            new KoreanEventSeed("윤여정", "윤여정 오스카 수상", LocalDate.of(2021, 4, 25)),

            // 2019
            new KoreanEventSeed("봉준호", "봉준호 칸영화제 황금종려상 수상", LocalDate.of(2019, 5, 25)),

            // 2018
            new KoreanEventSeed("2018년_4월_남북정상회담", "3차 남북정상회담", LocalDate.of(2018, 4, 27)),
            new KoreanEventSeed("N번방_사건", "텔레그램 N번방 사건", LocalDate.of(2018, 1, 1), LocalDate.of(2017, 1, 1), LocalDate.of(2018, 12, 31), "Nth Room case"),

            // 2017
            new KoreanEventSeed("박근혜_대통령_탄핵", "박근혜 대통령 탄핵", LocalDate.of(2017, 3, 10)),

            // 2016
            new KoreanEventSeed("박근혜_대통령_퇴진_운동", "박근혜 퇴진 촛불집회", LocalDate.of(2016, 10, 29)),

            // 2014
            new KoreanEventSeed("세월호_침몰_사고", "세월호 참사", LocalDate.of(2014, 4, 16)),

            // 2008
            new KoreanEventSeed("2008년_대한민국_미국산_쇠고기_수입_논란", "미국산 쇠고기 촛불시위", LocalDate.of(2008, 6, 10)),

            // 2007
            new KoreanEventSeed("2007년_남북정상회담", "2차 남북정상회담", LocalDate.of(2007, 10, 4), LocalDate.of(2007, 10, 3), LocalDate.of(2007, 10, 5)),

            // 2000
            new KoreanEventSeed("2000년_남북정상회담", "1차 남북정상회담", LocalDate.of(2000, 6, 14), LocalDate.of(2000, 6, 13), LocalDate.of(2000, 6, 15)),

            // 1997
            new KoreanEventSeed("1997년_대한민국_IMF_구제금융_요청", "IMF 외환위기", LocalDate.of(1997, 12, 18)),

            // 1993
            new KoreanEventSeed("문민정부", "문민정부 출범", LocalDate.of(1993, 2, 25)),

            // 1988
            new KoreanEventSeed("1988년_서울_올림픽", "서울 올림픽 개최", LocalDate.of(1988, 9, 17)),

            // 1987
            new KoreanEventSeed("6월_항쟁", "6월 민주항쟁", LocalDate.of(1987, 6, 10)),

            // 1980
            new KoreanEventSeed("5·18_광주_민주화_운동", "5.18 광주민주화운동", LocalDate.of(1980, 5, 18), LocalDate.of(1980, 5, 18), LocalDate.of(1980, 5, 27)),

            // 1979
            new KoreanEventSeed("12·12_군사_반란", "12.12 군사반란", LocalDate.of(1979, 12, 12)),
            new KoreanEventSeed("10·26_사건", "박정희 대통령 암살", LocalDate.of(1979, 10, 26)),

            // 1972
            new KoreanEventSeed("유신_헌법", "유신헌법 발표", LocalDate.of(1972, 10, 17), LocalDate.of(1972, 10, 17), LocalDate.of(1972, 10, 17), "Yushin Constitution"),

            // 1970
            new KoreanEventSeed("전태일", "전태일 분신 사건", LocalDate.of(1970, 11, 13)),

            // 1968
            new KoreanEventSeed("1·21_사태", "김신조 청와대 습격 사건", LocalDate.of(1968, 1, 21)),

            // 1965
            new KoreanEventSeed("한일기본조약", "한일협정 체결", LocalDate.of(1965, 6, 22)),

            // 1961
            new KoreanEventSeed("5·16_군사_정변", "5.16 군사정변", LocalDate.of(1961, 5, 16)),

            // 1960
            new KoreanEventSeed("4·19_혁명", "4.19 혁명", LocalDate.of(1960, 4, 19)),

            // 1953
            new KoreanEventSeed("한국_휴전_협정", "휴전협정", LocalDate.of(1953, 7, 27)),

            // 1950
            new KoreanEventSeed("한국_전쟁", "한국전쟁", LocalDate.of(1950, 6, 25), LocalDate.of(1950, 6, 25), LocalDate.of(1953, 7, 27)),

            // 1948
            new KoreanEventSeed("대한민국_정부_수립일", "대한민국 정부 수립", LocalDate.of(1948, 8, 15)),
            new KoreanEventSeed("제주_4·3_사건", "제주 4.3 사건", LocalDate.of(1948, 4, 3)),

            // 1945
            new KoreanEventSeed("8·15_광복", "광복", LocalDate.of(1945, 8, 15))
    );
}

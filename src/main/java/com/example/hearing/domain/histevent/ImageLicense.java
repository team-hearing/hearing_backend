package com.example.hearing.domain.histevent;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 이미지 라이선스 종류. FE의 ImageLicense 타입과 1:1 매칭.
 *
 * Java enum 명명 규칙은 언더스코어, FE TypeScript 타입은 하이픈을 쓰므로
 * @JsonValue로 직렬화 형식을 "CC-BY"처럼 통일해 응답한다. DB(@Enumerated.STRING)는
 * enum 이름(CC_BY) 그대로 저장된다.
 */
public enum ImageLicense {
    CC0("CC0"),
    CC_BY("CC-BY"),
    CC_BY_SA("CC-BY-SA"),
    PUBLIC_DOMAIN("PUBLIC_DOMAIN"),
    KOGL_TYPE1("KOGL_TYPE1"),
    KOGL_TYPE2("KOGL_TYPE2"),
    KOGL_TYPE3("KOGL_TYPE3"),
    KOGL_TYPE4("KOGL_TYPE4"),
    OTHER("OTHER");

    private final String jsonValue;

    ImageLicense(String jsonValue) {
        this.jsonValue = jsonValue;
    }

    @JsonValue
    public String getJsonValue() {
        return jsonValue;
    }

    @JsonCreator
    public static ImageLicense fromJson(String value) {
        for (ImageLicense l : values()) {
            if (l.jsonValue.equals(value) || l.name().equals(value)) {
                return l;
            }
        }
        return OTHER;
    }
}

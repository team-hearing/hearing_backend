package com.example.hearing.domain.histevent;

import jakarta.validation.constraints.NotNull;
import java.util.List;

/** imageIds 순서가 새 갤러리 순서. 첫 번째 id가 primary(썸네일)가 된다. */
public record ImageReorderRequest(@NotNull List<Long> imageIds) {}

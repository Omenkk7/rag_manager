package cn.hollis.llm.ragbase.model;

import java.util.List;

public record PagedResult<T>(List<T> items, long total) {
}

package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;

import java.util.List;

public interface ChunkStrategyHandler {

    String method();

    List<String> split(String content, ChunkStrategyRecord strategy);

    default boolean supports(String method) {
        return method().equalsIgnoreCase(method);
    }
}

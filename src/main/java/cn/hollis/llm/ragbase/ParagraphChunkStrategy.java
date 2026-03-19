package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;

import java.util.ArrayList;
import java.util.List;

public class ParagraphChunkStrategy implements ChunkStrategyHandler {

    @Override
    public String method() {
        return "PARAGRAPH";
    }

    @Override
    public List<String> split(String content, ChunkStrategyRecord strategy) {
        List<String> items = new ArrayList<>();
        for (String paragraph : content.split("\\R{2,}")) {
            String chunk = paragraph.trim();
            if (!chunk.isBlank()) {
                items.add(chunk);
            }
        }
        return items;
    }
}

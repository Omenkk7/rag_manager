package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;

import java.util.ArrayList;
import java.util.List;

public class FixedLengthChunkStrategy implements ChunkStrategyHandler {

    @Override
    public String method() {
        return "FIXED";
    }

    @Override
    public List<String> split(String content, ChunkStrategyRecord strategy) {
        int chunkSize = safe(strategy.chunkSize(), 300);
        int overlap = Math.max(0, safe(strategy.overlapSize(), 30));
        int step = Math.max(1, chunkSize - overlap);

        List<String> items = new ArrayList<>();
        for (int start = 0; start < content.length(); start += step) {
            int end = Math.min(content.length(), start + chunkSize);
            String chunk = content.substring(start, end).trim();
            if (!chunk.isBlank()) {
                items.add(chunk);
            }
        }
        return items;
    }

    private int safe(Integer value, int fallback) {
        return value == null || value <= 0 ? fallback : value;
    }
}

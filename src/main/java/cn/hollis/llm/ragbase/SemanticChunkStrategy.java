package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class SemanticChunkStrategy implements ChunkStrategyHandler {

    private static final Pattern SENTENCE_SPLITTER = Pattern.compile("(?<=[.!?;\\u3002\\uFF01\\uFF1F\\uFF1B])|\\R+");

    @Override
    public String method() {
        return "SEMANTIC";
    }

    @Override
    public List<String> split(String content, ChunkStrategyRecord strategy) {
        int targetSize = safe(strategy.chunkSize(), 220);
        List<String> items = new ArrayList<>();
        String[] sentences = SENTENCE_SPLITTER.split(content);
        StringBuilder builder = new StringBuilder();

        for (String sentence : sentences) {
            String trimmed = sentence.trim();
            if (trimmed.isBlank()) {
                continue;
            }
            if (builder.length() > 0 && builder.length() + trimmed.length() > targetSize) {
                items.add(builder.toString().trim());
                builder.setLength(0);
            }
            builder.append(trimmed);
            if (!isSentenceEnding(trimmed)) {
                builder.append(' ');
            }
        }

        if (builder.length() > 0) {
            items.add(builder.toString().trim());
        }
        return items;
    }

    private boolean isSentenceEnding(String value) {
        return value.endsWith(".")
                || value.endsWith("!")
                || value.endsWith("?")
                || value.endsWith("\u3002")
                || value.endsWith("\uFF01")
                || value.endsWith("\uFF1F")
                || value.endsWith("\uFF1B");
    }

    private int safe(Integer value, int fallback) {
        return value == null || value <= 0 ? fallback : value;
    }
}

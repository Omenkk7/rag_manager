package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;

import java.util.List;
import java.util.Objects;

public class StrategyBasedChunkingEngine {

    private final List<ChunkStrategyHandler> handlers;

    public StrategyBasedChunkingEngine() {
        this.handlers = List.of(
                new FixedLengthChunkStrategy(),
                new ParagraphChunkStrategy(),
                new SemanticChunkStrategy()
        );
    }

    public List<String> split(String content, ChunkStrategyRecord strategy) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        return handlers.stream()
                .filter(handler -> handler.supports(strategy.method()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unsupported chunk method: " + Objects.toString(strategy.method())))
                .split(content, strategy);
    }
}

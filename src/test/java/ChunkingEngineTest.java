package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

class ChunkingEngineTest {

    private final StrategyBasedChunkingEngine engine = new StrategyBasedChunkingEngine();

    @Test
    void shouldSplitByFixedLength() {
        ChunkStrategyRecord strategy = new ChunkStrategyRecord(1L, "fixed", "FIXED", 5, 1, "", "", null);
        List<String> chunks = engine.split("abcdefghijk", strategy);
        Assertions.assertEquals(List.of("abcde", "efghi", "ijkl", "k"), chunks);
    }

    @Test
    void shouldSplitByParagraph() {
        ChunkStrategyRecord strategy = new ChunkStrategyRecord(1L, "paragraph", "PARAGRAPH", 0, 0, "", "", null);
        List<String> chunks = engine.split("第一段\n\n第二段\n\n第三段", strategy);
        Assertions.assertEquals(List.of("第一段", "第二段", "第三段"), chunks);
    }

    @Test
    void shouldSplitBySemanticRule() {
        ChunkStrategyRecord strategy = new ChunkStrategyRecord(1L, "semantic", "SEMANTIC", 8, 0, "", "", null);
        List<String> chunks = engine.split("第一句。第二句。第三句。", strategy);
        Assertions.assertEquals(2, chunks.size());
        Assertions.assertTrue(chunks.get(0).contains("第一句"));
    }
}

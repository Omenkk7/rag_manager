package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.dao.DocumentChunkDao;
import cn.hollis.llm.ragbase.dao.SearchLogDao;
import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.model.DocumentChunkRecord;
import cn.hollis.llm.ragbase.model.SearchLogRecord;

import java.util.List;
import java.util.StringJoiner;

public class SearchService {

    private final DocumentChunkDao documentChunkDao;
    private final SearchLogDao searchLogDao;

    public SearchService(ConnectionManager connectionManager) {
        this.documentChunkDao = new DocumentChunkDao(connectionManager);
        this.searchLogDao = new SearchLogDao(connectionManager);
    }

    public SearchLogRecord executeSearch(String keyword) {
        long start = System.currentTimeMillis();
        List<DocumentChunkRecord> items = documentChunkDao.searchByKeyword(keyword);
        long elapsed = System.currentTimeMillis() - start;
        StringJoiner joiner = new StringJoiner(" | ");
        for (DocumentChunkRecord item : items) {
            joiner.add(item.documentTitle() + "#" + item.sequenceNo());
        }
        return searchLogDao.insert(keyword, joiner.toString(), items.size(), elapsed);
    }
}

package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.dao.ChunkStrategyDao;
import cn.hollis.llm.ragbase.dao.DocumentChunkDao;
import cn.hollis.llm.ragbase.dao.DocumentDao;
import cn.hollis.llm.ragbase.dao.EnhancedIndexStatusDao;
import cn.hollis.llm.ragbase.dao.KbDocRelationDao;
import cn.hollis.llm.ragbase.dao.KnowledgeBaseDao;
import cn.hollis.llm.ragbase.dao.ReportDao;
import cn.hollis.llm.ragbase.dao.SearchLogDao;
import cn.hollis.llm.ragbase.dao.UserDao;
import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.db.DatabaseBootstrap;
import cn.hollis.llm.ragbase.model.ChunkStrategyRecord;
import cn.hollis.llm.ragbase.model.DocumentChunkRecord;
import cn.hollis.llm.ragbase.model.DocumentRecord;
import cn.hollis.llm.ragbase.model.IndexStatusRecord;
import cn.hollis.llm.ragbase.model.KbDocRelationRecord;
import cn.hollis.llm.ragbase.model.KnowledgeBaseRecord;
import cn.hollis.llm.ragbase.model.PagedResult;
import cn.hollis.llm.ragbase.model.ReportRow;
import cn.hollis.llm.ragbase.model.SearchLogRecord;
import cn.hollis.llm.ragbase.model.UserRecord;

import java.util.List;

public class AdminService {

    private final DatabaseBootstrap bootstrap;
    private final UserDao userDao;
    private final DocumentDao documentDao;
    private final ChunkStrategyDao chunkStrategyDao;
    private final DocumentChunkDao documentChunkDao;
    private final EnhancedIndexStatusDao indexStatusDao;
    private final SearchLogDao searchLogDao;
    private final KnowledgeBaseDao knowledgeBaseDao;
    private final KbDocRelationDao relationDao;
    private final ReportDao reportDao;

    public AdminService(ConnectionManager connectionManager, DatabaseBootstrap bootstrap) {
        this.bootstrap = bootstrap;
        this.userDao = new UserDao(connectionManager);
        this.documentDao = new DocumentDao(connectionManager);
        this.chunkStrategyDao = new ChunkStrategyDao(connectionManager);
        this.documentChunkDao = new DocumentChunkDao(connectionManager);
        this.indexStatusDao = new EnhancedIndexStatusDao(connectionManager);
        this.searchLogDao = new SearchLogDao(connectionManager);
        this.knowledgeBaseDao = new KnowledgeBaseDao(connectionManager);
        this.relationDao = new KbDocRelationDao(connectionManager);
        this.reportDao = new ReportDao(connectionManager);
    }

    public void initializeSchema() {
        bootstrap.initializeSchema();
    }

    public void loadSampleData() {
        bootstrap.loadSampleData();
    }

    public List<UserRecord> listUsers(String keyword, String role) {
        return userDao.findAll(keyword, role);
    }

    public List<UserRecord> listUsers() {
        return listUsers(null, null);
    }

    public UserRecord login(String username, String password) {
        String normalized = username == null ? "" : username.trim();
        String normalizedPassword = password == null ? "" : password.trim();
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("账号不能为空");
        }
        if (normalizedPassword.isEmpty()) {
            throw new IllegalArgumentException("密码不能为空");
        }
        UserRecord user = userDao.findByUsername(normalized);
        if (user == null) {
            throw new IllegalArgumentException("账号不存在");
        }
        if (!userDao.verifyPassword(normalized, normalizedPassword)) {
            throw new IllegalArgumentException("密码错误");
        }
        return user;
    }

    public UserRecord addUser(String username, String password, String role) {
        return userDao.insert(username, password, role);
    }

    public List<DocumentRecord> listDocuments(String keyword, String type, String status) {
        return documentDao.findAll(keyword, type, status);
    }

    public List<DocumentRecord> listDocuments() {
        return listDocuments(null, null, null);
    }

    public List<DocumentRecord> listAllDocumentsBasic() {
        return documentDao.findAllBasic();
    }

    public DocumentRecord addDocument(String title, String type, String filePath, String content) {
        return documentDao.insert(title, type, filePath, content, "PENDING_CHUNK");
    }

    public List<ChunkStrategyRecord> listStrategies(String keyword, String method) {
        return chunkStrategyDao.findAll(keyword, method);
    }

    public List<ChunkStrategyRecord> listStrategies() {
        return listStrategies(null, null);
    }

    public ChunkStrategyRecord addStrategy(String name, String method, Integer chunkSize, Integer overlapSize, String separatorRule, String description) {
        return chunkStrategyDao.insert(name, method, chunkSize, overlapSize, separatorRule, description);
    }

    public PagedResult<DocumentChunkRecord> listChunks(String keyword, int page, int size) {
        return documentChunkDao.findPaged(keyword, page, size);
    }

    public List<IndexStatusRecord> listIndexStatuses(String keyword, String status) {
        return indexStatusDao.findAll(keyword, status);
    }

    public List<IndexStatusRecord> listIndexStatuses() {
        return listIndexStatuses(null, null);
    }

    public void updateIndexStatus(long indexStatusId, String status, String message) {
        indexStatusDao.updateStatus(indexStatusId, status, message);
    }

    public PagedResult<SearchLogRecord> listSearchLogs(String keyword, int page, int size) {
        return searchLogDao.findPaged(keyword, page, size);
    }

    public List<KnowledgeBaseRecord> listKnowledgeBases(String keyword, String theme) {
        return knowledgeBaseDao.findAll(keyword, theme);
    }

    public List<KnowledgeBaseRecord> listKnowledgeBases() {
        return listKnowledgeBases(null, null);
    }

    public KnowledgeBaseRecord addKnowledgeBase(String name, String theme, String description) {
        return knowledgeBaseDao.insert(name, theme, description);
    }

    public void bindDocumentToKnowledgeBase(long kbId, long docId) {
        relationDao.bind(kbId, docId);
    }

    public List<KbDocRelationRecord> listRelations(String keyword) {
        return relationDao.findAll(keyword);
    }

    public List<KbDocRelationRecord> listRelations() {
        return listRelations(null);
    }

    public List<ReportRow> documentChunkStats() {
        return reportDao.documentChunkCounts();
    }

    public List<ReportRow> knowledgeBaseStats() {
        return reportDao.knowledgeBaseDocCounts();
    }

    public List<ReportRow> searchHotStats() {
        return reportDao.searchHotKeywords();
    }
}

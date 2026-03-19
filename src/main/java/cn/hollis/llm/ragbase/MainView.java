package cn.hollis.llm.ragbase;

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
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.StringConverter;

import java.io.File;
import java.nio.file.Files;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.function.Function;

public class MainView extends BorderPane {

    private static final String APP_TITLE = "RAG Document Chunk and Index Manager";
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Stage stage;
    private final AdminService adminService;
    private final EnhancedChunkingService chunkingService;
    private final SearchService searchService;

    private final Label currentUserLabel = new Label("未登录");
    private final Label loginHintLabel = new Label("请先初始化数据库并准备用户数据。");
    private final Label loginFeedbackLabel = new Label(" ");
    private final TextField loginUsernameField = new TextField();
    private final PasswordField loginPasswordField = new PasswordField();
    private final Button loginButton = new Button("登录");
    private final Button logoutButton = new Button("退出");

    private final ObservableList<UserRecord> users = FXCollections.observableArrayList();
    private final ObservableList<DocumentRecord> documents = FXCollections.observableArrayList();
    private final ObservableList<ChunkStrategyRecord> strategies = FXCollections.observableArrayList();
    private final ObservableList<DocumentChunkRecord> chunks = FXCollections.observableArrayList();
    private final ObservableList<IndexStatusRecord> indexes = FXCollections.observableArrayList();
    private final ObservableList<SearchLogRecord> logs = FXCollections.observableArrayList();
    private final ObservableList<KnowledgeBaseRecord> knowledgeBases = FXCollections.observableArrayList();
    private final ObservableList<KbDocRelationRecord> relations = FXCollections.observableArrayList();
    private final ObservableList<ReportRow> docReports = FXCollections.observableArrayList();
    private final ObservableList<ReportRow> kbReports = FXCollections.observableArrayList();
    private final ObservableList<ReportRow> hotReports = FXCollections.observableArrayList();

    private final TableView<UserRecord> userTable = new TableView<>(users);
    private final TableView<DocumentRecord> documentTable = new TableView<>(documents);
    private final TableView<ChunkStrategyRecord> strategyTable = new TableView<>(strategies);
    private final TableView<DocumentChunkRecord> chunkTable = new TableView<>(chunks);
    private final TableView<IndexStatusRecord> indexTable = new TableView<>(indexes);
    private final TableView<SearchLogRecord> logTable = new TableView<>(logs);
    private final TableView<KnowledgeBaseRecord> kbTable = new TableView<>(knowledgeBases);
    private final TableView<KbDocRelationRecord> relationTable = new TableView<>(relations);
    private final TableView<ReportRow> docReportTable = new TableView<>(docReports);
    private final TableView<ReportRow> kbReportTable = new TableView<>(kbReports);
    private final TableView<ReportRow> hotReportTable = new TableView<>(hotReports);

    private final ComboBox<ChunkStrategyRecord> chunkStrategyCombo = new ComboBox<>();
    private final ComboBox<KnowledgeBaseRecord> kbCombo = new ComboBox<>();
    private final ComboBox<DocumentRecord> kbDocCombo = new ComboBox<>();
    private final TextField userFilterField = new TextField();
    private final ComboBox<String> userRoleFilter = new ComboBox<>();
    private final TextField documentFilterField = new TextField();
    private final ComboBox<String> documentTypeFilter = new ComboBox<>();
    private final ComboBox<String> documentStatusFilter = new ComboBox<>();
    private final TextField strategyFilterField = new TextField();
    private final ComboBox<String> strategyMethodFilter = new ComboBox<>();
    private final TextField chunkFilterField = new TextField();
    private final TextField chunkPageField = new TextField("1");
    private final TextField chunkSizeField = new TextField("10");
    private final Label chunkTotalLabel = new Label("总数: 0");
    private final TextField indexFilterField = new TextField();
    private final ComboBox<String> indexStatusFilter = new ComboBox<>();
    private final TextField logFilterField = new TextField();
    private final TextField logPageField = new TextField("1");
    private final TextField logSizeField = new TextField("10");
    private final Label logTotalLabel = new Label("总数: 0");
    private final TextField kbFilterField = new TextField();
    private final TextField kbThemeFilterField = new TextField();
    private final TextField relationFilterField = new TextField();

    private final TabPane mainTabs = new TabPane();
    private final VBox unauthenticatedPane = new VBox(12);
    private final ScrollPane contentScrollPane = new ScrollPane();

    private Tab userManagementTab;
    private Tab documentManagementTab;
    private Tab strategyManagementTab;
    private Tab chunkResultTab;
    private Tab indexManagementTab;
    private Tab searchLogTab;
    private Tab knowledgeManagementTab;
    private Tab reportManagementTab;

    private VBox documentAdminBox;
    private VBox knowledgeAdminBox;

    private UserRecord currentUser;

    public MainView(Stage stage, AdminService adminService, EnhancedChunkingService chunkingService, SearchService searchService) {
        this.stage = stage;
        this.adminService = adminService;
        this.chunkingService = chunkingService;
        this.searchService = searchService;

        initTables();
        decorateCombo(chunkStrategyCombo, strategy -> strategy == null ? "" : strategy.name() + " [" + strategy.method() + "]");
        decorateCombo(kbCombo, kb -> kb == null ? "" : kb.name());
        decorateCombo(kbDocCombo, doc -> doc == null ? "" : doc.title());
        decorateCombo(userRoleFilter, value -> value == null ? "" : value);
        decorateCombo(documentTypeFilter, value -> value == null ? "" : value);
        decorateCombo(documentStatusFilter, value -> value == null ? "" : value);
        decorateCombo(strategyMethodFilter, value -> value == null ? "" : value);
        decorateCombo(indexStatusFilter, value -> value == null ? "" : value);

        getStyleClass().add("app-root");
        mainTabs.getStyleClass().add("app-tabs");
        mainTabs.setStyle("-fx-padding: 12 0 0 0;");
        unauthenticatedPane.getStyleClass().add("auth-shell");
        currentUserLabel.getStyleClass().add("user-chip");
        logoutButton.getStyleClass().addAll("secondary-button", "toolbar-action");
        loginButton.getStyleClass().addAll("primary-button", "auth-submit");
        currentUserLabel.setStyle("-fx-padding: 10 18; -fx-font-size: 12px;");
        logoutButton.setStyle("-fx-padding: 10 20;");
        loginButton.setStyle("-fx-padding: 11 20; -fx-font-size: 13px;");
        mainTabs.setTabMinHeight(60);
        mainTabs.setTabMaxHeight(60);
        mainTabs.setTabMinWidth(142);

        loginUsernameField.setPromptText("请输入账号");
        loginPasswordField.setPromptText("请输入密码");
        loginUsernameField.setOnAction(event -> login());
        loginPasswordField.setOnAction(event -> login());
        loginUsernameField.textProperty().addListener((observable, oldValue, newValue) -> loginFeedbackLabel.setText(" "));
        loginPasswordField.textProperty().addListener((observable, oldValue, newValue) -> loginFeedbackLabel.setText(" "));
        loginButton.setDefaultButton(true);
        loginButton.setOnAction(event -> login());
        logoutButton.setOnAction(event -> logout());

        initTabs();
        initUnauthenticatedPane();

        setPadding(new Insets(28, 28, 22, 28));
        setTop(header());
        contentScrollPane.setFitToWidth(true);
        contentScrollPane.setFitToHeight(false);
        contentScrollPane.setPannable(true);
        contentScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        contentScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        contentScrollPane.setStyle("-fx-background-color: transparent; -fx-background: transparent;");
        setCenter(contentScrollPane);

        applySessionState();
    }

    public void bootstrap() {
        try {
            refreshAll();
        } catch (Exception e) {
            currentUser = null;
            applySessionState();
            warn("数据库尚未初始化，请先执行 schema.sql 和 sample_data.sql，或使用已初始化的数据环境。");
        }
    }

    private HBox header() {
        Label eyebrow = new Label("RAG WORKSPACE");
        eyebrow.getStyleClass().add("header-eyebrow");
        eyebrow.setStyle("-fx-font-size: 11px; -fx-font-weight: bold;");
        Label title = new Label("知识管理控制台");
        title.getStyleClass().add("header-title");
        title.setStyle("-fx-font-size: 28px; -fx-font-weight: bold;");
        Label subtitle = new Label("切片策略、文档索引、检索日志与知识库配置一体化工作区");
        subtitle.getStyleClass().add("header-subtitle");
        subtitle.setStyle("-fx-font-size: 13px;");

        VBox brandBlock = new VBox(10, eyebrow, title, subtitle);
        brandBlock.getStyleClass().add("brand-block");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(28, brandBlock, spacer, currentUserLabel, logoutButton);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("app-header");
        header.setPadding(new Insets(30, 34, 28, 34));
        header.setMinHeight(124);
        return header;
    }

    private void initTabs() {
        userManagementTab = createUserManagementTab();
        documentManagementTab = createDocumentTab();
        strategyManagementTab = createStrategyTab();
        chunkResultTab = createChunkTab();
        indexManagementTab = createIndexTab();
        searchLogTab = createSearchTab();
        knowledgeManagementTab = createKnowledgeTab();
        reportManagementTab = createReportTab();
        mainTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
    }

    private void initUnauthenticatedPane() {
        Label eyebrow = new Label("RAG MANAGEMENT");
        eyebrow.getStyleClass().add("auth-eyebrow");

        Label title = new Label("账号密码登录");
        title.getStyleClass().add("auth-title");

        Label description = new Label("请输入账号和密码进入系统。管理员与普通用户登录后会看到不同的页面状态。");
        description.setWrapText(true);
        description.getStyleClass().add("auth-description");

        loginUsernameField.setMaxWidth(Double.MAX_VALUE);
        loginPasswordField.setMaxWidth(Double.MAX_VALUE);
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setPrefHeight(44);

        loginFeedbackLabel.setWrapText(true);
        loginFeedbackLabel.setMinHeight(20);
        loginFeedbackLabel.getStyleClass().add("auth-feedback");
        loginHintLabel.setWrapText(true);
        loginHintLabel.getStyleClass().add("auth-hint");

        VBox card = new VBox(
                16,
                eyebrow,
                title,
                description,
                new Label("账号"),
                loginUsernameField,
                new Label("密码"),
                loginPasswordField,
                loginFeedbackLabel,
                loginButton,
                loginHintLabel
        );
        card.getStyleClass().add("auth-card");
        card.setMaxWidth(420);
        card.setPadding(new Insets(34));
        card.setSpacing(16);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setStyle("-fx-background-color: rgba(255,255,255,0.98);"
                + "-fx-border-radius: 22;"
                + "-fx-background-radius: 22;"
                + "-fx-border-color: rgba(15, 76, 129, 0.12);"
                + "-fx-effect: dropshadow(gaussian, rgba(16, 42, 67, 0.16), 28, 0.18, 0, 12);");

        unauthenticatedPane.getChildren().setAll(card);
        unauthenticatedPane.setAlignment(Pos.CENTER);
        unauthenticatedPane.setPadding(new Insets(64));
    }

    private Tab createUserManagementTab() {
        TextField username = new TextField();
        PasswordField password = new PasswordField();
        password.setPromptText("至少输入 6 位密码");
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList("ADMIN", "USER"));
        role.getSelectionModel().selectFirst();

        userFilterField.setPromptText("请输入用户名关键字");
        userRoleFilter.setItems(FXCollections.observableArrayList("全部角色", "ADMIN", "USER"));
        userRoleFilter.getSelectionModel().selectFirst();

        Button add = new Button("新增用户");
        add.setOnAction(event -> run("新增用户成功", () -> {
            requireAdmin();
            require(!username.getText().isBlank(), "用户名不能为空");
            require(!password.getText().isBlank(), "密码不能为空");
            require(password.getText().trim().length() >= 6, "密码长度不能少于 6 位");
            adminService.addUser(username.getText().trim(), password.getText().trim(), role.getValue());
            username.clear();
            password.clear();
            refreshUsers();
        }));
        add.getStyleClass().add("primary-button");

        Button resetFilter = new Button("重置");
        resetFilter.getStyleClass().add("secondary-button");
        resetFilter.setOnAction(event -> {
            userFilterField.clear();
            userRoleFilter.getSelectionModel().selectFirst();
            refreshUsers();
        });

        Button query = new Button("查询");
        query.getStyleClass().add("secondary-button");
        query.setOnAction(event -> run("用户列表已刷新", this::refreshUsers));

        VBox form = new VBox(
                12,
                row(new Label("用户名"), username, new Label("密码"), password),
                row(new Label("角色"), role, add)
        );

        VBox listCard = viewerCard(
                "用户列表",
                "当前系统中的用户账号、角色与创建时间，支持按用户名和角色筛选。",
                row(new Label("关键词"), userFilterField, new Label("角色"), userRoleFilter, query, resetFilter),
                userTable
        );
        VBox.setVgrow(listCard, Priority.ALWAYS);
        VBox box = tabCanvas(
                editorCard("新增用户", "在这里配置账号、密码和角色。系统会自动使用用户名作为显示名。", form),
                listCard
        );
        return new Tab("用户管理", box);
    }

    private Tab createDocumentTab() {
        TextField title = new TextField();
        TextField type = new TextField("txt");
        TextField filePath = new TextField();
        TextArea content = new TextArea();
        content.setPrefRowCount(6);
        documentFilterField.setPromptText("请输入标题或文件路径关键字");
        documentTypeFilter.setItems(FXCollections.observableArrayList("全部类型", "txt", "md"));
        documentTypeFilter.getSelectionModel().selectFirst();
        documentStatusFilter.setItems(FXCollections.observableArrayList("全部状态", "PENDING_CHUNK", "CHUNKED", "INDEXING", "INDEXED", "FAILED"));
        documentStatusFilter.getSelectionModel().selectFirst();

        Button choose = new Button("选择文件");
        choose.setOnAction(event -> {
            requireAdmin();
            FileChooser chooser = new FileChooser();
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text/Markdown", "*.txt", "*.md"));
            File file = chooser.showOpenDialog(stage);
            if (file != null) {
                filePath.setText(file.getAbsolutePath());
                try {
                    content.setText(Files.readString(file.toPath()));
                } catch (Exception e) {
                    error(e);
                }
            }
        });

        Button add = new Button("新增文档");
        add.setOnAction(event -> run("新增文档成功", () -> {
            requireAdmin();
            require(!title.getText().isBlank(), "文档标题不能为空");
            require(!type.getText().isBlank(), "文档类型不能为空");
            adminService.addDocument(title.getText().trim(), type.getText().trim(), filePath.getText().trim(), content.getText());
            title.clear();
            filePath.clear();
            content.clear();
            refreshDocuments();
            refreshReferenceData();
        }));
        add.getStyleClass().add("primary-button");

        Button chunk = new Button("对选中文档切片");
        chunk.setOnAction(event -> run("切片完成", () -> {
            requireAdmin();
            DocumentRecord document = documentTable.getSelectionModel().getSelectedItem();
            ChunkStrategyRecord strategy = chunkStrategyCombo.getValue();
            require(document != null, "请先选择文档");
            require(strategy != null, "请选择切片策略");
            int count = chunkingService.chunkDocument(document.id(), strategy.id());
            refreshDocuments();
            refreshChunks();
            refreshIndexes();
            refreshReports();
        }));
        chunk.getStyleClass().add("primary-button");
        choose.getStyleClass().add("secondary-button");

        Button query = new Button("查询");
        query.getStyleClass().add("secondary-button");
        query.setOnAction(event -> run("文档列表已刷新", this::refreshDocuments));

        Button reset = new Button("重置");
        reset.getStyleClass().add("secondary-button");
        reset.setOnAction(event -> {
            documentFilterField.clear();
            documentTypeFilter.getSelectionModel().selectFirst();
            documentStatusFilter.getSelectionModel().selectFirst();
            refreshDocuments();
        });

        documentAdminBox = editorCard(
                "文档录入与切片",
                "上方负责文档新增与切片配置，下方表格负责展示当前文档数据。",
                row(new Label("标题"), title, new Label("类型"), type),
                row(new Label("文件"), filePath, choose, add),
                content,
                row(new Label("切片策略"), chunkStrategyCombo, chunk)
        );

        VBox dataCard = viewerCard(
                "文档总览",
                "集中查看文档状态、类型、上传时间与文件路径。",
                row(new Label("关键词"), documentFilterField, new Label("类型"), documentTypeFilter, new Label("状态"), documentStatusFilter, query, reset),
                documentTable
        );
        VBox.setVgrow(dataCard, Priority.ALWAYS);
        VBox box = tabCanvas(documentAdminBox, dataCard);
        return new Tab("文档管理", box);
    }

    private Tab createStrategyTab() {
        TextField name = new TextField();
        ComboBox<String> method = new ComboBox<>(FXCollections.observableArrayList("FIXED", "PARAGRAPH", "SEMANTIC"));
        method.getSelectionModel().selectFirst();
        strategyFilterField.setPromptText("请输入策略名或描述关键字");
        strategyMethodFilter.setItems(FXCollections.observableArrayList("全部方式", "FIXED", "PARAGRAPH", "SEMANTIC"));
        strategyMethodFilter.getSelectionModel().selectFirst();
        TextField chunkSize = new TextField("300");
        TextField overlap = new TextField("30");
        TextField separator = new TextField();
        TextField desc = new TextField();

        Button add = new Button("新增策略");
        add.setOnAction(event -> run("新增策略成功", () -> {
            requireAdmin();
            require(!name.getText().isBlank(), "策略名不能为空");
            adminService.addStrategy(
                    name.getText().trim(),
                    method.getValue(),
                    nullableInt(chunkSize.getText()),
                    nullableInt(overlap.getText()),
                    separator.getText().trim(),
                    desc.getText().trim()
            );
            name.clear();
            separator.clear();
            desc.clear();
            refreshStrategies();
            refreshReferenceData();
        }));
        add.getStyleClass().add("primary-button");

        Button query = new Button("查询");
        query.getStyleClass().add("secondary-button");
        query.setOnAction(event -> run("策略列表已刷新", this::refreshStrategies));

        Button reset = new Button("重置");
        reset.getStyleClass().add("secondary-button");
        reset.setOnAction(event -> {
            strategyFilterField.clear();
            strategyMethodFilter.getSelectionModel().selectFirst();
            refreshStrategies();
        });

        VBox formCard = editorCard(
                "新增切片策略",
                "这里配置切片方式、长度、重叠与分隔规则。",
                row(new Label("策略"), name, new Label("方式"), method),
                row(new Label("长度"), chunkSize, new Label("重叠"), overlap, new Label("分隔"), separator),
                row(new Label("描述"), desc, add)
        );
        VBox listCard = viewerCard(
                "策略清单",
                "展示当前所有切片策略及其关键参数。",
                row(new Label("关键词"), strategyFilterField, new Label("方式"), strategyMethodFilter, query, reset),
                strategyTable
        );
        VBox.setVgrow(listCard, Priority.ALWAYS);
        VBox box = tabCanvas(formCard, listCard);
        return new Tab("切片策略", box);
    }

    private Tab createChunkTab() {
        chunkFilterField.setPromptText("请输入文档名、策略名或内容关键字");
        Button query = new Button("查询");
        query.setOnAction(event -> run("切片列表已刷新", this::refreshChunks));
        Button prev = new Button("上一页");
        prev.setOnAction(event -> movePage(chunkPageField, -1, this::refreshChunks));
        Button next = new Button("下一页");
        next.setOnAction(event -> movePage(chunkPageField, 1, this::refreshChunks));

        HBox actionRow = row(
                new Label("筛选"), chunkFilterField,
                new Label("页码"), chunkPageField,
                new Label("页大小"), chunkSizeField,
                query, prev, next, chunkTotalLabel
        );
        VBox filterCard = editorCard(
                "结果筛选",
                "通过关键词、页码和页大小快速定位目标切片。",
                actionRow
        );
        VBox listCard = viewerCard(
                "切片结果",
                "展示切片内容、字符数和来源策略。",
                chunkTable
        );
        VBox.setVgrow(listCard, Priority.ALWAYS);
        VBox box = tabCanvas(filterCard, listCard);
        return new Tab("切片结果", box);
    }

    private Tab createIndexTab() {
        ComboBox<String> status = new ComboBox<>(FXCollections.observableArrayList("PENDING", "INDEXING", "INDEXED", "FAILED"));
        status.getSelectionModel().selectFirst();
        TextField message = new TextField();
        indexFilterField.setPromptText("请输入文档标题或备注关键字");
        indexStatusFilter.setItems(FXCollections.observableArrayList("全部状态", "PENDING", "INDEXING", "INDEXED", "FAILED"));
        indexStatusFilter.getSelectionModel().selectFirst();

        Button update = new Button("更新状态");
        update.setOnAction(event -> run("索引状态更新成功", () -> {
            requireAdmin();
            IndexStatusRecord item = indexTable.getSelectionModel().getSelectedItem();
            require(item != null, "请先选择索引记录");
            adminService.updateIndexStatus(item.id(), status.getValue(), message.getText().trim());
            message.clear();
            refreshIndexes();
            refreshDocuments();
        }));
        update.getStyleClass().add("primary-button");

        Button query = new Button("查询");
        query.getStyleClass().add("secondary-button");
        query.setOnAction(event -> run("索引列表已刷新", this::refreshIndexes));

        Button reset = new Button("重置");
        reset.getStyleClass().add("secondary-button");
        reset.setOnAction(event -> {
            indexFilterField.clear();
            indexStatusFilter.getSelectionModel().selectFirst();
            refreshIndexes();
        });

        VBox actionCard = editorCard(
                "索引状态变更",
                "上方用于维护索引状态，下面的表格用于查看所有索引记录。",
                row(new Label("状态"), status, new Label("备注"), message, update)
        );
        VBox listCard = viewerCard(
                "索引记录",
                "展示文档与切片的当前索引状态、备注与更新时间。",
                row(new Label("关键词"), indexFilterField, new Label("状态"), indexStatusFilter, query, reset),
                indexTable
        );
        VBox.setVgrow(listCard, Priority.ALWAYS);
        VBox box = tabCanvas(actionCard, listCard);
        return new Tab("索引管理", box);
    }

    private Tab createSearchTab() {
        TextField keyword = new TextField();
        logFilterField.setPromptText("请输入检索关键词");

        Button search = new Button("执行检索并记录日志");
        search.setOnAction(event -> run("检索完成", () -> {
            requireLoggedIn();
            require(!keyword.getText().isBlank(), "检索关键词不能为空");
            searchService.executeSearch(keyword.getText().trim());
            refreshLogs();
            refreshReports();
        }));
        search.getStyleClass().add("primary-button");

        Button query = new Button("查询日志");
        query.setOnAction(event -> run("日志已刷新", this::refreshLogs));
        Button prev = new Button("上一页");
        prev.setOnAction(event -> movePage(logPageField, -1, this::refreshLogs));
        Button next = new Button("下一页");
        next.setOnAction(event -> movePage(logPageField, 1, this::refreshLogs));

        VBox actionCard = editorCard(
                "即时检索",
                "支持直接执行检索，并且在同页查看日志过滤结果。",
                row(new Label("即时检索"), keyword, search),
                row(new Label("日志筛选"), logFilterField, new Label("页码"), logPageField, new Label("页大小"), logSizeField, query, prev, next, logTotalLabel)
        );
        VBox logCard = viewerCard(
                "检索日志",
                "集中展示关键词、命中切片与耗时信息。",
                logTable
        );
        VBox.setVgrow(logCard, Priority.ALWAYS);
        VBox box = tabCanvas(actionCard, logCard);
        return new Tab("检索日志", box);
    }

    private Tab createKnowledgeTab() {
        TextField name = new TextField();
        TextField theme = new TextField();
        TextField desc = new TextField();
        kbFilterField.setPromptText("请输入知识库名称或描述关键字");
        kbThemeFilterField.setPromptText("请输入主题关键字");
        relationFilterField.setPromptText("请输入知识库或文档关键字");

        Button add = new Button("新增知识库");
        add.setOnAction(event -> run("新增知识库成功", () -> {
            requireAdmin();
            require(!name.getText().isBlank(), "知识库名不能为空");
            require(!theme.getText().isBlank(), "主题不能为空");
            adminService.addKnowledgeBase(name.getText().trim(), theme.getText().trim(), desc.getText().trim());
            name.clear();
            theme.clear();
            desc.clear();
            refreshKnowledgeBases();
            refreshReferenceData();
            refreshReports();
        }));
        add.getStyleClass().add("primary-button");

        Button bind = new Button("绑定文档");
        bind.setOnAction(event -> run("绑定成功", () -> {
            requireAdmin();
            KnowledgeBaseRecord kb = kbCombo.getValue();
            DocumentRecord doc = kbDocCombo.getValue();
            require(kb != null, "请选择知识库");
            require(doc != null, "请选择文档");
            adminService.bindDocumentToKnowledgeBase(kb.id(), doc.id());
            refreshKnowledgeBases();
            refreshRelations();
            refreshReports();
        }));
        bind.getStyleClass().add("primary-button");

        Button query = new Button("查询");
        query.getStyleClass().add("secondary-button");
        query.setOnAction(event -> run("知识库列表已刷新", () -> {
            refreshKnowledgeBases();
            refreshRelations();
        }));

        Button reset = new Button("重置");
        reset.getStyleClass().add("secondary-button");
        reset.setOnAction(event -> {
            kbFilterField.clear();
            kbThemeFilterField.clear();
            relationFilterField.clear();
            refreshKnowledgeBases();
            refreshRelations();
        });

        knowledgeAdminBox = editorCard(
                "知识库编排",
                "在这里新增知识库并建立文档绑定关系，下方展示当前分组结果。",
                row(new Label("名称"), name, new Label("主题"), theme, new Label("描述"), desc, add),
                row(new Label("知识库"), kbCombo, new Label("文档"), kbDocCombo, bind)
        );

        HBox tables = new HBox(18, kbTable, relationTable);
        tables.setPadding(new Insets(6, 0, 0, 0));
        HBox.setHgrow(kbTable, Priority.ALWAYS);
        HBox.setHgrow(relationTable, Priority.ALWAYS);

        VBox dataCard = viewerCard(
                "知识库与绑定关系",
                "左侧展示知识库概览，右侧展示知识库与文档的绑定记录。",
                row(new Label("知识库关键词"), kbFilterField, new Label("主题"), kbThemeFilterField, new Label("绑定关键词"), relationFilterField, query, reset),
                tables
        );
        VBox.setVgrow(dataCard, Priority.ALWAYS);
        VBox box = tabCanvas(knowledgeAdminBox, dataCard);
        return new Tab("知识库分组", box);
    }

    private Tab createReportTab() {
        VBox docCard = viewerCard(
                "文档切片统计",
                "按文档维度查看切片数量分布。",
                docReportTable
        );
        VBox kbCard = viewerCard(
                "知识库统计",
                "按知识库查看已绑定文档数量。",
                kbReportTable
        );
        VBox hotCard = viewerCard(
                "检索热词统计",
                "追踪系统中最常被检索的关键词。",
                hotReportTable
        );
        HBox cards = new HBox(20, docCard, kbCard, hotCard);
        cards.setPadding(new Insets(6, 0, 0, 0));
        HBox.setHgrow(docCard, Priority.ALWAYS);
        HBox.setHgrow(kbCard, Priority.ALWAYS);
        HBox.setHgrow(hotCard, Priority.ALWAYS);
        VBox.setVgrow(docCard, Priority.ALWAYS);
        VBox.setVgrow(kbCard, Priority.ALWAYS);
        VBox.setVgrow(hotCard, Priority.ALWAYS);
        VBox box = tabCanvas(cards);
        VBox.setVgrow(cards, Priority.ALWAYS);
        return new Tab("统计报表", box);
    }

    private void initTables() {
        initTable(userTable, List.of(
                col("ID", user -> text(user.id())),
                col("用户名", UserRecord::username),
                col("角色", UserRecord::role),
                col("创建时间", user -> time(user.createdAt()))
        ));
        initTable(documentTable, List.of(
                col("ID", document -> text(document.id())),
                col("标题", DocumentRecord::title),
                col("类型", DocumentRecord::type),
                col("状态", DocumentRecord::status),
                col("上传时间", document -> time(document.uploadTime())),
                col("文件路径", document -> safe(document.filePath()))
        ));
        initTable(strategyTable, List.of(
                col("ID", strategy -> text(strategy.id())),
                col("策略", ChunkStrategyRecord::name),
                col("方式", ChunkStrategyRecord::method),
                col("长度", strategy -> text(strategy.chunkSize())),
                col("重叠", strategy -> text(strategy.overlapSize())),
                col("描述", strategy -> safe(strategy.description()))
        ));
        initTable(chunkTable, List.of(
                col("ID", chunk -> text(chunk.id())),
                col("文档", DocumentChunkRecord::documentTitle),
                col("序号", chunk -> text(chunk.sequenceNo())),
                col("字符数", chunk -> text(chunk.charCount())),
                col("策略", DocumentChunkRecord::strategyName),
                col("内容", DocumentChunkRecord::content)
        ));
        initTable(indexTable, List.of(
                col("文档ID", index -> text(index.documentId())),
                col("文档标题", IndexStatusRecord::documentTitle),
                col("状态", IndexStatusRecord::status),
                col("备注", index -> safe(index.message())),
                col("更新时间", index -> time(index.updatedAt()))
        ));
        initTable(logTable, List.of(
                col("ID", log -> text(log.id())),
                col("关键词", SearchLogRecord::keyword),
                col("命中数", log -> text(log.hitCount())),
                col("耗时", log -> text(log.elapsedMs())),
                col("命中切片", log -> safe(log.hitChunks())),
                col("时间", log -> time(log.searchedAt()))
        ));
        initTable(kbTable, List.of(
                col("ID", kb -> text(kb.id())),
                col("名称", KnowledgeBaseRecord::name),
                col("主题", KnowledgeBaseRecord::theme),
                col("文档数", kb -> text(kb.documentCount())),
                col("描述", kb -> safe(kb.description()))
        ));
        initTable(relationTable, List.of(
                col("ID", relation -> text(relation.id())),
                col("知识库", KbDocRelationRecord::kbName),
                col("文档", KbDocRelationRecord::documentTitle),
                col("绑定时间", relation -> time(relation.createdAt()))
        ));
        initTable(docReportTable, List.of(
                col("文档", ReportRow::name),
                col("切片数", row -> text(row.value()))
        ));
        initTable(kbReportTable, List.of(
                col("知识库", ReportRow::name),
                col("文档数", row -> text(row.value()))
        ));
        initTable(hotReportTable, List.of(
                col("关键词", ReportRow::name),
                col("检索次数", row -> text(row.value()))
        ));
    }

    private <T> void initTable(TableView<T> table, List<TableColumn<T, ?>> columns) {
        table.getColumns().setAll(columns);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.getStyleClass().add("data-table");
        table.setFixedCellSize(38);
        table.setMinHeight(300);
        table.setPlaceholder(new Label("暂无数据"));
    }

    private VBox tabCanvas(Node... sections) {
        VBox shell = new VBox(28, sections);
        shell.getStyleClass().add("tab-canvas");
        shell.setPadding(new Insets(12, 0, 2, 0));
        if (sections.length > 0) {
            VBox.setVgrow(sections[sections.length - 1], Priority.ALWAYS);
        }
        return shell;
    }

    private VBox editorCard(String title, String subtitle, Node... content) {
        return panelCard("操作区", title, subtitle, "editor-card", content);
    }

    private VBox viewerCard(String title, String subtitle, Node... content) {
        return panelCard("显示区", title, subtitle, "viewer-card", content);
    }

    private VBox panelCard(String eyebrowText, String titleText, String subtitleText, String variant, Node... content) {
        Label eyebrow = new Label(eyebrowText);
        eyebrow.getStyleClass().add("panel-eyebrow");

        Label title = new Label(titleText);
        title.getStyleClass().add("panel-title");

        Label subtitle = new Label(subtitleText);
        subtitle.setWrapText(true);
        subtitle.getStyleClass().add("panel-subtitle");

        VBox headerBlock = new VBox(8, eyebrow, title, subtitle);
        VBox card = new VBox(18, headerBlock);
        card.getStyleClass().addAll("panel-card", variant);
        card.setSpacing(18);
        card.setPadding(new Insets(26, 28, 26, 28));
        card.setMaxWidth(Double.MAX_VALUE);
        if ("editor-card".equals(variant)) {
            card.setStyle("-fx-background-color: linear-gradient(to bottom right, #fff7ed, #fffdf8);"
                    + "-fx-border-color: #f7c58a;"
                    + "-fx-border-width: 1.2;"
                    + "-fx-border-radius: 20;"
                    + "-fx-background-radius: 20;"
                    + "-fx-effect: dropshadow(gaussian, rgba(163, 92, 40, 0.10), 24, 0.16, 0, 8);");
        } else {
            card.setStyle("-fx-background-color: linear-gradient(to bottom right, #ffffff, #f7fbff);"
                    + "-fx-border-color: #bfd3ea;"
                    + "-fx-border-width: 1.2;"
                    + "-fx-border-radius: 20;"
                    + "-fx-background-radius: 20;"
                    + "-fx-effect: dropshadow(gaussian, rgba(15, 76, 129, 0.10), 24, 0.16, 0, 8);");
        }
        for (Node node : content) {
            if ("viewer-card".equals(variant) && (node instanceof TableView || node instanceof HBox || node instanceof VBox)) {
                VBox.setVgrow(node, Priority.ALWAYS);
            }
            card.getChildren().add(node);
        }
        return card;
    }

    private void refreshAll() {
        refreshUsers();
        refreshDocuments();
        refreshStrategies();
        refreshChunks();
        refreshIndexes();
        refreshLogs();
        refreshKnowledgeBases();
        refreshRelations();
        refreshReports();
        refreshReferenceData();
        applySessionState();
    }

    private void refreshUsers() {
        users.setAll(adminService.listUsers(
                trimmed(userFilterField.getText()),
                normalizedFilterValue(userRoleFilter.getValue(), "全部角色")
        ));
        syncCurrentUser();
        updateLoginHint();
    }

    private void refreshDocuments() {
        documents.setAll(adminService.listDocuments(
                trimmed(documentFilterField.getText()),
                normalizedFilterValue(documentTypeFilter.getValue(), "全部类型"),
                normalizedFilterValue(documentStatusFilter.getValue(), "全部状态")
        ));
    }

    private void refreshStrategies() {
        strategies.setAll(adminService.listStrategies(
                trimmed(strategyFilterField.getText()),
                normalizedFilterValue(strategyMethodFilter.getValue(), "全部方式")
        ));
    }

    private void refreshChunks() {
        int page = positive(chunkPageField.getText(), 1);
        int size = positive(chunkSizeField.getText(), 10);
        PagedResult<DocumentChunkRecord> result = adminService.listChunks(chunkFilterField.getText().trim(), page, size);
        chunks.setAll(result.items());
        chunkTotalLabel.setText("总数: " + result.total());
        chunkPageField.setText(String.valueOf(page));
    }

    private void refreshIndexes() {
        indexes.setAll(adminService.listIndexStatuses(
                trimmed(indexFilterField.getText()),
                normalizedFilterValue(indexStatusFilter.getValue(), "全部状态")
        ));
    }

    private void refreshLogs() {
        int page = positive(logPageField.getText(), 1);
        int size = positive(logSizeField.getText(), 10);
        PagedResult<SearchLogRecord> result = adminService.listSearchLogs(logFilterField.getText().trim(), page, size);
        logs.setAll(result.items());
        logTotalLabel.setText("总数: " + result.total());
        logPageField.setText(String.valueOf(page));
    }

    private void refreshKnowledgeBases() {
        knowledgeBases.setAll(adminService.listKnowledgeBases(
                trimmed(kbFilterField.getText()),
                trimmed(kbThemeFilterField.getText())
        ));
    }

    private void refreshRelations() {
        relations.setAll(adminService.listRelations(trimmed(relationFilterField.getText())));
    }

    private void refreshReports() {
        docReports.setAll(adminService.documentChunkStats());
        kbReports.setAll(adminService.knowledgeBaseStats());
        hotReports.setAll(adminService.searchHotStats());
    }

    private void refreshReferenceData() {
        List<DocumentRecord> docList = adminService.listAllDocumentsBasic();
        List<KnowledgeBaseRecord> kbList = adminService.listKnowledgeBases();
        List<ChunkStrategyRecord> strategyList = adminService.listStrategies();
        kbDocCombo.setItems(FXCollections.observableArrayList(docList));
        kbCombo.setItems(FXCollections.observableArrayList(kbList));
        chunkStrategyCombo.setItems(FXCollections.observableArrayList(strategyList));
        if (!docList.isEmpty() && kbDocCombo.getValue() == null) {
            kbDocCombo.getSelectionModel().selectFirst();
        }
        if (!kbList.isEmpty() && kbCombo.getValue() == null) {
            kbCombo.getSelectionModel().selectFirst();
        }
        if (!strategyList.isEmpty() && chunkStrategyCombo.getValue() == null) {
            chunkStrategyCombo.getSelectionModel().selectFirst();
        }
    }

    private void login() {
        loginFeedbackLabel.setText(" ");
        try {
            UserRecord user = adminService.login(loginUsernameField.getText(), loginPasswordField.getText());
            currentUser = user;
            loginPasswordField.clear();
            applySessionState();
        } catch (Exception e) {
            String message = root(e);
            loginFeedbackLabel.setText(message);
        }
    }

    private void logout() {
        currentUser = null;
        loginUsernameField.clear();
        loginPasswordField.clear();
        loginFeedbackLabel.setText(" ");
        applySessionState();
    }

    private void syncCurrentUser() {
        if (currentUser == null) {
            return;
        }
        for (UserRecord user : users) {
            if (user.username().equalsIgnoreCase(currentUser.username())) {
                currentUser = user;
                return;
            }
        }
        currentUser = null;
        warn("当前登录用户不存在，请重新登录");
    }

    private void updateLoginHint() {
        if (users.isEmpty()) {
            loginHintLabel.setText("当前没有可登录用户。请先执行 schema.sql 和 sample_data.sql，或由管理员创建用户。");
            return;
        }
        StringJoiner joiner = new StringJoiner(", ");
        for (UserRecord user : users) {
            joiner.add(user.username() + " (" + user.role() + ")");
        }
        loginHintLabel.setText("可登录用户: " + joiner + "\n如已加载样例数据，可使用 admin / admin123 或 reader / reader123");
    }

    private void applySessionState() {
        boolean loggedIn = currentUser != null;
        boolean admin = isAdmin();

        currentUserLabel.setText(loggedIn
                ? currentUser.displayName() + " / " + currentUser.username() + " [" + currentUser.role() + "]"
                : "未登录");
        currentUserLabel.setVisible(loggedIn);
        currentUserLabel.setManaged(loggedIn);

        loginUsernameField.setVisible(!loggedIn);
        loginUsernameField.setManaged(!loggedIn);
        loginPasswordField.setVisible(!loggedIn);
        loginPasswordField.setManaged(!loggedIn);
        loginButton.setVisible(!loggedIn);
        loginButton.setManaged(!loggedIn);
        logoutButton.setVisible(loggedIn);
        logoutButton.setManaged(loggedIn);

        setNodeVisible(documentAdminBox, admin);
        setNodeVisible(knowledgeAdminBox, admin);

        configureVisibleTabs();
        contentScrollPane.setContent(loggedIn ? mainTabs : unauthenticatedPane);
        stage.setTitle(loggedIn
                ? APP_TITLE + " - " + currentUser.displayName() + " [" + currentUser.role() + "]"
                : APP_TITLE);
    }

    private void configureVisibleTabs() {
        if (currentUser == null) {
            mainTabs.getTabs().clear();
            return;
        }

        List<Tab> visibleTabs = new ArrayList<>();
        if (isAdmin()) {
            visibleTabs.add(userManagementTab);
        }
        visibleTabs.add(documentManagementTab);
        if (isAdmin()) {
            visibleTabs.add(strategyManagementTab);
        }
        visibleTabs.add(chunkResultTab);
        if (isAdmin()) {
            visibleTabs.add(indexManagementTab);
        }
        visibleTabs.add(searchLogTab);
        visibleTabs.add(knowledgeManagementTab);
        if (isAdmin()) {
            visibleTabs.add(reportManagementTab);
        }

        mainTabs.getTabs().setAll(visibleTabs);
        if (!visibleTabs.isEmpty() && !visibleTabs.contains(mainTabs.getSelectionModel().getSelectedItem())) {
            mainTabs.getSelectionModel().selectFirst();
        }
    }

    private void movePage(TextField pageField, int delta, Runnable refresh) {
        int next = Math.max(1, positive(pageField.getText(), 1) + delta);
        pageField.setText(String.valueOf(next));
        run("翻页完成", refresh);
    }

    private HBox row(Node... nodes) {
        HBox box = new HBox(12, nodes);
        box.getStyleClass().add("form-row");
        box.setPadding(new Insets(2, 0, 2, 0));
        for (Node node : nodes) {
            if (node instanceof Label label) {
                label.getStyleClass().add("form-label");
            }
            if (node instanceof TextField || node instanceof PasswordField || node instanceof ComboBox || node instanceof TextArea) {
                HBox.setHgrow(node, Priority.ALWAYS);
            }
        }
        return box;
    }

    private <T> TableColumn<T, String> col(String title, Function<T, String> mapper) {
        TableColumn<T, String> column = new TableColumn<>(title);
        column.setCellValueFactory(data -> new ReadOnlyStringWrapper(mapper.apply(data.getValue())));
        return column;
    }

    private <T> void decorateCombo(ComboBox<T> combo, Function<T, String> mapper) {
        combo.setConverter(new StringConverter<>() {
            @Override
            public String toString(T object) {
                return mapper.apply(object);
            }

            @Override
            public T fromString(String string) {
                return null;
            }
        });
        combo.setCellFactory(ignored -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : mapper.apply(item));
            }
        });
    }

    private Integer nullableInt(String text) {
        String value = text == null ? "" : text.trim();
        return value.isEmpty() ? null : Integer.parseInt(value);
    }

    private int positive(String text, int fallback) {
        try {
            int value = Integer.parseInt(text.trim());
            return value > 0 ? value : fallback;
        } catch (Exception e) {
            return fallback;
        }
    }

    private String trimmed(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        return value.isEmpty() ? null : value;
    }

    private String normalizedFilterValue(String value, String allLabel) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.equals(allLabel)) {
            return null;
        }
        return trimmed;
    }

    private void run(String okMessage, Runnable action) {
        try {
            action.run();
        } catch (Exception e) {
            error(e);
        }
    }

    private void require(boolean ok, String message) {
        if (!ok) {
            throw new IllegalArgumentException(message);
        }
    }

    private void requireLoggedIn() {
        require(currentUser != null, "请先登录");
    }

    private void requireAdmin() {
        requireLoggedIn();
        require(isAdmin(), "当前用户没有管理员权限");
    }

    private boolean isAdmin() {
        return currentUser != null && "ADMIN".equalsIgnoreCase(currentUser.role());
    }

    private void setNodeVisible(Node node, boolean visible) {
        if (node == null) {
            return;
        }
        node.setVisible(visible);
        node.setManaged(visible);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String time(Timestamp timestamp) {
        return timestamp == null ? "" : timestamp.toLocalDateTime().format(TIME_FORMATTER);
    }

    private void warn(String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message);
        alert.showAndWait();
    }

    private void error(Throwable throwable) {
        Alert alert = new Alert(Alert.AlertType.ERROR, root(throwable));
        alert.showAndWait();
    }

    private String root(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            current = current.getCause();
        }
        return current.getMessage() == null ? current.toString() : current.getMessage();
    }
}

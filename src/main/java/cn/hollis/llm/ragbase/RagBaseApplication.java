package cn.hollis.llm.ragbase;

import cn.hollis.llm.ragbase.config.AppConfig;
import cn.hollis.llm.ragbase.db.ConnectionManager;
import cn.hollis.llm.ragbase.db.DatabaseBootstrap;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.net.URL;

public class RagBaseApplication extends Application {

    @Override
    public void start(Stage stage) {
        AppConfig config = AppConfig.load();
        ConnectionManager connectionManager = new ConnectionManager(config);
        DatabaseBootstrap bootstrap = new DatabaseBootstrap(connectionManager, config);
        if (config.autoInit()) {
            bootstrap.initializeIfNeeded();
        }

        AdminService adminService = new AdminService(connectionManager, bootstrap);
        EnhancedChunkingService chunkingService = new EnhancedChunkingService(connectionManager);
        SearchService searchService = new SearchService(connectionManager);

        MainView view = new MainView(stage, adminService, chunkingService, searchService);
        Scene scene = new Scene(view, 1560, 920);
        URL stylesheet = getClass().getResource("/styles/main.css");
        if (stylesheet != null) {
            scene.getStylesheets().add(stylesheet.toExternalForm());
        }
        stage.setTitle("RAG Document Chunk and Index Manager");
        stage.setScene(scene);
        stage.show();
        view.bootstrap();
    }
}

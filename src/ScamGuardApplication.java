import controller.MainController;
import controller.Ui;
import service.AppContext;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

/** Membuka jendela utama ScamGuard. */
public final class ScamGuardApplication extends Application {

    private AppContext context;
    private MainController controller;

    @Override
    public void init() throws Exception {
        context = new AppContext();
    }

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/main.fxml"));
        loader.setControllerFactory(type -> new MainController(context));

        Scene scene = new Scene(loader.load(), 1280, 800);
        scene.getStylesheets().add(getClass().getResource("/css/main.css").toExternalForm());
        controller = loader.getController();

        stage.setScene(scene);
        stage.setTitle("ScamGuard — Periksa Sebelum Percaya.");
        stage.setMinWidth(960);
        stage.setMinHeight(650);
        stage.show();

        if (!context.warnings.isEmpty()) {
            String message = String.join("\n\n", context.warnings);
            Platform.runLater(() -> Ui.error("Penyimpanan perlu diperiksa", new Exception(message)));
        }
    }

    @Override
    public void stop() {
        if (controller != null) {
            controller.close();
        }
        if (context != null) {
            context.executor.shutdownNow();
        }
    }
}

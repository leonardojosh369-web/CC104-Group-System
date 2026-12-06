package com.roomsync.desktop;

import com.roomsync.web.RoomSyncApplication;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.scene.layout.BorderPane;
import javafx.scene.web.WebView;
import javafx.scene.web.WebEngine;
import javafx.stage.Stage;
import netscape.javascript.JSObject;
import javafx.stage.StageStyle;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.Environment;

import java.util.Map;
import java.util.Optional;

/** Native desktop window hosting the existing RoomSync web UI and its Java backend. */
public class RoomSyncDesktopApp extends Application {
    private ConfigurableApplicationContext backend;
    private int port;
    /** Strong reference so the JS-to-Java bridge is not garbage collected. */
    private final ExitBridge exitBridge = new ExitBridge();

    /** Called from the in-page "Exit RoomSync" modal when the user confirms. */
    public static class ExitBridge {
        public void exit() {
            Platform.exit();
        }
    }

    @Override
    public void init() {
        backend = new SpringApplicationBuilder(RoomSyncApplication.class)
                .web(WebApplicationType.SERVLET)
                .headless(false)
                .properties(Map.of(
                        "server.port", "0",
                        "server.address", "127.0.0.1",
                        "server.error.include-message", "always"
                ))
                .run();
        Environment environment = backend.getEnvironment();
        port = Integer.parseInt(environment.getProperty("local.server.port", "8080"));
    }

    @Override
    public void start(Stage stage) {
        WebView browser = new WebView();
        browser.setContextMenuEnabled(false);
        browser.setZoom(1.0);
        WebEngine engine = browser.getEngine();
        engine.setJavaScriptEnabled(true);
        engine.setOnAlert(event -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION, event.getData(), ButtonType.OK);
            alert.setHeaderText("RoomSync");
            alert.showAndWait();
        });
        engine.setConfirmHandler(message -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION, message, ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText("RoomSync confirmation");
            Optional<ButtonType> result = confirm.showAndWait();
            return result.isPresent() && result.get() == ButtonType.YES;
        });
        engine.setPromptHandler(data -> {
            TextInputDialog prompt = new TextInputDialog(data.getDefaultValue());
            prompt.setTitle("RoomSync");
            prompt.setHeaderText(data.getMessage());
            return prompt.showAndWait().orElse(null);
        });
        engine.setCreatePopupHandler(features -> {
            WebView popupView = new WebView();
            Stage popupStage = new Stage();
            popupStage.setTitle("RoomSync — Print Preview");
            popupStage.setScene(new Scene(popupView, 760, 900));
            popupStage.show();
            return popupView.getEngine();
        });
        engine.load("http://127.0.0.1:" + port + "/");

        BorderPane root = new BorderPane(browser);
        // Use a normal decorated window and size it to the usable screen area.
        // This prevents the title bar and window controls from being pushed off-screen.
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        double windowWidth = Math.min(1200, screen.getWidth() * 0.92);
        double windowHeight = Math.min(760, screen.getHeight() * 0.90);

        Scene scene = new Scene(root, windowWidth, windowHeight);
        stage.initStyle(StageStyle.DECORATED);
        stage.setTitle("RoomSync — Property Management");
        stage.setResizable(true);
        stage.setMaximized(false);
        stage.setFullScreen(false);
        stage.setMinWidth(Math.min(850, screen.getWidth() * 0.75));
        stage.setMinHeight(Math.min(600, screen.getHeight() * 0.75));
        stage.setScene(scene);
        stage.setWidth(windowWidth);
        stage.setHeight(windowHeight);
        stage.setX(screen.getMinX() + (screen.getWidth() - windowWidth) / 2);
        stage.setY(screen.getMinY() + (screen.getHeight() - windowHeight) / 2);
        stage.setOnCloseRequest(event -> {
            // Always consume: the in-page modal calls ExitBridge.exit() when the user confirms.
            event.consume();
            try {
                JSObject window = (JSObject) engine.executeScript("window");
                window.setMember("javaApp", exitBridge);
                if (Boolean.TRUE.equals(engine.executeScript("typeof window.roomsyncConfirmExit === 'function'"))) {
                    engine.executeScript("window.roomsyncConfirmExit()");
                    return;
                }
            } catch (Exception ignored) {
                // fall through to the native dialog below
            }
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                    "Are you sure you want to close RoomSync?", ButtonType.YES, ButtonType.NO);
            confirm.setHeaderText("Exit RoomSync");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.YES) {
                Platform.exit();
            }
        });
        stage.show();
    }

    @Override
    public void stop() {
        if (backend != null) backend.close();
        Platform.exit();
    }

    public static void main(String[] args) {
        launch(args);
    }
}

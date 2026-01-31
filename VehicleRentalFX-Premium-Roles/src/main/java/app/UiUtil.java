package app;

import javafx.animation.*;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.util.Duration;

public final class UiUtil {
    private UiUtil() {}

    public static SVGPath icon(String svgPath, double size) {
        SVGPath p = new SVGPath();
        p.setContent(svgPath);
        p.setScaleX(size / 24.0);
        p.setScaleY(size / 24.0);
        p.setFill(Color.rgb(255,255,255,0.88));
        return p;
    }

    public static void applyHoverScale(Node node) {
        ScaleTransition stIn = new ScaleTransition(Duration.millis(120), node);
        stIn.setToX(1.03); stIn.setToY(1.03);

        ScaleTransition stOut = new ScaleTransition(Duration.millis(160), node);
        stOut.setToX(1.0); stOut.setToY(1.0);

        node.setOnMouseEntered(e -> stIn.playFromStart());
        node.setOnMouseExited(e -> stOut.playFromStart());
    }

    /** Simple toast (bottom-right). Pass overlay StackPane. */
    public static void toast(StackPane overlayRoot, String title, String msg) {
        HBox box = new HBox();
        box.getStyleClass().add("toast");
        box.setSpacing(10);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setPadding(new Insets(10, 12, 10, 12));

        Label t = new Label(title);
        t.getStyleClass().add("toast-title");

        Label m = new Label(msg);
        m.getStyleClass().add("toast-msg");

        box.getChildren().addAll(t, m);

        StackPane.setAlignment(box, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(box, new Insets(0, 18, 18, 0));
        overlayRoot.getChildren().add(box);

        FadeTransition in = new FadeTransition(Duration.millis(180), box);
        in.setFromValue(0); in.setToValue(1);

        PauseTransition stay = new PauseTransition(Duration.seconds(2.1));

        FadeTransition out = new FadeTransition(Duration.millis(260), box);
        out.setFromValue(1); out.setToValue(0);

        SequentialTransition seq = new SequentialTransition(in, stay, out);
        seq.setOnFinished(e -> overlayRoot.getChildren().remove(box));
        seq.play();
    }
}

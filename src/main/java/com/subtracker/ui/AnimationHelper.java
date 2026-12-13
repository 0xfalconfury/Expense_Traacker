package com.subtracker.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.effect.DropShadow;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/**
 * Reusable JavaFX transitions and visual effects for cards, alerts, and charts.
 */
public final class AnimationHelper {

    private AnimationHelper() {
    }

    /**
     * Plays a smooth fade-in and upward slide entrance animation.
     */
    public static void playEntrance(Node node, int delayMillis) {
        node.setOpacity(0);
        node.setTranslateY(14);

        FadeTransition fade = new FadeTransition(Duration.millis(360), node);
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.setInterpolator(Interpolator.EASE_OUT);

        TranslateTransition slide = new TranslateTransition(Duration.millis(360), node);
        slide.setFromY(14);
        slide.setToY(0);
        slide.setInterpolator(Interpolator.EASE_OUT);

        ParallelTransition pt = new ParallelTransition(fade, slide);
        pt.setDelay(Duration.millis(Math.max(0, delayMillis)));
        pt.play();
    }

    /**
     * Plays a quick fade-in transition (e.g., on tab switch or chart refresh).
     */
    public static void playFadeIn(Node node, int durationMillis) {
        node.setOpacity(0.15);
        FadeTransition fade = new FadeTransition(Duration.millis(durationMillis), node);
        fade.setFromValue(0.15);
        fade.setToValue(1.0);
        fade.setInterpolator(Interpolator.EASE_OUT);
        fade.play();
    }

    /**
     * Plays a subtle pop/pulse scale animation when KPI values update.
     */
    public static void playPulse(Node node) {
        ScaleTransition up = new ScaleTransition(Duration.millis(140), node);
        up.setToX(1.06);
        up.setToY(1.06);
        up.setAutoReverse(true);
        up.setCycleCount(2);
        up.setInterpolator(Interpolator.EASE_BOTH);
        up.play();
    }

    /**
     * Attaches an interactive hover lift (scale + colored DropShadow glow) to a card node.
     */
    public static void installHoverLift(Node node, Color glowColor) {
        DropShadow restShadow = new DropShadow(10, 0, 3, Color.rgb(15, 23, 42, 0.08));
        DropShadow hoverShadow = new DropShadow(18, 0, 6, glowColor);
        node.setEffect(restShadow);

        node.setOnMouseEntered(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), node);
            st.setToX(1.02);
            st.setToY(1.02);
            st.setInterpolator(Interpolator.EASE_OUT);
            st.play();
            node.setEffect(hoverShadow);
        });

        node.setOnMouseExited(e -> {
            ScaleTransition st = new ScaleTransition(Duration.millis(150), node);
            st.setToX(1.0);
            st.setToY(1.0);
            st.setInterpolator(Interpolator.EASE_OUT);
            st.play();
            node.setEffect(restShadow);
        });
    }
}

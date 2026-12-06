package visualization;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.util.Duration;

/** Menjalankan langkah simulasi secara otomatis (tombol Play) dengan jeda tertentu. */
public final class SimulationPlayer {

    private Timeline timeline;

    public void play(double seconds, Runnable step) {
        pause();
        timeline = new Timeline(new KeyFrame(Duration.seconds(seconds), event -> step.run()));
        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();
    }

    public void pause() {
        if (timeline != null) {
            timeline.stop();
            timeline = null;
        }
    }
}

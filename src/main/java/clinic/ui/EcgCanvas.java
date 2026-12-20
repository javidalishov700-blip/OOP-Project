package clinic.ui;

import javafx.animation.AnimationTimer;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

public class EcgCanvas extends Canvas {
    private static final double CYCLE_PIXELS = 160.0;
    private static final double SCROLL_SPEED_PX_PER_SEC = 95.0;

    private final AnimationTimer timer;
    private double phaseOffset = 0.0;
    private long lastNanos = -1;

    public EcgCanvas(double width, double height) {
        super(width, height);
        this.timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastNanos < 0) {
                    lastNanos = now;
                }
                double dt = (now - lastNanos) / 1_000_000_000.0;
                lastNanos = now;
                // Advancing phaseOffset while sampling (x + phaseOffset) scrolls the waveform right-to-left
                phaseOffset = (phaseOffset + SCROLL_SPEED_PX_PER_SEC * dt) % CYCLE_PIXELS;
                draw();
            }
        };
        draw();
    }

    public void start() {
        lastNanos = -1;
        timer.start();
    }

    public void stop() {
        timer.stop();
    }

    private void draw() {
        double w = getWidth();
        double h = getHeight();
        double midY = h * 0.56;
        double amplitude = h * 0.36;

        GraphicsContext gc = getGraphicsContext2D();

        // Dark hospital monitor background
        gc.setFill(Color.web("#0c1a1d"));
        gc.fillRoundRect(0, 0, w, h, 8, 8);

        // Subtle monitor grid
        gc.setStroke(Color.web("#16353a"));
        gc.setLineWidth(1.0);
        for (double gx = 20; gx < w; gx += 20) {
            gc.strokeLine(gx, 0, gx, h);
        }
        for (double gy = 20; gy < h; gy += 20) {
            gc.strokeLine(0, gy, w, gy);
        }

        // Glow under-stroke
        gc.setStroke(Color.web("#00e676", 0.30));
        gc.setLineWidth(4.5);
        strokeWave(gc, w, midY, amplitude);

        // Main ECG trace
        gc.setStroke(Color.web("#2eff8d"));
        gc.setLineWidth(2.0);
        strokeWave(gc, w, midY, amplitude);

        // Small monitor label
        gc.setFill(Color.web("#76ff9e", 0.85));
        gc.setFont(Font.font("Monospaced", 11));
        gc.fillText("ECG  72 BPM", 10, 16);
    }

    private void strokeWave(GraphicsContext gc, double width, double midY, double amplitude) {
        gc.beginPath();
        for (double x = 0; x <= width; x += 1.5) {
            double sample = sampleEcg((x + phaseOffset) % CYCLE_PIXELS / CYCLE_PIXELS);
            double y = midY - sample * amplitude;
            if (x == 0) {
                gc.moveTo(x, y);
            } else {
                gc.lineTo(x, y);
            }
        }
        gc.stroke();
    }

    // Piecewise heartbeat shape (P wave, QRS complex, T wave) over normalized cycle [0, 1)
    private double sampleEcg(double u) {
        if (u < 0.18) {
            return 0.0;
        }
        if (u < 0.28) {
            // P wave
            double t = (u - 0.18) / 0.10;
            return 0.18 * Math.sin(t * Math.PI);
        }
        if (u < 0.34) {
            return 0.0;
        }
        if (u < 0.37) {
            // Q dip
            double t = (u - 0.34) / 0.03;
            return -0.20 * t;
        }
        if (u < 0.41) {
            // R sharp peak up
            double t = (u - 0.37) / 0.04;
            return -0.20 + 1.25 * t;
        }
        if (u < 0.45) {
            // R down to S dip
            double t = (u - 0.41) / 0.04;
            return 1.05 - 1.40 * t;
        }
        if (u < 0.49) {
            // S recovery to baseline
            double t = (u - 0.45) / 0.04;
            return -0.35 + 0.35 * t;
        }
        if (u < 0.56) {
            return 0.0;
        }
        if (u < 0.72) {
            // T wave
            double t = (u - 0.56) / 0.16;
            return 0.30 * Math.sin(t * Math.PI);
        }
        return 0.0;
    }
}

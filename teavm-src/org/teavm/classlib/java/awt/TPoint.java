package org.teavm.classlib.java.awt;

/**
 * TeaVM compatibility surface for the engine's small use of
 * {@code java.awt.Point}. The engine needs coordinates, accessors, and
 * distance calculation, but no desktop AWT implementation.
 */
public class TPoint {
    public int x;
    public int y;

    public TPoint(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double distance(double pointX, double pointY) {
        double deltaX = x - pointX;
        double deltaY = y - pointY;
        return Math.sqrt(deltaX * deltaX + deltaY * deltaY);
    }
}

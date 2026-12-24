package com.clutch;

public enum Difficulty {
    EASY(0.7, 4, 50, 0, 1.0),
    NORMAL(1.0, 2, 35, 1, 1.5),
    HARD(1.5, 1, 20, 3, 2.0),
    INSANE(2.0, 0, 12, 6, 3.0);

    public final double heightScale, points;
    public final int radius, prepTicks, obstacles;

    Difficulty(double heightScale, int radius, int prepTicks, int obstacles, double points) {
        this.heightScale = heightScale;
        this.radius = radius;
        this.prepTicks = prepTicks;
        this.obstacles = obstacles;
        this.points = points;
    }
}

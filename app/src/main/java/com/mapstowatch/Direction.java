package com.mapstowatch;

/** A turn, with the text arrow for the Music screen and the weather code that shows its picture on the watch face. */
enum Direction {
    // Each code becomes the Xiaomi weather number used for this arrow in watchface/make_face.py. Keep them in step.
    STRAIGHT("↑", 504), // 12
    LEFT("←", 503), // 11
    RIGHT("→", 502), // 10
    SLIGHT_LEFT("↖", 602), // 16
    SLIGHT_RIGHT("↗", 622), // 17
    U_TURN("↶", 611), // 6
    ROUNDABOUT("↻", 615), // 13
    ARRIVE("⚑", 511), // 19
    UNKNOWN("", 751); // 20

    final String arrow;
    final int weatherCode;

    Direction(String arrow, int weatherCode) {
        this.arrow = arrow;
        this.weatherCode = weatherCode;
    }
}

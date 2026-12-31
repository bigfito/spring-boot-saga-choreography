package com.bigfito.showcase.adapter.in.web;

/**
 * How a service printed its ink in the ticket.
 */
public enum Ink {
    NONE("none"),
    /** Still provisional. */
    HALFTONE("halftone"),
    SOLID("solid");

    private final String css;

    Ink(String css) {
        this.css = css;
    }

    public String css() {
        return css;
    }
}

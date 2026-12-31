package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.domain.Show;

/**
 * Ending that the result page suggests, in a show where it is possible.
 */
public record NextEnding(DemoEnding ending, Show show) {
}

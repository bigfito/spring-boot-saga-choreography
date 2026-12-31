package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.domain.Show;

import java.util.List;

/**
 * @param stamp {@code pending}, {@code confirmed}, {@code failed} or {@code null} if nothing was requested yet
 */
public record TicketView(Show show, List<String> seats, long amount, Inks inks, String stamp) {
}

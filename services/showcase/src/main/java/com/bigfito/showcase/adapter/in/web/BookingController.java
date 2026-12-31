package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.application.BookSeatsCommand;
import com.bigfito.showcase.application.SagaService;
import com.bigfito.showcase.application.port.ShowRepository;
import com.bigfito.showcase.domain.Participant;
import com.bigfito.showcase.domain.Saga;
import com.bigfito.showcase.domain.SagaOutcome;
import com.bigfito.showcase.domain.Show;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Pages of a booking: its saga step by step and its result.
 */
@Controller
@RequestMapping("/bookings")
@RequiredArgsConstructor
public class BookingController {

    private static final TypeReference<LinkedHashMap<String, Object>> FIELDS = new TypeReference<>() {
    };

    private final SagaService sagaService;
    private final ShowRepository showRepository;
    private final SagaStream sagaStream;
    private final Availability availability;
    private final JsonMapper jsonMapper;

    @PostMapping
    public String book(@RequestParam String showId, @RequestParam(required = false) List<String> seatIds,
                       @RequestParam(defaultValue = "false") boolean outage) {
        var command = new BookSeatsCommand(showId, seatIds);
        String bookingId = outage ? sagaService.simulateOutage(command) : sagaService.book(command);
        return "redirect:/bookings/" + bookingId;
    }

    /** The whole page. Without JavaScript, its links go through the steps one by one. */
    @GetMapping("/{bookingId}")
    public String saga(@PathVariable String bookingId, @RequestParam(defaultValue = "1") int step, Model model) {
        addStep(viewOf(bookingId, step), model);
        return "saga";
    }

    /** Only the part of the page that changes with each step. */
    @GetMapping("/{bookingId}/steps/{step}")
    public String step(@PathVariable String bookingId, @PathVariable int step, Model model) {
        addStep(viewOf(bookingId, step), model);
        return "saga :: step";
    }

    /** Tells the browser how many steps have already happened. */
    @GetMapping(path = "/{bookingId}/events", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter events(@PathVariable String bookingId) {
        find(bookingId);
        return sagaStream.open(bookingId, () -> find(bookingId));
    }

    @GetMapping("/{bookingId}/result")
    public String result(@PathVariable String bookingId, Model model) {
        SagaView view = viewOf(bookingId, Integer.MAX_VALUE);
        Optional<SagaOutcome> outcome = view.saga().outcome();
        if (outcome.isEmpty()) {
            return "redirect:/bookings/" + bookingId;
        }
        model.addAttribute("view", view);
        model.addAttribute("outcome", outcome.get());
        model.addAttribute("participants", Participant.values());
        model.addAttribute("next", availability.next(endingOf(outcome.get()).next(), view.show()));
        return "result";
    }

    private void addStep(SagaView view, Model model) {
        model.addAttribute("view", view);
        model.addAttribute("participants", Participant.values());
        if (view.current().message() != null) {
            Map<String, Object> fields = jsonMapper.convertValue(view.current().message().event(), FIELDS);
            fields.values().removeIf(value -> value == null);
            model.addAttribute("fields", fields);
        }
    }

    private SagaView viewOf(String bookingId, int step) {
        Saga saga = find(bookingId);
        Show show = showRepository.findById(saga.showId()).orElseThrow(() -> new BookingNotFoundException(bookingId));
        return SagaView.of(saga, show, step);
    }

    private Saga find(String bookingId) {
        return sagaService.findForVisitor(bookingId).orElseThrow(() -> new BookingNotFoundException(bookingId));
    }

    private static DemoEnding endingOf(SagaOutcome outcome) {
        return switch (outcome) {
            case CONFIRMED -> DemoEnding.SUCCESS;
            case PAYMENT_DECLINED -> DemoEnding.DECLINED;
            case SEATS_UNAVAILABLE -> DemoEnding.TAKEN;
            case EXPIRED -> DemoEnding.OUTAGE;
        };
    }
}

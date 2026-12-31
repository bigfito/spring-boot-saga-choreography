package com.bigfito.showcase.adapter.in.web;

import com.bigfito.showcase.application.SeatPrice;
import com.bigfito.showcase.application.ShowNotFoundException;
import com.bigfito.showcase.application.port.SeatInventory;
import com.bigfito.showcase.application.port.ShowRepository;
import com.bigfito.showcase.config.ShowcaseProperties;
import com.bigfito.showcase.domain.Participant;
import com.bigfito.showcase.domain.SeatMap;
import com.bigfito.showcase.domain.Show;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Arrays;
import java.util.List;

/**
 * Pages before the booking: the shows and the seats of one of them.
 */
@Controller
@RequiredArgsConstructor
public class ShowController {

    private final ShowRepository showRepository;
    private final SeatInventory seatInventory;
    private final Availability availability;
    private final SeatPrice seatPrice;
    private final ShowcaseProperties properties;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("shows", showRepository.findAll());
        model.addAttribute("freeSeats", availability.freeSeats());
        model.addAttribute("inks", Inks.FULL);
        model.addAttribute("participants", Participant.values());
        return "home";
    }

    @GetMapping("/shows/{showId}")
    public String seats(@PathVariable String showId, @RequestParam(defaultValue = "SUCCESS") DemoEnding ending,
                        Model model) {
        Show show = showRepository.findById(showId).orElseThrow(() -> new ShowNotFoundException(showId));
        SeatMap seats = seatInventory.seatsOf(showId);
        List<String> chosen = ending.seatsOf(seats);
        model.addAttribute("show", show);
        model.addAttribute("seatMap", seats);
        model.addAttribute("chosen", chosen);
        model.addAttribute("ticket", new TicketView(show, chosen, seatPrice.of(chosen.size()), Inks.EMPTY, null));
        model.addAttribute("ending", ending);
        model.addAttribute("endings", DemoEnding.values());
        model.addAttribute("possibleEndings",
                Arrays.stream(DemoEnding.values()).filter(option -> option.isPossible(seats)).toList());
        model.addAttribute("seatPrice", seatPrice.value());
        model.addAttribute("paymentLimit", properties.paymentLimit());
        model.addAttribute("declinedAmount", seatPrice.of(DemoEnding.DECLINED.mostSeats()));
        model.addAttribute("soldSeat", String.join(" ", DemoEnding.TAKEN.seatsOf(seats)));
        return "seats";
    }
}

package com.airline.controller.flight;
import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.flight.FlightDiscoveryDtos.*;
import com.airline.service.flight.FlightDiscoveryService;
import jakarta.validation.Valid;
import java.time.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api")
public class FlightDiscoveryController {
 private final FlightDiscoveryService service;
 public FlightDiscoveryController(FlightDiscoveryService service){this.service=service;}
 @GetMapping("/flights/ranked") public Object ranked(@RequestParam(required=false) LocalDate date,@RequestParam(defaultValue="") String origin,@RequestParam(defaultValue="") String destination,@RequestParam(defaultValue="departure") String sort,@RequestParam(required=false) LocalTime from,@RequestParam(required=false) LocalTime to,@RequestParam(required=false) Long maxPrice){return service.ranked(date,origin,destination,sort,from,to,maxPrice);}
 @GetMapping("/flights/popular-routes") public Object popularRoutes(){return service.popularRoutes();}
 @GetMapping("/flights/route-reviews") public Object routeReviews(@RequestParam String origin,@RequestParam String destination){return service.routeReviews(origin,destination);}
 @GetMapping("/flight-watches") public Object watches(@AuthenticationPrincipal SessionUser u){return service.watches(u.id());}
 @PostMapping("/flight-watches") public Object watch(@AuthenticationPrincipal SessionUser u,@Valid @RequestBody Watch w){return service.watch(u.id(),w);}
 @DeleteMapping("/flight-watches/{id}") public void cancel(@AuthenticationPrincipal SessionUser u,@PathVariable long id){service.cancel(u.id(),id);}
 @GetMapping("/flight-bookings/{id}/review") public Object reviewFor(@AuthenticationPrincipal SessionUser u,@PathVariable long id){return service.reviewFor(u.id(),id);}
 @PostMapping("/flight-bookings/{id}/review") public Object review(@AuthenticationPrincipal SessionUser u,@PathVariable long id,@Valid @RequestBody FlightReview r){return service.review(u.id(),id,r);}
 @GetMapping("/admin/flight-reviews") public Object adminReviews(){return service.adminReviews();}
}

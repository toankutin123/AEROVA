package com.airline.config.booking;
import com.airline.service.flight.FlightDiscoveryService;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
@Configuration @EnableScheduling
@ConditionalOnProperty(name="app.flight-watch.enabled",havingValue="true",matchIfMissing=true)
public class FlightWatchScheduler {
 private final FlightDiscoveryService discovery;
 public FlightWatchScheduler(FlightDiscoveryService discovery){this.discovery=discovery;}
 // Sau khi khởi động 60 giây, quét mỗi 30 giây kể từ khi lượt trước hoàn thành.
 @Scheduled(fixedDelay=30000,initialDelay=60000)
 public void notifyMatches(){discovery.matchPending();}
}

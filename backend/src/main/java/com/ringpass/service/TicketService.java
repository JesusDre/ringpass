package com.ringpass.service;

import com.ringpass.dto.TicketDtos.TicketDto;
import com.ringpass.model.Ticket;
import com.ringpass.repository.TicketRepository;
import com.ringpass.ringmatch.RmEvent;
import com.ringpass.ringmatch.RmEventRepository;
import com.ringpass.security.QrSigner;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TicketService {
    private final TicketRepository tickets;
    private final RmEventRepository rmEvents;
    private final QrSigner signer;

    @Transactional(readOnly = true)
    public List<TicketDto> mine(Long userId) {
        List<Ticket> list = tickets.findMine(userId);
        Map<Long, RmEvent> events = rmEvents.findAllByIdIn(list.stream().map(t -> t.getOrder().getEventSales().getEventId()).distinct().toList())
                .stream().collect(Collectors.toMap(RmEvent::getId, Function.identity()));
        return list.stream().map(t -> {
            var s = t.getOrder().getEventSales();
            RmEvent e = events.get(s.getEventId());
            // Los boletos cancelados no llevan QR: no sirven para entrar.
            String qr = "CANCELLED".equals(t.getStatus()) ? null : signer.payload(t.getId(), t.getCode());
            return new TicketDto(t.getId(), t.getOrder().getId(), t.getSeq(), t.getOrder().getQuantity(), s.getEventId(),
                    e == null ? "Evento" : e.getName(), e == null ? null : e.getEventDate(), s.getVenue().getName(),
                    s.getVenue().getAddress() + ", " + s.getVenue().getCity(), t.getZone().getZoneType().getName(),
                    t.getStatus(), t.getUsedAt(), qr);
        }).toList();
    }
}

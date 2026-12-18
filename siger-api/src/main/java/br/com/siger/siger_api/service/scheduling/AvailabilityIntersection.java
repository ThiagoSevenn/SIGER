package br.com.siger.siger_api.service.scheduling;

import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Cruzamento de agendas: dado, para um mesmo dia da semana, um conjunto de listas de
 * intervalos livres (uma lista por participante, cada uma já ordenada e sem sobreposição —
 * garantia de {@link br.com.siger.siger_api.service.UserAvailabilityService}), calcula os
 * intervalos em que TODOS os participantes estão livres simultaneamente.
 *
 * Ainda não exposta via endpoint (feature restrita a "/availability/me" por ora); fica pronta
 * para uso por um futuro serviço de sugestão de horário de reunião.
 */
public final class AvailabilityIntersection {

    private AvailabilityIntersection() {}

    public record TimeRange(LocalTime start, LocalTime end) {}

    /** Intersecção de duas listas de intervalos ordenados — two-pointer sweep, O(n+m). */
    public static List<TimeRange> intersectTwo(List<TimeRange> a, List<TimeRange> b) {
        List<TimeRange> result = new ArrayList<>();
        int i = 0, j = 0;
        while (i < a.size() && j < b.size()) {
            LocalTime start = a.get(i).start().isAfter(b.get(j).start()) ? a.get(i).start() : b.get(j).start();
            LocalTime end = a.get(i).end().isBefore(b.get(j).end()) ? a.get(i).end() : b.get(j).end();
            if (start.isBefore(end)) {
                result.add(new TimeRange(start, end));
            }
            if (a.get(i).end().isBefore(b.get(j).end())) {
                i++;
            } else {
                j++;
            }
        }
        return result;
    }

    /** Reduz N listas de intervalos a uma única lista de intervalos comuns a todas. */
    public static List<TimeRange> intersectAll(List<List<TimeRange>> participants) {
        if (participants.isEmpty()) {
            return List.of();
        }
        List<TimeRange> common = participants.get(0);
        for (int p = 1; p < participants.size() && !common.isEmpty(); p++) {
            common = intersectTwo(common, participants.get(p));
        }
        return common;
    }

    // Reduz uma lista N em um elemento que possui o maior intervalo de tempo
    public static TimeRange findLongest(List<TimeRange> ranges) {
        if (ranges == null || ranges.isEmpty()) {
            return null;
        }

        return ranges.stream()
                .max(Comparator.comparingLong(
                        range -> Duration.between(
                                range.start(),
                                range.end()
                        ).toMinutes()
                ))
                .orElse(null);
    }
}

package com.healthtracker.ingestor.infrastructure.adapter.input.rest.mapper;

import com.healthtracker.ingestor.domain.model.IngestMetricCommand;
import com.healthtracker.ingestor.domain.model.MetricType;
import com.healthtracker.ingestor.domain.port.output.IdGenerator;
import com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto.HealthDataPointRequest;
import com.healthtracker.ingestor.infrastructure.adapter.input.rest.dto.HealthMetricGroupRequest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Maps REST request DTOs to domain command objects.
 * Handles the Health Auto Export name-to-MetricType mapping and date parsing.
 */
@Component
@RequiredArgsConstructor
public class IngestRequestMapper {

  private static final Logger log = LoggerFactory.getLogger(IngestRequestMapper.class);

  private static final Map<String, MetricType> NAME_TO_METRIC_TYPE =
      Map.of(
          "Heart Rate", MetricType.HEART_RATE,
          "Steps", MetricType.STEPS,
          "Active Energy", MetricType.CALORIES,
          "Oxygen Saturation", MetricType.SPO2,
          "HRV", MetricType.HRV,
          "Walking Step Length", MetricType.WALKING_STEP_LENGTH);

  // Health Auto Export date format: "2024-01-15 10:30:00 +0000"
  private static final DateTimeFormatter DATE_FORMATTER =
      DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss Z");

  // iOS Shortcuts Spanish locale format: "25/4/26, 6:23 a. m." (normalised before parsing)
  private static final DateTimeFormatter IOS_ES_FORMATTER =
      DateTimeFormatter.ofPattern("d/M/yy, h:mm a", Locale.ENGLISH);

  private final IdGenerator idGenerator;

  public List<IngestMetricCommand> toCommands(String userId, HealthMetricGroupRequest group) {
    Optional<MetricType> metricTypeOpt = resolveMetricType(group.name());
    if (metricTypeOpt.isEmpty()) {
      log.warn("Unknown metric name '{}', skipping entire group", group.name());
      return List.of();
    }

    MetricType metricType = metricTypeOpt.get();
    String unit = group.units() != null ? group.units() : "";

    List<IngestMetricCommand> commands = new ArrayList<>();
    for (HealthDataPointRequest point : group.data()) {
      Optional<Instant> recordedAtOpt = parseDate(point.date());
      if (recordedAtOpt.isEmpty()) {
        log.warn(
            "Could not parse date '{}' for metric '{}', skipping data point",
            point.date(),
            group.name());
        continue;
      }

      String sourceDevice = point.source() != null ? point.source() : "unknown";
      commands.add(
          new IngestMetricCommand(
              idGenerator.generate(),
              userId,
              metricType,
              point.qty(),
              unit,
              recordedAtOpt.get(),
              sourceDevice));
    }
    return commands;
  }

  private Optional<MetricType> resolveMetricType(String name) {
    return Optional.ofNullable(NAME_TO_METRIC_TYPE.get(name));
  }

  private Optional<Instant> parseDate(String dateStr) {
    if (dateStr == null || dateStr.isBlank()) {
      return Optional.empty();
    }
    String cleaned = dateStr.trim().replaceAll("[\\r\\n\\u202F]", " ");
    try {
      return Optional.of(LocalDateTime.parse(cleaned, DATE_FORMATTER).toInstant(ZoneOffset.UTC));
    } catch (DateTimeParseException e) {
      try {
        return Optional.of(Instant.parse(cleaned));
      } catch (Exception ex) {
        try {
          String normalized =
              cleaned
                  .replaceAll("[aA][^mM]*[mM]\\.", "AM")
                  .replaceAll("[pP][^mM]*[mM]\\.", "PM");
          log.debug("Trying iOS ES format: cleaned='{}' normalized='{}'", cleaned, normalized);
          return Optional.of(
              LocalDateTime.parse(normalized, IOS_ES_FORMATTER).toInstant(ZoneOffset.UTC));
        } catch (Exception ex2) {
          log.warn(
              "All date parsers failed for: '{}'",
              cleaned.chars()
                  .mapToObj(c -> String.format("U+%04X(%c)", c, (char) c))
                  .collect(Collectors.joining(" ")));
          return Optional.empty();
        }
      }
    }
  }
}

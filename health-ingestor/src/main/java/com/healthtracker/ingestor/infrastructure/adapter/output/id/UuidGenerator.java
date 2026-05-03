package com.healthtracker.ingestor.infrastructure.adapter.output.id;

import com.healthtracker.ingestor.domain.port.output.IdGenerator;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class UuidGenerator implements IdGenerator {

  @Override
  public UUID generate() {
    return UUID.randomUUID();
  }
}

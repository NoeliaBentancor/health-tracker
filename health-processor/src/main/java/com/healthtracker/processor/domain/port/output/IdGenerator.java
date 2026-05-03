package com.healthtracker.processor.domain.port.output;

import java.util.UUID;

/** Domain port for generating unique identifiers. Inject this instead of UUID.randomUUID(). */
public interface IdGenerator {
  UUID generate();
}

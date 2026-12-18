package io.github.solutions418.okaunflips;

import java.security.SecureRandom;

/** A source of coin tosses. {@code true} is heads. */
public interface Coin {
    boolean heads();

    /** Fair 50/50 coin backed by the system's cryptographic random source. */
    Coin FAIR = new Coin() {
        private final SecureRandom random = new SecureRandom();

        @Override
        public boolean heads() {
            return random.nextBoolean();
        }
    };
}

package com.channelflow.room;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

class DirectPairTest {
    @Test
    void eitherDirectionUsesTheSameKey() {
        DirectPair pair = DirectPair.of(12, 7);
        assertThat(pair.low()).isEqualTo(7);
        assertThat(pair.high()).isEqualTo(12);
        assertThat(pair).isEqualTo(DirectPair.of(7, 12));
    }

    @Test
    void cannotOpenWithYourself() {
        assertThatIllegalArgumentException().isThrownBy(() -> DirectPair.of(7, 7));
    }
}

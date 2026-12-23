package com.krikbuzz.simulator;

import com.krikbuzz.scoreboard.rules.Delivery;
import com.krikbuzz.scoreboard.rules.Wicket;
import java.util.random.RandomGenerator;

/** Picks a plausible T20 delivery. The randomness is passed in, so results can be reproduced. */
public final class DeliveryGenerator {

    private DeliveryGenerator() {
    }

    public static Delivery next(RandomGenerator random, boolean freeHit) {
        int roll = random.nextInt(1000);
        if (roll < 40) {                       // 4.0% wide
            return new Delivery(0, random.nextInt(10) == 0 ? 2 : 1, 0, 0, 0, null);
        }
        if (roll < 48) {                       // 0.8% no-ball
            return new Delivery(batRuns(random), 0, 1, 0, 0, null);
        }
        if (roll < 58) {                       // 1.0% bye
            return new Delivery(0, 0, 0, 1, 0, null);
        }
        if (roll < 78) {                       // 2.0% leg-bye
            return new Delivery(0, 0, 0, 0, 1, null);
        }
        if (roll < 128) {                      // 5.0% wicket
            Wicket wicket = wicket(random);
            if (!freeHit || wicket == Wicket.RUN_OUT) {
                return new Delivery(0, 0, 0, 0, 0, wicket);
            }
        }
        return new Delivery(batRuns(random), 0, 0, 0, 0, null);
    }

    private static int batRuns(RandomGenerator random) {
        int roll = random.nextInt(100);
        if (roll < 36) return 0;
        if (roll < 73) return 1;
        if (roll < 82) return 2;
        if (roll < 83) return 3;
        if (roll < 94) return 4;
        return 6;
    }

    private static Wicket wicket(RandomGenerator random) {
        int roll = random.nextInt(100);
        if (roll < 55) return Wicket.CAUGHT;
        if (roll < 75) return Wicket.BOWLED;
        if (roll < 87) return Wicket.LBW;
        if (roll < 95) return Wicket.RUN_OUT;
        return Wicket.STUMPED;
    }
}

package dev.xylonity.olympus.common.ascent;

import java.util.ArrayList;
import java.util.List;

final class AfterHoursTrials {
    private static final List<String> CHAPTERS = List.of("i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x");

    static String id(God god, int step) {
        return god.id() + "_" + CHAPTERS.get(step / 3) + "_" + (step % 3 + 1);
    }

    static List<God.Trial> extend(God god, List<God.Trial> original) {
        var trials = new ArrayList<>(original);
        for (int i = God.ASCENT; i < God.STEPS; i++) {
            if (i < 18 && !god.id().equals("zeus")) {
                int total = i != 16 ? 1 : switch (god.id()) {
                    case "poseidon" -> dev.xylonity.olympus.common.tartaros.TideCourse.HATCHES.size();
                    case "hades" -> 3;
                    default -> 1;
                };
                trials.add(new God.Trial("region", id(god, i), total));
            } else if (i < 18) {
                trials.add(new God.Trial("storm", id(god, i), i == 16 ? 3 : 1));
            } else {
                trials.add(new God.Trial("pending", id(god, i), 0));
            }
        }
        return List.copyOf(trials);
    }
}

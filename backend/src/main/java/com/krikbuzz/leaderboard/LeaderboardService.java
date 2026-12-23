package com.krikbuzz.leaderboard;

import com.krikbuzz.prediction.PredictionService;
import com.krikbuzz.prediction.UserPoints;
import com.krikbuzz.user.UserService;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
class LeaderboardService {

    private final PredictionService predictions;
    private final UserService users;

    LeaderboardService(PredictionService predictions, UserService users) {
        this.predictions = predictions;
        this.users = users;
    }

    /** No email addresses: this is public. */
    record Entry(int rank, long userId, String name, long points, long exact, long scored) {
    }

    List<Entry> top(String matchId) {
        List<UserPoints> totals = predictions.totals(matchId, 50);
        var names = users.names(totals.stream().map(UserPoints::userId).toList());
        List<Entry> entries = new ArrayList<>();
        int rank = 0;
        for (int i = 0; i < totals.size(); i++) {
            UserPoints t = totals.get(i);
            // Equal points share a rank: 1, 1, 3.
            if (i == 0 || t.points() != totals.get(i - 1).points()) {
                rank = i + 1;
            }
            entries.add(new Entry(rank, t.userId(), names.get(t.userId()), t.points(), t.exact(), t.scored()));
        }
        return entries;
    }
}

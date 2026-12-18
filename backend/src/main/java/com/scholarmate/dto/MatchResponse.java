package com.scholarmate.dto;

import com.scholarmate.eligibility.MatchResult;
import com.scholarmate.eligibility.MatchStatus;
import com.scholarmate.eligibility.RuleCheck;

import java.util.List;

/** How the signed-in student matches one scholarship, rule by rule. */
public record MatchResponse(
        MatchStatus status,
        int score,
        long met,
        int total,
        String toConfirm,
        List<Check> checks
) {

    /** One rule: {@code outcome} is MET, NOT_MET or UNKNOWN (not in the profile yet). */
    public record Check(String label, RuleCheck.Outcome outcome, String yourValue, String hint) {
    }

    public static MatchResponse from(MatchResult r) {
        return new MatchResponse(r.status(), r.score(), r.met(), r.checks().size(), r.toConfirm(),
                r.checks().stream().map(c -> new Check(c.label(), c.outcome(), c.yourValue(), c.hint())).toList());
    }
}

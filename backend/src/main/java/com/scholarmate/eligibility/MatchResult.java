package com.scholarmate.eligibility;

import java.util.List;

/**
 * A student's match with one scholarship.
 *
 * @param score     share of the rules' weight the student meets, 0 to 100
 * @param toConfirm the scholarship's "only for" condition, which no profile field can check;
 *                  the student must confirm it themselves. Null when there is none.
 */
public record MatchResult(MatchStatus status, int score, List<RuleCheck> checks, String toConfirm) {

    public long failedMustMeet() {
        return checks.stream().filter(c -> c.mustMeet() && c.outcome() == RuleCheck.Outcome.NOT_MET).count();
    }

    public long met() {
        return checks.stream().filter(c -> c.outcome() == RuleCheck.Outcome.MET).count();
    }
}

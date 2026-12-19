import { describe, expect, it } from "vitest";
import { matchLine } from "../../app/lib/labels";

const check = (label, outcome, hint = label) => ({ label, outcome, hint });

describe("matchLine: the line under a card that says how the student matches", () => {
  it("says the student qualifies, and whether something is left to confirm", () => {
    expect(matchLine({ status: "ELIGIBLE", checks: [check("Kerala", "MET")] })).toBe(
      "✓ You qualify",
    );
    expect(matchLine({ status: "ELIGIBLE", toConfirm: true, checks: [] })).toBe(
      "✓ You qualify · one condition to confirm",
    );
  });

  it("names the first rule the profile can't answer yet", () => {
    const match = {
      status: "MAYBE",
      checks: [check("Kerala", "MET"), check("Income up to ₹2,50,000", "UNKNOWN")],
    };
    expect(matchLine(match)).toBe("? Add to your profile to check: Income up to ₹2,50,000");
  });

  it("counts the other unanswered rules", () => {
    const match = {
      status: "MAYBE",
      checks: [
        check("Disability", "UNKNOWN"),
        check("Minority", "UNKNOWN"),
        check("BPL", "UNKNOWN"),
      ],
    };
    expect(matchLine(match)).toBe("? Add to your profile to check: Disability (+2 more)");
  });

  it("names the rule a student fails", () => {
    const match = {
      status: "NOT_ELIGIBLE",
      checks: [check("Domicile of Kerala", "NOT_MET", "Only for students from Kerala")],
    };
    expect(matchLine(match)).toBe("✗ Needs: Domicile of Kerala");
    expect(matchLine(match, { showHint: true })).toBe("✗ Only for students from Kerala");
  });

  it("counts the other failed rules", () => {
    const match = {
      status: "NOT_ELIGIBLE",
      checks: [check("Kerala", "NOT_MET"), check("Girls only", "NOT_MET")],
    };
    expect(matchLine(match, { showHint: true })).toBe("✗ Needs: Kerala (+1 more)");
  });
});

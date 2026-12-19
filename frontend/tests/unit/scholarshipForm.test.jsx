import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { beforeEach, describe, expect, it, vi } from "vitest";
import ScholarshipForm from "../../app/components/ScholarshipForm";

const SPECS = [
  {
    field: "ANNUAL_FAMILY_INCOME",
    label: "Annual family income (₹)",
    kind: "NUMBER",
    operators: ["LTE", "GTE"],
    min: 0,
    max: 100000000,
    choices: [],
  },
  {
    field: "DOMICILE_STATE",
    label: "Domicile state",
    kind: "CHOICE",
    operators: ["IN", "NOT_IN"],
    choices: ["Bihar", "Kerala", "Punjab"],
  },
];

const json = (status, body) =>
  new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

let fetchMock;
beforeEach(() => {
  fetchMock = vi.fn().mockResolvedValueOnce(json(200, SPECS));
  vi.stubGlobal("fetch", fetchMock);
  Element.prototype.scrollIntoView = vi.fn();
});

async function addRule() {
  render(<ScholarshipForm initial={null} />);
  const add = screen.getByRole("button", { name: "Add a rule" });
  // The button waits for the list of fields from the API.
  await vi.waitFor(() => expect(add).toBeEnabled());
  await userEvent.click(add);
  return screen.getByRole("listitem");
}

describe("Admin scholarship form: the rule builder", () => {
  it("writes the sentence students read from the rule", async () => {
    const rule = await addRule();
    await userEvent.selectOptions(within(rule).getByLabelText("Checks"), "ANNUAL_FAMILY_INCOME");
    await userEvent.type(within(rule).getByRole("spinbutton", { name: "Value" }), "250000");

    expect(within(rule).getByLabelText(/What students read/)).toHaveValue(
      "Annual family income at most ₹2,50,000",
    );
  });

  it("says 'is' for a single state and lists several with 'or'", async () => {
    const rule = await addRule();
    await userEvent.selectOptions(within(rule).getByLabelText("Checks"), "DOMICILE_STATE");
    await userEvent.click(within(rule).getByRole("checkbox", { name: "Kerala" }));
    const label = within(rule).getByLabelText(/What students read/);
    expect(label).toHaveValue("Domicile state is Kerala");

    await userEvent.click(within(rule).getByRole("checkbox", { name: "Bihar" }));
    expect(label).toHaveValue("Domicile state is one of Bihar or Kerala");
  });

  it("stops suggesting once the admin writes their own sentence", async () => {
    const rule = await addRule();
    await userEvent.selectOptions(within(rule).getByLabelText("Checks"), "ANNUAL_FAMILY_INCOME");
    const label = within(rule).getByLabelText(/What students read/);
    await userEvent.clear(label);
    await userEvent.type(label, "Family income below ₹2.5 lakh");
    await userEvent.type(within(rule).getByRole("spinbutton", { name: "Value" }), "250000");

    expect(label).toHaveValue("Family income below ₹2.5 lakh");
  });

  it("shows each problem the API reports next to its field", async () => {
    const rule = await addRule();
    fetchMock.mockResolvedValueOnce(
      json(400, {
        message: "Check the highlighted fields.",
        validationErrors: {
          title: "Enter the scholarship's name.",
          "rules[0].field": "Choose what the rule checks.",
        },
      }),
    );
    await userEvent.click(screen.getByRole("button", { name: "Add scholarship" }));

    expect(
      await screen.findByText("Check the highlighted fields. 1 problem in the rules."),
    ).toBeVisible();
    expect(screen.getByText("Enter the scholarship's name.")).toBeVisible();
    expect(within(rule).getByText("Choose what the rule checks.")).toBeVisible();
    const sent = JSON.parse(fetchMock.mock.calls[1][1].body);
    expect(sent.rules).toEqual([
      { field: "", operator: "", values: [], label: "", mustMeet: true, weight: 1 },
    ]);
  });
});

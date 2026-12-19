"use client";

import { useEffect, useRef, useState } from "react";
import { OPERATOR_TEXT, suggestLabel, valueText } from "../lib/admin";
import { apiRequest } from "../lib/api";
import { PROVIDER_TYPES } from "../lib/labels";

const EMPTY = {
  slug: "",
  title: "",
  provider: "",
  providerType: "",
  description: "",
  amountText: "",
  amountValue: "",
  opensOn: "",
  deadline: "",
  applyUrl: "",
  sourceUrl: "",
  onlyFor: "",
  renewable: false,
  renewalNotes: "",
  requiredDocuments: [],
  rules: [],
};

let nextKey = 1;
const withKey = (rule) => ({ ...rule, key: nextKey++ });

/** The saved scholarship as the form edits it ("" for empty inputs). */
function toForm(s) {
  if (!s) return EMPTY;
  const text = (v) => (v === null || v === undefined ? "" : String(v));
  return {
    ...EMPTY,
    ...Object.fromEntries(Object.keys(EMPTY).map((k) => [k, s[k] ?? EMPTY[k]])),
    amountValue: text(s.amountValue),
    opensOn: text(s.opensOn),
    deadline: text(s.deadline),
    onlyFor: text(s.onlyFor),
    renewalNotes: text(s.renewalNotes),
    requiredDocuments: [...s.requiredDocuments],
    rules: s.rules.map((r) => withKey({ ...r, labelAuto: false })),
  };
}

/** What the API expects: empty inputs become null. */
function toRequest(form) {
  const orNull = (v) => (v === "" ? null : v);
  return {
    ...form,
    amountValue: form.amountValue === "" ? null : Number(form.amountValue),
    opensOn: orNull(form.opensOn),
    deadline: orNull(form.deadline),
    onlyFor: orNull(form.onlyFor),
    providerType: orNull(form.providerType),
    renewalNotes: form.renewable ? orNull(form.renewalNotes) : null,
    rules: form.rules.map((r) => ({
      field: r.field,
      operator: r.operator,
      values: r.values,
      label: r.label,
      mustMeet: r.mustMeet,
      weight: Number(r.weight) || 1,
    })),
  };
}

/**
 * A labelled control. `group` is for a set of checkboxes: they carry their own labels inside a
 * fieldset, and a label around them would make each box read as "Value Kerala".
 */
function Field({ label, error, hint, children, wide, group }) {
  const Tag = group ? "div" : "label";
  return (
    <Tag className={`field${wide ? " full" : ""}`}>
      {group ? <span aria-hidden="true">{label}</span> : label}
      {children}
      {hint && !error && <small className="field-hint">{hint}</small>}
      {error && (
        <small className="field-error" role="alert">
          {error}
        </small>
      )}
    </Tag>
  );
}

function ValuesInput({ spec, rule, onChange }) {
  const single = rule.operator !== "IN" && rule.operator !== "NOT_IN";
  const value = rule.values[0] ?? "";
  if (spec.kind === "NUMBER") {
    return (
      <input
        type="number"
        min={spec.min}
        max={spec.max}
        step={spec.field === "YEAR_OF_STUDY" ? 1 : "any"}
        value={value}
        aria-label="Value"
        onChange={(e) => onChange([e.target.value])}
      />
    );
  }
  if (spec.kind === "YES_NO") {
    return (
      <select value={value} aria-label="Value" onChange={(e) => onChange([e.target.value])}>
        <option value="">Choose…</option>
        <option value="true">Yes</option>
        <option value="false">No</option>
      </select>
    );
  }
  if (single) {
    return (
      <select value={value} aria-label="Value" onChange={(e) => onChange([e.target.value])}>
        <option value="">Choose…</option>
        {spec.choices.map((c) => (
          <option key={c} value={c}>
            {valueText(spec.field, c)}
          </option>
        ))}
      </select>
    );
  }
  const toggle = (c) =>
    onChange(
      rule.values.includes(c)
        ? rule.values.filter((v) => v !== c)
        : spec.choices.filter((x) => x === c || rule.values.includes(x)),
    );
  return (
    <fieldset className={`choice-grid${spec.choices.length > 10 ? " long" : ""}`}>
      <legend className="visually-hidden">{spec.label}</legend>
      {spec.choices.map((c) => (
        <label key={c} className="check-row">
          <input type="checkbox" checked={rule.values.includes(c)} onChange={() => toggle(c)} />
          {valueText(spec.field, c)}
        </label>
      ))}
    </fieldset>
  );
}

function RuleEditor({ index, count, rule, specs, errors, onChange, onMove, onRemove }) {
  const spec = specs.find((s) => s.field === rule.field);
  const err = (key) => errors[`rules[${index}].${key}`];

  const update = (changes) => {
    const next = { ...rule, ...changes };
    if (next.labelAuto) {
      const nextSpec = specs.find((s) => s.field === next.field);
      next.label = suggestLabel(nextSpec, next.operator, next.values);
    }
    onChange(next);
  };
  const changeField = (field) => {
    const s = specs.find((x) => x.field === field);
    update({ field, operator: s ? s.operators[0] : "", values: [] });
  };

  return (
    <li className="rule-editor">
      <div className="rule-head">
        <b>Rule {index + 1}</b>
        <span>
          <button
            type="button"
            className="link-button"
            disabled={index === 0}
            onClick={() => onMove(-1)}
            aria-label={`Move rule ${index + 1} up`}
          >
            ↑
          </button>
          <button
            type="button"
            className="link-button"
            disabled={index === count - 1}
            onClick={() => onMove(1)}
            aria-label={`Move rule ${index + 1} down`}
          >
            ↓
          </button>
          <button type="button" className="link-button muted" onClick={onRemove}>
            Remove
          </button>
        </span>
      </div>
      <div className="rule-grid">
        <Field label="Checks" error={err("field")}>
          <select value={rule.field} onChange={(e) => changeField(e.target.value)}>
            <option value="">Choose…</option>
            {specs.map((s) => (
              <option key={s.field} value={s.field}>
                {s.label}
              </option>
            ))}
          </select>
        </Field>
        {spec && (
          <Field label="Must be" error={err("operator")}>
            <select
              value={rule.operator}
              onChange={(e) =>
                update({ operator: e.target.value, values: rule.values.slice(0, 1) })
              }
            >
              {spec.operators.map((op) => (
                <option key={op} value={op}>
                  {OPERATOR_TEXT[op]}
                </option>
              ))}
            </select>
          </Field>
        )}
        {spec && (
          <Field
            label="Value"
            error={err("values")}
            wide={rule.operator === "IN" || rule.operator === "NOT_IN"}
            group={spec.kind === "CHOICE" && (rule.operator === "IN" || rule.operator === "NOT_IN")}
          >
            <ValuesInput spec={spec} rule={rule} onChange={(values) => update({ values })} />
          </Field>
        )}
      </div>
      <Field
        label="What students read"
        error={err("label")}
        hint={rule.labelAuto ? "Written for you from the rule; edit it if you like." : undefined}
        wide
      >
        <input
          value={rule.label}
          maxLength={200}
          onChange={(e) => onChange({ ...rule, label: e.target.value, labelAuto: false })}
        />
      </Field>
      <div className="rule-options">
        <label className="check-row">
          <input
            type="checkbox"
            checked={rule.mustMeet}
            onChange={(e) => onChange({ ...rule, mustMeet: e.target.checked })}
          />
          Must meet (otherwise it only improves the match score)
        </label>
        <Field label="Weight" error={err("weight")}>
          <input
            type="number"
            min={1}
            max={10}
            value={rule.weight}
            onChange={(e) => onChange({ ...rule, weight: e.target.value })}
          />
        </Field>
      </div>
    </li>
  );
}

/** Create or edit a scholarship. `initial` is the saved one, or null for a new one. */
export default function ScholarshipForm({ initial, onSaved }) {
  const [form, setForm] = useState(() => toForm(initial));
  const [specs, setSpecs] = useState([]);
  const [errors, setErrors] = useState({});
  const [state, setState] = useState({ busy: false, message: "", saved: false });
  const top = useRef(null);

  useEffect(() => {
    let active = true;
    apiRequest("/api/admin/rule-options")
      .then((list) => active && setSpecs(list))
      .catch((error) => active && setState((s) => ({ ...s, message: error.message })));
    return () => {
      active = false;
    };
  }, []);

  const set = (key) => (e) => {
    const value = e.target.type === "checkbox" ? e.target.checked : e.target.value;
    setForm({ ...form, [key]: value });
    setErrors({ ...errors, [key]: undefined });
    setState({ ...state, saved: false });
  };
  const setRules = (rules) => {
    setForm({ ...form, rules });
    setState({ ...state, saved: false });
  };
  const setDocs = (requiredDocuments) => {
    setForm({ ...form, requiredDocuments });
    setState({ ...state, saved: false });
  };

  const addRule = () =>
    setRules([
      ...form.rules,
      withKey({
        field: "",
        operator: "",
        values: [],
        label: "",
        labelAuto: true,
        mustMeet: true,
        weight: 1,
      }),
    ]);
  const moveRule = (i, step) => {
    const rules = [...form.rules];
    [rules[i], rules[i + step]] = [rules[i + step], rules[i]];
    setRules(rules);
    setErrors({});
  };

  const save = async (event) => {
    event.preventDefault();
    setState({ busy: true, message: "", saved: false });
    try {
      const saved = await apiRequest(
        initial ? `/api/admin/scholarships/${initial.id}` : "/api/admin/scholarships",
        { method: initial ? "PUT" : "POST", body: JSON.stringify(toRequest(form)) },
      );
      setErrors({});
      setForm(toForm(saved));
      setState({ busy: false, message: "", saved: true });
      onSaved?.(saved);
    } catch (error) {
      setErrors(error.validationErrors || {});
      setState({ busy: false, message: error.message, saved: false });
      top.current?.scrollIntoView({ behavior: "smooth", block: "start" });
    }
  };

  const e = errors;
  const ruleErrors = Object.keys(e).filter((k) => k.startsWith("rules")).length;

  return (
    <form className="scholarship-form" onSubmit={save} noValidate>
      <div ref={top} />
      {state.message && (
        <p className="form-alert" role="alert">
          {state.message}
          {ruleErrors > 0 && ` ${ruleErrors} problem${ruleErrors === 1 ? "" : "s"} in the rules.`}
        </p>
      )}

      <section className="panel">
        <h2>About the scholarship</h2>
        <div className="profile-form">
          <Field label="Name" error={e.title} wide>
            <input value={form.title} onChange={set("title")} maxLength={200} />
          </Field>
          <Field
            label="Web name"
            error={e.slug}
            hint="Lowercase words joined by hyphens, used in the page address. Changing it breaks old links."
          >
            <input value={form.slug} onChange={set("slug")} maxLength={120} />
          </Field>
          <Field label="Type of provider" error={e.providerType}>
            <select value={form.providerType} onChange={set("providerType")}>
              <option value="">Choose…</option>
              {PROVIDER_TYPES.map(([code, text]) => (
                <option key={code} value={code}>
                  {text}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Offered by" error={e.provider} wide>
            <input value={form.provider} onChange={set("provider")} maxLength={150} />
          </Field>
          <Field label="Who it is for" error={e.description} wide>
            <textarea
              rows={4}
              value={form.description}
              onChange={set("description")}
              maxLength={2000}
            />
          </Field>
          <Field
            label="Only for (shown as a note)"
            error={e.onlyFor}
            hint="Optional, e.g. students above the 80th percentile."
            wide
          >
            <input value={form.onlyFor} onChange={set("onlyFor")} maxLength={300} />
          </Field>
        </div>
      </section>

      <section className="panel">
        <h2>Amount and dates</h2>
        <div className="profile-form">
          <Field label="Amount, as students read it" error={e.amountText} wide>
            <input value={form.amountText} onChange={set("amountText")} maxLength={400} />
          </Field>
          <Field label="Amount a year in ₹ (for sorting)" error={e.amountValue}>
            <input type="number" min={0} value={form.amountValue} onChange={set("amountValue")} />
          </Field>
          <Field label="Opens on" error={e.opensOn} hint="Leave empty if not announced.">
            <input type="date" value={form.opensOn} onChange={set("opensOn")} />
          </Field>
          <Field label="Last date" error={e.deadline} hint="Leave empty if not announced.">
            <input type="date" value={form.deadline} onChange={set("deadline")} />
          </Field>
          <Field label="Where to apply (https link)" error={e.applyUrl} wide>
            <input type="url" value={form.applyUrl} onChange={set("applyUrl")} maxLength={500} />
          </Field>
          <Field label="Official source checked (https link)" error={e.sourceUrl} wide>
            <input type="url" value={form.sourceUrl} onChange={set("sourceUrl")} maxLength={500} />
          </Field>
          <label className="check-row full">
            <input type="checkbox" checked={form.renewable} onChange={set("renewable")} />
            Must be renewed every year
          </label>
          {form.renewable && (
            <Field label="How to renew" error={e.renewalNotes} wide>
              <input value={form.renewalNotes} onChange={set("renewalNotes")} maxLength={500} />
            </Field>
          )}
        </div>
      </section>

      <section className="panel">
        <h2>Required documents</h2>
        <p className="subcopy">Copied into each student&apos;s checklist when they track it.</p>
        {e.requiredDocuments && <p className="field-error">{e.requiredDocuments}</p>}
        <ul className="doc-editor">
          {form.requiredDocuments.map((doc, i) => (
            <li key={i}>
              <input
                value={doc}
                maxLength={200}
                aria-label={`Document ${i + 1}`}
                onChange={(ev) =>
                  setDocs(form.requiredDocuments.map((d, j) => (j === i ? ev.target.value : d)))
                }
              />
              <button
                type="button"
                className="link-button muted"
                onClick={() => setDocs(form.requiredDocuments.filter((_, j) => j !== i))}
              >
                Remove
              </button>
              {e[`requiredDocuments[${i}]`] && (
                <small className="field-error">{e[`requiredDocuments[${i}]`]}</small>
              )}
            </li>
          ))}
        </ul>
        <button
          type="button"
          className="secondary"
          onClick={() => setDocs([...form.requiredDocuments, ""])}
        >
          Add a document
        </button>
      </section>

      <section className="panel">
        <h2>Eligibility rules</h2>
        <p className="subcopy">
          Each rule checks one detail of a student&apos;s profile. Students who fail a must-meet
          rule are shown as not eligible; a missing profile detail makes them &quot;maybe&quot;.
        </p>
        {e.rules && <p className="field-error">{e.rules}</p>}
        <ol className="rule-list-editor">
          {form.rules.map((rule, i) => (
            <RuleEditor
              key={rule.key}
              index={i}
              count={form.rules.length}
              rule={rule}
              specs={specs}
              errors={e}
              onChange={(next) => setRules(form.rules.map((r, j) => (j === i ? next : r)))}
              onMove={(step) => moveRule(i, step)}
              onRemove={() => {
                setRules(form.rules.filter((_, j) => j !== i));
                setErrors({});
              }}
            />
          ))}
        </ol>
        <button type="button" className="secondary" onClick={addRule} disabled={!specs.length}>
          Add a rule
        </button>
      </section>

      <div className="form-actions sticky-actions">
        <button type="submit" className="primary" disabled={state.busy}>
          {state.busy ? "Saving…" : initial ? "Save changes" : "Add scholarship"}
        </button>
        <span role="status" className="form-note">
          {state.saved ? "Saved. Students see the change now." : ""}
        </span>
      </div>
    </form>
  );
}

package com.scholarmate.entity;

/** How a rule compares the profile value with the rule's values. */
public enum RuleOperator {
    /** Number at least the value, e.g. Class 12 percentage 60 or more. */
    GTE,
    /** Number at most the value, e.g. family income up to 2,50,000. */
    LTE,
    EQ,
    /** One of the values, e.g. category SC or ST. */
    IN,
    NOT_IN,
    /** Yes/no field equals the value ("true" or "false"). */
    BOOL
}

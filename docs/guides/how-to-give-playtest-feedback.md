# How to give playtest feedback

This guide is for the owner. After a play session you write down what you noticed, and the studio turns it into
ranked work. You do not need to structure anything.

## After a round

1. Write free text about the round, in any language. Mention what felt good, what annoyed you and what broke. One
   message can hold many points.
2. Run the `feedback` skill and paste the text.

If you disagree with a level B decision from an earlier report, say so in the same message and name the decision.

## What happens next

The skill splits your text into points and files one task per point in your Vikunja project "Voyager Playtest
Feedback". Then `voyager-player-insights` groups the points with open issues, and `voyager-producer` ranks them and
gives each one a decision level. A bug or a small tuning change goes to the `slice` skill. A new mechanic goes to
`voyager-game-director` and becomes a proposal. You get a short reply that says what was understood and what happens
with each point. Without Vikunja access the skill stops and tells you.

## Read the daily report

The `digest` skill publishes one report a day as a private artifact, "Voyager – Tagesbericht", and sends you a link.
It is in German. Each day is a new version under the same link. It holds, in order:

1. The game direction: the vision, the current focus and how feedback changed it.
2. Level B decisions, each with its reason and its veto deadline.
3. What shipped and what is in progress, linked to the feedback it answers.
4. The feedback status by task.
5. A pointer to waiting level C questions.
6. The error rate per category: changes you vetoed, reverted or reported again.

A day without a session produces no report. The next one covers the gap.

## Veto a level B decision

Level B decisions are made by `voyager-game-director`, and they stand unless you veto them. You have 48 hours from the
daily report that lists the decision. Answer in the session, or name the decision in your next `feedback` message,
and say what you want instead. The decision is then reopened. Silence after the deadline means you accept it.

## Answer level C questions

Level C questions are yours: breaking releases, cost, privacy, public communication, the vision and a wider level for
the studio. They collect in the `design.md` of open changes. The daily report points to them. Run the `decide`
skill, and it presents all open questions in one batch, each with options and the director's recommendation. Answer
each one. The skill writes your answers back and records the decisions. The full rules are in
[the decision policy](../reference/decision-policy.md).

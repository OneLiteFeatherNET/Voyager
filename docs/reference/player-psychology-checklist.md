# Player psychology checklist

This page holds the V-O-Y-A-G-E-R checklist, short summaries of the theories behind it, and the ethics limits that apply to every design decision. `voyager-game-designer` and `voyager-game-director` apply it to each gameplay feature, reward change, onboarding flow and feedback change.

## The V-O-Y-A-G-E-R checklist

Score each letter 0 (absent) or 1 (present). A score below 5 of 7 means the feature needs a redesign, or the team accepts the gaps in writing.

| Letter | Check | Theory | Question |
|---|---|---|---|
| V | Volition | Self-determination (autonomy) | Does the player feel they chose this? Are there meaningful alternatives? |
| O | Outcome clarity | Goal setting | Does the player know what they work toward and how close they are? |
| Y | Yield | Hook model, operant conditioning | Is the reward timely and satisfying? Does it cover social, material and personal rewards? |
| A | Adaptiveness | Flow | Does the challenge fit different skill levels? |
| G | Growth visibility | Self-determination (competence) | Can the player see themselves improving? |
| E | Engagement | Self-determination (relatedness) | Does the feature connect players to each other? |
| R | Return trigger | Hook model (trigger) | What brings the player back tomorrow? |

## Review format

Return a review in this order:

1. Self-determination: autonomy, competence, relatedness.
2. Flow: dead zones and feedback timing.
3. Hook cycle: trigger, action, variable reward, investment.
4. Player types: who benefits, who is left out, and whether that is acceptable.
5. Retention effect: which metric moves, with the evidence.
6. V-O-Y-A-G-E-R score with the flagged letters.
7. Measurable success criteria and the threshold that triggers a redesign.
8. Risks: which player group suffers most, and the worst case.
9. Recommendation: concrete changes in priority order, with the trade-off.

## Theory summaries

### Self-determination theory (Deci and Ryan, 1985)

Intrinsic motivation rests on three needs: autonomy (choice), competence (mastery) and relatedness (connection). Extrinsic rewards such as points and unlocks can crowd out intrinsic motivation. The sensation of flying through rings at speed must be enjoyable by itself. Rewards add to it and never replace it.

### Flow theory (Csikszentmihalyi, 1990)

Flow appears when challenge matches skill. Too much challenge causes anxiety, and too little causes boredom. Clear goals and immediate feedback sustain it. In a racing game, dead time between decisions breaks flow. Treat a straight stretch with nothing to do of more than 3 to 5 seconds as a defect, and aim for a decision every 2 to 3 seconds.

### Hook model (Eyal, 2014)

A cycle of trigger, action, variable reward and investment builds habits. The action must have low friction. The reward comes in three kinds: tribe (social standing), hunt (material gain) and self (personal mastery).

### Operant conditioning (Skinner, 1938)

Variable-ratio rewards resist extinction the most, and fixed-interval rewards the least. Variable rewards are powerful because they can be compulsive. In Voyager, variable rewards apply to cosmetics and celebrations only, never to power.

### Goal-setting theory (Locke and Latham, 1990)

Specific, challenging and reachable goals raise performance more than vague ones. Give the player a goal at every scale: the next ring, this map, this cup and the long term. The next milestone should feel reachable with one more good run.

### Loss aversion (Kahneman and Tversky, 1979)

Players feel a loss about twice as strongly as an equal gain.

| Mechanic | Verdict |
|---|---|
| Near-miss display that is true ("2 points from gold") | Fine |
| Streak protection that is free | Fine |
| Time-limited content | Use with care: fear of missing out |
| Rank-at-risk warnings | Use with care: anxiety |
| Paid protection against loss | Not allowed |

### Player types (Bartle)

Check every design against all four types: achievers (progress), explorers (discovery), socializers (connection) and killers (competition). A feature that serves one type at the cost of another needs a written reason.

## Timing and course targets

These are starting values for design review, not measured facts about Voyager. Replace them with playtest data when it exists.

| Item | Target |
|---|---|
| Feedback for a ring pass | Within 100 ms, which is 1 to 2 server ticks at 20 TPS |
| Gameplay-critical feedback | Never later than 1 second |
| Decision interval on a course | Every 2 to 3 seconds |
| Dead zone | At most 3 to 5 seconds |
| First ring after joining | Within 30 seconds |
| Respawn after a crash | Under 2 seconds |
| Time to first fun | Under 60 seconds |

Any sound that plays more than 10 times per race needs variation in pitch, timing or timbre, or players stop hearing it.

## First session rules

- The first ring comes within 30 seconds.
- The first map is finishable by any player: wide corridors, large rings, gentle turns.
- No tutorial screens. Teach by flying.
- The post-race view shows the personal result and one reachable next goal.
- A missed ring costs points only. It never ends the run.

## Rubber-banding

Voyager is a skill game. Catch-up help may add opportunities, such as bonus rings on risky routes. It must not change speed by position, teleport players, or remove a leader's earned lead.

## Ethics: limits that always apply

Do not recommend:

- variable rewards tied to a gameplay advantage;
- loot boxes or gacha tied to any gameplay element;
- near-miss messages that mislead about how close the player was;
- difficulty spikes meant to push players toward a purchase;
- dark patterns: false urgency, misleading countdowns, punishing logout, hidden quit options;
- guilt mechanics, such as "you missed 3 daily rewards";
- paid protection of streaks or rank.

Prefer:

- variable rewards for cosmetics and celebrations only;
- mastery progression earned through skill;
- mechanics that players can understand and verify;
- short races and fast restarts, with no forced waiting;
- opt-in intensity, so casual and competitive players are not forced into each other's modes.

The friend test: would you recommend the game to a friend who knows exactly how every mechanic works? If a mechanic needs hiding, redesign it.

These limits back the red lines in [decision-policy.md](decision-policy.md).

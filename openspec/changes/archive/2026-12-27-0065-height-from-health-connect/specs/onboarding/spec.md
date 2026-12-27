## ADDED Requirements

### Requirement: Height in About you

When Peak has no height, About you SHALL fill in Health Connect's newest one, if it is in range, marked "From Health
Connect" until it is changed. It SHALL never replace a typed height, and a failed read SHALL leave the field to type in.

#### Scenario: Height comes from Health Connect, and can be changed

- **GIVEN** a fresh install that may read Health Connect, where another app wrote a height of 183 cm
- **WHEN** the person gets to About you
- **THEN** height shows "183" with "From Health Connect" under it
- **AND** after typing "186" instead, "From Health Connect" is gone
- **AND** after onboarding, Profile shows "186 cm · 94.1 kg"
- **VERIFY** flow `.maestro/onboarding/height-from-health-connect.yaml`

## MODIFIED Requirements

### Requirement: Welcome and step 1

On a fresh install the app SHALL open on Welcome, with one button, Get started, and no step
dots or Skip. Get started SHALL open the Health Connect step, "Step 1 of 4", which lists the
five kinds of data Peak reads and what each is used for.

#### Scenario: A fresh install opens on Welcome, and Next opens step 1

- **GIVEN** a fresh install (no stored data)
- **WHEN** the app starts
- **THEN** Welcome shows "A small climb every day", with a "Get started" button, and no
  "Skip" button and no step dots
- **AND** after tapping Get started, "Step 1 of 4" and "Connect to Health Connect" show, with
  the rows "Steps and distance", "Sleep", "Heart rate" and "Workouts" labelled "Read",
  "Weight, body fat and height" labelled "Read and write" with "Height is only read.", and the buttons Connect and Later
- **VERIFY** flow `.maestro/onboarding/welcome-to-step-one.yaml`

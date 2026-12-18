# Spec delta: onboarding

## MODIFIED Requirements

### Requirement: Welcome and step 1

On a fresh install the app SHALL open on Welcome, with one button, Get started, and no step
dots or Skip. Get started SHALL open the Health Connect step, which lists the five kinds of
data Peak reads and what each is used for.

#### Scenario: A fresh install opens on Welcome, and Next opens step 1

- **GIVEN** a fresh install (no stored data)
- **WHEN** the app starts
- **THEN** Welcome shows "A small climb every day", with a "Get started" button, and no
  "Skip" button and no step dots
- **AND** after tapping Get started, "Step 1 of 2" and "Connect to Health Connect" show, with
  the rows "Steps and distance", "Sleep", "Heart rate" and "Workouts" labelled "Read",
  "Weight and body fat" labelled "Read and write", and the buttons Connect and Later
- **VERIFY** flow `.maestro/onboarding/welcome-to-step-one.yaml`

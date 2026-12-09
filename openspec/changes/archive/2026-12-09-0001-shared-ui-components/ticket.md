# Ticket

Source: Linear TOM-109 (copied 2026-12-08)

# TOM-109: UI: shared components (header, tabs, bottom nav, snackbar, pull to refresh, empty state)

Build the shared Compose components every screen uses. Design: canvas page "Home · features", the boards titled "Shared · …".

## Components

* **ScreenHeader:** subtitle + title, trailing avatar (opens Profile) or settings icon.
* **Tabs:** two-segment switch (Week/Month, Measurements/Photos).
* **BottomNav:** Home, Activity, Nutrition, Progress.
* **Snackbar:** tones neutral, success, loading, error, with optional action (Undo, Retry).
* **PullRefresh:** spinner while Health Connect re-syncs.
* **EmptyState:** illustration, title, body, primary and text action. Used for all full-screen empty and error moments.
* **Illustration slot:** unDraw vector, accent #116B56. Only on full-screen moments, never inside data cards.

## Done when

* All colors, shapes, spacing and type come from PeakTheme tokens (TOM-108). No Color/dp/sp outside ui/theme.
* Each component has a @Preview per state.

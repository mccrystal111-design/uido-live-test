# Kite course package and automatic hole detection

## Core rule
Kite's yardage and hole-detection engine is course-agnostic. Course-specific information belongs only in a versioned course package. The app, GPS matcher, remote-input handling and speech layer must not contain course names, fixed hole counts, or course-specific coordinates.

## Course package contract (schema version 1)
Each package contains `schemaVersion`, `courseId`, `courseName`, optional country, and `holes[]`. Each hole has a `holeNumber`, `par`, an ordered `centreline` in [latitude, longitude] order, `green.front/middle/back` GPS coordinates in the same order, `teeAreas[]`, plus retained `lineOfPlay`, `features`, `bunkers` and source provenance. Missing green points remain null; spoken F/M/B is unavailable rather than guessed.

## Runtime components
- `course-package.js`: selected course data only
- `course-model.js`: validates and adapts the package to a neutral runtime model
- `hole-detection.js`: generic GPS-to-centreline matcher with accuracy gating, corridor gating, consecutive-fix confirmation and switch hysteresis
- `index.html`: presentation and map renderer; it reads package data and owns no course coordinates

## First dataset: Overstone Park
Overstone is represented as `course-package.js` using the neutral contract. Future courses should add a package, not a course-specific Android build or detector fork.

## Detection safety
Initial conservative thresholds: reject fixes above 20 m accuracy; require within 32 m of a hole centreline; require four consecutive eligible fixes; retain the current hole unless another candidate is at least 18 m closer. These are initial test values, not production-grade recognition. Adjacent/crossing holes and tee/green transitions require outdoor validation. Manual selection remains available.

## Locked-screen work is separate
The BT1818 Activity key listener remains foreground-only. Background GPS and locked-screen remote-button delivery are separate Android capabilities and are not claimed by this course-model change. They will be developed and tested independently.

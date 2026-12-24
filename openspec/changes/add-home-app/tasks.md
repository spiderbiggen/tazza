# Tasks

## 1. Domain and data

- [ ] 1.1 Add recipes, own methods and references with their repositories; verify tests cover the mapping and that recipes others share are left out
- [ ] 1.2 Add the recommendation; verify tests cover the choice of recipe and grinder, each source of a setting, calibration, offsets, both dials, the temperature and the rest window

## 2. Screen

- [ ] 2.1 Add the Home screen with its view model; verify tests cover logged out, no bags, no grinder, no recipe, choosing, a restored choice and a failure
- [ ] 2.2 Start the app on Home and add it to the bar; verify the app tests cover going to another screen and back

## 3. Docs and checks

- [ ] 3.1 Update `README.md` and `app/AGENTS.md`; verify all app checks of CI pass
- [ ] 3.2 Check choosing a bag, method and grinder on an emulator in both themes; note anything that could not be checked. Choosing between two grinders was only checked in the UI test, not on the emulator

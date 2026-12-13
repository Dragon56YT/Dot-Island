## Summary
<!-- Briefly describe what this PR changes and why. -->

## Type of Change
- [ ] Bug fix
- [ ] New feature / enhancement
- [ ] Performance / animation / UX polish
- [ ] Community translation (i18n)
- [ ] Device cutout preset / Nothing hardware improvement
- [ ] Documentation / CI / Repo hygiene

## Checklist
- [ ] Tested locally with `./gradlew :app:testDebugUnitTest --max-workers=1 --no-daemon`
- [ ] Verified clean compilation with `./gradlew :app:assembleDebug --no-daemon`
- [ ] All user-facing strings use `AppStringsCatalog` (all 6 supported languages updated)
- [ ] Interactive controls keep `>= 48.dp` touch targets, valid `contentDescription`/`testTag`, and honor `rememberReducedMotion()`
- [ ] No hardcoded secrets, personal keystores, or `local.properties` included

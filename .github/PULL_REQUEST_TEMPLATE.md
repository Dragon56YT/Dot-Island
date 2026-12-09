## Summary
<!-- Briefly describe what this PR changes and why. -->

## Type of Change
- [ ] Bug fix
- [ ] New feature / enhancement
- [ ] Community translation (i18n)
- [ ] Device cutout preset / Nothing hardware improvement
- [ ] Documentation / CI / Repo hygiene

## Checklist
- [ ] Tested locally with `./gradlew :app:testDebugUnitTest --no-daemon`
- [ ] Verified clean compilation with `./gradlew :app:assembleDebug --no-daemon`
- [ ] All user-facing strings use `AppStringsCatalog` (all supported languages updated or safely defaulted)
- [ ] Interactive controls keep `>= 48.dp` touch targets and valid `contentDescription` / `testTag`
- [ ] No hardcoded secrets, personal keystores, or `local.properties` included

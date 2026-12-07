# Elevated errors after a deployment

## Symptoms
Error rate and latency rise within minutes of a release. Rollouts show new pods restarting.

## Diagnosis
Compare error rate before and after the release timestamp. Read the release notes and feature flags that changed.

## Mitigation
Roll back to the previous version, then open a follow up to fix forward. Keep the failed build for analysis.

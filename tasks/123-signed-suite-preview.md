# 123: Verify the signed suite and prepare public distribution

Read first: [release guide](../docs/RELEASING.md) and
[public-readiness gate](../docs/testing/daily-candidate.md).

Build from a known commit with the existing signer; verify APK identities, signer continuity,
checksums, native support and the optional-app catalog. Use synthetic Office and Files fixtures;
do not migrate live app data. Check sharing between production-signed packages without allowing
debug packages to join the signature boundary. Prepare a tested release for the owner; never
upload the key or the private preview APKs. Before source visibility changes, inspect Git history,
PRs, compiled artifacts and Actions history independently of the binary release.

Verify: suite release build, catalog generation and integrity, fresh catalog install, update over
the prior preview, and documented offline signing-key recovery. Do not claim all suite features
work based solely on a successful build or opening screen.

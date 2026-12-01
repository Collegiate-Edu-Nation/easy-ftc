# Java security mitigations and checks

## eMudhra trust-store mitigation

The devShell's JDK 21 and Temurin JRE 17 use copies of the pinned packages with the
four roots identified by Oracle's `CheckCerts.java` removed from their bundled trust stores:

- emSign ECC Root CA - G3
- AAA Certificate Services
- emSign Root CA - G1
- emSign Root CA - G2

This deliberately distrusts all chains anchored at these roots, including
otherwise legitimate certificates. Other roots are retained. Explicit custom
trust stores are not modified or protected by this mitigation.

`default.nix` also sanitizes macOS bundle trust stores and runs Oracle's checker
as a build-time assertion for each runtime. `CheckCerts.java` is the
Oracle-provided source from https://cr.openjdk.org/~mr/CheckCerts.java.

## Java4Shell runtime check

`CheckJava4Shell.java` checks the running JVM against known fixed versions for
CVE-2026-114938. Native ARM64 is exempt. Nix and CI run the checker alongside
`CheckCerts.java`; to run it manually, use `java nix/java/CheckJava4Shell.java`.

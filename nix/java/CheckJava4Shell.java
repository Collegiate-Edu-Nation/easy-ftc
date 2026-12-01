// SPDX-FileCopyrightText: Collegiate Edu-Nation
// SPDX-License-Identifier: GPL-3.0-or-later

import java.util.Locale;

public final class CheckJava4Shell {
    private static final String AZUL = "Azul Systems, Inc.";
    private static final String OPENJDK_VM = "OpenJDK 64-Bit Server VM";

    private static boolean recognizedVendor(
            Runtime.Version version, String vendor, String vendorVersion, String vm) {
        return switch (vendor) {
            case "Oracle Corporation", "OpenJDK", AZUL, "Eclipse Adoptium", "Amazon.com Inc." -> true;
            // nixpkgs OpenJDK may leave java.vendor unset (reported as N/A).
            case "N/A" -> vm.equals(OPENJDK_VM)
                    && (version.optional().orElse("").equals("nixos") || vendorVersion.equals("(nix)"));
            default -> false;
        };
    }

    // Returns the reason an x86-64 runtime failed verification, or null if fixed.
    private static String x64Failure(
            Runtime.Version version, String vendor, String vendorVersion, String vm) {
        if (!vm.equals(OPENJDK_VM) && !vm.equals("Java HotSpot(TM) 64-Bit Server VM")) {
            return "unrecognized HotSpot VM";
        }
        if (!recognizedVendor(version, vendor, vendorVersion, vm)) {
            return "unrecognized Java vendor";
        }
        // Azul's fixed Zulu 21.53.202 subscription build uses older release numbering.
        if (vendor.equals(AZUL)
                && version.compareToIgnoreOptional(Runtime.Version.parse("21.0.12.1.201+1")) == 0) {
            return null;
        }
        String minimum = switch (version.feature()) {
            case 17 -> "17.0.21.1";
            case 21 -> vendor.equals(AZUL) ? "21.0.13.1+2" : "21.0.13.1";
            case 25 -> "25.0.5.1";
            default -> null;
        };
        if (minimum == null) {
            return "unsupported HotSpot release line";
        }
        // Compare numeric version components and build, ignoring vendor metadata (e.g. -LTS).
        if (version.pre().isPresent() || version.compareToIgnoreOptional(Runtime.Version.parse(minimum)) < 0) {
            return "requires a GA build at " + minimum + " or later in the same release line";
        }
        return null;
    }

    public static void main(String[] args) {
        Runtime.Version version = Runtime.version();
        String vendor = System.getProperty("java.vendor", "");
        String vendorVersion = System.getProperty("java.vendor.version", "");
        String vm = System.getProperty("java.vm.name", "");
        String arch = System.getProperty("os.arch", "");
        System.out.printf("Java4Shell: %s %s (%s, %s) at %s: ",
                vendor, version, vm, arch, System.getProperty("java.home"));
        String reason;
        switch (arch.toLowerCase(Locale.ROOT)) {
            case "aarch64", "arm64" -> {
                System.out.println("PASS: ARM64 is unaffected");
                return;
            }
            case "amd64", "x86_64", "x64" -> reason = x64Failure(version, vendor, vendorVersion, vm);
            default -> reason = "unrecognized architecture";
        }
        if (reason != null) {
            System.out.println("FAIL: " + reason);
            System.exit(1);
        } else {
            System.out.println("PASS: fixed version");
        }
    }
}

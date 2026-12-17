# Nagisumi product fragment.
#
# Inherit from a device product makefile:
#   $(call inherit-product, vendor/nagisumi/nagisumi.mk)
#
# The APKs themselves are prebuilt imports (prebuilt/Android.bp); build
# them signed from the Nagisumi repo and drop them into prebuilt/ first.
# See rom/README.md in the Nagisumi repo. Not built in app CI.

# Launcher (priv-app, overrides stock launchers), suite apps, packs.
PRODUCT_PACKAGES += \
    NagisumiHome \
    NagisumiFeed \
    NagisumiFiles \
    NagisumiGallery \
    NagisumiMusic \
    NagisumiNearby \
    NagisumiNotes \
    NagisumiOffice \
    NagisumiPlayer \
    NagisumiIcons \
    NagisumiWallpapers

# Privileged-permission allowlist for the launcher (required on
# Android 9+ for every signature|privileged permission it requests)
# and first-boot runtime permission grants.
PRODUCT_COPY_FILES += \
    vendor/nagisumi/permissions/privapp-permissions-nagisumi.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/privapp-permissions-nagisumi.xml \
    vendor/nagisumi/default-permissions/default-permissions-nagisumi.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/default-permissions/default-permissions-nagisumi.xml

# Overlays are added to PRODUCT_PACKAGES here when they land (overlay/README.md).

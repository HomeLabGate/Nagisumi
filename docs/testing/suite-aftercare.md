# Suite aftercare verification

## Office open flow (106)

Codex trial: GPT-6.3-Astra, bounded to Office and the Files MIME handoff. The
baseline Files chooser passed ZIP and generic types through unchanged, so Android
could omit Office for real PPTX, DOCX and XLSX files with those provider MIME types.
The change prefers the known OOXML format in that specific case and lets Office's
own picker select generic-container documents without advertising Office as a ZIP app.

- Use synthetic fixtures only. Test bundled minimal decks, documents, and sheets.
- JVM verification: Office and Files suites. The development harness exercised
  the generic ZIP handoff and synthetic picker cases; it did not simulate a real
  user's persisted storage grants.
- Android checks to run: Office document picker, Files chooser, presentation
  first and second slides, cancellation, expired provider grants, and corrupt-file
  recovery. A file-view smoke test is not a picker or persisted-permission test.
- Normal Office support is viewer-first: PDF, OOXML text/slide/sheet previews
  and simple text/CSV workflows. Native PowerPoint editing is separate task 107.

## Ink assets (095)

Static checks: 16 192-pixel pack tiles, 37 unique component mappings, 10 adaptive
foreground/monochrome pairs with matching alpha and safe-zone bounds, plus the
original Home native vector. Artwork is ready for the launcher and native suite
reviews; full-suite APK and device-mask acceptance are not implied.

# Blackline in the SHWR design system

Use the existing SHWR Figma file for design work. Keep its link and account information private. Check the page list before adding the proposed **07 — Blackline** page. The Android implementation now follows SHWR Settings. The standalone reference kit below preserves the earlier design.

## Native implementation

[Page.java](../../app/src/main/java/dev/xperia/displayswitch/Page.java) provides the header, sections, list rows, status panels and actions. It uses SHWR’s Settings patterns with a light surface. Android builds use local native views and do not require the launcher checkout or Figma.

The universal build uses an interactive display readout. The supported Xperia profile opens a scale comparison. Other phones list the modes reported by Android. The [light study](../study/Light.html) records the design direction. The earlier concepts and standalone reference are historical.

The Tools and Shortcuts rows pair a monochrome symbol with a label and detail. Shortcut status moves under the detail on narrow screens and at larger font scales. The full row opens the feature. The browser start screen gives direct access to blocking levels. Use the blank start page for review and keep screenshot protection enabled.

| SHWR reference | Blackline use |
| --- | --- |
| Settings header and groups | 32 sp detail titles, a 48 dp close target, 18 dp page edges and 22 dp panel corners. Overview uses the wordmark. |
| Clock and widgets, Default Home app | 17 sp medium labels and 14 sp details. Navigation rows have a mirrored chevron. Static readings and display status have no chevron. |
| Automatic checks | A 54 dp minimum switch with separate explanatory text. Granting permissions leaves the switch off. |
| Update review | Use the filled action for the next access step and a secondary action for reviewing permissions. |

Check that closing each detail screen returns to Overview. Deny media access and confirm that Shot Drop remains off and other tools are accessible. Check the display profile on a supported device separately. On an emulator, Unavailable and Unsupported are expected for Sony-only features.

## Shared design workflow

Only the logo differs in branding. Use the same visual language and interaction philosophy across both apps. Equivalent actions should look and behave the same, including in neutral light and dark themes. Use the same motion, feedback, error handling and accessibility patterns. Keep product-specific content and permission boundaries intact.

| Design need | Reuse or extend |
| --- | --- |
| Color, typography and spacing | Start on Foundations. Bind existing variables and text styles where their meaning matches. |
| Navigation, settings, permission steps and switches | Use instances from Components. Use Settings as the reference for hierarchy and interaction. |
| Icons | Reuse the same vectors. Extend the shared icon style for hardware functions. Use the Blackline mark for the logo. |
| Display profiles, audio capabilities and device readings | Compose these on Blackline’s page. Keep their states local until another surface needs them. |

Start with Overview and compare one interaction at a time. Check the familiar path, a mistake and recovery. Review at 393 × 851, 418 × 975 and 411 × 882 with fictional data. Keep features off until the user enables them. Preserve the Android Quick Settings route for display changes.

Use instance overrides for app content. Before changing a shared master, check affected launcher and Blackline screens. Verify component links and screenshots after editing. Keep the existing shared variables intact during migration.

## Standalone reference only

The local plugin reproduces the earlier Blackline 1.3.0-dev design for comparison in a fresh disposable file. **Do not run it in SHWR.** It creates independent styles and variables and cannot link to the shared masters. It makes no network requests.

### Import the reference on Mac or Windows

1. Extract the Blackline-Figma ZIP. Keep the folder in place for future runs.
2. In the [Figma desktop app](https://www.figma.com/downloads/), create a blank **Design** file in Drafts. Name it **Blackline standalone reference**.
3. In the main menu choose **Plugins → Development → Import plugin from manifest…** and select the extracted **manifest.json**.
4. Choose **Plugins → Development → Blackline Design System**. Zoom out with **Shift + 1** to see the whole canvas.

The plugin works on an empty page. Running it again in the same file preserves edits. Use a fresh file to try a new version. Each file has its own local components and variables. Nothing is published or shared by the plugin.

### Explore the standalone reference

- Duplicate Overview or a detail frame before editing. Change the **Profile** property on the display card. Select a nested feature status to explore **Off**, **On**, **Access needed**, **Standalone active** and **Unsupported**. Use the separate **Thumbnails** switch for Shot Drop.
- Change shared colors and dimensions in the **Blackline** collection. Type uses local text styles with Roboto, falling back to Inter if needed. Artwork comes from the Android drawables and repository wordmark.
- The reference width is 418 dp. Screen frames grow to show scrolling content. The device readings are illustrative. Android system bars, service prompts and live interactions are outside this kit. Use the Android app for behavior, text scaling and hardware checks.
- Save design changes in Figma. Review them against the Android implementation before updating code. This is a one-time starter with no automatic two-way sync.

## Build from the app checkout

From `design/figma`, run `npm ci` and `npm test`. This compiles the plugin, embeds the current artwork and exercises a mock scene graph. Import `out/Blackline-Figma/manifest.json` from the repository root. The generated folder is portable. The source lives in `design/figma/plugin.ts` and the artwork conversion lives in `build.mjs`.

After import, check the wordmark, text wrapping and profile gradient. Change the display instance to Sony Auto and back, then try the Shot Drop switch on a duplicate. Rerun the plugin to check that the duplicate and any edits remain intact. The local tests do not cover Figma rendering.

Code and app resources use GPL-3.0-only. Original documentation uses CC BY-SA 4.0. Credit Blackline and AV Xperia contributors.

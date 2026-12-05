# Sign media map

`LessonCatalog.java` is the source of truth. This file describes what each level shows.

| Level | What the lesson shows | Asset slot |
|---|---|---|
| 1 · Numbers 1–10 | The sign photo, plus 2–3 numbered hand-position steps (`LessonCatalog.NUMBER_STEPS`). The drawn cartoon hand appears only if a photo is missing | `signs/isl/numbers/number_01.png` … `number_10.png` |
| 2 · Alphabet A–Z | The sign photo (cropped from the original alphabet illustration grids). If a photo is missing, a drawn letter card is shown instead | `signs/isl/letters/letter_a.png` … `letter_z.png` |
| 3 · Basic Signs | 27 lessons, each playing its own recorded clip cropped from the original Basic Signs grid videos (see `videos/README.md`) | `videos/basic/<slug>.mp4`, thumbnail `signs/isl/basic/<slug>.png` |
| 4 · Basic sentences | 8 lessons, each playing its own recorded clip cropped from the original Basic Sentences stacked videos. The caption is hidden in quizzes | `videos/sentences/<slug>.mp4`, thumbnail `signs/isl/sentences/<slug>.png` |

Numbers and letters never use video. The quiz shows the same photo as the lesson.

## Numbers 1–10

The photos were imported from 10 generated images in timestamp order, oldest = 1. Each one was cropped to 4:3, centred on the signer, and resized to 800×600 PNG. The steps describe exactly what each photo shows.

| # | Hand shape in the photo |
|---|---|
| 1 | Index finger up |
| 2 | Index + middle (V), thumb holds the rest |
| 3 | Index + middle + ring, thumb holds the little finger |
| 4 | Four fingers up, thumb folded |
| 5 | Open hand, all five spread |
| 6 | Little finger only |
| 7 | Hooked index finger, fist turned sideways |
| 8 | Index + ring + little up, middle fingertip touches the thumb |
| 9 | Index touches the thumb in a circle, other three up |
| 10 | Thumbs-up |

**Needs review:** photos 6–10 do not match the hand shapes in the original ISL demonstration video. That video showed:

- 6 = thumb
- 7 = thumb + index
- 8 = thumb + index + middle
- 9 = thumb + three fingers
- 10 = index with a twist

Photos 9 and 10 look like the ASL signs for 9 and 10. Check them against the ISLRTC dictionary before release.

## Alphabet A–Z

All 26 letters come from the original illustration grids. The source files are not kept in the repository; only the finished photos are. Each panel was cut along the white grid dividers, then cleaned up:

- The printed letter in the corner was painted out with the background colour, so quiz photos never show the answer.
- The generator's sparkle mark was removed (F, L).
- The panel was kept whole and widened to 4:3 with plain background, so no hand is clipped.
- It was saved as an 800×600 PNG.

| Letters | Source grid (layout) |
|---|---|
| A B C / D E F | `Gemini_Generated_Image_i7z55pi7z55pi7z5.png` (3×2) |
| G H I / J K L | `Gemini_Generated_Image_8tvi5h8tvi5h8tvi.png` (3×2) |
| M N O / P Q R | `Sign Language Alphabet M–R Chart.png` (3×2) |
| S T U / V W | `Sign Language Letters S–W Grid.png` (3×2, last panel empty) |
| X Y / Z | `Sign Language X, Y, Z, and 0 Chart.png` (2×2, "0" panel skipped) |

Not used:

- `Gemini_Generated_Image_tvwcjntvwcjntvwc.png`, an older M–R grid in the teal outfit. The newer grey-outfit chart matches S–Z.
- The S–W grid's empty panel and the "0" panel.

**Needs review:** B and C look almost identical in the source grid. Check both, and the rest of the alphabet, against the ISLRTC dictionary.

To replace a letter, save a new `letter_?.png` in `letters/`. It is picked up with no code change.

## Video slugs (Levels 3–4)

- **basic (recorded clip):** remember, forget, confusion, pay_attention, explain, example, decide, happy, sad, angry, worried, stress, shy, jealous, fear, ego, patience, responsibility, hold, postpone, different, possible, impossible, difficult, culture, above, below
- **sentences (recorded clip):** i_like_you_a_lot, sorry_i_fell_asleep, its_very_cold_outside, leave_me_alone, please_help_yourself, i_hope_so, i_hope_you_understand, i_will_call_you_later

The placeholder lessons (thank you, please, sorry, yes, no, help, water, friend, hello, how are you, my name is, what is your name, nice to meet you, I am learning sign language) and their character animations were removed. Saved progress for them is kept and listed under "Saved from the earlier course" on the Progress screen.

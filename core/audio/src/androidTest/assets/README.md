# Test Audio Files

Place test audio files here for BPM detection testing.

## Filename Format

**BPM is parsed from the filename!**

Pattern: `anything_XXXbpm.ext` where XXX is the expected BPM.

Examples:
- `song_120bpm.mp3` → expects 120 BPM
- `click_140bpm.wav` → expects 140 BPM  
- `rock_90bpm_variable.m4a` → expects 90 BPM

## What Gets Tested

The test runs **audio analysis only** (NOT metadata). This verifies that the 
beat detection algorithm correctly analyzes the audio waveform.

All audio files with BPM in the filename are automatically discovered and tested.

## Creating Test Files

### Using Audacity (free audio editor):
1. Open Audacity
2. Generate > Rhythm Track
3. Set Tempo to desired BPM (e.g., 120)
4. Set Duration to 30-60 seconds
5. Click "Generate"
6. Export as MP3 with BPM in filename: `click_120bpm.mp3`

### File Guidelines:
- Duration: 30-60 seconds is sufficient
- Format: MP3, WAV, M4A, OGG, FLAC, AAC supported
- Keep files under 5MB for faster tests
- Metronome/click tracks give most accurate results

## Running Tests

```bash
./gradlew :core:audio:connectedDebugAndroidTest --info
```

Output shows a results table:
```
======================================================================
BPM DETECTION TEST RESULTS (Audio Analysis Only)
======================================================================
File                           Expected Detected Confidence Status
----------------------------------------------------------------------
click_120bpm.mp3                    120      118        92% ✓ PASS
song_140bpm.mp3                     140      142        85% ✓ PASS
======================================================================
Total: 2/2 passed
```

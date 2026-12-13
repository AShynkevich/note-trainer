import os
import resvg_py
from PIL import Image, ImageDraw

OUT_DIR = "note-trainer"
os.makedirs(OUT_DIR, exist_ok=True)

# ---------------------------------------------------------
# PRIMARY ICON & OPTION 1: "Melody Barbell" (Beamed Note Dumbbell)
# Two eighth-note heads ARE the gym weight plates on a knurled barbell,
# connected at the top by an ascending musical melody beam + soundwave pulse.
# ---------------------------------------------------------
svg_option_1 = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">
  <defs>
    <!-- Deep Obsidian & Midnight Gym Background -->
    <radialGradient id="bg1" cx="50%" cy="32%" r="78%">
      <stop offset="0%" stop-color="#192344"/>
      <stop offset="55%" stop-color="#0C1124"/>
      <stop offset="100%" stop-color="#050710"/>
    </radialGradient>

    <!-- Outer Border Highlight -->
    <linearGradient id="border1" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#00F5A0" stop-opacity="0.6"/>
      <stop offset="50%" stop-color="#00D9F5" stop-opacity="0.25"/>
      <stop offset="100%" stop-color="#FF4B72" stop-opacity="0.55"/>
    </linearGradient>

    <!-- Workout Progress Ring Gradient (Mint -> Cyan -> Electric Coral) -->
    <linearGradient id="gymArc" x1="10%" y1="15%" x2="90%" y2="85%">
      <stop offset="0%" stop-color="#00F5A0"/>
      <stop offset="45%" stop-color="#00D9F5"/>
      <stop offset="80%" stop-color="#7B2FF7"/>
      <stop offset="100%" stop-color="#FF3D71"/>
    </linearGradient>

    <!-- Left Note-Plate Gradient (Electric Mint to Cyan) -->
    <linearGradient id="plateL" x1="15%" y1="0%" x2="85%" y2="100%">
      <stop offset="0%" stop-color="#B8FFEE"/>
      <stop offset="28%" stop-color="#00F5A0"/>
      <stop offset="75%" stop-color="#00B8E6"/>
      <stop offset="100%" stop-color="#0869A8"/>
    </linearGradient>

    <!-- Right Note-Plate Gradient (Cyan to Vibrant Coral-Magenta Energy) -->
    <linearGradient id="plateR" x1="15%" y1="0%" x2="85%" y2="100%">
      <stop offset="0%" stop-color="#FFE0EC"/>
      <stop offset="28%" stop-color="#FF5E8E"/>
      <stop offset="72%" stop-color="#FF2E93"/>
      <stop offset="100%" stop-color="#8F1BFF"/>
    </linearGradient>

    <!-- Metallic Barbell Bar Gradient -->
    <linearGradient id="steelBar" x1="0%" y1="0%" x2="0%" y2="100%">
      <stop offset="0%" stop-color="#E6F0FF"/>
      <stop offset="35%" stop-color="#8FA8CC"/>
      <stop offset="70%" stop-color="#455A7A"/>
      <stop offset="100%" stop-color="#1E2A3D"/>
    </linearGradient>

    <!-- Luminous Melody Beam & Stems Gradient -->
    <linearGradient id="beamGrad" x1="0%" y1="50%" x2="100%" y2="0%">
      <stop offset="0%" stop-color="#00F5A0"/>
      <stop offset="45%" stop-color="#FFFFFF"/>
      <stop offset="100%" stop-color="#FF5E8E"/>
    </linearGradient>

    <!-- Soft Neon Glow -->
    <filter id="glow1" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="8" result="blur"/>
      <feComposite in="SourceGraphic" in2="blur" operator="over"/>
    </filter>

    <!-- Ambient Backlight -->
    <filter id="ambient1" x="-50%" y="-50%" width="200%" height="200%">
      <feGaussianBlur stdDeviation="28"/>
    </filter>

    <!-- Crisp Elevation Shadow -->
    <filter id="shadow1" x="-30%" y="-30%" width="160%" height="160%">
      <feDropShadow dx="0" dy="10" stdDeviation="10" flood-color="#03050B" flood-opacity="0.65"/>
    </filter>
  </defs>

  <!-- Android Rounded Square App Icon Background -->
  <rect x="8" y="8" width="496" height="496" rx="112" fill="url(#bg1)" stroke="url(#border1)" stroke-width="4"/>

  <!-- Ambient Gym Energy Auras -->
  <circle cx="170" cy="310" r="130" fill="#00F5A0" opacity="0.18" filter="url(#ambient1)"/>
  <circle cx="345" cy="270" r="130" fill="#FF2E93" opacity="0.18" filter="url(#ambient1)"/>

  <!-- Musical Staff Flowing Wave Lines (Subtle Background Melody Track) -->
  <g fill="none" stroke="#2D3F6E" stroke-width="2" opacity="0.55">
    <path d="M 48 220 Q 152 190, 256 220 T 464 220"/>
    <path d="M 48 244 Q 152 214, 256 244 T 464 244"/>
    <path d="M 48 268 Q 152 238, 256 268 T 464 268"/>
  </g>

  <!-- Outer Workout Rep / Tempo Ring (Unfilled Track + Active Arc) -->
  <circle cx="256" cy="264" r="196" fill="none" stroke="#1A2647" stroke-width="14"/>
  <circle cx="256" cy="264" r="196" fill="none" stroke="url(#gymArc)" stroke-width="14"
          stroke-linecap="round" stroke-dasharray="520 1240" transform="rotate(-142 256 264)"
          filter="url(#glow1)"/>

  <!-- Barbell Knurled Steel Shaft (Spans horizontally across both note-plates) -->
  <g filter="url(#shadow1)">
    <!-- Outer Barbell End Caps -->
    <rect x="46" y="323" width="420" height="26" rx="13" fill="url(#steelBar)"/>
    <!-- Center Grip Collar -->
    <rect x="192" y="320" width="128" height="32" rx="8" fill="url(#steelBar)"/>
    <!-- Top Specular Highlight on Bar -->
    <rect x="198" y="324" width="116" height="5" rx="2.5" fill="#FFFFFF" opacity="0.45"/>
    <!-- Gym Knurling Hatch Marks -->
    <g stroke="#182235" stroke-width="3" stroke-linecap="round" opacity="0.65">
      <line x1="214" y1="326" x2="214" y2="346"/>
      <line x1="228" y1="326" x2="228" y2="346"/>
      <line x1="242" y1="326" x2="242" y2="346"/>
      <line x1="256" y1="326" x2="256" y2="346"/>
      <line x1="270" y1="326" x2="270" y2="346"/>
      <line x1="284" y1="326" x2="284" y2="346"/>
      <line x1="298" y1="326" x2="298" y2="346"/>
    </g>
  </g>

  <!-- Outer Secondary Weight Plates (Left & Right) -->
  <g filter="url(#shadow1)">
    <rect x="64" y="274" width="28" height="124" rx="14" fill="url(#plateL)"/>
    <rect x="420" y="274" width="28" height="124" rx="14" fill="url(#plateR)"/>
    <!-- Highlights -->
    <rect x="69" y="286" width="6" height="100" rx="3" fill="#FFFFFF" opacity="0.35"/>
    <rect x="425" y="286" width="6" height="100" rx="3" fill="#FFFFFF" opacity="0.35"/>
  </g>

  <!-- Beamed Double Eighth-Note Stems & Ascending Melody Beam (Forms the Note + Dumbbell Frame) -->
  <g filter="url(#shadow1)">
    <!-- Left Note Stem -->
    <rect x="172" y="138" width="22" height="202" rx="11" fill="url(#beamGrad)"/>
    <!-- Right Note Stem -->
    <rect x="378" y="104" width="22" height="236" rx="11" fill="url(#beamGrad)"/>
    <!-- Primary Upper Melody Beam (Ascending from Left to Right = Progress/Training) -->
    <path d="M 172 138 L 400 100 L 400 134 L 172 172 Z" fill="url(#beamGrad)"/>
    <!-- Secondary Lower Sixteenth-Note Melody Beam -->
    <path d="M 172 186 L 400 148 L 400 174 L 172 212 Z" fill="url(#beamGrad)" opacity="0.9"/>
  </g>

  <!-- Main Note Heads = Heavy Gym Weight Discs (Tilted Elliptical Bumper Plates) -->
  <g filter="url(#shadow1)">
    <!-- Left Note-Head Weight Plate -->
    <g transform="rotate(-18 144 336)">
      <ellipse cx="144" cy="336" rx="58" ry="46" fill="url(#plateL)"/>
      <ellipse cx="144" cy="336" rx="44" ry="34" fill="none" stroke="#062838" stroke-width="4" opacity="0.45"/>
      <ellipse cx="144" cy="336" rx="38" ry="29" fill="none" stroke="#FFFFFF" stroke-width="2.5" opacity="0.35"/>
      <!-- Center Barbell Collar Hub -->
      <ellipse cx="144" cy="336" rx="16" ry="13" fill="#0B1326" stroke="#FFFFFF" stroke-width="3" stroke-opacity="0.6"/>
    </g>

    <!-- Right Note-Head Weight Plate -->
    <g transform="rotate(-18 350 336)">
      <ellipse cx="350" cy="336" rx="58" ry="46" fill="url(#plateR)"/>
      <ellipse cx="350" cy="336" rx="44" ry="34" fill="none" stroke="#2D0726" stroke-width="4" opacity="0.45"/>
      <ellipse cx="350" cy="336" rx="38" ry="29" fill="none" stroke="#FFFFFF" stroke-width="2.5" opacity="0.35"/>
      <!-- Center Barbell Collar Hub -->
      <ellipse cx="350" cy="336" rx="16" ry="13" fill="#0B1326" stroke="#FFFFFF" stroke-width="3" stroke-opacity="0.6"/>
    </g>
  </g>

  <!-- Energy Sparkle at Peak of the Ascending Note Beam -->
  <path d="M 424 62 C 427 78, 435 86, 451 89 C 435 92, 427 100, 424 116 C 421 100, 413 92, 397 89 C 413 86, 421 78, 424 62 Z"
        fill="#FFFFFF" filter="url(#glow1)"/>
</svg>
"""

# ---------------------------------------------------------
# OPTION 2: "Power Clef Kettlebell"
# A heavy gym kettlebell with an illuminated musical eighth-note emblem
# sculpted into its core and dynamic soundwave strength rings.
# ---------------------------------------------------------
svg_option_2 = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">
  <defs>
    <radialGradient id="bg2" cx="50%" cy="35%" r="78%">
      <stop offset="0%" stop-color="#1F163D"/>
      <stop offset="55%" stop-color="#0E0A1F"/>
      <stop offset="100%" stop-color="#06040F"/>
    </radialGradient>

    <linearGradient id="kbBody" x1="20%" y1="0%" x2="85%" y2="100%">
      <stop offset="0%" stop-color="#85F7FF"/>
      <stop offset="25%" stop-color="#00D9F5"/>
      <stop offset="68%" stop-color="#7B2FF7"/>
      <stop offset="100%" stop-color="#35107A"/>
    </linearGradient>

    <linearGradient id="kbHandle" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#FFFFFF"/>
      <stop offset="45%" stop-color="#9BB4D6"/>
      <stop offset="100%" stop-color="#394B68"/>
    </linearGradient>

    <linearGradient id="goldNote" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#FFF6B7"/>
      <stop offset="45%" stop-color="#FFAA00"/>
      <stop offset="100%" stop-color="#FF2E93"/>
    </linearGradient>

    <filter id="glow2" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="8" result="b"/>
      <feComposite in="SourceGraphic" in2="b" operator="over"/>
    </filter>

    <filter id="ambient2" x="-50%" y="-50%" width="200%" height="200%">
      <feGaussianBlur stdDeviation="28"/>
    </filter>

    <filter id="shadow2" x="-30%" y="-30%" width="160%" height="160%">
      <feDropShadow dx="0" dy="12" stdDeviation="12" flood-color="#04020A" flood-opacity="0.7"/>
    </filter>
  </defs>

  <!-- App Icon Container -->
  <rect x="8" y="8" width="496" height="496" rx="112" fill="url(#bg2)" stroke="#3D2970" stroke-width="4"/>

  <!-- Ambient Glows -->
  <circle cx="256" cy="280" r="150" fill="#7B2FF7" opacity="0.24" filter="url(#ambient2)"/>
  <circle cx="256" cy="210" r="110" fill="#00D9F5" opacity="0.20" filter="url(#ambient2)"/>

  <!-- Acoustic Soundwave Strength Bars (Left & Right of Kettlebell) -->
  <g fill="url(#goldNote)" filter="url(#glow2)">
    <!-- Left Equalizer Wing -->
    <rect x="48" y="280" width="14" height="64" rx="7"/>
    <rect x="76" y="246" width="14" height="132" rx="7"/>
    <!-- Right Equalizer Wing -->
    <rect x="422" y="246" width="14" height="132" rx="7"/>
    <rect x="450" y="280" width="14" height="64" rx="7"/>
  </g>

  <!-- Kettlebell Steel Handle Horns -->
  <path d="M 168 214 C 152 104, 360 104, 344 214"
        fill="none" stroke="url(#kbHandle)" stroke-width="34" stroke-linecap="round"
        filter="url(#shadow2)"/>
  <path d="M 178 190 C 170 120, 342 120, 334 190"
        fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" opacity="0.45"/>

  <!-- Kettlebell Main Cannonball Body -->
  <g filter="url(#shadow2)">
    <path d="M 140 232
             C 122 268, 118 320, 140 368
             C 160 410, 198 432, 256 432
             C 314 432, 352 410, 372 368
             C 394 320, 390 268, 372 232
             C 356 202, 314 192, 256 192
             C 198 192, 156 202, 140 232 Z"
          fill="url(#kbBody)"/>
    <!-- Flat Machined Kettlebell Base Rim -->
    <rect x="184" y="420" width="144" height="16" rx="8" fill="#1F0B4D"/>
    <!-- Upper-Left Specular Highlight Arc -->
    <path d="M 156 296 C 154 256, 174 224, 216 212"
          fill="none" stroke="#FFFFFF" stroke-width="10" stroke-linecap="round" opacity="0.42"/>
  </g>

  <!-- Recessed Gym Weight Faceplate -->
  <circle cx="256" cy="316" r="92" fill="#100A26" opacity="0.72" stroke="#00D9F5" stroke-width="3" stroke-opacity="0.5"/>

  <!-- Bold Glowing Musical Eighth Note Sculpted Inside Kettlebell Core -->
  <g filter="url(#glow2)">
    <ellipse cx="238" cy="350" rx="34" ry="25" transform="rotate(-18 238 350)" fill="url(#goldNote)"/>
    <rect x="258" y="236" width="12" height="114" rx="6" fill="url(#goldNote)"/>
    <path d="M 270 240 C 312 254, 334 282, 322 318 C 312 286, 294 268, 260 256 Z" fill="url(#goldNote)"/>
  </g>

  <!-- Peak Training Spark -->
  <path d="M 382 108 C 385 122, 392 129, 406 132 C 392 135, 385 142, 382 156 C 379 142, 372 135, 358 132 C 372 129, 379 122, 382 108 Z"
        fill="#00F5A0" filter="url(#glow2)"/>
</svg>
"""

# ---------------------------------------------------------
# OPTION 3: "Acoustic Pulse Barbell"
# A heavy gym barbell where the center shaft transforms into a glowing
# audio waveform and lifts a radiant musical note overhead.
# ---------------------------------------------------------
svg_option_3 = """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" width="512" height="512">
  <defs>
    <linearGradient id="bg3" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#111C35"/>
      <stop offset="100%" stop-color="#060A14"/>
    </linearGradient>

    <linearGradient id="waveGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#00F5A0"/>
      <stop offset="50%" stop-color="#00D9F5"/>
      <stop offset="100%" stop-color="#7B2FF7"/>
    </linearGradient>

    <linearGradient id="bumperGrad" x1="0%" y1="0%" x2="100%" y2="100%">
      <stop offset="0%" stop-color="#FF8A00"/>
      <stop offset="50%" stop-color="#FF2E93"/>
      <stop offset="100%" stop-color="#7B2FF7"/>
    </linearGradient>

    <filter id="glow3" x="-30%" y="-30%" width="160%" height="160%">
      <feGaussianBlur stdDeviation="7" result="blur"/>
      <feComposite in="SourceGraphic" in2="blur" operator="over"/>
    </filter>

    <filter id="shadow3" x="-30%" y="-30%" width="160%" height="160%">
      <feDropShadow dx="0" dy="10" stdDeviation="10" flood-color="#03050B" flood-opacity="0.65"/>
    </filter>
  </defs>

  <!-- App Icon Container -->
  <rect x="8" y="8" width="496" height="496" rx="112" fill="url(#bg3)" stroke="#243763" stroke-width="4"/>

  <!-- Concentric Gym Target / Tempo Rings -->
  <circle cx="256" cy="256" r="192" fill="none" stroke="#1A294B" stroke-width="16"/>
  <circle cx="256" cy="256" r="192" fill="none" stroke="url(#waveGrad)" stroke-width="16"
          stroke-linecap="round" stroke-dasharray="680 1200" transform="rotate(-90 256 256)"
          filter="url(#glow3)"/>

  <!-- Barbell Horizontal Spine -->
  <rect x="52" y="328" width="408" height="20" rx="10" fill="#5D7599"/>

  <!-- Left & Right Gym Weight Plate Stacks -->
  <g filter="url(#shadow3)">
    <!-- Outer Plates -->
    <rect x="64" y="274" width="32" height="128" rx="16" fill="url(#bumperGrad)"/>
    <rect x="416" y="274" width="32" height="128" rx="16" fill="url(#bumperGrad)"/>
    <!-- Inner Heavy Plates -->
    <rect x="104" y="246" width="40" height="184" rx="20" fill="url(#bumperGrad)"/>
    <rect x="368" y="246" width="40" height="184" rx="20" fill="url(#bumperGrad)"/>
    <!-- Rim Highlights -->
    <rect x="112" y="264" width="7" height="148" rx="3.5" fill="#FFFFFF" opacity="0.35"/>
    <rect x="376" y="264" width="7" height="148" rx="3.5" fill="#FFFFFF" opacity="0.35"/>
  </g>

  <!-- Soundwave Equalizer Barbell Core -->
  <g fill="url(#waveGrad)" filter="url(#glow3)">
    <rect x="166" y="298" width="16" height="80" rx="8"/>
    <rect x="196" y="272" width="16" height="132" rx="8"/>
    <rect x="226" y="248" width="16" height="180" rx="8"/>
    <rect x="256" y="264" width="16" height="148" rx="8"/>
    <rect x="286" y="286" width="16" height="104" rx="8"/>
    <rect x="316" y="304" width="16" height="68" rx="8"/>
  </g>

  <!-- Overhead Lifted Musical Eighth Note -->
  <g filter="url(#shadow3)">
    <ellipse cx="236" cy="196" rx="36" ry="26" transform="rotate(-18 236 196)" fill="#FFFFFF"/>
    <rect x="258" y="76" width="13" height="122" rx="6.5" fill="#FFFFFF"/>
    <path d="M 271 80 C 316 96, 342 126, 330 164 C 318 130, 298 110, 260 98 Z" fill="#FFFFFF"/>
  </g>

  <!-- Sparkle -->
  <path d="M 356 76 C 358 88, 365 95, 377 97 C 365 99, 358 106, 356 118 C 354 106, 347 99, 335 97 C 347 95, 354 88, 356 76 Z"
        fill="#00F5A0" filter="url(#glow3)"/>
</svg>
"""

# ---------------------------------------------------------
# ANDROID VECTOR DRAWABLE (Adaptive Icon Foreground 108x108dp)
# Ready to drop directly into res/drawable/ic_launcher_foreground.xml
# ---------------------------------------------------------
android_vector_drawable = """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="512"
    android:viewportHeight="512">

    <!-- Scaled into the 66dp (312px) Android Adaptive Icon Safe Zone -->
    <group
        android:pivotX="256"
        android:pivotY="256"
        android:scaleX="0.72"
        android:scaleY="0.72">

        <!-- Outer Workout Progress Arc -->
        <path
            android:strokeWidth="14"
            android:strokeLineCap="round"
            android:pathData="M 102,142 A 196,196 0 0,1 436,186">
            <aapt:attr name="android:strokeColor">
                <gradient
                    android:startX="102"
                    android:startY="142"
                    android:endX="436"
                    android:endY="186"
                    android:type="linear">
                    <item android:offset="0.0" android:color="#FF00F5A0"/>
                    <item android:offset="0.5" android:color="#FF00D9F5"/>
                    <item android:offset="1.0" android:color="#FFFF3D71"/>
                </gradient>
            </aapt:attr>
        </path>

        <!-- Barbell Steel Bar -->
        <path
            android:fillColor="#8FA8CC"
            android:pathData="M59,323h394c7.2,0 13,5.8 13,13v0c0,7.2 -5.8,13 -13,13h-394c-7.2,0 -13,-5.8 -13,-13v0c0,-7.2 5.8,-13 13,-13z"/>

        <!-- Outer Weight Plates -->
        <path
            android:fillColor="#00D9F5"
            android:pathData="M78,274c7.7,0 14,6.3 14,14v96c0,7.7 -6.3,14 -14,14s-14,-6.3 -14,-14v-96c0,-7.7 6.3,-14 14,-14z"/>
        <path
            android:fillColor="#FF2E93"
            android:pathData="M434,274c7.7,0 14,6.3 14,14v96c0,7.7 -6.3,14 -14,14s-14,-6.3 -14,-14v-96c0,-7.7 6.3,-14 14,-14z"/>

        <!-- Beamed Note Stems & Ascending Melody Beams -->
        <path
            android:fillColor="#FFFFFF"
            android:pathData="M172,138h22v202h-22z M378,104h22v236h-22z M172,138L400,100L400,134L172,172Z M172,186L400,148L400,174L172,212Z"/>

        <!-- Left Note-Head Weight Disc -->
        <group android:pivotX="144" android:pivotY="336" android:rotation="-18">
            <path
                android:fillColor="#00F5A0"
                android:pathData="M144,336m-58,0a58,46 0,1 1,116 0a58,46 0,1 1,-116 0"/>
            <path
                android:fillColor="#0B1326"
                android:pathData="M144,336m-16,0a16,13 0,1 1,32 0a16,13 0,1 1,-32 0"/>
        </group>

        <!-- Right Note-Head Weight Disc -->
        <group android:pivotX="350" android:pivotY="336" android:rotation="-18">
            <path
                android:fillColor="#FF3D71"
                android:pathData="M350,336m-58,0a58,46 0,1 1,116 0a58,46 0,1 1,-116 0"/>
            <path
                android:fillColor="#0B1326"
                android:pathData="M350,336m-16,0a16,13 0,1 1,32 0a16,13 0,1 1,-32 0"/>
        </group>
    </group>
</vector>
"""

files_to_render = [
    ("ic_note_trainer", svg_option_1, "Option 1: Melody Barbell (Main)"),
    ("option_1_melody_barbell", svg_option_1, "Option 1: Melody Barbell"),
    ("option_2_power_clef_kettlebell", svg_option_2, "Option 2: Power Clef Kettlebell"),
    ("option_3_acoustic_pulse_barbell", svg_option_3, "Option 3: Acoustic Pulse Barbell"),
]

rendered = []
for name, svg_str, label in files_to_render:
    svg_path = f"{OUT_DIR}/{name}.svg"
    png_path = f"{OUT_DIR}/{name}.png"
    with open(svg_path, "w", encoding="utf-8") as f:
        f.write(svg_str.strip())
    png_bytes = resvg_py.svg_to_bytes(svg_string=svg_str, width=512, height=512)
    with open(png_path, "wb") as f:
        f.write(bytes(png_bytes))
    img = Image.open(png_path).convert("RGBA")
    rendered.append((name, label, img))

with open(f"{OUT_DIR}/ic_launcher_foreground.xml", "w", encoding="utf-8") as f:
    f.write(android_vector_drawable.strip())

# Side-by-side comparison sheet in root of note-trainer/
options_only = rendered[1:]
sheet_w = 512 * 3 + 48 * 4
sheet_h = 512 + 96
sheet = Image.new("RGBA", (sheet_w, sheet_h), (11, 15, 25, 255))

for idx, (name, label, img) in enumerate(options_only):
    x = 48 + idx * (512 + 48)
    y = 48
    sheet.paste(img, (x, y), img)

sheet.save(f"{OUT_DIR}/preview_comparison.png")
print("Generated root SVG/PNG icons and preview_comparison.png in note-trainer/")

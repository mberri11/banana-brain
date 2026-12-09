# banana — tokens (verbatim from the design Tokens board, lines 1020-1133)

```
3 · Tokens
Colour
banana / sunny
#FFD23F
Home, Closet, Daily bg, tile fill
jungle
#146B45
play field bg, icon bg, switch on
leaf
#2FA35A
hidden tip, decor
pink action
#FF5D8F
primary buttons, streak, timer low
Kiki brown
#6B3E1F
fur, numbers, secondary text
peach
#F2C9A0
Kiki face, hands
cream
#FFF8E1
surfaces, nav bar, text on green
ink
#2A1708
text, outlines, shadows
banana shade
#E8B21F
banana inner curve
banana flesh
#FFF3C4
peeled banana
unripe
#9BCB3C
hidden tile band
splat
#8A5A2B
wrong tile
error ink
#B0124A
destructive, ad labels, errors
disabled fill
#E9DFC4
disabled buttons
disabled text
#7A6448
disabled labels
muted
#EFE6CC
dividers, empty dots
night
#2C4A3A
widget asleep
sweat
#8FD6F5
Kiki sweat, tears
Contrast (checked): ink on yellow 13:1 · ink on pink 6.3:1 · cream on jungle 6.4:1 · brown on yellow 6.3:1 · brown on cream 8.8:1 · error ink on cream 6.8:1. Muted alpha text is not used.
Type scale (sp)
Role	Family	Size	Weight	Line	Tracking	Sample
Display XL	Luckiest Guy	96	400	96	0 sp	Peel 123
Display L	Luckiest Guy	48	400	52	0 sp	Peel 123
Headline	Luckiest Guy	36	400	40	0 sp	Peel 123
Button XL (PEEL!)	Luckiest Guy	40	400	44	0.5 sp	Peel 123
Button L	Luckiest Guy	28	400	32	0.5 sp	Peel 123
Title	Luckiest Guy	24	400	28	0 sp	Peel 123
Tile number	Luckiest Guy	22	400	22	0 sp	Peel 123
Top app bar	Fredoka	22	600	28	0 sp	Peel 123
Body L	Fredoka	17	500	24	0 sp	Peel 123
Body	Fredoka	15	400	22	0 sp	Peel 123
Label	Fredoka	14	600	20	0.1 sp	Peel 123
Caption	Fredoka	13	500	18	0.2 sp	Peel 123
Nav label	Fredoka	12	600	16	0.4 sp	Peel 123
Luckiest Guy: uppercase-like glyphs, add 2 dp top padding to centre optically. Must survive font scale 1.3×: no fixed heights on text containers.
Spacing (dp)
4
8
12
16
20
24
32
48
Screen padding 16–20. Safe zones: top 32, bottom 24 (no taps). Touch ≥ 48.
Corner radii (dp)
8 · snackbar
12 · chips
16 · small btn
20 · cards
22 · buttons
24 · PEEL!, widget
28 · sheet, dialog
full · pills, nav
Elevation
Token	Value
chunky	solid ink offset y 5 dp, no blur (buttons, cards)
chunky pressed	y 1 dp + translateY 4 dp
small	y 4 dp (inner buttons)
border	2–3 dp ink outline on all surfaces
scrim	ink @ 55 % (sheets, dialogs), 70 % over play
snackbar	M3 level 3
No blurred shadows anywhere. Draw with Modifier.drawBehind (offset rounded rect).
Motion
Token	Value
press	90 ms
short	120–150 ms
medium	200–250 ms
long	300–400 ms
celebrate	600–900 ms
standard	cubic(0.2, 0, 0, 1)
emph. decel.	cubic(0.05, 0.7, 0.1, 1)
emph. accel.	cubic(0.3, 0, 0.8, 0.15)
overshoot	cubic(0.34, 1.56, 0.64, 1)
timer	linear
Remove animations → durations 0, keep haptics.
```

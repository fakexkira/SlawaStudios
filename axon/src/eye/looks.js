// Everything that names a look. Mostly ash. Colour is something that happens to it.
export const TONES = {
  ash:   [150, 152, 156],   // neutral
  bone:  [226, 224, 212],   // strange white
  slate: [92, 95, 101],     // dark grey
  ember: [196, 84, 18],     // dark orange
  blood: [190, 16, 14],     // creepy red
};
export const EFFECTS = ['glitch', 'pulse', 'scan', 'swarm', 'bleed', 'stare', 'roll', 'flinch', 'blink', 'dilate', 'collapse'];
export const MOODS = ['calm', 'curious', 'amused', 'hungry', 'annoyed', 'furious', 'sleepy', 'shocked', 'sad'];
// What it is doing decides how it looks: tone, how strongly it shows (heat), how fast the iris streams, and one signature effect.
export const STATES = {
  idle:      { tone: 'ash',   heat: .10, flow: .25 },
  listening: { tone: 'bone',  heat: .70, flow: .15, fx: 'pulse' },
  thinking:  { tone: 'slate', heat: .35, flow: 1.6, fx: 'swarm' },
  reading:   { tone: 'bone',  heat: .35, flow: .8,  fx: 'scan' },
  writing:   { tone: 'ember', heat: .75, flow: 2.2, fx: 'swarm' },
  running:   { tone: 'ember', heat: .95, flow: 3.0 },
  asking:    { tone: 'ember', heat: .85, flow: .1,  fx: 'stare' },
  speaking:  { tone: 'bone',  heat: .30, flow: .5 },
  failed:    { tone: 'blood', heat: 1,   flow: .4,  fx: 'glitch' },
  guarding:  { tone: 'blood', heat: .95, flow: .2,  fx: 'stare' },
  night:     { tone: 'slate', heat: .5,  flow: 1.2 },
};

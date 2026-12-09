// Banana Brain flat-vector art. Every shape here maps 1:1 to a Compose ImageVector path.
export const K = { brown:'#6B3E1F', peach:'#F2C9A0', ink:'#2A1708', y:'#FFD23F', yd:'#E8B21F', yl:'#FFF3C4', g:'#146B45', gd:'#0E5536', leaf:'#2FA35A', unripe:'#9BCB3C', pink:'#FF5D8F', cream:'#FFF8E1', splat:'#8A5A2B', sweat:'#8FD6F5', red:'#E5483B' };
const SL = 'stroke-linecap="round" stroke-linejoin="round"';
const ol = (w) => `stroke="${K.ink}" stroke-width="${w}" ${SL}`;
const uri = (vb, b) => 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(`<svg xmlns="http://www.w3.org/2000/svg" viewBox="${vb}">${b}</svg>`);
export const BAN = 'M4 16C8 56 46 56 52 14C44 30 12 32 4 16Z';

function nana(x, y, r, s = 1) {
  return `<g transform="translate(${x} ${y}) rotate(${r}) scale(${s}) translate(-28 -26)"><path d="${BAN}" fill="${K.y}" ${ol(3)}/><path d="M12 28C20 40 36 40 46 28" fill="none" stroke="${K.yd}" stroke-width="2.5" stroke-linecap="round"/><path d="M52 14L55 7" fill="none" stroke="${K.brown}" stroke-width="5" stroke-linecap="round"/><circle cx="4.5" cy="16.5" r="3" fill="${K.brown}"/></g>`;
}
const FACE = 'M64 80C62 58 84 52 100 62C116 52 138 58 136 80C136 92 130 98 126 102C132 114 124 128 100 128C76 128 68 114 74 102C70 98 64 92 64 80Z';
const EYES = {
  open: `<ellipse cx="86" cy="80" rx="6" ry="7.5" fill="${K.ink}"/><ellipse cx="114" cy="80" rx="6" ry="7.5" fill="${K.ink}"/><circle cx="88" cy="77" r="2" fill="#fff"/><circle cx="116" cy="77" r="2" fill="#fff"/>`,
  wide: `<circle cx="86" cy="80" r="10" fill="#fff" ${ol(2.5)}/><circle cx="114" cy="80" r="10" fill="#fff" ${ol(2.5)}/><circle cx="86" cy="81" r="3.5" fill="${K.ink}"/><circle cx="114" cy="81" r="3.5" fill="${K.ink}"/>`,
  side: `<circle cx="86" cy="80" r="9" fill="#fff" ${ol(2.5)}/><circle cx="114" cy="80" r="9" fill="#fff" ${ol(2.5)}/><circle cx="82" cy="80" r="4.5" fill="${K.ink}"/><circle cx="110" cy="80" r="4.5" fill="${K.ink}"/>`,
  happy: `<path d="M79 83Q86 74 93 83M107 83Q114 74 121 83" fill="none" ${ol(4)}/>`,
  closed: `<path d="M79 80Q86 86 93 80M107 80Q114 86 121 80" fill="none" ${ol(4)}/>`,
  squint: `<path d="M80 74L92 80L80 86M120 74L108 80L120 86" fill="none" ${ol(4)}/>`,
};
EYES.grumpy = EYES.open + `<path d="M78 70h17v9H78zM105 70h17v9h-17z" fill="${K.peach}"/><path d="M78 79h17M105 79h17" fill="none" ${ol(3)}/>`;
const BR = {
  neutral: ['M76 63Q86 58 94 64', 'M106 64Q114 58 124 63'],
  raised: ['M76 57Q85 50 94 56', 'M106 65Q115 62 124 66'],
  worried: ['M76 64Q86 62 94 55', 'M106 55Q114 62 124 64'],
  high: ['M74 54Q84 45 94 52', 'M106 52Q116 45 126 54'],
  happy: ['M76 60Q85 54 94 59', 'M106 59Q115 54 124 60'],
  angry: ['M76 58Q86 61 96 67', 'M104 67Q114 61 124 58'],
  sleepy: ['M77 67Q86 65 94 68', 'M106 68Q114 65 123 67'],
};
const brows = (b) => BR[b].map(d => `<path d="${d}" fill="none" ${ol(5)}/>`).join('');
const MOUTH = {
  smile: `<path d="M88 113Q100 121 112 113" fill="none" ${ol(3.5)}/>`,
  smirk: `<path d="M88 115Q103 119 113 108" fill="none" ${ol(3.5)}/>`,
  wavy: `<path d="M86 114Q91 109 96 114Q101 119 106 114Q111 109 114 114" fill="none" ${ol(3)}/>`,
  O: `<ellipse cx="100" cy="116" rx="8" ry="10" fill="${K.ink}"/><ellipse cx="100" cy="121" rx="5" ry="3.5" fill="${K.pink}"/>`,
  laugh: `<path d="M84 106Q100 103 116 106Q115 126 100 126Q85 126 84 106Z" fill="${K.ink}" ${ol(2)}/><path d="M91 120Q100 113 109 120Q105 125 100 125Q95 125 91 120Z" fill="${K.pink}"/>`,
  frown: `<path d="M88 118Q100 109 112 118" fill="none" ${ol(3.5)}/>`,
  grin: `<path d="M86 108Q100 126 114 108Z" fill="${K.ink}" ${ol(2.5)}/><path d="M93 117Q100 112 107 117Q104 120 100 120Q96 120 93 117Z" fill="${K.pink}"/>`,
  sleep: `<circle cx="100" cy="115" r="3.5" fill="${K.ink}"/>`,
  none: '',
};
const head = (e, b, m, x = '') => `<path d="M86 32Q92 14 100 26Q107 12 115 32Z" fill="${K.brown}" ${ol(3)}/>
<circle cx="50" cy="80" r="21" fill="${K.brown}" ${ol(3)}/><circle cx="50" cy="80" r="11" fill="${K.peach}"/>
<circle cx="150" cy="80" r="21" fill="${K.brown}" ${ol(3)}/><circle cx="150" cy="80" r="11" fill="${K.peach}"/>
<circle cx="100" cy="76" r="50" fill="${K.brown}" ${ol(3)}/><path d="${FACE}" fill="${K.peach}" ${ol(2.5)}/>${EYES[e]}${brows(b)}
<ellipse cx="95" cy="99" rx="2.6" ry="2" fill="${K.ink}"/><ellipse cx="105" cy="99" rx="2.6" ry="2" fill="${K.ink}"/>${MOUTH[m]}${x}`;
const ARM = (d, f) => `<path d="${d}" fill="none" stroke="${K.ink}" stroke-width="19" ${SL}/><path d="${d}" fill="none" stroke="${f}" stroke-width="13" ${SL}/>`;
const HAND = (x, y) => `<circle cx="${x}" cy="${y}" r="9" fill="${K.peach}" ${ol(3)}/>`;
const GLOVE = (x, y) => `<circle cx="${x}" cy="${y}" r="14" fill="${K.red}" ${ol(3)}/><path d="M${x - 7} ${y - 5}q4-4 9-3" fill="none" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/>`;
const BODY = (coat) => `<ellipse cx="100" cy="162" rx="44" ry="36" fill="${coat ? '#fff' : K.brown}" ${ol(3)}/>` +
  (coat ? `<path d="M86 130L100 178L114 130Z" fill="${K.brown}" ${ol(2.5)}/><path d="M86 130L95 160L84 163M114 130L105 160L116 163" fill="none" ${ol(2.5)}/><rect x="117" y="168" width="15" height="11" rx="2" fill="#fff" ${ol(2.5)}/><path d="M122 168V160" stroke="${K.pink}" stroke-width="3" stroke-linecap="round"/>`
        : `<ellipse cx="100" cy="168" rx="27" ry="24" fill="${K.peach}"/>`) +
  `<ellipse cx="78" cy="197" rx="15" ry="7" fill="${K.peach}" ${ol(3)}/><ellipse cx="122" cy="197" rx="15" ry="7" fill="${K.peach}" ${ol(3)}/>`;
const BOW = `<path d="M100 138L82 128V148Z" fill="${K.pink}" ${ol(3)}/><path d="M100 138L118 128V148Z" fill="${K.pink}" ${ol(3)}/><rect x="94" y="132" width="12" height="12" rx="4" fill="${K.pink}" ${ol(3)}/>`;
const SUN = `<path d="M71 70H98V77A10 10 0 0 1 88 87H81A10 10 0 0 1 71 77Z" fill="${K.ink}"/><path d="M102 70H129V77A10 10 0 0 1 119 87H112A10 10 0 0 1 102 77Z" fill="${K.ink}"/><path d="M98 73H102M71 72L58 76M129 72L142 76" fill="none" ${ol(4)}/><path d="M76 74h6M107 74h6" stroke="#fff" stroke-width="2.5" stroke-linecap="round"/>`;
const PARTY = `<g transform="rotate(14 102 34)"><path d="M80 36L102 -16L124 36Z" fill="${K.pink}" ${ol(3)}/><circle cx="101" cy="8" r="4" fill="${K.y}"/><circle cx="93" cy="26" r="4" fill="${K.y}"/><circle cx="111" cy="24" r="4" fill="${K.y}"/><circle cx="102" cy="-18" r="7" fill="${K.y}" ${ol(3)}/></g>`;
const CROWN = `<path d="M72 38L70 6L87 22L100 -2L113 22L130 6L128 38Z" fill="${K.y}" ${ol(3)}/><circle cx="100" cy="28" r="4" fill="${K.pink}" ${ol(2)}/><circle cx="84" cy="31" r="3" fill="${K.pink}" ${ol(2)}/><circle cx="116" cy="31" r="3" fill="${K.pink}" ${ol(2)}/>`;
const HALF = `<path d="M94 116Q94 108 97 110Q100 105 103 110Q106 108 106 116V134H94Z" fill="${K.yl}" ${ol(2.5)}/><path d="M92 132H108Q110 150 102 158Q98 159 94 154Q90 146 92 132Z" fill="${K.y}" ${ol(2.5)}/><path d="M93 133Q80 130 74 142Q86 144 96 138Z" fill="${K.y}" ${ol(2.5)}/><path d="M107 133Q120 130 126 142Q114 144 104 138Z" fill="${K.y}" ${ol(2.5)}/><path d="M97 134Q100 150 103 134Z" fill="${K.yd}" ${ol(2)}/><path d="M100 158v5" stroke="${K.brown}" stroke-width="4" stroke-linecap="round"/>`;
const CHEEKS = `<circle cx="73" cy="108" r="9" fill="${K.peach}" ${ol(2.5)}/><circle cx="127" cy="108" r="9" fill="${K.peach}" ${ol(2.5)}/>`;
const FINGER = `<path d="M180 111L189 100" fill="none" stroke="${K.ink}" stroke-width="10" ${SL}/><path d="M180 111L189 100" fill="none" stroke="${K.peach}" stroke-width="4.5" ${SL}/>`;
const SWEAT = `<path d="M150 34Q159 47 155 54Q149 59 144 53Q141 46 150 34Z" fill="${K.sweat}" ${ol(2.5)}/><path d="M163 58Q168 65 166 69Q162 72 159 69Q157 65 163 58Z" fill="${K.sweat}" ${ol(2)}/>`;
const POSES = {
  idle: { arms: ['M62 142Q74 172 122 164', 'M138 142Q126 172 78 164'], hands: [[122, 164], [78, 164]], mid: nana(140, 138, -40, .95), e: 'open', b: 'neutral', m: 'smile' },
  taunt: { arms: ['M62 144Q50 166 70 178', 'M138 142Q162 134 176 118'], hands: [[70, 178], [177, 116]], mid: FINGER, e: 'open', b: 'raised', m: 'smirk' },
  eating: { armsFront: true, arms: ['M62 146Q60 130 86 132', 'M138 146Q140 130 114 132'], hands: [[88, 132], [112, 132]], pre: HALF, e: 'happy', b: 'happy', m: 'none', x: CHEEKS },
  nervous: { arms: ['M62 142Q72 168 94 162', 'M138 142Q128 168 106 162'], hands: [[95, 162], [105, 162]], mid: nana(100, 160, 95, .85), e: 'side', b: 'worried', m: 'wavy', fx: SWEAT },
  shocked: { handsFront: true, arms: ['M64 140Q40 128 36 100', 'M136 140Q160 128 164 100'], hands: [[36, 98], [164, 98]], e: 'wide', b: 'high', m: 'O',
    fx: nana(168, 188, 150, .85) + `<path d="M152 148l-3-9M166 144v-10M180 148l4-9M28 28l10 10M172 28l-10 10M100 -18v10" fill="none" ${ol(3.5)}/>` },
  laughing: { arms: ['M62 142Q64 174 90 172', 'M138 142Q136 174 110 172'], hands: [[90, 172], [110, 172]], e: 'squint', b: 'happy', m: 'laugh',
    fx: `<path d="M74 86Q66 96 70 101Q77 102 76 93Z" fill="${K.sweat}" ${ol(2)}/><path d="M126 86Q134 96 130 101Q123 102 124 93Z" fill="${K.sweat}" ${ol(2)}/><path d="M22 54l-12-4M20 70H8M178 54l12-4M180 70h12" fill="none" ${ol(3.5)}/>` },
  clapping: { arms: ['M62 142Q74 162 95 152', 'M138 142Q126 162 105 150'], hands: [[96, 152], [104, 148]], e: 'happy', b: 'happy', m: 'grin',
    fx: `<path d="M82 140l-8-7M118 138l8-7M78 156H66M122 154h12" fill="none" ${ol(3.5)}/>` },
  sleeping: { arms: ['M62 144Q56 170 70 184', 'M138 144Q144 170 130 184'], hands: [[70, 184], [130, 184]], e: 'closed', b: 'sleepy', m: 'sleep', tilt: -10,
    fx: `<path d="M148 4h13l-13 15h13" fill="none" ${ol(3.5)}/><path d="M170 -14h9l-9 10h9" fill="none" ${ol(3)}/>` },
};
POSES.grumpy = { ...POSES.idle, e: 'grumpy', b: 'angry', m: 'frown' };

export function kiki(pose = 'idle', outfit = 'none') {
  const p = POSES[pose] || POSES.idle;
  const sl = outfit === 'labcoat' ? '#fff' : K.brown;
  const arms = p.arms.map(d => ARM(d, sl)).join('');
  const hands = p.hands.map(([x, y]) => outfit === 'gloves' ? GLOVE(x, y) : HAND(x, y)).join('');
  const mid = outfit === 'gloves' && pose !== 'taunt' ? '' : (p.mid || '');
  let hd = head(p.e, p.b, p.m, p.x || '') + (outfit === 'sunglasses' ? SUN : '') + (outfit === 'party' ? PARTY : '') + (outfit === 'crown' ? CROWN : '');
  if (p.tilt) hd = `<g transform="rotate(${p.tilt} 100 130)">${hd}</g>`;
  let s = BODY(outfit === 'labcoat') + (outfit === 'bowtie' ? BOW : '');
  if (p.armsFront) s += hd + arms + (p.pre || '') + hands;
  else if (p.handsFront) s += arms + hd + hands;
  else s += arms + mid + hands + hd;
  return uri('0 -24 200 230', s + (p.fx || ''));
}

export function tile(state = 'showing') {
  if (state === 'wrong') return uri('0 0 56 56', `<path d="M28 14C34 12 36 20 41 18C48 16 50 24 46 28C52 32 50 40 43 39C42 46 34 48 30 42C26 48 16 46 17 39C9 40 6 32 12 29C6 24 10 16 17 19C20 13 24 15 28 14Z" fill="${K.splat}" ${ol(2.5)}/><circle cx="8" cy="45" r="3" fill="${K.splat}"/><circle cx="49" cy="11" r="2.5" fill="${K.splat}"/><circle cx="50" cy="47" r="2" fill="${K.splat}"/><path d="M19 25l7-3 1 5zM33 35l6 1-3 4z" fill="${K.y}"/><path d="M2 23v10M54 23v10" fill="none" ${ol(2.5)}/>`);
  if (state === 'peeling' || state === 'peeled') return uri('0 0 56 56', `<g transform="translate(0 2)"><path d="M22 36Q10 40 5 52Q16 50 26 42Z" fill="${K.y}" ${ol(2)}/><path d="M34 36Q46 40 51 52Q40 50 30 42Z" fill="${K.y}" ${ol(2)}/><path d="M24 40Q28 57 32 40Z" fill="${K.yd}" ${ol(2)}/><path d="M8 18C12 44 44 44 48 16C40 32 16 34 8 18Z" fill="${K.yl}" ${ol(2.5)}/></g>`);
  const green = state === 'hidden';
  return uri('0 0 56 56', `<defs><clipPath id="c"><path d="${BAN}"/></clipPath></defs><g transform="translate(0 1)"><path d="${BAN}" fill="${K.y}"/>${green ? `<g clip-path="url(#c)"><path d="M31 0H41V60H31Z" fill="${K.unripe}"/><path d="M40 0H60V60H40Z" fill="${K.leaf}"/></g>` : ''}<path d="M12 28C20 40 36 40 46 28" fill="none" stroke="${K.yd}" stroke-width="2.5" stroke-linecap="round"/><path d="${BAN}" fill="none" ${ol(2.5)}/><path d="M52 14L55 7" fill="none" stroke="${green ? '#1F7A3E' : K.brown}" stroke-width="4.5" stroke-linecap="round"/><circle cx="4.5" cy="16.5" r="2.6" fill="${K.brown}"/></g>`);
}

const CBS = ['<circle cx="8" cy="4" r="3"/>', '<rect x="3" y="2.5" width="10" height="3" rx="1.5"/>', '<path d="M8 .5L12 7.5H4Z"/>', '<rect x="5" y="1" width="6" height="6"/>', '<path d="M8 0L12 4L8 8L4 4Z"/>', '<path d="M7 0h2v3h3v2H9v3H7V5H4V3h3Z"/>', `<circle cx="8" cy="4" r="2.6" fill="none" stroke="${K.brown}" stroke-width="1.6"/>`, `<path d="M3.5 1.5L8 6L12.5 1.5" fill="none" stroke="${K.brown}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>`, '<path d="M8 0l1.2 2.6 2.8.3-2.1 1.9.6 2.8L8 6.2 5.5 7.6l.6-2.8L4 2.9l2.8-.3z"/>'];
export const CB_NAMES = ['dot', 'bar', 'triangle', 'square', 'diamond', 'plus', 'ring', 'chevron', 'star'];
export function cb(n) { n = +n || 1; return uri('0 0 16 11', `<g fill="${K.brown}">${CBS[(n - 1) % 9]}</g>${n > 9 ? `<rect x="3" y="9.5" width="10" height="1.5" fill="${K.brown}"/>` : ''}`); }
export function life(on = true) { return uri('0 0 56 44', `<g transform="translate(0 2)">${on ? `<path d="${BAN}" fill="${K.y}" ${ol(3)}/><path d="M52 14L55 7" stroke="${K.brown}" stroke-width="5" stroke-linecap="round"/>` : `<path d="${BAN}" fill="none" stroke="${K.cream}" stroke-opacity=".6" stroke-width="3" stroke-dasharray="5 4"/>`}</g>`); }
export function finger() { return uri('0 0 48 64', `<path d="M17 8a5 5 0 0 1 10 0v19l2-.5a5 5 0 0 1 5.5 2.5 4.5 4.5 0 0 1 6 3.5V44c0 10-6.5 17-16 17h-2c-7 0-12-3.5-15-9.5L2 41a4.5 4.5 0 0 1 7-5.5l8 7.5V8z" fill="${K.peach}" ${ol(2.5)}/><path d="M27 27v8M34.5 29v7" fill="none" ${ol(2)}/>`); }
export function leaf(c = K.leaf) { return uri('0 0 60 100', `<path d="M30 2C56 28 56 72 30 98C4 72 4 28 30 2Z" fill="${c}"/><path d="M30 12V90" stroke="#000" stroke-opacity=".18" stroke-width="3" stroke-linecap="round"/>`); }
export function peelCoin() { return uri('0 0 32 32', `<path d="M13 10Q4 14 3 27Q10 23 14.5 14Z" fill="${K.y}" ${ol(2)}/><path d="M19 10Q28 14 29 27Q22 23 17.5 14Z" fill="${K.y}" ${ol(2)}/><path d="M13 10Q16 32 19 10Z" fill="${K.yd}" ${ol(2)}/><path d="M16 10V4" stroke="${K.brown}" stroke-width="3.5" stroke-linecap="round"/>`); }
export function burst(c1 = K.y, c2 = '#FFE27A') { let r = ''; for (let i = 0; i < 16; i++) { const a = i * 22.5; r += `<path d="M0 0L-60 -700L60 -700Z" transform="rotate(${a})" fill="${i % 2 ? c1 : c2}"/>`; } return uri('-400 -400 800 800', `<rect x="-400" y="-400" width="800" height="800" fill="${c1}"/>${r}`); }

const HEAD_T = 'translate(216 226) scale(1.25) translate(-100 -76)';
const BAN_T = 'translate(92 150.5) scale(4.2)';
const ONE = 'M207 293L219 286H225V322H214V299L207 301Z';
export function appIcon(layer = 'full', mono = '#000') {
  const bg = `<rect width="432" height="432" fill="${K.g}"/><g fill="${K.leaf}" fill-opacity=".35"><path d="M-20 120C60 60 150 70 190 0H-20Z"/><path d="M452 300C380 350 330 420 340 452H452Z"/></g>`;
  const fg = `<g transform="${HEAD_T}">${head('open', 'raised', 'none')}</g><g transform="${BAN_T}"><path d="${BAN}" fill="${K.y}" stroke="${K.ink}" stroke-width="1.9" ${SL}/><path d="M12 28C20 40 36 40 46 28" fill="none" stroke="${K.yd}" stroke-width="1.6" stroke-linecap="round"/><path d="M52 14L55 7" fill="none" stroke="${K.brown}" stroke-width="2.6" stroke-linecap="round"/><circle cx="4.5" cy="16.5" r="2.4" fill="${K.brown}"/></g><circle cx="162" cy="268" r="16" fill="${K.peach}" ${ol(5)}/><circle cx="268" cy="266" r="16" fill="${K.peach}" ${ol(5)}/><circle cx="214" cy="304" r="25" fill="#fff" ${ol(5)}/><path d="${ONE}" fill="${K.ink}"/>`;
  if (layer === 'bg') return uri('0 0 432 432', bg);
  if (layer === 'fg') return uri('0 0 432 432', fg);
  if (layer === 'mono') return uri('0 0 432 432', `<defs><mask id="m"><rect width="432" height="432" fill="#fff"/><g transform="${HEAD_T}"><path d="${FACE}" fill="#000"/><circle cx="50" cy="80" r="11" fill="#000"/><circle cx="150" cy="80" r="11" fill="#000"/></g><circle cx="214" cy="304" r="25" fill="#000"/></mask></defs><g mask="url(#m)" fill="${mono}"><g transform="${HEAD_T}"><circle cx="50" cy="80" r="21"/><circle cx="150" cy="80" r="21"/><path d="M86 32Q92 14 100 26Q107 12 115 32Z"/><circle cx="100" cy="76" r="50"/></g><g transform="${BAN_T}"><path d="${BAN}"/><path d="M52 14L55 7" stroke="${mono}" stroke-width="2.6" stroke-linecap="round"/></g></g><g transform="${HEAD_T}" fill="${mono}"><ellipse cx="86" cy="80" rx="6" ry="7.5"/><ellipse cx="114" cy="80" rx="6" ry="7.5"/><ellipse cx="95" cy="99" rx="2.6" ry="2"/><ellipse cx="105" cy="99" rx="2.6" ry="2"/>${BR.raised.map(d => `<path d="${d}" fill="none" stroke="${mono}" stroke-width="5" stroke-linecap="round"/>`).join('')}</g><path d="${ONE}" fill="${mono}"/>`);
  return uri('0 0 432 432', bg + fg);
}

const I = {
  play: '<path d="M8 5.5v13l10.5-6.5z"/>',
  pause: '<path d="M9 5v14M15 5v14"/>',
  back: '<path d="M19 12H5M11 6l-6 6 6 6"/>',
  close: '<path d="M6 6l12 12M18 6L6 18"/>',
  settings: '<path d="M4 7h8M18 7h2M4 17h2M12 17h8"/><circle cx="15" cy="7" r="2.5"/><circle cx="9" cy="17" r="2.5"/>',
  records: '<path d="M8 4h8v5a4 4 0 0 1-8 0zM8 6H5.5a2.5 2.5 0 0 0 2.6 3.4M16 6h2.5a2.5 2.5 0 0 1-2.6 3.4M12 13v4M8.5 20h7M10 17h4v3h-4z"/>',
  closet: '<path d="M12 8.5V8c0-1 2-1.3 2-3a2 2 0 0 0-4 0M12 8.5l8.3 6.4c.8.6.4 1.6-.5 1.6H4.2c-.9 0-1.3-1-.5-1.6z"/>',
  lock: '<rect x="5.5" y="10.5" width="13" height="10" rx="2"/><path d="M8.5 10.5V8a3.5 3.5 0 0 1 7 0v2.5M12 14.5v2"/>',
  peel: '<path d="M12 4.5v2M12 6.5c-1.2 4.5-1 9 0 13 1-4 1.2-8.5 0-13zM11 7.5C7 8.5 4.5 12 4 17c2.8-2 5-5 6.5-8.5M13 7.5c4 1 6.5 4.5 7 9.5-2.8-2-5-5-6.5-8.5"/>',
  timer: '<circle cx="12" cy="13.5" r="7"/><path d="M12 13.5V10M10 3h4M12 3v3.5M18 7l1.5-1.5"/>',
  ad: '<rect x="3" y="5.5" width="18" height="13" rx="2.5"/><path d="M10.5 9.5v5l4-2.5z"/>',
  share: '<circle cx="17.5" cy="5.5" r="2.5"/><circle cx="6.5" cy="12" r="2.5"/><circle cx="17.5" cy="18.5" r="2.5"/><path d="M8.7 10.7l6.6-3.9M8.7 13.3l6.6 3.9"/>',
  sound: '<path d="M4 9.5v5h3.5L12 18V6L7.5 9.5z"/><path d="M15.5 9.5a3.5 3.5 0 0 1 0 5M18 7a7 7 0 0 1 0 10"/>',
  music: '<path d="M9 17.5V6l10-2v11.5"/><circle cx="6.5" cy="17.5" r="2.5"/><circle cx="16.5" cy="15.5" r="2.5"/>',
  haptics: '<rect x="8" y="4" width="8" height="16" rx="2"/><path d="M4.5 8.5v7M19.5 8.5v7M2 10.5v3M22 10.5v3"/>',
  eye: '<path d="M2.5 12S6 6 12 6s9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6z"/><circle cx="12" cy="12" r="3"/>',
  info: '<circle cx="12" cy="12" r="9"/><path d="M12 11v5.5M12 7.8v.2"/>',
  shield: '<path d="M12 3.5l7 2.8v5.2c0 4.3-3 7.7-7 9-4-1.3-7-4.7-7-9V6.3z"/><path d="M9 12l2.2 2.2L15.5 10"/>',
  reset: '<path d="M4.5 12a7.5 7.5 0 1 0 2.2-5.3L4.5 9M4.5 4.5V9H9"/>',
  check: '<path d="M5 12.5l4.5 4.5L19 7.5"/>',
  streak: '<path d="M12 21a6 6 0 0 0 6-6c0-4.5-3.5-6.5-4.5-11-1.3 2.5-2.3 3.7-3.3 4.6C9.3 7.4 9 6.5 9 5.5 7 7.5 6 10.5 6 15a6 6 0 0 0 6 6z"/><path d="M12 21a2.5 2.5 0 0 1-2.5-2.5c0-1.7 1.3-2.7 2.5-4.5 1.2 1.8 2.5 2.8 2.5 4.5A2.5 2.5 0 0 1 12 21z"/>',
  daily: '<rect x="4" y="5.5" width="16" height="14.5" rx="2.5"/><path d="M4 10h16M8.5 3.5v4M15.5 3.5v4"/>',
  blitz: '<path d="M13.5 3L5.5 13.5h6L10.5 21l8-10.5h-6z"/>',
  reverse: '<path d="M7 3.5L3.5 7 7 10.5M3.5 7H17M17 13.5l3.5 3.5-3.5 3.5M20.5 17H7"/>',
  endless: '<path d="M8 8.5c-2 0-3.5 1.6-3.5 3.5S6 15.5 8 15.5c3.5 0 4.5-7 8-7 2 0 3.5 1.6 3.5 3.5S18 15.5 16 15.5c-3.5 0-4.5-7-8-7z"/>',
  steal: '<path d="M4 9c1 6.5 5.5 10.5 11.5 10.5 2 0 3.5-.6 4.5-1.6-5 .3-9.5-3.3-11-9.4M4 9l1-3.5h2.6L9 9"/><path d="M15 3.5l.8 2.5M19.5 5l-1.7 1.8M21 9.5l-2.5.2"/>',
  second: '<path d="M12 20s-7.5-4.6-7.5-10A4.2 4.2 0 0 1 12 7.6 4.2 4.2 0 0 1 19.5 10c0 5.4-7.5 10-7.5 10z"/><path d="M12 10.5v5M9.5 13h5"/>',
  plus: '<path d="M12 5v14M5 12h14"/>',
  star: '<path d="M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z"/>',
  chevron: '<path d="M9.5 6l6 6-6 6"/>',
  external: '<path d="M14 4.5h5.5V10M19.5 4.5L11 13M17.5 14v4.5a1 1 0 0 1-1 1h-11a1 1 0 0 1-1-1v-11a1 1 0 0 1 1-1H10"/>',
  hint: '<path d="M9 11V5.5a1.5 1.5 0 0 1 3 0V11M12 10V9a1.5 1.5 0 0 1 3 0v2M15 10.5a1.5 1.5 0 0 1 3 0V15a6 6 0 0 1-6 6h-.5a5.5 5.5 0 0 1-4.7-2.6L5 15.3a1.5 1.5 0 0 1 2.4-1.8L9 15"/>',
  wifioff: '<path d="M3 3l18 18M8.5 16a5 5 0 0 1 7 0M5 12.5a10 10 0 0 1 4-2.3M19 12.5a10 10 0 0 0-3.2-2M2 9a15 15 0 0 1 5-2.8M22 9a15 15 0 0 0-9-3.9M12 19.5h.01"/>',
  home: '<path d="M4 11l8-7 8 7v9h-5.5v-6h-5v6H4z"/>',
};
export const ICON_NAMES = Object.keys(I);
export function icon(name = 'play', c = K.ink) { return uri('0 0 24 24', `<g fill="none" stroke="${c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">${I[name] || ''}</g>`); }

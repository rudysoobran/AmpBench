const presets = [
  { id: "class_a_ce", short: "Class-A CE", name: "Class-A CE Preamp", topology: "single", description: "Single-ended voltage-divider biased common-emitter stage with emitter bypass and RC coupling.", supply: 12, min: 5, max: 45, load: 10000, input: 100, gain: 24, cin: 4.7, cout: 22, comp: 100, iq: 4, transistor: "BC547B", rin: 10000, rout: 3800, swing: v => v / 2 - 1.4, fcHigh: v => v },
  { id: "class_ab_pp", short: "Class-AB", name: "Class-AB Push-Pull", topology: "dual", description: "Dual-rail complementary BJT power amplifier with differential input, VAS, Vbe multiplier, and emitter-follower output.", supply: 35, min: 12, max: 80, load: 8, input: 775, gain: 26, cin: 4.7, cout: 47, comp: 100, iq: 45, transistor: "2SC5200", rin: 22000, rout: 0.08, swing: v => v - 3.2, fcHigh: v => 1 / (2 * Math.PI * 18000 * (v * 1e-12) * 0.25) },
  { id: "jlh_1969", short: "JLH 1969", name: "JLH 1969 Class-A", topology: "single", description: "Iconic John Linsley Hood 4-transistor Class-A amplifier with capacitive speaker coupling.", supply: 27, min: 12, max: 42, load: 8, input: 500, gain: 20, cin: 10, cout: 2200, comp: 47, iq: 1200, transistor: "2N3055", rin: 18000, rout: 0.25, swing: v => v / 2 - 2.8, fcHigh: v => 1 / (2 * Math.PI * 22000 * (v * 1e-12) * 0.18) },
  { id: "opamp_cmoy", short: "CMoy / Op-Amp", name: "CMoy / Op-Amp", topology: "dual", description: "Clean dual-supply non-inverting audio op-amp gain stage for line preamps and studio headphones.", supply: 15, min: 4.5, max: 22, load: 32, input: 300, gain: 14, cin: 1, cout: 100, comp: 47, iq: 6, transistor: "NE5532", rin: 47000, rout: 10, swing: v => v - 1.8, fcHigh: v => 1 / (2 * Math.PI * 18000 * (v * 1e-12) * 0.25) },
  { id: "diff_pair", short: "Diff Pair", name: "Long-Tailed Diff", topology: "dual", description: "Low-distortion dual-rail differential input pair with constant-current tail bias for power amp front-ends.", supply: 24, min: 9, max: 60, load: 10000, input: 200, gain: 28, cin: 2.2, cout: 47, comp: 68, iq: 2, transistor: "KSA992", rin: 10000, rout: 1200, swing: v => v - 2.5, fcHigh: v => 1 / (2 * Math.PI * 18000 * (v * 1e-12) * 0.25) }
];
const e24 = [1,1.1,1.2,1.3,1.5,1.6,1.8,2,2.2,2.4,2.7,3,3.3,3.6,3.9,4.3,4.7,5.1,5.6,6.2,6.8,7.5,8.2,9.1];
const e6 = [1,1.5,2.2,3.3,4.7,6.8];
let current = { ...presets[1] };
let phaseVisible = false;

const $ = (id) => document.getElementById(id);
const round = (n, digits = 1) => Number.isFinite(n) ? Number(n.toFixed(digits)) : 0;
const fmt = (n, digits = 1) => round(n, digits).toLocaleString("en-US", { maximumFractionDigits: digits });
const freq = n => n >= 1000 ? `${fmt(n / 1000, n >= 10000 ? 1 : 2)} kHz` : `${fmt(n, n >= 100 ? 0 : 1)} Hz`;
const ohms = n => n >= 1e6 ? `${fmt(n / 1e6, 2)} MΩ` : n >= 1000 ? `${fmt(n / 1000, 2)} kΩ` : `${fmt(n, n < 1 ? 2 : 1)} Ω`;
const caps = n => n >= 1000 ? `${fmt(n / 1000, 2)} mF` : n >= 1 ? `${fmt(n, 1)} µF` : `${fmt(n * 1000, 0)} nF`;
const escapeHtml = value => String(value).replace(/[&<>"']/g, char => ({ "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;" })[char]);
function nearest(values, raw) {
  const decade = 10 ** Math.floor(Math.log10(Math.max(raw, 1e-9)));
  return [...values.map(x => x * decade), decade * 10].reduce((best, value) => Math.abs(value - raw) < Math.abs(best - raw) ? value : best);
}
function setPreset(preset) {
  current = { ...preset };
  $("supply").min = preset.min;
  $("supply").max = preset.max;
  $("supply").step = preset.max > 50 ? 1 : 0.5;
  ["supply","load","input","gain","cin","cout"].forEach(id => $(id).value = current[id]);
  render();
  renderPresets();
}
function valuesFromControls() {
  ["supply","load","input","gain","cin","cout"].forEach(id => current[id] = Number($(id).value));
  render();
}
function analyze() {
  const vcc = current.supply, rl = Math.max(2, current.load);
  const av = 10 ** (current.gain / 20), targetVrms = current.input / 1000 * av;
  const targetVpk = targetVrms * Math.SQRT2, maxVpk = Math.max(.2, current.swing(vcc));
  const effectiveVpk = Math.min(targetVpk, maxVpk);
  let rin = current.rin, rout = current.rout, low2R = rl;
  if (current.id === "class_ab_pp") low2R = 22000 / Math.max(.5, av - 1);
  const fLow1 = 1 / (2 * Math.PI * rin * current.cin * 1e-6);
  const fLow2 = 1 / (2 * Math.PI * low2R * current.cout * 1e-6);
  let high = current.fcHigh(current.comp);
  if (current.id === "class_a_ce") high = 1 / (2 * Math.PI * Math.max(rout * .5, 100) * Math.max(current.comp * 1e-12 * (av + 1), 10e-12));
  if (current.id === "class_ab_pp") high = Math.min(260000, Math.max(12000, high));
  if (current.id === "jlh_1969") high = Math.min(280000, Math.max(15000, high));
  if (current.id === "class_a_ce") high = Math.min(450000, Math.max(5000, high));
  const low = Math.max(fLow1, fLow2);
  const requestedWatts = targetVpk ** 2 / (2 * rl), outputWatts = effectiveVpk ** 2 / (2 * rl);
  const dcPower = vcc * current.iq / 1000;
  const dissipation = current.topology === "dual" ? Math.max(2 * vcc * current.iq / 1000, (2 * vcc * effectiveVpk / rl / Math.PI) + (2 * vcc * current.iq / 1000) - outputWatts) : Math.max(dcPower - outputWatts, dcPower * .65);
  return { av, maxVpk, effectiveVpk, outputWatts, maxWatts: maxVpk ** 2 / (2 * rl), clipping: targetVpk > maxVpk, headroom: Math.max(-100, Math.min(100, (maxVpk - targetVpk) / maxVpk * 100)), low, high, rin, rout, fLow1, fLow2, dissipation, biasVb: current.id === "class_a_ce" ? Math.max(vcc * .12, .5) + .65 : current.id === "jlh_1969" ? vcc / 2 + .7 : .65, biasVe: current.id === "class_a_ce" ? Math.max(vcc * .12, .5) : current.id === "jlh_1969" ? vcc / 2 - .7 : 0, biasVc: current.id === "class_a_ce" ? Math.max(vcc * .55, 1.5) : current.id === "jlh_1969" ? vcc / 2 : vcc };
}
function renderChart(a) {
  const w = 600, h = 190, pad = { l: 42, r: 20, t: 12, b: 27 };
  const x = f => pad.l + (Math.log10(f) - 0) / 5 * (w - pad.l - pad.r);
  const y = db => pad.t + (30 - db) / 60 * (h - pad.t - pad.b);
  const grid = [];
  for (const db of [-30,-20,-10,0,10,20,30]) grid.push(`<line x1="${pad.l}" y1="${y(db)}" x2="${w-pad.r}" y2="${y(db)}" stroke="#ffffff12"/><text class="chart-label" x="${pad.l-8}" y="${y(db)+3}" text-anchor="end">${db}</text>`);
  for (const decade of [1,10,100,1000,10000,100000]) grid.push(`<line x1="${x(decade)}" y1="${pad.t}" x2="${x(decade)}" y2="${h-pad.b}" stroke="#ffffff12"/><text class="chart-label" x="${x(decade)}" y="${h-8}" text-anchor="middle">${decade >= 1000 ? `${decade/1000}k` : decade}</text>`);
  const points = Array.from({ length: 100 }, (_, i) => {
    const f = 10 ** (i / 99 * 5);
    const lowLoss = 10 * Math.log10(1 + (a.low / f) ** 2);
    const highLoss = 10 * Math.log10(1 + (f / a.high) ** 2);
    return `${x(f).toFixed(1)},${y(Math.max(-30, 20 - lowLoss - highLoss)).toFixed(1)}`;
  }).join(" ");
  const phase = phaseVisible ? `<polyline points="${Array.from({length:50},(_,i)=>{const f=10**(i/49*5); const deg=(Math.atan(f/a.low)-Math.atan(f/a.high))*180/Math.PI; return `${x(f).toFixed(1)},${y(deg/3).toFixed(1)}`}).join(" ")}" fill="none" stroke="#77a9ff" stroke-width="1.5" stroke-dasharray="4 4"/>` : "";
  $("response-chart").innerHTML = `<svg viewBox="0 0 ${w} ${h}" aria-hidden="true">${grid.join("")}<polyline points="${points}" fill="none" stroke="#65e3ce" stroke-width="2.5" stroke-linejoin="round"/>${phase}<text class="chart-label" x="${w/2}" y="${h-1}" text-anchor="middle">Frequency (Hz, log scale) · ${phaseVisible ? "dashed = phase estimate" : "gain (dB)"}</text></svg>`;
}
function recommendationRows(a) {
  const cin = nearest(e6, 1e6 / (2 * Math.PI * a.rin * 20));
  const cout = nearest(e6, 1e6 / (2 * Math.PI * current.load * 20));
  const rg = current.id === "class_ab_pp" ? 22000 / Math.max(.5, a.av - 1) : current.id === "jlh_1969" ? Math.max(68, 2700 / Math.max(.5, a.av - 1)) : 1000;
  const rf = current.id === "jlh_1969" ? 2700 : current.id === "class_ab_pp" ? 22000 : Math.max(100, rg * Math.max(.1,a.av-1));
  return [
    { id: "Cin", role: "Input coupling · 20 Hz", exact: caps(1e6/(2*Math.PI*a.rin*20)), standard: caps(cin), apply: "cin", value: cin },
    { id: current.id === "class_ab_pp" ? "Cfb" : "Cout", role: "Output / feedback capacitor", exact: caps(1e6/(2*Math.PI*current.load*20)), standard: caps(cout), apply: "cout", value: cout },
    { id: "Rf", role: "Feedback resistor", exact: ohms(rf), standard: `${ohms(nearest(e24,rf))} (E24)` },
    { id: "Rg", role: "Gain-set resistor", exact: ohms(rg), standard: `${ohms(nearest(e24,rg))} (E24)` }
  ];
}
function render() {
  const a = analyze();
  $("topology-title").textContent = current.name;
  $("topology-description").textContent = current.description;
  $("supply-value").textContent = `${current.topology === "dual" ? "±" : "+"}${fmt(current.supply,1)} V`;
  $("load-value").textContent = ohms(current.load);
  $("input-value").textContent = `${fmt(current.input,0)} mV RMS`;
  $("gain-value").textContent = `${fmt(current.gain,0)} dB`;
  $("cin-value").textContent = caps(current.cin);
  $("cout-value").textContent = caps(current.cout);
  $("rail-status").innerHTML = `<i></i><span>${current.topology === "dual" ? "±" : "+"}${fmt(current.supply,0)} V</span>`;
  $("clip-badge").textContent = a.clipping ? "CLIPPING" : "WITHIN RAILS";
  $("clip-badge").className = `status-badge ${a.clipping ? "clip" : "safe"}`;
  $("metric-power").textContent = a.outputWatts < 1 ? `${fmt(a.outputWatts*1000,0)} mW` : `${fmt(a.outputWatts,2)} W`;
  $("metric-maxpower").textContent = `Max unclipped ${fmt(a.maxWatts,2)} W @ ${ohms(current.load)}`;
  $("metric-gain").textContent = `${fmt(20*Math.log10(a.av),1)} dB`;
  $("metric-vpp").textContent = `${fmt(a.effectiveVpk*2,2)} Vpp`;
  $("metric-low").textContent = freq(a.low);
  $("metric-high").textContent = freq(a.high);
  $("safety-note").className = `safety-note ${a.clipping ? "warning" : ""}`;
  $("safety-note").textContent = a.clipping ? `Output is clipping: target swing exceeds the estimated rail limit by ${fmt(Math.abs(a.headroom),0)}%.` : `Estimated headroom: ${fmt(a.headroom,0)}% · Output stage remains within the modeled rail limits.`;
  renderChart(a);
  $("recommendations").innerHTML = recommendationRows(a).map(r => `<div class="recommendation"><span class="designator">${r.id}</span><span>${r.role}<small class="part-exact">Exact target ${r.exact}</small></span><span class="part-value">${r.standard}</span></div>`).join("");
  const notes = [["Input impedance", ohms(a.rin)], ["Output impedance", ohms(a.rout)], ["Bias base", `${fmt(a.biasVb,2)} V`], ["Bias collector", `${fmt(a.biasVc,2)} V`], ["Device dissipation", `${fmt(a.dissipation,2)} W`], ["Primary device", current.transistor]];
  $("bench-notes").innerHTML = notes.map(([k,v]) => `<div class="note"><span>${k}</span><strong>${v}</strong></div>`).join("");
  const saved = JSON.parse(localStorage.getItem("ampbench-designs") || "[]");
  $("save-count").textContent = `${saved.length} saved`;
  $("saved-designs").hidden = !saved.length;
  $("saved-designs").innerHTML = saved.map((d,i) => `<div class="saved-item"><button data-load="${i}">${escapeHtml(d.label)}</button><button data-delete="${i}" aria-label="Delete ${escapeHtml(d.label)}">Remove</button></div>`).join("");
  document.querySelectorAll("[data-load]").forEach(b => b.onclick = () => {
    const design = JSON.parse(localStorage.getItem("ampbench-designs"))[b.dataset.load];
    const preset = presets.find(p => p.id === design.id);
    if (preset) setPreset({ ...preset, ...design });
  });
  document.querySelectorAll("[data-delete]").forEach(b => b.onclick = () => { const list = JSON.parse(localStorage.getItem("ampbench-designs") || "[]"); list.splice(b.dataset.delete,1); localStorage.setItem("ampbench-designs",JSON.stringify(list)); render(); });
}
function setControls() { ["supply","load","input","gain","cin","cout"].forEach(id => $(id).value = current[id]); render(); }
function renderPresets() {
  $("preset-list").innerHTML = presets.map(p => `<button class="preset ${p.id === current.id ? "active" : ""}" data-preset="${p.id}">${p.short}</button>`).join("");
  document.querySelectorAll("[data-preset]").forEach(b => b.onclick = () => setPreset(presets.find(p => p.id === b.dataset.preset)));
}
document.querySelectorAll(".tab").forEach(tab => tab.addEventListener("click", () => {
  document.querySelectorAll(".tab").forEach(x => x.classList.toggle("active", x === tab));
  document.querySelectorAll(".page").forEach(x => { const active = x.id === `${tab.dataset.page}-page`; x.classList.toggle("active",active); x.hidden = !active; });
}));
["supply","load","input","gain","cin","cout"].forEach(id => $(id).addEventListener("input", valuesFromControls));
$("reset-design").onclick = () => setPreset(presets.find(p => p.id === current.id));
$("phase-toggle").onclick = () => { phaseVisible = !phaseVisible; $("phase-toggle").textContent = phaseVisible ? "Hide phase" : "Show phase"; renderChart(analyze()); };
$("apply-caps").onclick = () => { const a = analyze(), recs = recommendationRows(a); current.cin = recs[0].value; current.cout = recs[1].value; setControls(); };
$("save-design").onclick = () => {
  const label = window.prompt("Name this design", `${current.short} ${fmt(current.supply,0)}V`);
  if (!label?.trim()) return;
  const saved = JSON.parse(localStorage.getItem("ampbench-designs") || "[]");
  saved.unshift({ id: current.id, label: label.trim(), supply: current.supply, load: current.load, input: current.input, gain: current.gain, cin: current.cin, cout: current.cout });
  localStorage.setItem("ampbench-designs", JSON.stringify(saved.slice(0,12)));
  render();
};
const calcSpecs = {
  power: { title: "Power & rail", intro: "Estimate the voltage swing, current, and rail voltage for a target RMS output.", fields: [["watts","Target output","W",10,.01,500],["load","Load impedance","Ω",8,1,1000]], calc: v => { const vrms=Math.sqrt(v.watts*v.load), peak=vrms*Math.SQRT2; return [["Output voltage (RMS)",`${fmt(vrms,2)} V`],["Peak / peak-to-peak",`${fmt(peak,2)} V / ${fmt(2*peak,2)} Vpp`],["Load current (RMS)",`${fmt(vrms/v.load,3)} A`],["Suggested rail",`${fmt(peak+4,2)} V per rail`],["Gain from 1 Vrms",`${fmt(20*Math.log10(vrms),2)} dBV`]]; } },
  caps: { title: "Coupling capacitors", intro: "Find the nearest E6 capacitor for a desired high-pass cutoff.", fields: [["resistance","Input / load resistance","Ω",10000,1,1e7],["cutoff","Target cutoff","Hz",20,1,20000]], calc: v => { const exact=1e6/(2*Math.PI*v.resistance*v.cutoff), standard=nearest(e6,exact); return [["Exact capacitance",caps(exact)],["Suggested E6 value",caps(standard)],["Actual cutoff",freq(1e6/(2*Math.PI*v.resistance*standard))],["Reactance at 1 kHz",ohms(1/(2*Math.PI*1000*standard*1e-6))]]; } },
  bias: { title: "BJT voltage-divider bias", intro: "Estimate a stiff divider with emitter voltage near 12% of the supply.", fields: [["supply","Supply voltage","V",current.supply,1,100],["current","Collector current","mA",4,.1,500],["hfe","Transistor hFE", "",200,20,1000]], calc: v => { const ic=Math.max(.0001,v.current/1000), ve=Math.max(v.supply*.12,.4), vc=ve+(v.supply-ve)*.5, vb=ve+.65, rc=(v.supply-vc)/ic, re=ve/ic, div=ic/8, r2=vb/div, r1=(v.supply-vb)/(div+ic/Math.max(20,v.hfe)); return [["Base / emitter",`${fmt(vb,2)} V / ${fmt(ve,2)} V`],["Collector / VCE",`${fmt(vc,2)} V / ${fmt(vc-ve,2)} V`],["R1 / R2",`${ohms(nearest(e24,r1))} / ${ohms(nearest(e24,r2))}`],["Rc / Re",`${ohms(nearest(e24,rc))} / ${ohms(nearest(e24,re))}`],["Transistor dissipation",`${fmt((vc-ve)*ic,2)} W`]]; } },
  zobel: { title: "Zobel network", intro: "Calculate a speaker output damping network from load impedance and voice-coil inductance.", fields: [["load","Load impedance","Ω",8,2,1000],["inductance","Voice-coil inductance","mH",0.8,.01,100]], calc: v => { const r=Math.max(2,v.load), l=Math.max(.00005,v.inductance/1000), rz=r*1.25, c=l/(r*r); return [["Series resistor",`${ohms(nearest(e24,rz))} (E24)`],["Capacitor",`${fmt(c*1e9,2)} nF`],["Corner frequency",`${fmt(1/(2*Math.PI*rz*c)/1000,2)} kHz`]]; } },
  thermal: { title: "Heatsink sizing", intro: "Estimate the heatsink thermal resistance required for a transistor dissipation target.", fields: [["dissipation","Dissipation","W",Math.max(1,round(analyze().dissipation,1)),.1,1000],["junction","Maximum junction temperature","°C",150,40,250],["ambient","Ambient temperature","°C",25,-20,80],["jc","Junction-to-case RθJC","°C/W",1.5,.1,30],["cs","Case-to-sink RθCS","°C/W",.5,0,20]], calc: v => { const total=Math.max(5,v.junction-v.ambient)/Math.max(.1,v.dissipation), sink=total-v.jc-v.cs; return [["Required total Rθ",`${fmt(total,2)} °C/W`],["Required heatsink Rθ",`${fmt(sink,2)} °C/W`],["Bare-device limit",`${fmt(Math.max(5,v.junction-v.ambient)/35,2)} W`],["Recommendation",sink<=0?"Impossible — reduce load or parallel devices":sink<2.2?"Large / fan-cooled sink":sink<6?"Medium finned heatsink":"Small clip-on heatsink"]]; } }
};
function renderCalculator(type) {
  const spec = calcSpecs[type];
  $("calculator-card").innerHTML = `<p class="eyebrow">QUICK DESIGN TOOL</p><h2>${spec.title}</h2><p class="muted calc-intro">${spec.intro}</p><div class="calc-inputs">${spec.fields.map(([id,label,unit,value,min,max]) => `<label>${label}${unit ? ` (${unit})` : ""}<input type="number" id="calc-${id}" value="${value}" min="${min}" max="${max}" step="any"></label>`).join("")}</div><div id="calc-results" class="calc-results"></div><p class="disclaimer">Calculated values are engineering estimates; verify component ratings and operating conditions before building.</p>`;
  const update = () => {
    const vals = Object.fromEntries(spec.fields.map(([id]) => [id, Number($(`calc-${id}`).value)]));
    if (Object.values(vals).some(n => !Number.isFinite(n))) { $("calc-results").textContent = "Enter valid numeric values to calculate."; return; }
    $("calc-results").innerHTML = spec.calc(vals).map(([name,value]) => `<div class="calc-result"><span>${name}</span><strong>${value}</strong></div>`).join("");
  };
  spec.fields.forEach(([id]) => $(`calc-${id}`).addEventListener("input",update));
  update();
}
document.querySelectorAll(".calc-tab").forEach(tab => tab.addEventListener("click", () => {
  document.querySelectorAll(".calc-tab").forEach(x => x.classList.toggle("active",x === tab));
  renderCalculator(tab.dataset.calc);
}));
renderPresets();
setPreset(presets[1]);
renderCalculator("power");
